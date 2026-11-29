package org.example.lab1.interservice;

import java.math.BigDecimal;
import org.example.lab1.interservice.InterserviceConfiguration.SelectedSubscriptionAdapter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Service A API depends on business ports, not on the selected transport client. */
@RestController
@RequestMapping("/api/remote-subscriptions")
public class RemoteSubscriptionController {
    private final SelectedSubscriptionAdapter adapter;

    public RemoteSubscriptionController(SelectedSubscriptionAdapter adapter) { this.adapter = adapter; }

    /** Business action 1: retrieve all available details for a subscription. */
    @GetMapping("/{id}")
    public SubscriptionData details(@PathVariable long id) { return adapter.lookup().findById(id); }

    /** Business action 2: retrieve the subscription price from its owning service. */
    @GetMapping("/{id}/price")
    public BigDecimal price(@PathVariable long id) { return adapter.price().findPrice(id); }

    /** Business action 3: check the subscription status through the selected adapter. */
    @GetMapping("/{id}/status")
    public String status(@PathVariable long id) { return adapter.status().findStatus(id); }
}
