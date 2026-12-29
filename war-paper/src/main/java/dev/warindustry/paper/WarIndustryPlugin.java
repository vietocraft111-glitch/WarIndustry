package dev.warindustry.paper;

import dev.warindustry.core.audit.AuditRecord;
import dev.warindustry.core.command.Actor;
import dev.warindustry.core.command.DatabaseReport;
import dev.warindustry.core.command.ReloadResult;
import dev.warindustry.core.command.WarBackend;
import dev.warindustry.core.command.WarCommand;
import dev.warindustry.core.concurrent.DatabaseExecutor;
import dev.warindustry.core.config.ConfigException;
import dev.warindustry.core.config.DatabaseType;
import dev.warindustry.core.config.Settings;
import dev.warindustry.core.lifecycle.ServiceLifecycle;
import dev.warindustry.core.lifecycle.ServiceState;
import dev.warindustry.database.Database;
import dev.warindustry.integrations.nuclear.NuclearIntegration;
import dev.warindustry.integrations.nuclear.NuclearIntegrationResolver;
import dev.warindustry.integrations.nuclear.NuclearStatus;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/** Точка входа плагина: связывает сервисы и управляет их жизненным циклом. */
public class WarIndustryPlugin extends JavaPlugin implements WarBackend {

    private final ServiceLifecycle<Database> database = new ServiceLifecycle<>();
    private Settings settings;
    private DatabaseExecutor executor;
    private NuclearIntegration nuclear = () -> NuclearStatus.PENDING;
    private CompletableFuture<ServiceState> startup;

    @Override
    public void onEnable() {
        try {
            settings = new ConfigLoader(this).load();
        } catch (ConfigException e) {
            e.errors().forEach(error -> getLogger().severe("Конфигурация: " + error));
            getLogger().severe("WarIndustry выключен: исправьте конфигурацию и перезапустите сервер.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        int threads = settings.database().type() == DatabaseType.SQLITE ? 1 : settings.database().poolSize();
        executor = new DatabaseExecutor(threads, settings.core().taskQueueCapacity());

        WarCommand command = new WarCommand(this, this::runOnMainThread, getLogger());
        BukkitWarCommand adapter = new BukkitWarCommand(command);
        PluginCommand war = Objects.requireNonNull(getCommand("war"), "Команда war не объявлена в plugin.yml");
        war.setExecutor(adapter);
        war.setTabCompleter(adapter);

        // К первому тику включены все плагины, поэтому проверка интеграций не зависит от порядка загрузки.
        getServer().getScheduler().runTask(this, this::resolveIntegrations);

        Settings startupSettings = settings;
        Path dataFolder = getDataFolder().toPath();
        startup = database.start(
                () -> Database.open(startupSettings.database(), dataFolder, getClassLoader()), executor);
        startup.thenAccept(state -> {
            if (state == ServiceState.READY) {
                getLogger().info("База данных готова: " + startupSettings.database());
            } else if (state == ServiceState.FAILED) {
                getLogger().log(Level.SEVERE, "База данных не запустилась: " + startupSettings.database()
                        + ". Проверьте database.yml и перезапустите сервер.", database.failure().orElse(null));
            }
        });
    }

    @Override
    public void onDisable() {
        if (executor != null) {
            Duration timeout = Duration.ofSeconds(settings.core().shutdownTimeoutSeconds());
            if (!executor.shutdown(timeout)) {
                getLogger().warning("Не все задачи базы данных завершились за отведённое время.");
            }
        }
        try {
            database.stop();
        } catch (IllegalStateException e) {
            getLogger().log(Level.SEVERE, "Ошибка при закрытии базы данных", e);
        }
        getServer().getScheduler().cancelTasks(this);
    }

    /** Завершается, когда запуск базы данных окончен (успешно или нет). */
    CompletableFuture<ServiceState> startup() {
        return startup;
    }

    @Override
    public String version() {
        return getPluginMeta().getVersion();
    }

    @Override
    public ServiceState databaseState() {
        return database.state();
    }

    @Override
    public ReloadResult reload(Actor actor) {
        Settings loaded;
        try {
            loaded = new ConfigLoader(this).load();
        } catch (ConfigException e) {
            List<String> messages = new ArrayList<>();
            messages.add("Конфигурация не применена, действуют прежние настройки:");
            messages.addAll(e.errors());
            audit(actor, "config.reload.failed", String.join("; ", e.errors()));
            return new ReloadResult(false, messages);
        }
        List<String> messages = new ArrayList<>();
        messages.add("Конфигурация перечитана.");
        if (!loaded.database().equals(settings.database()) || !loaded.core().equals(settings.core())) {
            messages.add("Изменения в database.yml и config.yml вступят в силу после перезапуска сервера.");
        }
        // Пул соединений и очередь не пересоздаются на ходу.
        settings = new Settings(settings.core(), settings.database(), loaded.integrations());
        resolveIntegrations();
        audit(actor, "config.reload", "Конфигурация перечитана");
        return new ReloadResult(true, messages);
    }

    @Override
    public CompletableFuture<DatabaseReport> databaseReport() {
        return database.service()
                .map(db -> executor.submit(db::report))
                .orElseGet(this::databaseUnavailable);
    }

    @Override
    public CompletableFuture<List<AuditRecord>> recentAudit(int limit) {
        return database.service()
                .map(db -> executor.submit(() -> db.auditLog().recent(limit)))
                .orElseGet(this::databaseUnavailable);
    }

    @Override
    public List<String> diagnostics() {
        List<String> lines = new ArrayList<>();
        lines.add("Версия плагина: " + version());
        lines.add("Сервер: " + getServer().getVersion());
        lines.add("Java: " + Runtime.version());
        lines.add("База данных: " + databaseState().title() + ", " + settings.database());
        lines.add("Задач в очереди: " + executor.queuedTasks());
        lines.add("Ядерная интеграция: " + nuclear.status().description());
        database.failure().ifPresent(error -> lines.add("Ошибка запуска БД: " + error.getMessage()));
        return lines;
    }

    private <T> CompletableFuture<T> databaseUnavailable() {
        return CompletableFuture.failedFuture(
                new IllegalStateException("База данных недоступна: " + databaseState().title()));
    }

    private void audit(Actor actor, String action, String details) {
        getLogger().info("Аудит: " + actor.name() + " — " + action);
        AuditRecord record = AuditRecord.now(actor.id(), actor.name(), action, details);
        database.service().ifPresentOrElse(
                db -> executor.submit(() -> {
                    db.auditLog().append(record);
                    return null;
                }).whenComplete((ignored, error) -> {
                    if (error != null) {
                        getLogger().log(Level.SEVERE, "Не удалось записать аудит: " + action, error);
                    }
                }),
                () -> getLogger().warning("Аудит не записан в БД (она недоступна): " + action));
    }

    private void resolveIntegrations() {
        nuclear = NuclearIntegrationResolver.resolve(
                settings.integrations(), name -> getServer().getPluginManager().isPluginEnabled(name));
        if (nuclear.status() != NuclearStatus.DISABLED) {
            getLogger().warning("Ядерная интеграция отключена: " + nuclear.status().description() + ".");
        }
    }

    private void runOnMainThread(Runnable task) {
        if (!isEnabled()) {
            return;
        }
        if (getServer().isPrimaryThread()) {
            task.run();
        } else {
            getServer().getScheduler().runTask(this, task);
        }
    }
}
