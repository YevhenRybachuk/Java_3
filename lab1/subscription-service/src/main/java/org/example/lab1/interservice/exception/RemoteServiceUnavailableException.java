package org.example.lab1.interservice.exception;

/** Спільне представлення мережевих помилок, тайм-аутів і відповідей сервісу-провайдера з помилкою. */
public class RemoteServiceUnavailableException extends RuntimeException {
    public RemoteServiceUnavailableException(String message, Throwable cause) { super(message, cause); }
}
