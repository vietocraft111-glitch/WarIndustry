package dev.warindustry.core.config;

/** Настройки внешних плагинов из integrations.yml. */
public record IntegrationSettings(boolean nuclearEnabled, String nuclearPluginName) {
}
