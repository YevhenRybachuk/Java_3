package org.example.lab1.batch;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.configuration.JobRegistry;
import org.springframework.batch.core.configuration.support.MapJobRegistry;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.launch.support.TaskExecutorJobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineTokenizer;
import org.springframework.batch.infrastructure.item.file.transform.FieldSet;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.beans.factory.annotation.Value;

/** Описує chunk-oriented імпорт і обмежений пул потоків для асинхронного запуску Batch job. */
@Configuration
@RequiredArgsConstructor
public class CsvImportJobConfiguration {
    private final SubscriptionImportProcessor processor;
    private final SubscriptionImportWriter writer;
    private final ImportSkipListener skipListener;

    @Bean
    public JobRegistry batchJobRegistry() {
        return new MapJobRegistry();
    }

    @Bean
    public JobOperator csvImportJobOperator(JobRepository jobRepository, JobRegistry batchJobRegistry,
                                            TaskExecutor csvImportTaskExecutor)
            throws Exception {
        TaskExecutorJobOperator operator = new TaskExecutorJobOperator();
        operator.setJobRepository(jobRepository);
        operator.setJobRegistry(batchJobRegistry);
        operator.setTaskExecutor(csvImportTaskExecutor);
        operator.afterPropertiesSet();
        return operator;
    }

    @Bean
    public TaskExecutor csvImportTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(10);
        executor.setThreadNamePrefix("csv-import-");
        executor.initialize();
        return executor;
    }

    @Bean
    public Job subscriptionCsvImportJob(JobRepository jobRepository, Step subscriptionCsvImportStep) {
        return new JobBuilder("subscriptionCsvImport", jobRepository)
                .start(subscriptionCsvImportStep)
                .build();
    }

    @Bean
    public Step subscriptionCsvImportStep(JobRepository jobRepository,
                                          PlatformTransactionManager transactionManager,
                                          FlatFileItemReader<CsvSubscriptionRow> csvSubscriptionReader,
                                          @Value("${app.import.chunk-size:100}") int chunkSize,
                                          @Value("${app.import.skip-limit:25}") int skipLimit) {
        return new StepBuilder("subscriptionCsvImportStep", jobRepository)
                .<CsvSubscriptionRow, ImportedSubscription>chunk(chunkSize)
                .transactionManager(transactionManager)
                .reader(csvSubscriptionReader)
                .processor(processor)
                .writer(writer)
                .faultTolerant()
                .skip(ImportRowValidationException.class)
                .skip(org.springframework.batch.infrastructure.item.file.FlatFileParseException.class)
                .skipLimit(skipLimit)
                .listener(skipListener)
                .build();
    }

    @Bean
    @StepScope
    public FlatFileItemReader<CsvSubscriptionRow> csvSubscriptionReader(
            @Value("#{jobParameters['filePath']}") String filePath) {
        DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();
        tokenizer.setNames("id", "name", "price", "billingDate", "userId", "categoryId");
        return new FlatFileItemReaderBuilder<CsvSubscriptionRow>()
                .name("csvSubscriptionReader")
                .resource(new FileSystemResource(Path.of(filePath)))
                .encoding("UTF-8")
                .linesToSkip(1)
                .lineMapper((line, lineNumber) -> mapLine(tokenizer.tokenize(line), lineNumber))
                .build();
    }

    private CsvSubscriptionRow mapLine(FieldSet fields, int lineNumber) {
        try {
            return new CsvSubscriptionRow(lineNumber, nullableLong(fields.readString("id")),
                    fields.readString("name").trim(), nullableDecimal(fields.readString("price")),
                    nullableDate(fields.readString("billingDate")), nullableLong(fields.readString("userId")),
                    nullableLong(fields.readString("categoryId")));
        } catch (NumberFormatException | DateTimeParseException failure) {
            throw new ImportRowValidationException("неправильний формат числа або дати", failure);
        }
    }

    private static Long nullableLong(String value) {
        return value == null || value.isBlank() ? null : Long.valueOf(value.trim());
    }

    private static BigDecimal nullableDecimal(String value) {
        return value == null || value.isBlank() ? null : new BigDecimal(value.trim());
    }

    private static LocalDate nullableDate(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value.trim());
    }
}
