package org.example.lab1.controller;

import lombok.RequiredArgsConstructor;
import org.example.lab1.annotation.CurrentJwt;
import org.example.lab1.reporting.SubscriptionReportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Видає користувацькі документи та адміністративні PDF/CSV-звіти. */
@RestController
@RequiredArgsConstructor
public class SubscriptionReportController {
    private final SubscriptionReportService reportService;

    @GetMapping("/api/subscriptions/{id}/receipt.pdf")
    public ResponseEntity<byte[]> receipt(@PathVariable Long id, @CurrentJwt Jwt jwt) {
        byte[] document = reportService.receipt(id, username(jwt));
        return pdf(document, "receipt-" + id + ".pdf");
    }

    /** Ключ запиту зберігає той самий PDF на диску для повторної відповіді після перезапуску. */
    @PostMapping("/api/subscriptions/{id}/confirmation.pdf")
    public ResponseEntity<byte[]> confirmation(@PathVariable Long id,
            @RequestHeader("Idempotency-Key") String key, @CurrentJwt Jwt jwt) {
        byte[] document = reportService.confirmation(id, username(jwt), key);
        return pdf(document, "confirmation-" + id + ".pdf");
    }

    @GetMapping("/api/admin/reports/subscriptions.pdf")
    public ResponseEntity<byte[]> adminPdf() {
        return pdf(reportService.adminPdf(), "subscriptions-report.pdf");
    }

    @GetMapping("/api/admin/reports/subscriptions.csv")
    public ResponseEntity<byte[]> adminCsv() {
        byte[] csv = reportService.adminCsv();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("subscriptions-report.csv").build().toString())
                .body(csv);
    }

    private static ResponseEntity<byte[]> pdf(byte[] document, String filename) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(document);
    }

    private static String username(Jwt jwt) {
        String preferredUsername = jwt.getClaimAsString("preferred_username");
        return preferredUsername == null || preferredUsername.isBlank() ? jwt.getSubject() : preferredUsername;
    }
}
