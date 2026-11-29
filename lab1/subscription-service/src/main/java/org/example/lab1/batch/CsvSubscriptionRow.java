package org.example.lab1.batch;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Рядок CSV із номером фізичного рядка для зрозумілого журналу помилок імпорту. */
public record CsvSubscriptionRow(int rowNumber, Long id, String name, BigDecimal price,
                                 LocalDate billingDate, Long userId, Long categoryId) { }
