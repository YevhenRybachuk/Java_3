package org.example.lab1.reporting;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.example.lab1.entity.Subscription;
import org.example.lab1.repository.SubscriptionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Формує DTO, обчислює дати й суми в Java та передає пласкі дані шаблонам. */
@Service
public class SubscriptionReportService {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.forLanguageTag("uk"));
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm z", Locale.forLanguageTag("uk"));

    private final SubscriptionRepository repository;
    private final PdfTemplateRenderer renderer;
    private final PersistentPdfStore pdfStore;
    private final int maximumRecords;
    private final ZoneId zone;

    public SubscriptionReportService(SubscriptionRepository repository, PdfTemplateRenderer renderer,
                                     PersistentPdfStore pdfStore,
                                     @Value("${app.reporting.max-records:5000}") int maximumRecords,
                                     @Value("${app.reporting.zone:Europe/Kyiv}") String zone) {
        if (maximumRecords < 1) throw new IllegalArgumentException("Ліміт записів звіту має бути додатним");
        this.repository = repository;
        this.renderer = renderer;
        this.pdfStore = pdfStore;
        this.maximumRecords = maximumRecords;
        this.zone = ZoneId.of(zone);
    }

    @Transactional(readOnly = true)
    public byte[] receipt(Long subscriptionId, String username) {
        Subscription subscription = findOwnedSubscription(subscriptionId, username);
        return renderer.render("receipt.ftlh", receiptModel(subscription, username));
    }

    /** Ідемпотентне підтвердження записується на диск і повторно читається після рестарту. */
    @Transactional(readOnly = true)
    public byte[] confirmation(Long subscriptionId, String username, String idempotencyKey) {
        Subscription subscription = findOwnedSubscription(subscriptionId, username);
        String scope = "subscription-confirmation/" + subscription.getUser().getId() + "/" + subscriptionId;
        Map<String, Object> model = receiptModel(subscription, username);
        model.put("title", "Підтвердження підписки");
        model.put("documentNumber", "CONF-" + subscriptionId);
        return pdfStore.getOrCreate(scope, idempotencyKey,
                () -> renderer.render("confirmation.ftlh", model));
    }

    @Transactional(readOnly = true)
    public byte[] adminPdf() {
        List<Subscription> subscriptions = loadBoundedList();
        List<ReportLineDto> lines = subscriptions.stream().map(this::line).toList();
        Map<String, Object> model = new HashMap<>();
        model.put("title", "Звіт за підписками");
        model.put("generatedAt", ZonedDateTime.now(zone).format(DATE_TIME_FORMAT));
        model.put("rows", lines);
        model.put("recordCount", lines.size());
        model.put("total", formatMoney(subscriptions.stream().map(Subscription::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        model.put("currency", "грн");
        return renderer.render("admin-subscriptions.ftlh", model);
    }

    @Transactional(readOnly = true)
    public byte[] adminCsv() {
        List<Subscription> subscriptions = loadBoundedList();
        StringBuilder csv = new StringBuilder("\uFEFFID;Назва;Власник;Категорія;Створено;Наступне списання;Ціна (грн)\r\n");
        for (Subscription subscription : subscriptions) {
            ReportLineDto row = line(subscription);
            csv.append(subscription.getId()).append(';').append(csvCell(row.name())).append(';')
                    .append(csvCell(row.owner())).append(';').append(csvCell(row.category())).append(';')
                    .append(csvCell(row.createdAt())).append(';').append(csvCell(row.billingDate()))
                    .append(';').append(csvCell(row.price())).append("\r\n");
        }
        return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private List<Subscription> loadBoundedList() {
        // Запит обмежений лімітом + 1: не завантажуємо необмежений набір у пам'ять процесу.
        List<Subscription> subscriptions = repository.findAll(
                PageRequest.of(0, maximumRecords + 1, Sort.by(Sort.Direction.ASC, "id"))).getContent();
        if (subscriptions.size() > maximumRecords) throw new ReportLimitExceededException(maximumRecords);
        return subscriptions;
    }

    private Subscription findOwnedSubscription(Long id, String username) {
        return repository.findByIdAndUserUsername(id, username)
                .orElseThrow(() -> new ReportNotFoundException(id));
    }

    private Map<String, Object> receiptModel(Subscription subscription, String username) {
        ReportLineDto line = line(subscription);
        Map<String, Object> model = new HashMap<>();
        model.put("title", "Квитанція про підписку");
        model.put("documentNumber", "INV-" + subscription.getId());
        model.put("issuedAt", ZonedDateTime.now(zone).format(DATE_TIME_FORMAT));
        model.put("customer", username);
        model.put("rows", List.of(line));
        model.put("subtotal", line.price());
        model.put("discount", "0.00");
        model.put("total", line.price());
        model.put("currency", "грн");
        model.put("timezone", zone.getId());
        return model;
    }

    private ReportLineDto line(Subscription subscription) {
        // Дату створення беремо з аудиту; billingDate — це майбутня дата наступного списання.
        String createdAt = DATE_TIME_FORMAT.format(subscription.getCreatedAt().atZone(zone));
        return new ReportLineDto(subscription.getId().toString(), subscription.getName(), subscription.getUser().getUsername(),
                subscription.getCategory().getName(), createdAt, DATE_FORMAT.format(subscription.getBillingDate()),
                formatMoney(subscription.getPrice()));
    }

    private static String formatMoney(BigDecimal amount) {
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("uk")));
        format.setGroupingUsed(false);
        return format.format(amount);
    }

    private static String csvCell(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
