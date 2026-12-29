package dev.warindustry.core.command;

import dev.warindustry.core.audit.AuditRecord;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Разбор команды /war, проверка прав и подсказки по Tab. */
public final class WarCommand {

    private static final int AUDIT_LIMIT = 10;
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd.MM HH:mm:ss").withZone(ZoneId.systemDefault());

    private final WarBackend backend;
    private final Executor mainThread;
    private final Logger logger;

    public WarCommand(WarBackend backend, Executor mainThread, Logger logger) {
        this.backend = backend;
        this.mainThread = mainThread;
        this.logger = logger;
    }

    public void execute(Actor actor, String[] args) {
        if (!actor.hasPermission(Permissions.USE)) {
            denied(actor);
            return;
        }
        if (args.length == 0) {
            status(actor);
            return;
        }
        String subcommand = args[0].toLowerCase(Locale.ROOT);
        switch (subcommand) {
            case "help" -> help(actor);
            case "reload" -> reload(actor);
            case "admin" -> admin(actor, args);
            default -> PlannedSection.byCommand(subcommand).ifPresentOrElse(
                    section -> actor.send(MessageStyle.WARNING, "Раздел «" + section.title()
                            + "» пока недоступен: будет реализован на этапе " + section.stage() + "."),
                    () -> actor.send(MessageStyle.ERROR, "Неизвестная команда. Список: /war help"));
        }
    }

    public List<String> complete(Actor actor, String[] args) {
        if (!actor.hasPermission(Permissions.USE) || args.length == 0) {
            return List.of();
        }
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.add("help");
            if (actor.hasPermission(Permissions.RELOAD)) {
                options.add("reload");
            }
            if (actor.hasPermission(Permissions.DIAGNOSTICS)) {
                options.add("admin");
            }
            for (PlannedSection section : PlannedSection.values()) {
                options.add(section.command());
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("admin")
                && actor.hasPermission(Permissions.DIAGNOSTICS)) {
            options.addAll(List.of("db", "diag", "audit"));
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(prefix)).toList();
    }

    private void status(Actor actor) {
        actor.send(MessageStyle.TITLE, "WarIndustry " + backend.version());
        actor.send(MessageStyle.INFO, "База данных: " + backend.databaseState().title());
        actor.send(MessageStyle.INFO, "Список команд: /war help");
    }

    private void help(Actor actor) {
        actor.send(MessageStyle.TITLE, "Команды WarIndustry");
        actor.send(MessageStyle.INFO, "/war — состояние плагина");
        actor.send(MessageStyle.INFO, "/war help — эта справка");
        if (actor.hasPermission(Permissions.RELOAD)) {
            actor.send(MessageStyle.INFO, "/war reload — перечитать конфигурацию");
        }
        if (actor.hasPermission(Permissions.DIAGNOSTICS)) {
            actor.send(MessageStyle.INFO, "/war admin db|diag|audit — база данных, диагностика, аудит");
        }
        for (PlannedSection section : PlannedSection.values()) {
            actor.send(MessageStyle.WARNING, "/war " + section.command() + " — " + section.title()
                    + " (недоступно, этап " + section.stage() + ")");
        }
    }

    private void reload(Actor actor) {
        if (!actor.hasPermission(Permissions.RELOAD)) {
            denied(actor);
            return;
        }
        ReloadResult result = backend.reload(actor);
        MessageStyle style = result.success() ? MessageStyle.SUCCESS : MessageStyle.ERROR;
        result.messages().forEach(message -> actor.send(style, message));
    }

    private void admin(Actor actor, String[] args) {
        if (!actor.hasPermission(Permissions.DIAGNOSTICS)) {
            denied(actor);
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        switch (action) {
            case "db" -> reply(actor, backend.databaseReport(), report -> {
                actor.send(MessageStyle.TITLE, "База данных");
                actor.send(MessageStyle.INFO, "Тип: " + report.type());
                actor.send(MessageStyle.INFO, "Версия схемы: " + report.schemaVersion());
                actor.send(MessageStyle.INFO, "Отклик: " + report.pingMillis() + " мс");
            });
            case "diag" -> {
                actor.send(MessageStyle.TITLE, "Диагностика");
                backend.diagnostics().forEach(line -> actor.send(MessageStyle.INFO, line));
            }
            case "audit" -> reply(actor, backend.recentAudit(AUDIT_LIMIT), records -> {
                actor.send(MessageStyle.TITLE, "Последние административные действия");
                if (records.isEmpty()) {
                    actor.send(MessageStyle.INFO, "Записей нет.");
                }
                for (AuditRecord record : records) {
                    actor.send(MessageStyle.INFO, TIME.format(record.createdAt()) + " " + record.actorName()
                            + ": " + record.action() + " — " + record.details());
                }
            });
            default -> actor.send(MessageStyle.ERROR, "Использование: /war admin db|diag|audit");
        }
    }

    private <T> void reply(Actor actor, CompletableFuture<T> future, Consumer<T> onSuccess) {
        future.whenComplete((value, error) -> mainThread.execute(() -> {
            if (error == null) {
                onSuccess.accept(value);
            } else {
                logger.log(Level.WARNING, "Ошибка выполнения команды /war", error);
                actor.send(MessageStyle.ERROR, "Не удалось выполнить запрос (база данных: "
                        + backend.databaseState().title() + "). Подробности в консоли.");
            }
        }));
    }

    private static void denied(Actor actor) {
        actor.send(MessageStyle.ERROR, "У вас нет прав на эту команду.");
    }
}
