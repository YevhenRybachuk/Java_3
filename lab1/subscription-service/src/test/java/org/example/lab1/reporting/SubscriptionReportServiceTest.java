package org.example.lab1.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.example.lab1.entity.Category;
import org.example.lab1.entity.Subscription;
import org.example.lab1.entity.User;
import org.example.lab1.repository.SubscriptionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.domain.PageImpl;

class SubscriptionReportServiceTest {
    @TempDir
    Path storage;

    @Test
    @DisplayName("Квитанція отримує DTO з обчисленими в Java датою, сумою та часовою зоною")
    void receiptBuildsPrintDtoAndRestrictsDocumentToItsOwner() {
        SubscriptionRepository repository = mock(SubscriptionRepository.class);
        PdfTemplateRenderer renderer = mock(PdfTemplateRenderer.class);
        Subscription subscription = subscription();
        when(repository.findByIdAndUserUsername(10L, "olena")).thenReturn(Optional.of(subscription));
        when(renderer.render(eq("receipt.ftlh"), any())).thenAnswer(invocation -> {
            Map<String, Object> model = invocation.getArgument(1);
            assertEquals("8,50", model.get("total"));
            assertEquals("Europe/Kyiv", model.get("timezone"));
            ReportLineDto row = (ReportLineDto) ((List<?>) model.get("rows")).get(0);
            assertEquals("02.01.2030", row.billingDate());
            assertEquals("01.01.2026 12:00 EET", row.createdAt());
            return pdf("receipt");
        });
        SubscriptionReportService service = new SubscriptionReportService(repository, renderer,
                new PersistentPdfStore(storage.toString()), 100, "Europe/Kyiv");

        service.receipt(10L, "olena");

        verify(repository).findByIdAndUserUsername(10L, "olena");
        verify(renderer).render(eq("receipt.ftlh"), any());
    }

    @Test
    @DisplayName("Звіт понад конфігураційний ліміт відхиляється до рендерингу")
    void adminReportRejectsRecordsBeyondConfiguredLimit() {
        SubscriptionRepository repository = mock(SubscriptionRepository.class);
        PdfTemplateRenderer renderer = mock(PdfTemplateRenderer.class);
        when(repository.findAll(any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(subscription(), subscription(), subscription())));
        SubscriptionReportService service = new SubscriptionReportService(repository, renderer,
                new PersistentPdfStore(storage.toString()), 2, "Europe/Kyiv");

        assertThrows(ReportLimitExceededException.class, service::adminPdf);
        verify(renderer, never()).render(eq("admin-subscriptions.ftlh"), any());
    }

    @Test
    @DisplayName("Повторний ключ повертає ті самі байти підтвердження після перезапуску сховища")
    void confirmationIsNotRenderedAgainAfterRestart() {
        SubscriptionRepository repository = mock(SubscriptionRepository.class);
        PdfTemplateRenderer renderer = mock(PdfTemplateRenderer.class);
        Subscription subscription = subscription();
        when(repository.findByIdAndUserUsername(10L, "olena")).thenReturn(Optional.of(subscription));
        when(renderer.render(eq("confirmation.ftlh"), any())).thenReturn(pdf("confirmation")).thenReturn(pdf("new"));
        SubscriptionReportService firstProcess = new SubscriptionReportService(repository, renderer,
                new PersistentPdfStore(storage.toString()), 100, "Europe/Kyiv");
        byte[] first = firstProcess.confirmation(10L, "olena", "key-1");

        SubscriptionReportService restartedProcess = new SubscriptionReportService(repository, renderer,
                new PersistentPdfStore(storage.toString()), 100, "Europe/Kyiv");
        byte[] restored = restartedProcess.confirmation(10L, "olena", "key-1");

        org.junit.jupiter.api.Assertions.assertArrayEquals(first, restored);
        verify(renderer).render(eq("confirmation.ftlh"), any());
    }

    @Test
    @DisplayName("CSV-експорт екранує роздільники та лапки в користувацьких даних")
    void adminCsvQuotesCellsAndDoublesQuotes() {
        SubscriptionRepository repository = mock(SubscriptionRepository.class);
        Subscription subscription = subscription();
        subscription.setName("Music; \"Premium\"");
        when(repository.findAll(any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(subscription)));
        SubscriptionReportService service = new SubscriptionReportService(repository, mock(PdfTemplateRenderer.class),
                new PersistentPdfStore(storage.toString()), 100, "Europe/Kyiv");

        String csv = new String(service.adminCsv(), StandardCharsets.UTF_8);

        org.junit.jupiter.api.Assertions.assertTrue(csv.startsWith("\uFEFFID;Назва;"));
        org.junit.jupiter.api.Assertions.assertTrue(csv.contains("\"Music; \"\"Premium\"\"\""));
    }

    @Test
    @DisplayName("Чужий документ не повертається як квитанція")
    void receiptForAnotherUserIsNotFound() {
        SubscriptionRepository repository = mock(SubscriptionRepository.class);
        when(repository.findByIdAndUserUsername(10L, "intruder")).thenReturn(Optional.empty());
        SubscriptionReportService service = new SubscriptionReportService(repository, mock(PdfTemplateRenderer.class),
                new PersistentPdfStore(storage.toString()), 100, "Europe/Kyiv");

        assertThrows(ReportNotFoundException.class, () -> service.receipt(10L, "intruder"));
    }

    private static Subscription subscription() {
        User user = new User();
        user.setId(4L);
        user.setUsername("olena");
        Category category = new Category();
        category.setName("Розваги");
        Subscription subscription = new Subscription();
        subscription.setId(10L);
        subscription.setName("Музика");
        subscription.setPrice(new BigDecimal("8.50"));
        subscription.setBillingDate(LocalDate.of(2030, 1, 2));
        subscription.setCreatedAt(Instant.parse("2026-01-01T10:00:00Z"));
        subscription.setUser(user);
        subscription.setCategory(category);
        return subscription;
    }

    private static byte[] pdf(String suffix) {
        return ("%PDF-" + suffix).getBytes(StandardCharsets.UTF_8);
    }
}
