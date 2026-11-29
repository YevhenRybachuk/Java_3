package org.example.lab1.interservice;

import java.util.Map;
import org.example.lab1.interservice.exception.RemoteResourceNotFoundException;
import org.example.lab1.interservice.exception.RemoteServiceUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps transport-independent integration errors to the public API status codes. */
@RestControllerAdvice(assignableTypes = RemoteSubscriptionController.class)
public class InterserviceExceptionHandler {
    /** The provider confirmed that the requested subscription does not exist. */
    @ExceptionHandler(RemoteResourceNotFoundException.class)
    ResponseEntity<Map<String, String>> notFound(RemoteResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    /** The provider could not be reached, timed out, or returned another error. */
    @ExceptionHandler(RemoteServiceUnavailableException.class)
    ResponseEntity<Map<String, String>> unavailable(RemoteServiceUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", ex.getMessage()));
    }
}
