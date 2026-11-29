package org.example.lab1.batch;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.lab1.audit.AuditActorContext;
import org.example.lab1.entity.Subscription;
import org.example.lab1.repository.SubscriptionRepository;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.stereotype.Component;

/** Записує chunks і примусово виконує JPA callbacks під автором аудиту csv-import. */
@Component
@RequiredArgsConstructor
public class SubscriptionImportWriter implements ItemWriter<ImportedSubscription> {
    private final SubscriptionRepository subscriptionRepository;

    @Override
    public void write(Chunk<? extends ImportedSubscription> chunk) {
        List<Subscription> subscriptions = chunk.getItems().stream()
                .map(ImportedSubscription::subscription)
                .toList();
        try (AuditActorContext.Scope ignored = AuditActorContext.as("csv-import")) {
            // Flush усередині контексту гарантує, що Spring Data auditing бачить автора імпорту.
            subscriptionRepository.saveAllAndFlush(subscriptions);
        }
    }
}
