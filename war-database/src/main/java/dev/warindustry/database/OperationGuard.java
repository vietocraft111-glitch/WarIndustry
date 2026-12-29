package dev.warindustry.database;

import dev.warindustry.core.operation.OperationId;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;

/**
 * Защита от повторного выполнения. Отметка об операции и сама работа
 * фиксируются одной транзакцией, поэтому рестарт сервера не приводит к дюпу.
 */
public final class OperationGuard {

    static final String INSERT_SQL = "INSERT INTO processed_operations (operation_id, operation_type, created_at) "
            + "VALUES (?, ?, ?) ON CONFLICT (operation_id) DO NOTHING";

    private final TransactionRunner transactions;
    private final Clock clock;

    public OperationGuard(TransactionRunner transactions, Clock clock) {
        this.transactions = transactions;
        this.clock = clock;
    }

    public <T> OperationResult<T> executeOnce(OperationId id, String type, SqlFunction<Connection, T> work)
            throws SQLException {
        return transactions.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
                statement.setString(1, id.toString());
                statement.setString(2, type);
                statement.setLong(3, clock.millis());
                if (statement.executeUpdate() == 0) {
                    return new OperationResult<T>(false, null);
                }
            }
            return new OperationResult<>(true, work.apply(connection));
        });
    }
}
