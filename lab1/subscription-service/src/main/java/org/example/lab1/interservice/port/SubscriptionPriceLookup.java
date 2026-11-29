package org.example.lab1.interservice.port;

import java.math.BigDecimal;

public interface SubscriptionPriceLookup { BigDecimal findPrice(long id); }
