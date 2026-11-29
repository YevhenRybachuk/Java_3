package org.example.lab1.interservice.http;

import java.math.BigDecimal;
import org.example.lab1.interservice.SubscriptionData;
import org.example.lab1.interservice.exception.RemoteResourceNotFoundException;
import org.example.lab1.interservice.exception.RemoteServiceUnavailableException;
import org.example.lab1.interservice.port.SubscriptionLookup;
import org.example.lab1.interservice.port.SubscriptionPriceLookup;
import org.example.lab1.interservice.port.SubscriptionStatusLookup;
import org.springframework.web.client.HttpStatusCodeException;

/** HTTP-реалізація трьох портів; перетворює протокольні помилки на винятки домену інтеграції. */
public class HttpSubscriptionAdapter implements SubscriptionLookup, SubscriptionPriceLookup, SubscriptionStatusLookup {
    private final SubscriptionHttpClient client;

    public HttpSubscriptionAdapter(SubscriptionHttpClient client) { this.client = client; }

    @Override public SubscriptionData findById(long id) {
        try { return client.getSubscription(id); }
        catch (HttpStatusCodeException e) {
            // Лише HTTP 404 означає відсутній запис; решта HTTP-помилок вважаються недоступністю сервісу.
            if (e.getStatusCode().value() == 404) throw new RemoteResourceNotFoundException("Subscription " + id + " was not found");
            throw new RemoteServiceUnavailableException("Subscription service returned HTTP " + e.getStatusCode().value(), e);
        } catch (RemoteResourceNotFoundException | RemoteServiceUnavailableException e) { throw e; }
        catch (Exception e) { throw new RemoteServiceUnavailableException("Subscription service is unavailable", e); }
    }
    // Ціна та статус — окремі бізнес-порти, які використовують той самий HTTP-контракт.
    @Override public BigDecimal findPrice(long id) { return findById(id).price(); }
    @Override public String findStatus(long id) { return findById(id).status(); }
}
