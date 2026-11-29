package org.example.lab1.audit;

import java.time.Instant;
import java.util.Map;

/** Безпечне представлення однієї версії сутності для адміністративного API. */
public record AuditHistoryEntry(int revision, Instant revisionAt, String author,
                                String changeType, String entityType, Map<String, Object> snapshot) { }
