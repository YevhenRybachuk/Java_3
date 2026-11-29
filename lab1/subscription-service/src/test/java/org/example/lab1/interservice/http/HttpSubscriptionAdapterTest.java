package org.example.lab1.interservice.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import org.example.lab1.interservice.SubscriptionData;
import org.example.lab1.interservice.exception.RemoteResourceNotFoundException;
import org.example.lab1.interservice.exception.RemoteServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpStatusCodeException;

/** Перевіряє перетворення HTTP-відповідей у спільні винятки та значення бізнес-портів. */
class HttpSubscriptionAdapterTest {
    private SubscriptionHttpClient client;
    private HttpSubscriptionAdapter adapter;

    @BeforeEach
    void setUp() {
        client = mock(SubscriptionHttpClient.class);
        adapter = new HttpSubscriptionAdapter(client);
    }

    @Test
    @DisplayName("HTTP-адаптер повертає повні дані підписки від REST-клієнта")
    void findById_success_returnsSubscriptionData() {
        SubscriptionData expected = data();
        when(client.getSubscription(8L)).thenReturn(expected);

        assertSame(expected, adapter.findById(8L));
    }

    @Test
    @DisplayName("HTTP-адаптер отримує ціну через той самий REST-контракт")
    void findPrice_success_returnsPrice() {
        when(client.getSubscription(8L)).thenReturn(data());

        assertEquals(new BigDecimal("14.99"), adapter.findPrice(8L));
    }

    @Test
    @DisplayName("HTTP-адаптер отримує статус через той самий REST-контракт")
    void findStatus_success_returnsStatus() {
        when(client.getSubscription(8L)).thenReturn(data());

        assertEquals("ACTIVE", adapter.findStatus(8L));
    }

    @Test
    @DisplayName("HTTP 404 перетворюється на спільний виняток відсутнього ресурсу")
    void findById_httpNotFound_throwsNotFound() {
        when(client.getSubscription(404L)).thenThrow(httpError(HttpStatus.NOT_FOUND));

        assertThrows(RemoteResourceNotFoundException.class, () -> adapter.findById(404L));
    }

    @Test
    @DisplayName("HTTP 5xx перетворюється на спільний виняток недоступності")
    void findById_httpServerError_throwsUnavailable() {
        HttpStatusCodeException failure = httpError(HttpStatus.INTERNAL_SERVER_ERROR);
        when(client.getSubscription(8L)).thenThrow(failure);

        RemoteServiceUnavailableException actual = assertThrows(RemoteServiceUnavailableException.class,
                () -> adapter.findById(8L));

        assertSame(failure, actual.getCause());
    }

    @Test
    @DisplayName("Помилка з'єднання REST-клієнта перетворюється на недоступність сервісу")
    void findById_connectionFailure_throwsUnavailable() {
        when(client.getSubscription(8L)).thenThrow(new IllegalStateException("connection refused"));

        assertThrows(RemoteServiceUnavailableException.class, () -> adapter.findById(8L));
    }

    private static HttpStatusCodeException httpError(HttpStatus status) {
        return new HttpStatusCodeException(status) { };
    }

    private static SubscriptionData data() {
        return new SubscriptionData(8L, 2L, "Video", new BigDecimal("14.99"), "ACTIVE");
    }
}
