package dev.warindustry.paper;

import dev.warindustry.core.command.Actor;
import dev.warindustry.core.command.MessageStyle;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Отправитель команды Bukkit. */
final class BukkitActor implements Actor {

    private final CommandSender sender;

    BukkitActor(CommandSender sender) {
        this.sender = sender;
    }

    @Override
    public String name() {
        return sender.getName();
    }

    @Override
    public UUID id() {
        return sender instanceof Player player ? player.getUniqueId() : null;
    }

    @Override
    public boolean hasPermission(String permission) {
        return sender.hasPermission(permission);
    }

    @Override
    public void send(MessageStyle style, String text) {
        NamedTextColor color = switch (style) {
            case TITLE -> NamedTextColor.GOLD;
            case INFO -> NamedTextColor.GRAY;
            case SUCCESS -> NamedTextColor.GREEN;
            case WARNING -> NamedTextColor.YELLOW;
            case ERROR -> NamedTextColor.RED;
        };
        sender.sendMessage(Component.text(text, color));
    }
}
