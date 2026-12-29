package dev.warindustry.core.audit;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

/**
 * Запись аудита административного действия.
 *
 * @param actorId UUID игрока или {@code null} для консоли
 */
public record AuditRecord(UUID id, Instant createdAt, UUID actorId, String actorName, String action, String details) {

    public AuditRecord {
        Objects.requireNonNull(id, "id");
        createdAt = createdAt.truncatedTo(ChronoUnit.MILLIS);
        actorName = limit(actorName, 64);
        action = limit(action, 64);
        details = limit(details, 1024);
    }

    public static AuditRecord now(UUID actorId, String actorName, String action, String details) {
        return new AuditRecord(UUID.randomUUID(), Instant.now(), actorId, actorName, action, details);
    }

    private static String limit(String value, int max) {
        String text = value == null ? "" : value;
        return text.length() <= max ? text : text.substring(0, max);
    }
}
