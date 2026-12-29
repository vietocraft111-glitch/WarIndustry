package dev.warindustry.core.command;

import dev.warindustry.core.audit.AuditRecord;
import dev.warindustry.core.config.DatabaseType;
import dev.warindustry.core.lifecycle.ServiceState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WarCommandTest {

    private final FakeBackend backend = new FakeBackend();
    private final WarCommand command = new WarCommand(backend, Runnable::run, Logger.getAnonymousLogger());

    private static FakeActor user() {
        return new FakeActor(Set.of(Permissions.USE));
    }

    private static FakeActor admin() {
        return new FakeActor(Set.of(Permissions.USE, Permissions.RELOAD, Permissions.DIAGNOSTICS));
    }

    private void run(FakeActor actor, String line) {
        command.execute(actor, line.isEmpty() ? new String[0] : line.split(" "));
    }

    @Test
    void withoutPermissionNothingIsShown() {
        FakeActor nobody = new FakeActor(Set.of());
        run(nobody, "help");

        assertEquals(List.of("ERROR: У вас нет прав на эту команду."), nobody.messages);
        assertTrue(command.complete(nobody, new String[] {""}).isEmpty());
    }

    @Test
    void ordinaryPlayerCannotReloadOrAdministrate() {
        FakeActor player = user();
        run(player, "reload");
        run(player, "admin db");

        assertEquals(0, backend.reloads);
        assertEquals(2, player.messages.size());
        assertTrue(player.messages.stream().allMatch(line -> line.startsWith("ERROR")));
    }

    @Test
    void adminCanReload() {
        FakeActor admin = admin();
        run(admin, "reload");

        assertEquals(1, backend.reloads);
        assertEquals(List.of("SUCCESS: Конфигурация перечитана."), admin.messages);
    }

    @Test
    void unfinishedSectionsSayTheyAreUnavailable() {
        for (PlannedSection section : PlannedSection.values()) {
            FakeActor player = user();
            run(player, section.command());

            assertEquals(1, player.messages.size());
            assertTrue(player.messages.get(0).contains("пока недоступен"));
        }
    }

    @Test
    void databaseReportIsShownToAdmin() {
        FakeActor admin = admin();
        run(admin, "admin db");

        assertTrue(admin.messages.contains("INFO: Версия схемы: 1"));
    }

    @Test
    void databaseFailureDoesNotLeakDetails() {
        backend.fail = true;
        FakeActor admin = admin();
        run(admin, "admin db");

        assertEquals(1, admin.messages.size());
        assertFalse(admin.messages.get(0).contains("secret"));
    }

    @Test
    void tabCompletionRespectsPermissionsAndPrefix() {
        assertFalse(command.complete(user(), new String[] {""}).contains("reload"));
        assertEquals(List.of("reload", "research"), command.complete(admin(), new String[] {"re"}));
        assertEquals(List.of("db", "diag"), command.complete(admin(), new String[] {"admin", "d"}));
        assertTrue(command.complete(user(), new String[] {"admin", ""}).isEmpty());
    }

    private static final class FakeActor implements Actor {

        private final Set<String> permissions;
        private final List<String> messages = new ArrayList<>();

        private FakeActor(Set<String> permissions) {
            this.permissions = permissions;
        }

        @Override
        public String name() {
            return "Tester";
        }

        @Override
        public UUID id() {
            return null;
        }

        @Override
        public boolean hasPermission(String permission) {
            return permissions.contains(permission);
        }

        @Override
        public void send(MessageStyle style, String text) {
            messages.add(style + ": " + text);
        }
    }

    private static final class FakeBackend implements WarBackend {

        private int reloads;
        private boolean fail;

        @Override
        public String version() {
            return "test";
        }

        @Override
        public ServiceState databaseState() {
            return ServiceState.READY;
        }

        @Override
        public ReloadResult reload(Actor actor) {
            reloads++;
            return new ReloadResult(true, List.of("Конфигурация перечитана."));
        }

        @Override
        public CompletableFuture<DatabaseReport> databaseReport() {
            return fail
                    ? CompletableFuture.failedFuture(new IllegalStateException("secret"))
                    : CompletableFuture.completedFuture(new DatabaseReport(DatabaseType.SQLITE, "1", 0));
        }

        @Override
        public CompletableFuture<List<AuditRecord>> recentAudit(int limit) {
            return CompletableFuture.completedFuture(List.of());
        }

        @Override
        public List<String> diagnostics() {
            return List.of("ok");
        }
    }
}
