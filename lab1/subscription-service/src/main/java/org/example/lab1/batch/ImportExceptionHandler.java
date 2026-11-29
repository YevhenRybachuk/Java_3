package org.example.lab1.batch;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Повертає клієнту зрозумілі HTTP-коди для повторного імпорту та некоректного завантаження. */
@RestControllerAdvice(assignableTypes = org.example.lab1.controller.CsvImportController.class)
public class ImportExceptionHandler {
    @ExceptionHandler(DuplicateImportException.class)
    public ResponseEntity<Map<String, String>> duplicate(DuplicateImportException failure) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", failure.getMessage()));
    }

    @ExceptionHandler(ImportExecutionNotFoundException.class)
    public ResponseEntity<Map<String, String>> executionNotFound(ImportExecutionNotFoundException failure) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", failure.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException failure) {
        return ResponseEntity.badRequest().body(Map.of("error", failure.getMessage()));
    }
}
