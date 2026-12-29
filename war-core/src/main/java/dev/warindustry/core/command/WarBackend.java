package dev.warindustry.core.command;

import dev.warindustry.core.audit.AuditRecord;
import dev.warindustry.core.lifecycle.ServiceState;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Сервисный слой, которым пользуется команда /war. */
public interface WarBackend {

    String version();

    ServiceState databaseState();

    ReloadResult reload(Actor actor);

    CompletableFuture<DatabaseReport> databaseReport();

    CompletableFuture<List<AuditRecord>> recentAudit(int limit);

    List<String> diagnostics();
}
