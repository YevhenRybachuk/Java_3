package org.example.reporting;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** REST adapter that exposes subscription data owned by reporting-service. */
@RestController
@RequestMapping("/internal/subscriptions")
class SubscriptionCatalogController {
    private final ReportingService reportingService;

    SubscriptionCatalogController(ReportingService reportingService) { this.reportingService = reportingService; }

    /** Missing records are translated to HTTP 404 by ReportingExceptionHandler. */
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    SubscriptionData get(@PathVariable long id) { return reportingService.findSubscription(id); }
}
