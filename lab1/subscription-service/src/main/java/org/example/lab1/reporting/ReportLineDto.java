package org.example.lab1.reporting;

/** Плоский рядок для друку: шаблони не залежать від JPA-сутностей і lazy-зв'язків. */
public record ReportLineDto(String id, String name, String owner, String category,
                             String createdAt, String billingDate, String price) { }
