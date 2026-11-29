package org.example.lab1.batch;

/** Повторне завантаження вже обробленого файлу без явного прапорця повторного запуску. */
public class DuplicateImportException extends RuntimeException {
    public DuplicateImportException(String message) { super(message); }
}
