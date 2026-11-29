package org.example.lab1.interservice.exception;

/** Сигналізує, що автоматичний вимикач відхилив виклик до звернення до цільового сервісу. */
public class CircuitOpenException extends RuntimeException {
    public CircuitOpenException(String message, Throwable cause) { super(message, cause); }
}
