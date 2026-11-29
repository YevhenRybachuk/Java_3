package org.example.lab1.reporting;

import java.util.Map;
import org.example.lab1.controller.SubscriptionReportController;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Повертає JSON-помилку замість порожнього чи частково сформованого PDF. */
@RestControllerAdvice(assignableTypes = SubscriptionReportController.class)
public class ReportExceptionHandler {
    @ExceptionHandler(ReportLimitExceededException.class)
    public ResponseEntity<Map<String, Object>> handleLimit(ReportLimitExceededException failure) {
        return ResponseEntity.status(HttpStatusCode.valueOf(413))
                .body(Map.of("error", "Report limit exceeded", "message", failure.getMessage(),
                        "maximumRecords", failure.getMaximum()));
    }

    @ExceptionHandler(ReportGenerationException.class)
    public ResponseEntity<Map<String, String>> handleGeneration(ReportGenerationException failure) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Report generation failed", "message", failure.getMessage()));
    }

    @ExceptionHandler(ReportNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(ReportNotFoundException failure) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "Not Found", "message", failure.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidKey(IllegalArgumentException failure) {
        return ResponseEntity.badRequest().body(Map.of("error", "Bad Request", "message", failure.getMessage()));
    }
}
