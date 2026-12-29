package dev.warindustry.core.config;

/** Общие настройки из config.yml. */
public record CoreSettings(int shutdownTimeoutSeconds, int taskQueueCapacity) {
}
