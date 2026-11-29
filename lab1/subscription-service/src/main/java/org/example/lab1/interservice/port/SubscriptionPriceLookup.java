package org.example.lab1.interservice.port;

import java.math.BigDecimal;

/** Порт для бізнес-сценаріїв, яким потрібна лише ціна підписки. */
public interface SubscriptionPriceLookup { BigDecimal findPrice(long id); }
