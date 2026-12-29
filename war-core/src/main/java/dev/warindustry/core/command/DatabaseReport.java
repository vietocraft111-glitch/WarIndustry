package dev.warindustry.core.command;

import dev.warindustry.core.config.DatabaseType;

public record DatabaseReport(DatabaseType type, String schemaVersion, long pingMillis) {
}
