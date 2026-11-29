package org.example.lab1.reporting;

/** Повідомляє клієнту, що звіт не вдалося повністю підготувати. */
public class ReportGenerationException extends RuntimeException {
    public ReportGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
