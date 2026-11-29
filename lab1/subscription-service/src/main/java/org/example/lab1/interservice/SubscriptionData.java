package org.example.lab1.interservice;

import java.math.BigDecimal;

public record SubscriptionData(long subscriptionId, long userId, String name,
                               BigDecimal price, String status) { }
