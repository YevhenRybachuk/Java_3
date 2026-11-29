package org.example.lab1.reporting;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Зберігає PDF на диску під хешованим ключем, щоб файл переживав перезапуск сервісу. */
@Component
public class PersistentPdfStore {
    private final Path directory;
    private final ConcurrentMap<String, Object> locks = new ConcurrentHashMap<>();

    public PersistentPdfStore(@Value("${app.reporting.idempotent-directory:./report-storage}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    public byte[] getOrCreate(String scope, String key, Supplier<byte[]> generator) {
        validateKey(key);
        String filename = sha256(scope + "\n" + key) + ".pdf";
        Path target = directory.resolve(filename).normalize();
        if (!target.startsWith(directory)) throw new IllegalArgumentException("Недозволений шлях до PDF");

        // Синхронізація не дозволяє двом потокам цього екземпляра одночасно згенерувати той самий документ.
        synchronized (locks.computeIfAbsent(filename, ignored -> new Object())) {
            try {
                if (Files.exists(target)) return Files.readAllBytes(target);
                Files.createDirectories(directory);
                Path temporary = Files.createTempFile(directory, ".pdf-", ".tmp");
                try {
                    byte[] document = generator.get();
                    if (document == null || document.length < 5 || document[0] != '%' || document[1] != 'P'
                            || document[2] != 'D' || document[3] != 'F') {
                        throw new ReportGenerationException("Згенерований документ не є повним PDF", null);
                    }
                    Files.write(temporary, document);
                    try {
                        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
                    } catch (AtomicMoveNotSupportedException unsupported) {
                        Files.move(temporary, target);
                    }
                    return document;
                } finally {
                    Files.deleteIfExists(temporary);
                }
            } catch (IOException failure) {
                throw new ReportGenerationException("Не вдалося зберегти PDF-документ", failure);
            }
        }
    }

    private static void validateKey(String key) {
        if (key == null || key.isBlank() || key.length() > 200) {
            throw new IllegalArgumentException("Idempotency-Key має містити від 1 до 200 символів");
        }
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("У середовищі виконання відсутній SHA-256", impossible);
        }
    }
}
