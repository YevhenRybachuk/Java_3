package org.example.lab1.interservice.http;

import org.example.lab1.interservice.SubscriptionData;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/** Spring creates the implementation of this declarative HTTP contract at runtime. */
@HttpExchange
public interface SubscriptionHttpClient {
    /** Calls the subscription catalog endpoint exposed by reporting-service. */
    @GetExchange("/internal/subscriptions/{id}")
    SubscriptionData getSubscription(@PathVariable("id") long id);
}
