package org.example.lab1.interservice.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import org.example.contract.subscription.SubscriptionCatalogGrpc;
import org.example.contract.subscription.SubscriptionReply;
import org.example.contract.subscription.SubscriptionRequest;
import org.example.lab1.interservice.SubscriptionData;
import org.example.lab1.interservice.exception.RemoteResourceNotFoundException;
import org.example.lab1.interservice.exception.RemoteServiceUnavailableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Виконує справжні gRPC-виклики через in-process канал, щоб перевірити контракт і мапінг статусів. */
class GrpcSubscriptionAdapterTest {
    private Server server;
    private ManagedChannel channel;
    private GrpcSubscriptionAdapter adapter;

    @BeforeEach
    void startGrpcFixture() throws Exception {
        String serverName = "catalog-test-" + UUID.randomUUID();
        server = InProcessServerBuilder.forName(serverName)
                .directExecutor()
                .addService(new SubscriptionCatalogGrpc.SubscriptionCatalogImplBase() {
                    @Override
                    public void getSubscription(SubscriptionRequest request,
                                                StreamObserver<SubscriptionReply> observer) {
                        if (request.getSubscriptionId() == 404L) {
                            observer.onError(Status.NOT_FOUND.withDescription("missing").asRuntimeException());
                            return;
                        }
                        if (request.getSubscriptionId() == 503L) {
                            observer.onError(Status.UNAVAILABLE.withDescription("offline").asRuntimeException());
                            return;
                        }
                        observer.onNext(SubscriptionReply.newBuilder()
                                .setSubscriptionId(request.getSubscriptionId())
                                .setUserId(2L)
                                .setName("Video")
                                .setPrice("14.99")
                                .setStatus("ACTIVE")
                                .build());
                        observer.onCompleted();
                    }
                })
                .build()
                .start();
        channel = InProcessChannelBuilder.forName(serverName).directExecutor().build();
        adapter = new GrpcSubscriptionAdapter(channel, Duration.ofSeconds(2));
    }

    @AfterEach
    void stopGrpcFixture() {
        if (channel != null) channel.shutdownNow();
        if (server != null) server.shutdownNow();
    }

    @Test
    @DisplayName("gRPC-адаптер перетворює protobuf-відповідь на внутрішні дані підписки")
    void findById_success_mapsReply() {
        SubscriptionData result = adapter.findById(8L);

        assertEquals(new SubscriptionData(8L, 2L, "Video", new BigDecimal("14.99"), "ACTIVE"), result);
    }

    @Test
    @DisplayName("gRPC-адаптер отримує ціну через контракт каталогу")
    void findPrice_success_returnsPrice() {
        assertEquals(new BigDecimal("14.99"), adapter.findPrice(8L));
    }

    @Test
    @DisplayName("gRPC-адаптер отримує статус через контракт каталогу")
    void findStatus_success_returnsStatus() {
        assertEquals("ACTIVE", adapter.findStatus(8L));
    }

    @Test
    @DisplayName("gRPC NOT_FOUND перетворюється на спільний виняток відсутнього ресурсу")
    void findById_notFoundStatus_throwsNotFound() {
        assertThrows(RemoteResourceNotFoundException.class, () -> adapter.findById(404L));
    }

    @Test
    @DisplayName("Інші помилки gRPC, зокрема UNAVAILABLE, перетворюються на недоступність")
    void findById_unavailableStatus_throwsUnavailable() {
        assertThrows(RemoteServiceUnavailableException.class, () -> adapter.findById(503L));
    }
}
