package org.example.lab1.interservice.port;

import org.example.lab1.interservice.SubscriptionData;

public interface SubscriptionLookup { SubscriptionData findById(long id); }
