package org.example.lab1.reporting;

/** Не розкриває існування документа, який належить іншому користувачу. */
public class ReportNotFoundException extends RuntimeException {
    public ReportNotFoundException(Long subscriptionId) {
        super("Підписку " + subscriptionId + " не знайдено");
    }
}
