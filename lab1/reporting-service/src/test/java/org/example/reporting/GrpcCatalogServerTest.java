package org.example.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.math.BigDecimal;
import java.net.ServerSocket;
import org.example.contract.subscription.SubscriptionCatalogGrpc;
import org.example.contract.subscription.SubscriptionRequest;
import org.example.reporting.messaging.SubscriptionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Інтеграційні тести життєвого циклу та RPC-відповідей gRPC-сервера сервісу B. */
class GrpcCatalogServerTest {
    private GrpcCatalogServer grpcServer;
    private ManagedChannel channel;

    @AfterEach
    void stopResources() {
        if (channel != null) channel.shutdownNow();
        if (grpcServer != null) grpcServer.stop();
    }

    @Test
    @DisplayName("gRPC-сервер залишається вимкненим, якщо властивість enabled має значення false")
    void start_disabledServer_remainsStopped() throws Exception {
        grpcServer = new GrpcCatalogServer(new ReportingService(), false, availablePort());

        grpcServer.start();

        assertFalse(grpcServer.isRunning());
    }

    @Test
    @DisplayName("Увімкнений gRPC-сервер повертає дані каталогу через RPC")
    void start_enabledServer_servesSubscription() throws Exception {
        int port = availablePort();
        ReportingService reportingService = new ReportingService();
        reportingService.apply(new SubscriptionEvent(12L, 4L, "Music", new BigDecimal("8.50"), "UPSERT"));
        grpcServer = new GrpcCatalogServer(reportingService, true, port);

        grpcServer.start();
        channel = ManagedChannelBuilder.forAddress("localhost", port).usePlaintext().build();
        var reply = SubscriptionCatalogGrpc.newBlockingStub(channel)
                .getSubscription(SubscriptionRequest.newBuilder().setSubscriptionId(12L).build());

        assertTrue(grpcServer.isRunning());
        assertEquals(12L, reply.getSubscriptionId());
        assertEquals(4L, reply.getUserId());
        assertEquals("Music", reply.getName());
        assertEquals("8.50", reply.getPrice());
        assertEquals("ACTIVE", reply.getStatus());
    }

    @Test
    @DisplayName("gRPC-сервер повертає статус NOT_FOUND для відсутньої підписки")
    void getSubscription_missingRecord_returnsNotFoundStatus() throws Exception {
        int port = availablePort();
        grpcServer = new GrpcCatalogServer(new ReportingService(), true, port);
        grpcServer.start();
        channel = ManagedChannelBuilder.forAddress("localhost", port).usePlaintext().build();

        StatusRuntimeException failure = assertThrows(StatusRuntimeException.class,
                () -> SubscriptionCatalogGrpc.newBlockingStub(channel)
                        .getSubscription(SubscriptionRequest.newBuilder().setSubscriptionId(404L).build()));

        assertEquals(Status.Code.NOT_FOUND, failure.getStatus().getCode());
    }

    private static int availablePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
