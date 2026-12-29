package dev.warindustry.integrations.nuclear;

import dev.warindustry.core.config.IntegrationSettings;

import java.util.function.Predicate;

/** Определяет состояние ядерной интеграции по настройкам и списку плагинов. */
public final class NuclearIntegrationResolver {

    private NuclearIntegrationResolver() {
    }

    public static NuclearIntegration resolve(IntegrationSettings settings, Predicate<String> isPluginEnabled) {
        NuclearStatus status;
        if (!settings.nuclearEnabled()) {
            status = NuclearStatus.DISABLED;
        } else if (settings.nuclearPluginName().isEmpty()) {
            status = NuclearStatus.NOT_CONFIGURED;
        } else if (!isPluginEnabled.test(settings.nuclearPluginName())) {
            status = NuclearStatus.PLUGIN_MISSING;
        } else {
            status = NuclearStatus.ADAPTER_REQUIRED;
        }
        return () -> status;
    }
}
