package org.example.lab1.batch;

/** Запитаний execution ID відсутній або належить іншому batch-job. */
public class ImportExecutionNotFoundException extends RuntimeException {
    public ImportExecutionNotFoundException(long id) { super("Виконання імпорту " + id + " не знайдено"); }
}
