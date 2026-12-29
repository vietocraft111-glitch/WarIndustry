package dev.warindustry.integrations.nuclear;

public enum NuclearStatus {
    PENDING("проверка ещё не выполнена"),
    DISABLED("отключена в integrations.yml"),
    NOT_CONFIGURED("не задано имя внешнего плагина (nuclear.plugin-name в integrations.yml)"),
    PLUGIN_MISSING("внешний ядерный плагин не найден"),
    ADAPTER_REQUIRED("плагин найден, но адаптер под его API ещё не написан (docs/NUCLEAR_INTEGRATION.md)");

    private final String description;

    NuclearStatus(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
