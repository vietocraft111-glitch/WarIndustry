package dev.warindustry.core.operation;

import java.util.Objects;
import java.util.UUID;

/** Уникальный идентификатор операции: защищает от повторного выполнения. */
public record OperationId(UUID value) {

    public OperationId {
        Objects.requireNonNull(value, "value");
    }

    public static OperationId random() {
        return new OperationId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
