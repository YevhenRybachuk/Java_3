package org.example.lab1.audit;

import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Потоковий контекст дозволяє фоновим операціям вказати власного автора аудиту. */
public final class AuditActorContext {
    private static final ThreadLocal<String> ACTOR = new ThreadLocal<>();

    private AuditActorContext() { }

    public static Optional<String> currentActor() {
        return Optional.ofNullable(ACTOR.get());
    }

    /** Визначає автора з batch-контексту або SecurityContext, а за їх відсутності повертає system. */
    public static String resolveActor() {
        return currentActor().or(() -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()
                    || authentication instanceof AnonymousAuthenticationToken
                    || authentication.getName() == null || authentication.getName().isBlank()) {
                return Optional.empty();
            }
            return Optional.of(authentication.getName());
        }).orElse("system");
    }

    /** Тимчасово встановлює автора та відновлює попереднє значення після завершення операції. */
    public static Scope as(String actor) {
        String previous = ACTOR.get();
        ACTOR.set(actor);
        return () -> {
            if (previous == null) ACTOR.remove();
            else ACTOR.set(previous);
        };
    }

    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
