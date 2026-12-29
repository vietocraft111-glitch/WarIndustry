package dev.warindustry.paper;

import dev.warindustry.core.config.ConfigException;
import dev.warindustry.core.config.ConfigSource;
import dev.warindustry.core.config.Settings;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** Создаёт стандартные файлы конфигурации и читает настройки. */
final class ConfigLoader {

    static final List<String> FILES = List.of(
            "config.yml", "database.yml", "nations.yml", "production.yml", "weapons.yml",
            "vehicles.yml", "research.yml", "permissions.yml", "integrations.yml");

    private final JavaPlugin plugin;

    ConfigLoader(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    Settings load() {
        saveMissingFiles();
        return Settings.load(
                read("config.yml"), read("database.yml"), read("integrations.yml"), System.getenv());
    }

    private void saveMissingFiles() {
        for (String name : FILES) {
            if (!new File(plugin.getDataFolder(), name).exists()) {
                plugin.saveResource(name, false);
            }
        }
    }

    private ConfigSource read(String name) {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(new File(plugin.getDataFolder(), name));
        } catch (IOException | InvalidConfigurationException e) {
            throw new ConfigException(List.of(name + ": файл не читается — " + e.getMessage()));
        }
        return yaml::get;
    }
}
