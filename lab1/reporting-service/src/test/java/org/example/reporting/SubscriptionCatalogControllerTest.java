package org.example.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import org.example.reporting.messaging.SubscriptionEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** Перевіряє REST-порт сервісу B та його контракт для відсутнього ресурсу. */
class SubscriptionCatalogControllerTest {

    @Test
    @DisplayName("REST-каталог повертає дані підписки, якими володіє сервіс B")
    void get_existingSubscription_returnsCatalogData() {
        ReportingService reportingService = new ReportingService();
        reportingService.apply(new SubscriptionEvent(21L, 6L, "Cloud", new BigDecimal("5.00"), "UPSERT"));
        SubscriptionCatalogController controller = new SubscriptionCatalogController(reportingService);

        SubscriptionData result = controller.get(21L);

        assertEquals(new SubscriptionData(21L, 6L, "Cloud", new BigDecimal("5.00"), "ACTIVE"), result);
    }

    @Test
    @DisplayName("REST-каталог перетворює відсутній запис на HTTP 404")
    void get_missingSubscription_mapsToHttp404() {
        ReportingService reportingService = new ReportingService();
        SubscriptionCatalogController controller = new SubscriptionCatalogController(reportingService);
        ReportingExceptionHandler exceptionHandler = new ReportingExceptionHandler();

        NoSuchElementException failure = assertThrows(NoSuchElementException.class, () -> controller.get(404L));
        var response = exceptionHandler.notFound(failure);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Subscription 404 was not found", response.getBody().get("error"));
    }
}
