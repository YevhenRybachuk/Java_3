package org.example.lab1.interservice.port;

import org.example.lab1.interservice.SubscriptionData;

/** Порт для отримання повного опису віддаленої підписки. */
public interface SubscriptionLookup { SubscriptionData findById(long id); }
