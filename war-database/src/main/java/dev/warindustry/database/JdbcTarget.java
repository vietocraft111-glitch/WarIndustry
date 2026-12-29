package dev.warindustry.database;

import dev.warindustry.core.config.DatabaseSettings;
import dev.warindustry.core.config.DatabaseType;

import java.nio.file.Path;
import java.util.Map;

/** Параметры JDBC, вычисленные из настроек. */
public record JdbcTarget(String url, String driverClass, String user, String password, Map<String, String> properties) {

    public static JdbcTarget from(DatabaseSettings settings, Path dataFolder) {
        if (settings.type() == DatabaseType.SQLITE) {
            Path file = dataFolder.resolve(settings.sqliteFile()).toAbsolutePath();
            return new JdbcTarget(
                    "jdbc:sqlite:" + file,
                    "org.sqlite.JDBC",
                    null,
                    null,
                    Map.of(
                            "foreign_keys", "true",
                            "journal_mode", "WAL",
                            "busy_timeout", "5000"));
        }
        return new JdbcTarget(
                "jdbc:postgresql://" + settings.host() + ":" + settings.port() + "/" + settings.database(),
                "org.postgresql.Driver",
                settings.user(),
                settings.password(),
                Map.of(
                        "sslmode", settings.sslMode(),
                        "ApplicationName", "WarIndustry",
                        "socketTimeout", "30"));
    }

    @Override
    public String toString() {
        return url;
    }
}
