package dev.warindustry.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import dev.warindustry.core.command.DatabaseReport;
import dev.warindustry.core.config.DatabaseSettings;
import dev.warindustry.core.config.DatabaseType;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;

/** Подключение, миграции и репозитории. Все методы блокирующие. */
public final class Database implements AutoCloseable {

    private final DatabaseType type;
    private final HikariDataSource dataSource;
    private final String schemaVersion;
    private final AuditLogRepository auditLog;
    private final TransactionRunner transactions;
    private final OperationGuard operations;

    private Database(DatabaseType type, HikariDataSource dataSource, String schemaVersion) {
        this.type = type;
        this.dataSource = dataSource;
        this.schemaVersion = schemaVersion;
        this.auditLog = new AuditLogRepository(dataSource);
        this.transactions = new TransactionRunner(dataSource);
        this.operations = new OperationGuard(transactions, Clock.systemUTC());
    }

    public static Database open(DatabaseSettings settings, Path dataFolder, ClassLoader classLoader)
            throws IOException {
        JdbcTarget target = JdbcTarget.from(settings, dataFolder);
        if (settings.type() == DatabaseType.SQLITE) {
            Files.createDirectories(dataFolder.resolve(settings.sqliteFile()).toAbsolutePath().getParent());
        }
        // Миграциям нужно два соединения, поэтому для них отдельный временный пул.
        String version = migrate(target, settings, classLoader);
        int poolSize = settings.type() == DatabaseType.SQLITE ? 1 : settings.poolSize();
        return new Database(settings.type(), createPool(target, settings, poolSize, "WarIndustry"), version);
    }

    private static String migrate(JdbcTarget target, DatabaseSettings settings, ClassLoader classLoader) {
        try (HikariDataSource migrationSource = createPool(target, settings, 3, "WarIndustry-Migrations")) {
            Flyway flyway = Flyway.configure(classLoader)
                    .dataSource(migrationSource)
                    .locations("classpath:db/migration")
                    .table("warindustry_schema_history")
                    .baselineOnMigrate(true)
                    .baselineVersion("0")
                    .load();
            flyway.migrate();
            MigrationInfo current = flyway.info().current();
            if (current == null) {
                throw new IllegalStateException("Миграции не найдены внутри JAR (db/migration)");
            }
            return current.getVersion().getVersion();
        }
    }

    private static HikariDataSource createPool(
            JdbcTarget target, DatabaseSettings settings, int size, String name) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(name);
        config.setDriverClassName(target.driverClass());
        config.setJdbcUrl(target.url());
        if (target.user() != null) {
            config.setUsername(target.user());
            config.setPassword(target.password());
        }
        target.properties().forEach(config::addDataSourceProperty);
        config.setMaximumPoolSize(size);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(settings.connectionTimeoutMillis());
        return new HikariDataSource(config);
    }

    public DatabaseReport report() throws SQLException {
        long started = System.nanoTime();
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.isValid(5)) {
                throw new SQLException("Соединение с базой данных не отвечает");
            }
        }
        return new DatabaseReport(type, schemaVersion, (System.nanoTime() - started) / 1_000_000);
    }

    public AuditLogRepository auditLog() {
        return auditLog;
    }

    public TransactionRunner transactions() {
        return transactions;
    }

    public OperationGuard operations() {
        return operations;
    }

    public String schemaVersion() {
        return schemaVersion;
    }

    @Override
    public void close() {
        dataSource.close();
    }
}
