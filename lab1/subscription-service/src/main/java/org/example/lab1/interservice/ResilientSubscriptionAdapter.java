package org.example.lab1.interservice;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.math.BigDecimal;
import org.example.lab1.interservice.exception.CircuitOpenException;
import org.example.lab1.interservice.exception.RemoteServiceUnavailableException;
import org.example.lab1.interservice.port.SubscriptionLookup;
import org.example.lab1.interservice.port.SubscriptionPriceLookup;
import org.example.lab1.interservice.port.SubscriptionStatusLookup;

/** Декорує вибраний адаптер лабораторної №9 і надає ті самі бізнес-порти. */
public class ResilientSubscriptionAdapter implements SubscriptionLookup, SubscriptionPriceLookup, SubscriptionStatusLookup {
    private final SubscriptionLookup lookup;
    private final SubscriptionPriceLookup priceLookup;
    private final SubscriptionStatusLookup statusLookup;

    public ResilientSubscriptionAdapter(SubscriptionLookup lookup,
                                        SubscriptionPriceLookup priceLookup,
                                        SubscriptionStatusLookup statusLookup) {
        this.lookup = lookup;
        this.priceLookup = priceLookup;
        this.statusLookup = statusLookup;
    }

    @Override
    @Retry(name = "subscriptionProvider")
    @CircuitBreaker(name = "subscriptionProvider", fallbackMethod = "detailsFallback")
    public SubscriptionData findById(long id) {
        return lookup.findById(id);
    }

    @Override
    @Retry(name = "subscriptionProvider")
    @CircuitBreaker(name = "subscriptionProvider", fallbackMethod = "priceFallback")
    public BigDecimal findPrice(long id) {
        return priceLookup.findPrice(id);
    }

    @Override
    @Retry(name = "subscriptionProvider")
    @CircuitBreaker(name = "subscriptionProvider", fallbackMethod = "statusFallback")
    public String findStatus(long id) {
        return statusLookup.findStatus(id);
    }

    // Resilience4j спрямовує сюди відхилені виклики; звичайні помилки цільового сервісу зберігають свій зміст.
    public SubscriptionData detailsFallback(long id, Throwable failure) {
        throw translateFailure(failure);
    }

    public BigDecimal priceFallback(long id, Throwable failure) {
        throw translateFailure(failure);
    }

    public String statusFallback(long id, Throwable failure) {
        throw translateFailure(failure);
    }

    private RuntimeException translateFailure(Throwable failure) {
        if (failure instanceof CallNotPermittedException) {
            return new CircuitOpenException("Subscription provider circuit is open; request rejected", failure);
        }
        if (failure instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        return new RemoteServiceUnavailableException("Subscription provider call failed", failure);
    }
}
