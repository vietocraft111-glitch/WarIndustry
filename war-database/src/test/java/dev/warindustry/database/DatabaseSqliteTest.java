package dev.warindustry.database;

import dev.warindustry.core.audit.AuditRecord;
import dev.warindustry.core.config.DatabaseSettings;
import dev.warindustry.core.config.Settings;
import dev.warindustry.core.operation.OperationId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseSqliteTest {

    @TempDir
    Path folder;

    private Database open() throws Exception {
        DatabaseSettings settings = Settings.load(path -> null, path -> null, path -> null, Map.of()).database();
        return Database.open(settings, folder, getClass().getClassLoader());
    }

    @Test
    void migratesAndKeepsDataAfterReopen() throws Exception {
        AuditRecord record = AuditRecord.now(UUID.randomUUID(), "Admin", "test", "подробности");
        try (Database database = open()) {
            assertEquals("1", database.report().schemaVersion());
            database.auditLog().append(record);
        }
        try (Database database = open()) {
            assertEquals("1", database.schemaVersion());
            assertEquals(List.of(record), database.auditLog().recent(10));
        }
    }

    @Test
    void operationRunsOnlyOnceEvenAfterRestart() throws Exception {
        OperationId id = OperationId.random();
        try (Database database = open()) {
            assertTrue(database.operations().executeOnce(id, "test", connection -> 1).executed());
            assertFalse(database.operations().executeOnce(id, "test", connection -> 2).executed());
        }
        try (Database database = open()) {
            assertFalse(database.operations().executeOnce(id, "test", connection -> 3).executed());
        }
    }

    @Test
    void failedOperationCanBeRetried() throws Exception {
        OperationId id = OperationId.random();
        try (Database database = open()) {
            assertThrows(SQLException.class, () -> database.operations().executeOnce(id, "test", connection -> {
                throw new SQLException("сбой");
            }));
            assertTrue(database.operations().executeOnce(id, "test", connection -> 1).executed());
        }
    }
}
