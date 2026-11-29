package org.example.lab1.interservice.exception;

/** Спільне представлення HTTP 404 та gRPC NOT_FOUND для решти сервісу A. */
public class RemoteResourceNotFoundException extends RuntimeException {
    public RemoteResourceNotFoundException(String message) { super(message); }
}
