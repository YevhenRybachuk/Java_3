package org.example.lab1.interservice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.example.lab1.interservice.exception.RemoteResourceNotFoundException;
import org.example.lab1.interservice.exception.RemoteServiceUnavailableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** Перевіряє публічні HTTP-коди для транспортно-незалежних помилок інтеграції. */
class InterserviceExceptionHandlerTest {
    private final InterserviceExceptionHandler handler = new InterserviceExceptionHandler();

    @Test
    @DisplayName("Відсутній ресурс повертається клієнту як HTTP 404")
    void notFound_mapsToHttp404() {
        var response = handler.notFound(new RemoteResourceNotFoundException("Subscription not found"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Subscription not found", response.getBody().get("error"));
    }

    @Test
    @DisplayName("Недоступність віддаленого сервісу повертається клієнту як HTTP 503")
    void unavailable_mapsToHttp503() {
        var response = handler.unavailable(new RemoteServiceUnavailableException("Provider unavailable", null));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("Provider unavailable", response.getBody().get("error"));
    }
}
