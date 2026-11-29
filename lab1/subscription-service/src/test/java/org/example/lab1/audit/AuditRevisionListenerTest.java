package org.example.lab1.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Перевіряє, що Envers revision listener записує автора у метадані ревізії. */
class AuditRevisionListenerTest {
    @AfterEach
    void clearActor() {
        try (AuditActorContext.Scope ignored = AuditActorContext.as(null)) {
            // Закриваємо scope, щоб очистити ThreadLocal після сценарію тесту.
        }
    }

    @Test
    @DisplayName("Envers зберігає csv-import як автора ревізії")
    void newRevision_importContextStoresImportActor() {
        AuditRevision revision = new AuditRevision();
        AuditRevisionListener listener = new AuditRevisionListener();

        try (AuditActorContext.Scope ignored = AuditActorContext.as("csv-import")) {
            listener.newRevision(revision);
        }

        assertEquals("csv-import", revision.getUsername());
    }

    @Test
    @DisplayName("Envers використовує system, якщо контекст користувача відсутній")
    void newRevision_withoutActorUsesSystem() {
        AuditRevision revision = new AuditRevision();

        new AuditRevisionListener().newRevision(revision);

        assertEquals("system", revision.getUsername());
    }
}
