package org.example.reporting;

import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.NoSuchElementException;
import org.example.reporting.messaging.SubscriptionEvent;
import org.springframework.stereotype.Service;

@Service
/** Зберігає локальну проєкцію підписок з подій і надає її REST/gRPC адаптерам. */
public class ReportingService {
    private final ConcurrentMap<Long, SubscriptionEvent> activeSubscriptions = new ConcurrentHashMap<>();

    public void apply(SubscriptionEvent event) {
        // Події UPSERT додають або оновлюють запис; DELETE прибирає його з активного каталогу.
        if ("DELETE".equals(event.action())) {
            activeSubscriptions.remove(event.subscriptionId());
        } else {
            activeSubscriptions.put(event.subscriptionId(), event);
        }
    }

    SubscriptionReport summary(Long userId) {
        var subscriptions = activeSubscriptions.values().stream()
                .filter(subscription -> subscription.userId().equals(userId))
                .toList();
        BigDecimal total = subscriptions.stream().map(SubscriptionEvent::price)
                .filter(price -> price != null).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SubscriptionReport(subscriptions.size(), total);
    }

    SubscriptionData findSubscription(long id) {
        SubscriptionEvent event = activeSubscriptions.get(id);
        // Один виняток використовується обома адаптерами; вони відображають його у власний протокол.
        if (event == null) throw new NoSuchElementException("Subscription " + id + " was not found");
        return new SubscriptionData(id, event.userId(), event.name(), event.price(), "ACTIVE");
    }
}
