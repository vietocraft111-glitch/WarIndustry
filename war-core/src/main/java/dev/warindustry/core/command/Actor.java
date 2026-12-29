package dev.warindustry.core.command;

import java.util.UUID;

/** Отправитель команды (игрок или консоль) без привязки к Bukkit. */
public interface Actor {

    String name();

    /** UUID игрока или {@code null} для консоли. */
    UUID id();

    boolean hasPermission(String permission);

    void send(MessageStyle style, String text);
}
