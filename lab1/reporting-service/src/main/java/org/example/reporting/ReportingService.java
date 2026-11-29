package org.example.reporting;

import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.NoSuchElementException;
import org.example.reporting.messaging.SubscriptionEvent;
import org.springframework.stereotype.Service;

@Service
public class ReportingService {
    private final ConcurrentMap<Long, SubscriptionEvent> activeSubscriptions = new ConcurrentHashMap<>();

    public void apply(SubscriptionEvent event) {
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
        if (event == null) throw new NoSuchElementException("Subscription " + id + " was not found");
        return new SubscriptionData(id, event.userId(), event.name(), event.price(), "ACTIVE");
    }
}
