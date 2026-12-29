package dev.warindustry.paper;

import dev.warindustry.core.lifecycle.ServiceState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WarIndustryPluginTest {

    private ServerMock server;
    private WarIndustryPlugin plugin;

    @BeforeEach
    void startServer() throws Exception {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(WarIndustryPlugin.class);
        assertEquals(ServiceState.READY, plugin.startup().get(30, TimeUnit.SECONDS));
        server.getScheduler().performOneTick();
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void createsConfigurationAndDatabase() {
        assertTrue(plugin.isEnabled());
        for (String name : ConfigLoader.FILES) {
            assertTrue(new File(plugin.getDataFolder(), name).isFile(), name);
        }
        assertTrue(new File(plugin.getDataFolder(), "warindustry.db").isFile());
    }

    @Test
    void helpIsInRussian() {
        PlayerMock player = server.addPlayer();
        player.performCommand("war help");

        assertTrue(player.nextMessage().contains("Команды WarIndustry"));
    }

    @Test
    void ordinaryPlayerCannotReload() {
        PlayerMock player = server.addPlayer();
        player.performCommand("war reload");

        assertTrue(player.nextMessage().contains("нет прав"));
    }

    @Test
    void operatorCanReload() {
        PlayerMock player = server.addPlayer();
        player.setOp(true);
        player.performCommand("war reload");

        assertTrue(player.nextMessage().contains("Конфигурация перечитана"));
    }

    @Test
    void disablingClosesDatabase() {
        server.getPluginManager().disablePlugin(plugin);

        assertEquals(ServiceState.STOPPED, plugin.databaseState());
    }
}
