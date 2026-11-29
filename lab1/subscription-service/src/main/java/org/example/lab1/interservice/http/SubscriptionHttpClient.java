package org.example.lab1.interservice.http;

import org.example.lab1.interservice.SubscriptionData;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface SubscriptionHttpClient {
    @GetExchange("/internal/subscriptions/{id}")
    SubscriptionData getSubscription(@PathVariable("id") long id);
}
