package org.example.lab1.interservice.exception;

public class RemoteResourceNotFoundException extends RuntimeException {
    public RemoteResourceNotFoundException(String message) { super(message); }
}
