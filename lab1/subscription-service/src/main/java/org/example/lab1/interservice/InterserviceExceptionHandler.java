package org.example.lab1.interservice;

import java.util.Map;
import org.example.lab1.interservice.exception.RemoteResourceNotFoundException;
import org.example.lab1.interservice.exception.RemoteServiceUnavailableException;
import org.example.lab1.interservice.exception.CircuitOpenException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Перетворює помилки міжсервісної взаємодії на стабільні HTTP-статуси API сервісу A. */
@RestControllerAdvice(assignableTypes = RemoteSubscriptionController.class)
public class InterserviceExceptionHandler {
    /** Цільовий сервіс підтвердив, що підписки з таким ідентифікатором немає. */
    @ExceptionHandler(RemoteResourceNotFoundException.class)
    ResponseEntity<Map<String, String>> notFound(RemoteResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    /** Цільовий сервіс недоступний, перевищив час очікування або повернув іншу помилку. */
    @ExceptionHandler(RemoteServiceUnavailableException.class)
    ResponseEntity<Map<String, String>> unavailable(RemoteServiceUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", ex.getMessage()));
    }

    /** Окреме повідомлення пояснює, що запит відхилено розімкненим автоматичним вимикачем. */
    @ExceptionHandler(CircuitOpenException.class)
    ResponseEntity<Map<String, String>> circuitOpen(CircuitOpenException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", ex.getMessage()));
    }
}
