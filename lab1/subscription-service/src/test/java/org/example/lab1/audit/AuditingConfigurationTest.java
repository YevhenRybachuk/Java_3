package org.example.lab1.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.example.lab1.entity.Category;
import org.example.lab1.entity.Subscription;
import org.example.lab1.entity.User;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** Перевіряє джерело автора для звичайного користувача, анонімного запиту та імпорту. */
class AuditingConfigurationTest {
    private final AuditingConfiguration configuration = new AuditingConfiguration();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("AuditorAware бере автора з автентифікованого SecurityContext")
    void auditorAware_authenticatedUserUsesSecurityName() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("olena", "n/a", List.of()));

        assertEquals("olena", configuration.auditorAware().getCurrentAuditor().orElseThrow());
    }

    @Test
    @DisplayName("За відсутності користувача аудит явно позначає автора як system")
    void auditorAware_missingUserUsesSystemActor() {
        SecurityContextHolder.clearContext();

        assertEquals("system", configuration.auditorAware().getCurrentAuditor().orElseThrow());
    }

    @Test
    @DisplayName("Фоновий імпорт має пріоритет над користувачем і фіксується як окремий автор")
    void auditorAware_importContextUsesImportIdentity() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("admin", "n/a", List.of()));

        try (AuditActorContext.Scope ignored = AuditActorContext.as("csv-import")) {
            assertEquals("csv-import", configuration.auditorAware().getCurrentAuditor().orElseThrow());
        }
    }

    @Test
    @DisplayName("Користувачі, категорії та підписки позначені для Envers аудиту")
    void auditedEntities_haveEnversAnnotation() {
        org.junit.jupiter.api.Assertions.assertTrue(User.class.isAnnotationPresent(Audited.class));
        org.junit.jupiter.api.Assertions.assertTrue(Category.class.isAnnotationPresent(Audited.class));
        org.junit.jupiter.api.Assertions.assertTrue(Subscription.class.isAnnotationPresent(Audited.class));
    }

    @Test
    @DisplayName("Email виключено з ревізій як персональні контактні дані")
    void userEmail_isExplicitlyExcludedFromHistory() throws Exception {
        var email = User.class.getDeclaredField("email");

        org.junit.jupiter.api.Assertions.assertTrue(email.isAnnotationPresent(NotAudited.class));
    }
}
