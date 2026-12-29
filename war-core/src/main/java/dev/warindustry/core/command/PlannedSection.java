package dev.warindustry.core.command;

import java.util.Locale;
import java.util.Optional;

/** Разделы, которые ещё не реализованы. Команда честно сообщает об этом. */
public enum PlannedSection {
    PROFILE("Профиль", 2),
    NATION("Государство", 2),
    INDUSTRY("Промышленность", 4),
    FACTORY("Заводы", 4),
    RESEARCH("Исследования", 6),
    ECONOMY("Экономика", 3),
    COMPANY("Компании", 3);

    private final String title;
    private final int stage;

    PlannedSection(String title, int stage) {
        this.title = title;
        this.stage = stage;
    }

    public String command() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String title() {
        return title;
    }

    public int stage() {
        return stage;
    }

    static Optional<PlannedSection> byCommand(String command) {
        for (PlannedSection section : values()) {
            if (section.command().equals(command)) {
                return Optional.of(section);
            }
        }
        return Optional.empty();
    }
}
