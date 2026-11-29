package org.example.lab1.audit;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.example.lab1.entity.Category;
import org.example.lab1.entity.Subscription;
import org.example.lab1.entity.User;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Читає журнал Envers лише для дозволених сутностей і не повертає виключені персональні поля. */
@Service
@RequiredArgsConstructor
public class AuditHistoryService {
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<AuditHistoryEntry> history(String entityName, long entityId) {
        Class<?> entityType = switch (entityName.toLowerCase(java.util.Locale.ROOT)) {
            case "users" -> User.class;
            case "categories" -> Category.class;
            case "subscriptions" -> Subscription.class;
            default -> throw new IllegalArgumentException("Unsupported audited entity: " + entityName);
        };

        AuditReader reader = AuditReaderFactory.get(entityManager);
        @SuppressWarnings("unchecked")
        List<Object[]> rows = reader.createQuery()
                .forRevisionsOfEntity(entityType, false, true)
                .add(AuditEntity.id().eq(entityId))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();

        List<AuditHistoryEntry> history = new ArrayList<>(rows.size());
        for (Object[] row : rows) {
            Object snapshot = row[0];
            AuditRevision revision = (AuditRevision) row[1];
            RevisionType change = (RevisionType) row[2];
            history.add(new AuditHistoryEntry(revision.getRevisionNumber(), Instant.ofEpochMilli(revision.getRevisionTimestamp()),
                    revision.getUsername(), change.name(), entityName, snapshotOf(snapshot)));
        }
        return List.copyOf(history);
    }

    private Map<String, Object> snapshotOf(Object entity) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (entity instanceof User user) {
            snapshot.put("id", user.getId());
            snapshot.put("username", user.getUsername());
            snapshot.put("role", user.getRole());
            // email навмисно не віддається: він позначений @NotAudited і не входить до ревізій.
            snapshot.put("createdAt", user.getCreatedAt());
            snapshot.put("createdBy", user.getCreatedBy());
            snapshot.put("updatedAt", user.getUpdatedAt());
            snapshot.put("updatedBy", user.getUpdatedBy());
        } else if (entity instanceof Category category) {
            snapshot.put("id", category.getId());
            snapshot.put("name", category.getName());
            snapshot.put("createdAt", category.getCreatedAt());
            snapshot.put("createdBy", category.getCreatedBy());
            snapshot.put("updatedAt", category.getUpdatedAt());
            snapshot.put("updatedBy", category.getUpdatedBy());
        } else if (entity instanceof Subscription subscription) {
            snapshot.put("id", subscription.getId());
            snapshot.put("name", subscription.getName());
            snapshot.put("price", subscription.getPrice());
            snapshot.put("billingDate", subscription.getBillingDate());
            snapshot.put("userId", subscription.getUser() == null ? null : subscription.getUser().getId());
            snapshot.put("categoryId", subscription.getCategory() == null ? null : subscription.getCategory().getId());
            snapshot.put("createdAt", subscription.getCreatedAt());
            snapshot.put("createdBy", subscription.getCreatedBy());
            snapshot.put("updatedAt", subscription.getUpdatedAt());
            snapshot.put("updatedBy", subscription.getUpdatedBy());
        }
        // Деякі зв'язки можуть бути відсутні, тому зберігаємо null-значення й лише блокуємо зміну відповіді.
        return Collections.unmodifiableMap(snapshot);
    }
}
