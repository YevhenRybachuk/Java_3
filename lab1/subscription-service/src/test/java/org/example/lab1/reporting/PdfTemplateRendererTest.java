package org.example.lab1.reporting;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PdfTemplateRendererTest {
    @Test
    @DisplayName("FreeMarker шаблон з include створює PDF із читабельним українським текстом")
    void renderReceiptEmbedsCyrillicFontAndProducesReadablePdf() throws Exception {
        PdfTemplateRenderer renderer = new PdfTemplateRenderer();
        Map<String, Object> model = Map.of(
                "title", "Квитанція про підписку",
                "documentNumber", "INV-15",
                "issuedAt", "01.01.2030 10:00 EET",
                "customer", "Олена",
                "rows", List.of(new ReportLineDto("15", "Музика", "Олена", "Розваги", "01.01.2026 12:00 EET", "02.01.2030", "8,50")),
                "subtotal", "8,50", "discount", "0,00", "total", "8,50", "currency", "грн", "timezone", "Europe/Kyiv");

        byte[] pdfBytes = renderer.render("receipt.ftlh", model);

        try (var pdf = Loader.loadPDF(pdfBytes)) {
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("Квитанція"));
            assertTrue(text.contains("Підписка"));
            assertTrue(text.contains("Олена"));
            assertTrue(pdf.getNumberOfPages() > 0);
        }
    }

    @Test
    @DisplayName("Помилка шаблону не повертає порожній PDF або його частину")
    void missingTemplateIsReportedAsRenderFailure() {
        PdfTemplateRenderer renderer = new PdfTemplateRenderer();

        assertThrows(ReportGenerationException.class,
                () -> renderer.render("missing-template.ftlh", Map.of()));
    }

    @Test
    @DisplayName("Адміністративний PDF переносить таблицю на сторінки та повторює заголовок")
    void adminReportRepeatsTableHeaderOnEveryPage() throws Exception {
        PdfTemplateRenderer renderer = new PdfTemplateRenderer();
        List<ReportLineDto> rows = new ArrayList<>();
        for (int i = 1; i <= 100; i++) {
            rows.add(new ReportLineDto(Integer.toString(i), "Назва підписки " + i,
                    "Користувач", "Категорія", "01.01.2026 12:00 EET", "01.01.2030", "99,99"));
        }

        byte[] pdfBytes = renderer.render("admin-subscriptions.ftlh", Map.of(
                "title", "Звіт за підписками", "generatedAt", "01.01.2030 10:00 EET",
                "rows", rows, "recordCount", rows.size(), "total", "9999,00", "currency", "грн"));

        try (var pdf = Loader.loadPDF(pdfBytes)) {
            assertTrue(pdf.getNumberOfPages() > 1);
            // Остання сторінка може містити лише підсумок, тому перевіряємо кожну сторінку з рядками таблиці.
            for (int page = 1; page < pdf.getNumberOfPages(); page++) {
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String pageText = stripper.getText(pdf);
                assertTrue(pageText.contains("ID"), pageText);
                assertTrue(pageText.contains("Назва"), pageText);
            }
        }
    }
}
