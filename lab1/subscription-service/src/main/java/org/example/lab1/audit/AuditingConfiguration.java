package org.example.lab1.audit;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Налаштовує Spring Data auditing на основі SecurityContext та імені фонового актора. */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class AuditingConfiguration {
    @Bean
    public AuditorAware<String> auditorAware() {
        // Для анонімного запиту чи системного процесу запис отримує явного автора system.
        return () -> java.util.Optional.of(AuditActorContext.resolveActor());
    }
}
