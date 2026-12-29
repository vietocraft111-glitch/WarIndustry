package dev.warindustry.paper;

import dev.warindustry.core.command.WarCommand;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.util.List;

final class BukkitWarCommand implements TabExecutor {

    private final WarCommand command;

    BukkitWarCommand(WarCommand command) {
        this.command = command;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command ignored, String label, String[] args) {
        command.execute(new BukkitActor(sender), args);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command ignored, String label, String[] args) {
        return command.complete(new BukkitActor(sender), args);
    }
}
