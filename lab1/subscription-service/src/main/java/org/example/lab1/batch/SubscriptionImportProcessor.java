package org.example.lab1.batch;

import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.example.lab1.entity.Category;
import org.example.lab1.entity.Subscription;
import org.example.lab1.entity.User;
import org.example.lab1.repository.CategoryRepository;
import org.example.lab1.repository.SubscriptionRepository;
import org.example.lab1.repository.UserRepository;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.stereotype.Component;

/** Перевіряє рядок, виконує upsert за ID та відфільтровує незмінені сутності. */
@Component
@RequiredArgsConstructor
public class SubscriptionImportProcessor implements ItemProcessor<CsvSubscriptionRow, ImportedSubscription> {
    private final SubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;

    @Override
    public ImportedSubscription process(CsvSubscriptionRow row) {
        if (row.name() == null || row.name().isBlank()) throw invalid(row, "назва підписки обов'язкова");
        if (row.price() == null || row.price().signum() <= 0) throw invalid(row, "ціна має бути більшою за нуль");
        if (row.billingDate() == null) throw invalid(row, "дата наступного списання обов'язкова");

        User user = userRepository.findById(requiredId(row.userId(), row, "userId"))
                .orElseThrow(() -> invalid(row, "користувача з ID " + row.userId() + " не знайдено"));
        Category category = categoryRepository.findById(requiredId(row.categoryId(), row, "categoryId"))
                .orElseThrow(() -> invalid(row, "категорію з ID " + row.categoryId() + " не знайдено"));

        Subscription subscription;
        if (row.id() == null) {
            // Порожній ID означає новий запис; база сама призначає йому ключ.
            subscription = new Subscription();
        } else {
            subscription = subscriptionRepository.findById(row.id())
                    .orElseThrow(() -> invalid(row, "підписку з ID " + row.id() + " не знайдено"));
        }

        boolean changed = row.id() == null
                || !Objects.equals(subscription.getName(), row.name().trim())
                || subscription.getPrice() == null || subscription.getPrice().compareTo(row.price()) != 0
                || !Objects.equals(subscription.getBillingDate(), row.billingDate())
                || subscription.getUser() == null || !Objects.equals(subscription.getUser().getId(), user.getId())
                || subscription.getCategory() == null
                || !Objects.equals(subscription.getCategory().getId(), category.getId());
        if (!changed) return null;

        subscription.setName(row.name().trim());
        subscription.setPrice(row.price());
        subscription.setBillingDate(row.billingDate());
        subscription.setUser(user);
        subscription.setCategory(category);
        return new ImportedSubscription(row.rowNumber(), subscription);
    }

    private static Long requiredId(Long id, CsvSubscriptionRow row, String field) {
        if (id == null || id <= 0) throw invalid(row, field + " має бути додатним числом");
        return id;
    }

    private static ImportRowValidationException invalid(CsvSubscriptionRow row, String reason) {
        return new ImportRowValidationException("рядок " + row.rowNumber() + ": " + reason);
    }
}
