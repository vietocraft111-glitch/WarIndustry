package dev.warindustry.database;

import dev.warindustry.core.audit.AuditRecord;
import dev.warindustry.core.config.DatabaseSettings;
import dev.warindustry.core.config.DatabaseType;
import dev.warindustry.core.operation.OperationId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Запускается только при заданной переменной WARINDUSTRY_TEST_PG_DATABASE.
 * Пример и остальные переменные описаны в docs/POSTGRESQL.md.
 */
@EnabledIfEnvironmentVariable(named = "WARINDUSTRY_TEST_PG_DATABASE", matches = ".+")
class PostgresDatabaseTest {

    @TempDir
    Path folder;

    private static String variable(String name, String fallback) {
        String value = System.getenv(name);
        return value == null ? fallback : value;
    }

    @Test
    void migratesAndProtectsFromRepeats() throws Exception {
        DatabaseSettings settings = new DatabaseSettings(
                DatabaseType.POSTGRESQL, "",
                variable("WARINDUSTRY_TEST_PG_HOST", "localhost"),
                Integer.parseInt(variable("WARINDUSTRY_TEST_PG_PORT", "5432")),
                variable("WARINDUSTRY_TEST_PG_DATABASE", ""),
                variable("WARINDUSTRY_TEST_PG_USER", "warindustry"),
                variable("WARINDUSTRY_TEST_PG_PASSWORD", ""),
                "prefer", 2, 5_000);

        try (Database database = Database.open(settings, folder, getClass().getClassLoader())) {
            assertEquals("1", database.report().schemaVersion());
            database.auditLog().append(AuditRecord.now(null, "CONSOLE", "test", "postgres"));
            assertEquals("postgres", database.auditLog().recent(1).get(0).details());

            OperationId id = OperationId.random();
            assertTrue(database.operations().executeOnce(id, "test", connection -> 1).executed());
            assertFalse(database.operations().executeOnce(id, "test", connection -> 2).executed());
        }
    }
}
