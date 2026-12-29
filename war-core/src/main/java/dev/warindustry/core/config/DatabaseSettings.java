package dev.warindustry.core.config;

/** Настройки подключения из database.yml. */
public record DatabaseSettings(
        DatabaseType type,
        String sqliteFile,
        String host,
        int port,
        String database,
        String user,
        String password,
        String sslMode,
        int poolSize,
        int connectionTimeoutMillis) {

    /** Пароль не должен попадать в логи. */
    @Override
    public String toString() {
        return type == DatabaseType.SQLITE
                ? "SQLite (" + sqliteFile + ")"
                : "PostgreSQL (" + user + "@" + host + ":" + port + "/" + database + ")";
    }
}
