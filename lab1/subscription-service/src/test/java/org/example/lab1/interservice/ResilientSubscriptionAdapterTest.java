package org.example.lab1.interservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.math.BigDecimal;
import org.example.lab1.interservice.exception.CircuitOpenException;
import org.example.lab1.interservice.exception.RemoteResourceNotFoundException;
import org.example.lab1.interservice.exception.RemoteServiceUnavailableException;
import org.example.lab1.interservice.port.SubscriptionLookup;
import org.example.lab1.interservice.port.SubscriptionPriceLookup;
import org.example.lab1.interservice.port.SubscriptionStatusLookup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit-тести перевіряють, що resilience-декоратор делегує виклики та приховує помилки бібліотеки. */
class ResilientSubscriptionAdapterTest {
    private SubscriptionLookup lookup;
    private SubscriptionPriceLookup priceLookup;
    private SubscriptionStatusLookup statusLookup;
    private ResilientSubscriptionAdapter adapter;

    @BeforeEach
    void setUp() {
        lookup = mock(SubscriptionLookup.class);
        priceLookup = mock(SubscriptionPriceLookup.class);
        statusLookup = mock(SubscriptionStatusLookup.class);
        adapter = new ResilientSubscriptionAdapter(lookup, priceLookup, statusLookup);
    }

    @Test
    @DisplayName("Отримання повної інформації делегується вибраному клієнту")
    void findById_delegatesToClient() {
        SubscriptionData expected = new SubscriptionData(7L, 3L, "Premium", new BigDecimal("12.50"), "ACTIVE");
        when(lookup.findById(7L)).thenReturn(expected);

        assertSame(expected, adapter.findById(7L));
        verify(lookup).findById(7L);
    }

    @Test
    @DisplayName("Отримання ціни делегується вибраному клієнту")
    void findPrice_delegatesToClient() {
        when(priceLookup.findPrice(7L)).thenReturn(new BigDecimal("12.50"));

        assertEquals(new BigDecimal("12.50"), adapter.findPrice(7L));
        verify(priceLookup).findPrice(7L);
    }

    @Test
    @DisplayName("Отримання статусу делегується вибраному клієнту")
    void findStatus_delegatesToClient() {
        when(statusLookup.findStatus(7L)).thenReturn("ACTIVE");

        assertEquals("ACTIVE", adapter.findStatus(7L));
        verify(statusLookup).findStatus(7L);
    }

    @Test
    @DisplayName("Помилка NOT_FOUND зберігається як бізнес-помилка без перетворення на недоступність")
    void detailsFallback_notFound_preservesNotFoundException() {
        RemoteResourceNotFoundException notFound = new RemoteResourceNotFoundException("Підписку не знайдено");

        assertSame(notFound, assertThrows(RemoteResourceNotFoundException.class,
                () -> adapter.detailsFallback(404L, notFound)));
    }

    @Test
    @DisplayName("Помилка недоступності провайдера лишається тимчасовою для Retry")
    void detailsFallback_unavailable_preservesRetryableException() {
        RemoteServiceUnavailableException unavailable =
                new RemoteServiceUnavailableException("Сервіс недоступний", new RuntimeException());

        assertSame(unavailable, assertThrows(RemoteServiceUnavailableException.class,
                () -> adapter.detailsFallback(7L, unavailable)));
    }

    @Test
    @DisplayName("Відкритий Circuit Breaker перетворюється на власний виняток застосунку")
    void detailsFallback_openCircuit_translatesToApplicationException() {
        CallNotPermittedException rejected = CallNotPermittedException
                .createCallNotPermittedException(CircuitBreaker.ofDefaults("subscriptionProvider"));

        CircuitOpenException actual = assertThrows(CircuitOpenException.class,
                () -> adapter.detailsFallback(7L, rejected));

        assertSame(rejected, actual.getCause());
    }
}
