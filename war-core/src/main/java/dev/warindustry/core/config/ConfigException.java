package dev.warindustry.core.config;

import java.util.List;

/** Ошибки конфигурации. Содержит все найденные проблемы сразу. */
public final class ConfigException extends RuntimeException {

    @java.io.Serial
    private static final long serialVersionUID = 1L;

    private final transient List<String> errors;

    public ConfigException(List<String> errors) {
        super(String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> errors() {
        return errors;
    }
}
