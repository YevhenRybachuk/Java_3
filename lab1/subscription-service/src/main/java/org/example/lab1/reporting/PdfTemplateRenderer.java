package org.example.lab1.reporting;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import freemarker.template.Configuration;
import freemarker.core.HTMLOutputFormat;
import freemarker.template.TemplateExceptionHandler;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Готує HTML із FreeMarker і повертає лише повністю зрендерений PDF. */
@Component
public class PdfTemplateRenderer {
    private static final String FONT_RESOURCE = "fonts/ttf/Roboto/Roboto-Regular.ttf";
    private final Configuration templates;
    private final byte[] fontBytes;

    public PdfTemplateRenderer() {
        templates = new Configuration(Configuration.VERSION_2_3_35);
        templates.setClassLoaderForTemplateLoading(getClass().getClassLoader(), "templates/reports");
        templates.setDefaultEncoding(StandardCharsets.UTF_8.name());
        templates.setOutputFormat(HTMLOutputFormat.INSTANCE);
        templates.setAutoEscapingPolicy(Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY);
        templates.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        templates.setLogTemplateExceptions(false);
        templates.setWrapUncheckedExceptions(true);
        fontBytes = loadFontAtStartup();
    }

    /** Відсутній шрифт вважається помилкою конфігурації та зупиняє створення компонента під час запуску. */
    private byte[] loadFontAtStartup() {
        ClassPathResource font = new ClassPathResource(FONT_RESOURCE);
        if (!font.exists() || !font.isReadable()) {
            throw new IllegalStateException("Не знайдено вбудований шрифт для PDF: " + FONT_RESOURCE);
        }
        try (var input = font.getInputStream()) {
            byte[] bytes = input.readAllBytes();
            if (bytes.length < 4) throw new IllegalStateException("Файл PDF-шрифту порожній або пошкоджений");
            return bytes;
        } catch (IOException failure) {
            throw new IllegalStateException("Не вдалося прочитати вбудований PDF-шрифт", failure);
        }
    }

    public byte[] render(String templateName, Map<String, Object> model) {
        try {
            StringWriter html = new StringWriter();
            templates.getTemplate(templateName).process(model, html);

            ByteArrayOutputStream pdf = new ByteArrayOutputStream();
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(html.toString(), null)
                    .useFont(() -> new ByteArrayInputStream(fontBytes), "Roboto")
                    .toStream(pdf)
                    .run();
            byte[] result = pdf.toByteArray();
            if (result.length < 5 || result[0] != '%' || result[1] != 'P' || result[2] != 'D' || result[3] != 'F') {
                throw new IllegalStateException("Рендерер повернув неповний PDF-документ");
            }
            return result;
        } catch (Exception failure) {
            throw new ReportGenerationException("Не вдалося сформувати PDF-документ", failure);
        }
    }
}
