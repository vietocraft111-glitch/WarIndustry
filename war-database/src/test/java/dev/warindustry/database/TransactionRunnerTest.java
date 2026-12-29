package dev.warindustry.database;

import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransactionRunnerTest {

    private final List<String> calls = new ArrayList<>();

    private TransactionRunner runner() {
        Connection connection = proxy(Connection.class, (proxy, method, args) -> {
            calls.add(args == null ? method.getName() : method.getName() + " " + args[0]);
            return null;
        });
        DataSource source = proxy(DataSource.class, (proxy, method, args) -> connection);
        return new TransactionRunner(source);
    }

    private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }

    @Test
    void successIsCommitted() throws SQLException {
        assertEquals("ok", runner().inTransaction(connection -> "ok"));

        assertEquals(List.of("setAutoCommit false", "commit", "setAutoCommit true", "close"), calls);
    }

    @Test
    void failureIsRolledBack() {
        TransactionRunner runner = runner();

        assertThrows(SQLException.class, () -> runner.inTransaction(connection -> {
            throw new SQLException("сбой");
        }));

        assertEquals(List.of("setAutoCommit false", "rollback", "setAutoCommit true", "close"), calls);
    }
}
