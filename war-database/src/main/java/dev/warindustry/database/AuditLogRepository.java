package dev.warindustry.database;

import dev.warindustry.core.audit.AuditRecord;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Журнал административных действий. Вызывать только вне главного потока. */
public final class AuditLogRepository {

    static final String INSERT_SQL = "INSERT INTO audit_log "
            + "(id, created_at, actor_id, actor_name, action, details) VALUES (?, ?, ?, ?, ?, ?)";
    static final String SELECT_RECENT_SQL = "SELECT id, created_at, actor_id, actor_name, action, details "
            + "FROM audit_log ORDER BY created_at DESC, id LIMIT ?";

    private final DataSource dataSource;

    public AuditLogRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void append(AuditRecord record) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            statement.setString(1, record.id().toString());
            statement.setLong(2, record.createdAt().toEpochMilli());
            statement.setString(3, record.actorId() == null ? null : record.actorId().toString());
            statement.setString(4, record.actorName());
            statement.setString(5, record.action());
            statement.setString(6, record.details());
            statement.executeUpdate();
        }
    }

    public List<AuditRecord> recent(int limit) throws SQLException {
        if (limit < 1 || limit > 1000) {
            throw new IllegalArgumentException("limit должен быть от 1 до 1000");
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_RECENT_SQL)) {
            statement.setInt(1, limit);
            try (ResultSet rows = statement.executeQuery()) {
                List<AuditRecord> records = new ArrayList<>();
                while (rows.next()) {
                    String actor = rows.getString("actor_id");
                    records.add(new AuditRecord(
                            UUID.fromString(rows.getString("id")),
                            Instant.ofEpochMilli(rows.getLong("created_at")),
                            actor == null ? null : UUID.fromString(actor),
                            rows.getString("actor_name"),
                            rows.getString("action"),
                            rows.getString("details")));
                }
                return records;
            }
        }
    }
}
