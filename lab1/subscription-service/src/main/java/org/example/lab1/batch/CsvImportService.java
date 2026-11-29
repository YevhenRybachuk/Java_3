package org.example.lab1.batch;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.launch.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Приймає файл, безпечно зберігає його за вмістом та запускає асинхронний Spring Batch job. */
@Service
public class CsvImportService {
    private static final String JOB_NAME = "subscriptionCsvImport";
    private static final int INSTANCE_PAGE_SIZE = 100;

    private final JobOperator jobOperator;
    private final JobRepository jobRepository;
    private final Job importJob;
    private final Path importDirectory;

    public CsvImportService(@Qualifier("csvImportJobOperator") JobOperator jobOperator,
                            JobRepository jobRepository,
                            @Qualifier("subscriptionCsvImportJob") Job importJob,
                            @Value("${app.import.directory:./imports}") String importDirectory) {
        this.jobOperator = jobOperator;
        this.jobRepository = jobRepository;
        this.importJob = importJob;
        this.importDirectory = Path.of(importDirectory).toAbsolutePath().normalize();
    }

    public JobExecution start(MultipartFile upload, boolean allowRerun) {
        String originalFilename = validateFilename(upload.getOriginalFilename());
        if (upload.isEmpty()) throw new IllegalArgumentException("CSV-файл порожній");

        Path temporaryFile = null;
        try {
            Files.createDirectories(importDirectory);
            temporaryFile = Files.createTempFile(importDirectory, ".csv-upload-", ".tmp");
            copyUpload(upload, temporaryFile);
            String fileHash = sha256(temporaryFile);

            if (hasPreviousExecution(fileHash, allowRerun)) {
                throw new DuplicateImportException("Файл із таким вмістом уже імпортувався; задайте allowRerun=true для повторного запуску");
            }

            Path safeFile = importDirectory.resolve(fileHash + ".csv").normalize();
            ensureInsideImportDirectory(safeFile);
            Files.move(temporaryFile, safeFile, StandardCopyOption.REPLACE_EXISTING);
            temporaryFile = null;

            JobParametersBuilder parameters = new JobParametersBuilder()
                    .addString("fileHash", fileHash, true)
                    .addString("filePath", safeFile.toString(), false)
                    .addString("originalFilename", originalFilename, false);
            if (allowRerun) parameters.addString("rerunToken", UUID.randomUUID().toString(), true);

            return jobOperator.start(importJob, parameters.toJobParameters());
        } catch (DuplicateImportException | IllegalArgumentException failure) {
            throw failure;
        } catch (JobExecutionAlreadyRunningException | JobInstanceAlreadyCompleteException failure) {
            throw new DuplicateImportException("Для цього файлу вже є активний або завершений імпорт");
        } catch (Exception failure) {
            throw new IllegalStateException("Не вдалося запустити імпорт CSV", failure);
        } finally {
            if (temporaryFile != null) {
                try { Files.deleteIfExists(temporaryFile); }
                catch (IOException ignored) { /* Тимчасовий файл не впливає на результат job. */ }
            }
        }
    }

    public ImportStatusResponse status(long executionId) {
        JobExecution execution = jobRepository.getJobExecution(executionId);
        if (execution == null || !JOB_NAME.equals(execution.getJobInstance().getJobName())) {
            throw new ImportExecutionNotFoundException(executionId);
        }
        int read = 0;
        int written = 0;
        int filtered = 0;
        int skipped = 0;
        for (StepExecution step : execution.getStepExecutions()) {
            read += step.getReadCount();
            written += step.getWriteCount();
            filtered += step.getFilterCount();
            skipped += step.getReadSkipCount() + step.getProcessSkipCount() + step.getWriteSkipCount();
        }
        String message = execution.getExitStatus() == null ? "" : execution.getExitStatus().getExitDescription();
        return new ImportStatusResponse(executionId, execution.getStatus().name(), read,
                written, filtered, skipped, message);
    }

    private boolean hasPreviousExecution(String hash, boolean allowRerun) {
        int start = 0;
        while (true) {
            List<JobInstance> instances = jobRepository.getJobInstances(JOB_NAME, start, INSTANCE_PAGE_SIZE);
            if (instances.isEmpty()) return false;
            for (JobInstance instance : instances) {
                for (JobExecution execution : jobRepository.getJobExecutions(instance)) {
                    JobParameters params = execution.getJobParameters();
                    if (!hash.equals(params.getString("fileHash"))) continue;
                    if (execution.isRunning() || !allowRerun) return true;
                }
            }
            if (instances.size() < INSTANCE_PAGE_SIZE) return false;
            start += INSTANCE_PAGE_SIZE;
        }
    }

    private String validateFilename(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("/") || filename.contains("\\")
                || Path.of(filename).isAbsolute() || !filename.toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
            throw new IllegalArgumentException("Потрібно передати CSV-файл з безпечним ім'ям без шляхів");
        }
        return filename;
    }

    private void ensureInsideImportDirectory(Path file) {
        if (!file.startsWith(importDirectory)) throw new IllegalArgumentException("Недозволений шлях до файлу імпорту");
    }

    private static void copyUpload(MultipartFile upload, Path destination) throws IOException {
        try (InputStream input = upload.getInputStream()) {
            Files.copy(input, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String sha256(Path file) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(file)) {
            byte[] buffer = new byte[16 * 1024];
            int length;
            while ((length = input.read(buffer)) != -1) digest.update(buffer, 0, length);
        }
        return HexFormat.of().formatHex(digest.digest());
    }
}
