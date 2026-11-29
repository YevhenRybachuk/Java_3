package org.example.lab1.batch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import org.example.lab1.audit.AuditActorContext;
import org.example.lab1.entity.Subscription;
import org.example.lab1.repository.SubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.job.Job;
import org.springframework.mock.web.MockMultipartFile;

class CsvImportServiceTest {
    private static final String CSV = "id,name,price,billingDate,userId,categoryId\n,Music,8.50,2030-01-01,5,9\n";

    @TempDir
    Path importDirectory;

    private JobOperator operator;
    private JobRepository jobRepository;
    private Job job;
    private CsvImportService importService;

    @BeforeEach
    void setUp() {
        operator = mock(JobOperator.class);
        jobRepository = mock(JobRepository.class);
        job = mock(Job.class);
        importService = new CsvImportService(operator, jobRepository, job, importDirectory.toString());
        when(jobRepository.getJobInstances("subscriptionCsvImport", 0, 100)).thenReturn(List.of());
        JobExecution accepted = mock(JobExecution.class);
        when(accepted.getId()).thenReturn(51L);
        try {
            when(operator.start(any(Job.class), any(JobParameters.class))).thenReturn(accepted);
        } catch (Exception failure) {
            throw new AssertionError(failure);
        }
    }

    @Test
    @DisplayName("Безпечне CSV-завантаження зберігається за SHA-256 і запускає Spring Batch")
    void start_validCsvStoresContentAndLaunchesJob() throws Exception {
        var result = importService.start(upload("subscriptions.csv", CSV), false);

        assertEquals(51L, result.getId());
        String hash = sha256(CSV);
        assertEquals(CSV, Files.readString(importDirectory.resolve(hash + ".csv")));
        verify(operator).start(any(Job.class), any(JobParameters.class));
    }

    @Test
    @DisplayName("Ім'я файлу з path traversal відхиляється до запуску завдання")
    void start_pathTraversalFilenameIsRejected() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> importService.start(upload("..\\outside.csv", CSV), false));

        verify(operator, never()).start(any(Job.class), any(JobParameters.class));
    }

    @Test
    @DisplayName("Файл без розширення CSV відхиляється")
    void start_nonCsvFilenameIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> importService.start(upload("subscriptions.txt", CSV), false));
    }

    @Test
    @DisplayName("Повторний вміст повертає конфлікт, якщо не дозволено свідомий повторний запуск")
    void start_duplicateContentWithoutRerunIsRejected() throws Exception {
        JobInstance instance = mock(JobInstance.class);
        JobExecution previousExecution = mock(JobExecution.class);
        JobParameters previousParameters = new JobParametersBuilder()
                .addString("fileHash", sha256(CSV), true)
                .toJobParameters();
        when(jobRepository.getJobInstances("subscriptionCsvImport", 0, 100)).thenReturn(List.of(instance));
        when(jobRepository.getJobExecutions(instance)).thenReturn(List.of(previousExecution));
        when(previousExecution.getJobParameters()).thenReturn(previousParameters);
        when(previousExecution.isRunning()).thenReturn(false);

        assertThrows(DuplicateImportException.class,
                () -> importService.start(upload("again.csv", CSV), false));

        verify(operator, never()).start(any(Job.class), any(JobParameters.class));
    }

    @Test
    @DisplayName("allowRerun=true створює новий запуск для файлу з уже відомим вмістом")
    void start_duplicateContentWithRerunLaunchesNewExecution() throws Exception {
        JobInstance instance = mock(JobInstance.class);
        JobExecution previousExecution = mock(JobExecution.class);
        JobParameters previousParameters = new JobParametersBuilder()
                .addString("fileHash", sha256(CSV), true)
                .toJobParameters();
        when(jobRepository.getJobInstances("subscriptionCsvImport", 0, 100)).thenReturn(List.of(instance));
        when(jobRepository.getJobExecutions(instance)).thenReturn(List.of(previousExecution));
        when(previousExecution.getJobParameters()).thenReturn(previousParameters);
        when(previousExecution.isRunning()).thenReturn(false);

        var result = importService.start(upload("again.csv", CSV), true);

        assertEquals(51L, result.getId());
        verify(operator).start(any(Job.class), any(JobParameters.class));
    }

    @Test
    @DisplayName("Writer виконує flush під автором csv-import для полів аудиту та ревізії")
    void writer_flushesWithImportActor() throws Exception {
        SubscriptionRepository repository = mock(SubscriptionRepository.class);
        SubscriptionImportWriter writer = new SubscriptionImportWriter(repository);
        Subscription subscription = new Subscription();
        org.springframework.batch.infrastructure.item.Chunk<ImportedSubscription> chunk =
                new org.springframework.batch.infrastructure.item.Chunk<>(List.of(new ImportedSubscription(2, subscription)));
        org.mockito.Mockito.doAnswer(invocation -> {
            assertEquals("csv-import", AuditActorContext.currentActor().orElseThrow());
            return List.of(subscription);
        }).when(repository).saveAllAndFlush(any(Iterable.class));

        writer.write(chunk);

        verify(repository).saveAllAndFlush(any(Iterable.class));
        assertEquals(java.util.Optional.empty(), AuditActorContext.currentActor());
    }

    private static MockMultipartFile upload(String filename, String content) {
        return new MockMultipartFile("file", filename, "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(String content) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(content.getBytes(StandardCharsets.UTF_8)));
    }
}
