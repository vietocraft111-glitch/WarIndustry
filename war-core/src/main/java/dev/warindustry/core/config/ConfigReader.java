package dev.warindustry.core.config;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Типизированное чтение с накоплением ошибок. Отсутствующее значение заменяется стандартным. */
final class ConfigReader {

    private final String file;
    private final ConfigSource source;
    private final List<String> errors;

    ConfigReader(String file, ConfigSource source, List<String> errors) {
        this.file = file;
        this.source = source;
        this.errors = errors;
    }

    String string(String path, String fallback) {
        Object value = source.get(path);
        if (value == null) {
            return fallback;
        }
        if (value instanceof String text) {
            return text.trim();
        }
        error(path, "ожидается строка (возьмите значение в кавычки)");
        return fallback;
    }

    int integer(String path, int fallback, int min, int max) {
        Object value = source.get(path);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Integer || value instanceof Long) {
            long number = ((Number) value).longValue();
            if (number >= min && number <= max) {
                return (int) number;
            }
        }
        error(path, "ожидается целое число от " + min + " до " + max);
        return fallback;
    }

    boolean bool(String path, boolean fallback) {
        Object value = source.get(path);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Boolean flag) {
            return flag;
        }
        error(path, "ожидается true или false");
        return fallback;
    }

    <E extends Enum<E>> E enumValue(String path, Class<E> type, E fallback) {
        String text = string(path, fallback.name());
        try {
            return Enum.valueOf(type, text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            error(path, "допустимые значения: " + Arrays.toString(type.getEnumConstants()));
            return fallback;
        }
    }

    void error(String path, String message) {
        errors.add(file + ": " + path + " — " + message);
    }
}
