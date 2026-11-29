package org.example.lab1.batch;

/** Помилка одного некоректного CSV-рядка, яку batch-job може пропустити в межах заданого ліміту. */
public class ImportRowValidationException extends RuntimeException {
    public ImportRowValidationException(String message) { super(message); }
    public ImportRowValidationException(String message, Throwable cause) { super(message, cause); }
}
