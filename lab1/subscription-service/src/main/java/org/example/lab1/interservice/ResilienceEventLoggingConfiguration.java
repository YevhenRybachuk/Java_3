package org.example.lab1.interservice;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Записує в журнал кожну повторну спробу та кожну зміну стану автоматичного вимикача. */
@Configuration
public class ResilienceEventLoggingConfiguration {
    private static final Logger log = LoggerFactory.getLogger(ResilienceEventLoggingConfiguration.class);

    @Bean
    ApplicationRunner logResilienceEvents(RetryRegistry retries, CircuitBreakerRegistry circuitBreakers) {
        return args -> {
            retries.getEventPublisher().onEntryAdded(event -> event.getAddedEntry().getEventPublisher()
                    .onRetry(retry -> log.warn("Retry attempt {} for '{}' after {}",
                            retry.getNumberOfRetryAttempts(), retry.getName(), retry.getLastThrowable().toString())));
            circuitBreakers.getEventPublisher().onEntryAdded(event -> event.getAddedEntry().getEventPublisher()
                    .onStateTransition(transition -> log.info("Circuit breaker '{}' changed state: {}",
                            transition.getCircuitBreakerName(), transition.getStateTransition())));
        };
    }
}
