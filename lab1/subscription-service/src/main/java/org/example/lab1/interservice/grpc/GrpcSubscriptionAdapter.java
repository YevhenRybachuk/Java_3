package org.example.lab1.interservice.grpc;

import java.math.BigDecimal;
import java.time.Duration;
import org.example.contract.subscription.SubscriptionCatalogGrpc;
import org.example.contract.subscription.SubscriptionRequest;
import org.example.lab1.interservice.SubscriptionData;
import org.example.lab1.interservice.exception.RemoteResourceNotFoundException;
import org.example.lab1.interservice.exception.RemoteServiceUnavailableException;
import org.example.lab1.interservice.port.SubscriptionLookup;
import org.example.lab1.interservice.port.SubscriptionPriceLookup;
import org.example.lab1.interservice.port.SubscriptionStatusLookup;
import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

/** gRPC-адаптер: ізолює протокол і gRPC-помилки від решти subscription-service. */
public class GrpcSubscriptionAdapter implements SubscriptionLookup, SubscriptionPriceLookup, SubscriptionStatusLookup {
    private final ManagedChannel channel;
    private final Duration deadline;

    public GrpcSubscriptionAdapter(ManagedChannel channel, Duration deadline) { this.channel = channel; this.deadline = deadline; }

    @Override public SubscriptionData findById(long id) {
        try {
            // Deadline обмежує час очікування відповіді та не дає запиту зависнути.
            var reply = SubscriptionCatalogGrpc.newBlockingStub(channel).withDeadlineAfter(deadline.toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS)
                    .getSubscription(SubscriptionRequest.newBuilder().setSubscriptionId(id).build());
            return new SubscriptionData(reply.getSubscriptionId(), reply.getUserId(), reply.getName(), new BigDecimal(reply.getPrice()), reply.getStatus());
        } catch (StatusRuntimeException e) {
            // Контракт розрізняє відсутній запис і всі інші помилки транспорту/сервера.
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) throw new RemoteResourceNotFoundException("Subscription " + id + " was not found");
            throw new RemoteServiceUnavailableException("Subscription gRPC service is unavailable", e);
        } catch (Exception e) {
            throw new RemoteServiceUnavailableException("Subscription gRPC response was invalid", e);
        }
    }

    // Порти ціни та статусу використовують той самий gRPC-виклик, що й отримання деталей.
    @Override public BigDecimal findPrice(long id) { return findById(id).price(); }
    @Override public String findStatus(long id) { return findById(id).status(); }
}
