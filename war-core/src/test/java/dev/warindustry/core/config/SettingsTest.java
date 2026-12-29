package dev.warindustry.core.config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {

    private static final ConfigSource EMPTY = path -> null;

    private static ConfigSource of(Map<String, Object> values) {
        return values::get;
    }

    @Test
    void emptyFilesGiveDefaults() {
        Settings settings = Settings.load(EMPTY, EMPTY, EMPTY, Map.of());

        assertEquals(DatabaseType.SQLITE, settings.database().type());
        assertEquals("warindustry.db", settings.database().sqliteFile());
        assertEquals(15, settings.core().shutdownTimeoutSeconds());
        assertTrue(settings.integrations().nuclearEnabled());
    }

    @Test
    void allErrorsAreReportedTogether() {
        ConfigException error = assertThrows(ConfigException.class, () -> Settings.load(
                of(Map.of("shutdown-timeout-seconds", 0)),
                of(Map.of("type", "mysql", "pool.max-size", "many")),
                EMPTY,
                Map.of()));

        assertEquals(3, error.errors().size());
    }

    @Test
    void environmentPasswordWinsAndIsNeverPrinted() {
        Settings settings = Settings.load(
                EMPTY,
                of(Map.of("type", "postgresql", "postgresql.password", "from-file")),
                EMPTY,
                Map.of(Settings.PASSWORD_VARIABLE, "from-env"));

        assertEquals("from-env", settings.database().password());
        assertFalse(settings.database().toString().contains("from-env"));
    }

    @Test
    void unsafeValuesAreRejected() {
        assertThrows(ConfigException.class, () -> Settings.load(
                EMPTY, of(Map.of("sqlite.file", "../outside.db")), EMPTY, Map.of()));
        assertThrows(ConfigException.class, () -> Settings.load(
                EMPTY,
                of(Map.of("type", "postgresql", "postgresql.database", "war?user=admin")),
                EMPTY,
                Map.of()));
    }
}
