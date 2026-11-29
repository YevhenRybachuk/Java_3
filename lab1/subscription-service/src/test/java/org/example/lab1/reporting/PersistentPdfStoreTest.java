package org.example.lab1.reporting;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PersistentPdfStoreTest {
    @TempDir
    Path storage;

    @Test
    @DisplayName("Збережений PDF повертається після створення нового сховища, як після перезапуску")
    void sameIdempotencyKeyReturnsPersistedDocumentAfterStoreRecreation() {
        byte[] original = "%PDF-original-document".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        AtomicInteger generationCount = new AtomicInteger();
        PersistentPdfStore firstProcess = new PersistentPdfStore(storage.toString());
        byte[] first = firstProcess.getOrCreate("user-4/subscription-10", "request-key", () -> {
            generationCount.incrementAndGet();
            return original;
        });

        PersistentPdfStore restartedProcess = new PersistentPdfStore(storage.toString());
        byte[] restored = restartedProcess.getOrCreate("user-4/subscription-10", "request-key", () -> {
            generationCount.incrementAndGet();
            return "%PDF-new-document".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        });

        assertArrayEquals(first, restored);
        assertEquals(1, generationCount.get());
    }

    @Test
    @DisplayName("Порожній або надто довгий ключ ідемпотентності відхиляється")
    void invalidIdempotencyKeyIsRejected() {
        PersistentPdfStore store = new PersistentPdfStore(storage.toString());

        assertThrows(IllegalArgumentException.class, () -> store.getOrCreate("user", " ", () -> new byte[0]));
        assertThrows(IllegalArgumentException.class,
                () -> store.getOrCreate("user", "x".repeat(201), () -> new byte[0]));
    }
}
