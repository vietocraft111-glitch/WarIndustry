package dev.warindustry.database;

/**
 * @param executed {@code false}, если операция с этим ID уже выполнялась
 * @param value    результат работы или {@code null} для повтора
 */
public record OperationResult<T>(boolean executed, T value) {
}
