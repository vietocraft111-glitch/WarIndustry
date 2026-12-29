-- Общий синтаксис PostgreSQL и SQLite.
-- UUID хранятся строками из 36 символов, время — в миллисекундах Unix.

CREATE TABLE audit_log (
    id          VARCHAR(36)   NOT NULL PRIMARY KEY CHECK (length(id) = 36),
    created_at  BIGINT        NOT NULL,
    actor_id    VARCHAR(36),
    actor_name  VARCHAR(64)   NOT NULL,
    action      VARCHAR(64)   NOT NULL,
    details     VARCHAR(1024) NOT NULL
);

CREATE INDEX idx_audit_log_created_at ON audit_log (created_at);
CREATE INDEX idx_audit_log_actor ON audit_log (actor_id);

-- Выполненные операции. Первичный ключ не даёт выполнить одну операцию дважды.
CREATE TABLE processed_operations (
    operation_id   VARCHAR(36) NOT NULL PRIMARY KEY CHECK (length(operation_id) = 36),
    operation_type VARCHAR(64) NOT NULL,
    created_at     BIGINT      NOT NULL
);
