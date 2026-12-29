package dev.warindustry.core.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Полный набор проверенных настроек. */
public record Settings(CoreSettings core, DatabaseSettings database, IntegrationSettings integrations) {

    /** Переменная окружения, которая заменяет пароль PostgreSQL из файла. */
    public static final String PASSWORD_VARIABLE = "WARINDUSTRY_DB_PASSWORD";

    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9._:\\[\\]-]+");
    private static final Pattern DATABASE_NAME = Pattern.compile("[A-Za-z0-9_.-]+");
    private static final Set<String> SSL_MODES =
            Set.of("disable", "allow", "prefer", "require", "verify-ca", "verify-full");

    public static Settings load(
            ConfigSource config,
            ConfigSource database,
            ConfigSource integrations,
            Map<String, String> environment) {
        List<String> errors = new ArrayList<>();
        CoreSettings core = loadCore(new ConfigReader("config.yml", config, errors));
        DatabaseSettings db = loadDatabase(new ConfigReader("database.yml", database, errors), environment);
        ConfigReader reader = new ConfigReader("integrations.yml", integrations, errors);
        IntegrationSettings external = new IntegrationSettings(
                reader.bool("nuclear.enabled", true),
                reader.string("nuclear.plugin-name", ""));
        if (!errors.isEmpty()) {
            throw new ConfigException(errors);
        }
        return new Settings(core, db, external);
    }

    private static CoreSettings loadCore(ConfigReader reader) {
        return new CoreSettings(
                reader.integer("shutdown-timeout-seconds", 15, 1, 120),
                reader.integer("task-queue-capacity", 10_000, 100, 1_000_000));
    }

    private static DatabaseSettings loadDatabase(ConfigReader reader, Map<String, String> environment) {
        DatabaseType type = reader.enumValue("type", DatabaseType.class, DatabaseType.SQLITE);
        String sqliteFile = reader.string("sqlite.file", "warindustry.db");
        String host = reader.string("postgresql.host", "localhost");
        int port = reader.integer("postgresql.port", 5432, 1, 65_535);
        String name = reader.string("postgresql.database", "warindustry");
        String user = reader.string("postgresql.user", "warindustry");
        String password = reader.string("postgresql.password", "");
        String override = environment.get(PASSWORD_VARIABLE);
        if (override != null && !override.isEmpty()) {
            password = override;
        }
        String sslMode = reader.string("postgresql.ssl-mode", "prefer");
        int poolSize = reader.integer("pool.max-size", 10, 1, 50);
        int timeout = reader.integer("pool.connection-timeout-ms", 5_000, 250, 60_000);

        if (type == DatabaseType.SQLITE) {
            if (sqliteFile.isEmpty() || sqliteFile.contains("..") || sqliteFile.contains("?")) {
                reader.error("sqlite.file", "укажите имя файла без \"..\" и \"?\"");
            }
        } else {
            if (!HOST.matcher(host).matches()) {
                reader.error("postgresql.host", "недопустимое имя хоста");
            }
            if (!DATABASE_NAME.matcher(name).matches()) {
                reader.error("postgresql.database", "допустимы латинские буквы, цифры, \"_\", \".\" и \"-\"");
            }
            if (user.isEmpty()) {
                reader.error("postgresql.user", "пользователь не задан");
            }
            if (!SSL_MODES.contains(sslMode)) {
                reader.error("postgresql.ssl-mode", "допустимые значения: " + SSL_MODES.stream().sorted().toList());
            }
        }
        return new DatabaseSettings(type, sqliteFile, host, port, name, user, password, sslMode, poolSize, timeout);
    }
}
