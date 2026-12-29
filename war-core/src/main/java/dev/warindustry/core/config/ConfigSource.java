package dev.warindustry.core.config;

/** Источник значений конфигурации. Пути разделяются точкой, как в Bukkit. */
@FunctionalInterface
public interface ConfigSource {

    /** Возвращает значение по пути или {@code null}, если его нет. */
    Object get(String path);
}
