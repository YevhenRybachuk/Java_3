package org.example.lab1.batch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.example.lab1.entity.Category;
import org.example.lab1.entity.Subscription;
import org.example.lab1.entity.User;
import org.example.lab1.repository.CategoryRepository;
import org.example.lab1.repository.SubscriptionRepository;
import org.example.lab1.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Тестує створення, оновлення, фільтрацію незмінених рядків та валідацію CSV-даних. */
class SubscriptionImportProcessorTest {
    private SubscriptionRepository subscriptions;
    private UserRepository users;
    private CategoryRepository categories;
    private SubscriptionImportProcessor processor;
    private User user;
    private Category category;

    @BeforeEach
    void setUp() {
        subscriptions = mock(SubscriptionRepository.class);
        users = mock(UserRepository.class);
        categories = mock(CategoryRepository.class);
        processor = new SubscriptionImportProcessor(subscriptions, users, categories);
        user = new User(5L, "olena", "olena@example.test", "USER");
        category = new Category(9L, "Video");
        when(users.findById(5L)).thenReturn(Optional.of(user));
        when(categories.findById(9L)).thenReturn(Optional.of(category));
    }

    @Test
    @DisplayName("Рядок без ID створює нову підписку з указаними зв'язками")
    void process_newRowBuildsSubscription() {
        ImportedSubscription result = processor.process(row(null, "Basic", "8.50", 2));

        assertEquals(2, result.rowNumber());
        assertEquals("Basic", result.subscription().getName());
        assertEquals(new BigDecimal("8.50"), result.subscription().getPrice());
        assertSame(user, result.subscription().getUser());
        assertSame(category, result.subscription().getCategory());
    }

    @Test
    @DisplayName("Існуючий ID оновлює підписку, якщо хоча б одне поле змінилося")
    void process_existingChangedRowUpdatesEntity() {
        Subscription existing = subscription(20L, "Basic", "5.00");
        when(subscriptions.findById(20L)).thenReturn(Optional.of(existing));

        ImportedSubscription result = processor.process(row(20L, "Premium", "8.50", 3));

        assertSame(existing, result.subscription());
        assertEquals("Premium", existing.getName());
        assertEquals(new BigDecimal("8.50"), existing.getPrice());
    }

    @Test
    @DisplayName("Незмінений рядок повертає null і збільшує лічильник filter у Spring Batch")
    void process_unchangedRowIsFiltered() {
        Subscription existing = subscription(20L, "Basic", "8.50");
        when(subscriptions.findById(20L)).thenReturn(Optional.of(existing));

        assertNull(processor.process(row(20L, "Basic", "8.50", 3)));
    }

    @Test
    @DisplayName("Нульова або від'ємна ціна відхиляє рядок із поясненням і його номером")
    void process_invalidPriceReportsRowNumber() {
        CsvSubscriptionRow invalid = new CsvSubscriptionRow(17, null, "Basic", BigDecimal.ZERO,
                LocalDate.of(2030, 1, 1), 5L, 9L);

        ImportRowValidationException failure = assertThrows(ImportRowValidationException.class,
                () -> processor.process(invalid));

        assertEquals(true, failure.getMessage().contains("рядок 17"));
        assertEquals(true, failure.getMessage().contains("ціна"));
    }

    @Test
    @DisplayName("ID, якого немає у сховищі, не створює приховану копію підписки")
    void process_unknownExistingIdIsSkippedAsInvalid() {
        when(subscriptions.findById(777L)).thenReturn(Optional.empty());

        assertThrows(ImportRowValidationException.class,
                () -> processor.process(row(777L, "Basic", "8.50", 3)));
    }

    private CsvSubscriptionRow row(Long id, String name, String price, int line) {
        return new CsvSubscriptionRow(line, id, name, new BigDecimal(price),
                LocalDate.of(2030, 1, 1), 5L, 9L);
    }

    private Subscription subscription(Long id, String name, String price) {
        return new Subscription(id, name, new BigDecimal(price), LocalDate.of(2030, 1, 1), user, category);
    }
}
