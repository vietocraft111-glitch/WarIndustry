package dev.warindustry.integrations.nuclear;

import java.util.Locale;
import java.util.Set;

/**
 * Связь с внешним ядерным плагином. WarIndustry не содержит собственной ядерной системы.
 * Методы вызова внешнего плагина добавляются только после получения его настоящего API.
 */
public interface NuclearIntegration {

    /** Государства, для которых предусмотрена интеграция. */
    Set<String> SUPPORTED_NATIONS = Set.of("ussr", "usa");

    NuclearStatus status();

    /** {@code true}, только когда есть работающий адаптер. Сейчас адаптера нет. */
    default boolean isAvailable() {
        return false;
    }

    default boolean supportsNation(String nationId) {
        return nationId != null && SUPPORTED_NATIONS.contains(nationId.toLowerCase(Locale.ROOT));
    }
}
