package org.example.lab1.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.listener.SkipListener;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.stereotype.Component;

/** Логує кожен пропуск із номером рядка CSV та причиною помилки. */
@Component
public class ImportSkipListener implements SkipListener<CsvSubscriptionRow, ImportedSubscription> {
    private static final Logger log = LoggerFactory.getLogger(ImportSkipListener.class);

    @Override
    public void onSkipInRead(Throwable failure) {
        if (failure instanceof FlatFileParseException parseFailure) {
            log.warn("Імпорт CSV пропустив рядок {}: {}", parseFailure.getLineNumber(), rootMessage(failure));
        } else {
            log.warn("Імпорт CSV пропустив нерозібраний рядок (номер невідомий): {}", rootMessage(failure));
        }
    }

    @Override
    public void onSkipInProcess(CsvSubscriptionRow row, Throwable failure) {
        log.warn("Імпорт CSV пропустив рядок {}: {}", row.rowNumber(), rootMessage(failure));
    }

    @Override
    public void onSkipInWrite(ImportedSubscription item, Throwable failure) {
        log.warn("Імпорт CSV пропустив рядок {} під час запису: {}", item.rowNumber(), rootMessage(failure));
    }

    private static String rootMessage(Throwable failure) {
        Throwable root = failure;
        while (root.getCause() != null) root = root.getCause();
        return root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();
    }
}
