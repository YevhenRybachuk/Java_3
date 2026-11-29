package org.example.lab1.interservice;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import org.example.lab1.interservice.grpc.GrpcSubscriptionAdapter;
import org.example.lab1.interservice.http.HttpSubscriptionAdapter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Перевіряє, що конфігурація явно обирає транспорт і відхиляє невідомі значення. */
class InterserviceConfigurationTest {
    private final InterserviceConfiguration configuration = new InterserviceConfiguration();
    private final HttpSubscriptionAdapter http = mock(HttpSubscriptionAdapter.class);
    private final GrpcSubscriptionAdapter grpc = mock(GrpcSubscriptionAdapter.class);

    @Test
    @DisplayName("Властивість http обирає HTTP-адаптер для всіх бізнес-портів")
    void selectedAdapter_httpChoosesHttpTransport() {
        var selected = configuration.selectedSubscriptionAdapter("http", http, grpc);

        assertInstanceOf(HttpSubscriptionAdapter.class, selected.lookup());
        assertInstanceOf(HttpSubscriptionAdapter.class, selected.price());
        assertInstanceOf(HttpSubscriptionAdapter.class, selected.status());
    }

    @Test
    @DisplayName("Властивість grpc обирає gRPC-адаптер для всіх бізнес-портів")
    void selectedAdapter_grpcChoosesGrpcTransport() {
        var selected = configuration.selectedSubscriptionAdapter("grpc", http, grpc);

        assertInstanceOf(GrpcSubscriptionAdapter.class, selected.lookup());
        assertInstanceOf(GrpcSubscriptionAdapter.class, selected.price());
        assertInstanceOf(GrpcSubscriptionAdapter.class, selected.status());
    }

    @Test
    @DisplayName("Невідоме значення адаптера завершує конфігурацію помилкою")
    void selectedAdapter_unknownValueFailsFast() {
        assertThrows(IllegalStateException.class,
                () -> configuration.selectedSubscriptionAdapter("soap", http, grpc));
    }
}
