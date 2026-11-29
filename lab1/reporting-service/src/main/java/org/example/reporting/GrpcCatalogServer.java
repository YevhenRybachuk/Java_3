package org.example.reporting;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.example.contract.subscription.SubscriptionCatalogGrpc;
import org.example.contract.subscription.SubscriptionReply;
import org.example.contract.subscription.SubscriptionRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Component
class GrpcCatalogServer implements SmartLifecycle {
    private final ReportingService reportingService;
    private final boolean enabled;
    private final int port;
    private volatile Server server;

    GrpcCatalogServer(ReportingService reportingService,
                      @Value("${interservice.grpc.server.enabled:false}") boolean enabled,
                      @Value("${interservice.grpc.server.port:9090}") int port) {
        this.reportingService = reportingService;
        this.enabled = enabled;
        this.port = port;
    }

    @Override public synchronized void start() {
        // SmartLifecycle запускає сервер разом із Spring; конфігурація вимикає його за замовчуванням.
        if (!enabled || server != null) return;
        try {
            server = ServerBuilder.forPort(port).addService(new Catalog()).build().start();
        } catch (Exception e) {
            throw new IllegalStateException("Could not start subscription gRPC server on port " + port, e);
        }
    }

    @Override public synchronized void stop() {
        // Зупиняємо вбудований gRPC-сервер під час завершення Spring-застосунку.
        if (server != null) { server.shutdown(); server = null; }
    }
    @Override public boolean isRunning() { return server != null && !server.isShutdown(); }
    @Override public boolean isAutoStartup() { return enabled; }
    @Override public int getPhase() { return Integer.MAX_VALUE; }

    private final class Catalog extends SubscriptionCatalogGrpc.SubscriptionCatalogImplBase {
        @Override public void getSubscription(SubscriptionRequest request, StreamObserver<SubscriptionReply> observer) {
            try {
                // Перетворюємо внутрішню модель reporting-service на незалежне protobuf-повідомлення.
                SubscriptionData data = reportingService.findSubscription(request.getSubscriptionId());
                observer.onNext(SubscriptionReply.newBuilder().setSubscriptionId(data.subscriptionId())
                        .setUserId(data.userId()).setName(data.name()).setPrice(data.price().toPlainString())
                        .setStatus(data.status()).build());
                observer.onCompleted();
            } catch (java.util.NoSuchElementException e) {
                // NOT_FOUND — єдина помилка, яку клієнт трактує як відсутній ресурс.
                observer.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
            } catch (RuntimeException e) {
                observer.onError(Status.UNAVAILABLE.withDescription("Subscription lookup failed").withCause(e).asRuntimeException());
            }
        }
    }
}
