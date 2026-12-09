package cc.cebridge.client;

import cc.cebridge.CraftEngineBridgePlugin;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.messaging.Messenger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Acknowledgements respect both protocol validation and the artifact's server API boundary. */
class OptionalClientHandshakeTest {
    @ParameterizedTest
    @CsvSource({
        "1.21.2-R0.1-SNAPSHOT, 1.21.2",
        "1.21.11-R0.1-SNAPSHOT, 1.21.11",
        "26.1-R0.1-SNAPSHOT, 26.1",
        "26.1.2.build.8-stable, 26.1.2",
        "26.2, 26.2"
    })
    void catalogUsesExactGameVersion(String apiVersion, String gameVersion) {
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getBukkitVersion).thenReturn(apiVersion);
            assertEquals(gameVersion, CraftEngineBridgePlugin.minecraftVersion());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"26.1.2", "26.2"})
    void supportedPatchAcceptsAcknowledgementAndUnknownProtocolIsRejected(String minecraftVersion) throws Exception {
        var plugin = mock(CraftEngineBridgePlugin.class);
        var config = mock(FileConfiguration.class);
        when(plugin.getConfig()).thenReturn(config);
        when(config.getBoolean("client-mod.enabled", true)).thenReturn(true);
        var player = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getMessenger).thenReturn(mock(Messenger.class));
            bukkit.when(Bukkit::getPluginManager).thenReturn(mock(PluginManager.class));
            bukkit.when(Bukkit::getBukkitVersion).thenReturn(minecraftVersion + "-R0.1-SNAPSHOT");
            var bridge = new OptionalClientBridge(plugin);
            Class<?> sessionType = Class.forName(OptionalClientBridge.class.getName() + "$Session");
            var constructor = sessionType.getDeclaredConstructor(long.class, boolean.class);
            constructor.setAccessible(true);
            Object session = constructor.newInstance(System.nanoTime(), false);
            Field sessionsField = OptionalClientBridge.class.getDeclaredField("sessions");
            sessionsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<UUID, Object> sessions = (Map<UUID, Object>) sessionsField.get(bridge);
            sessions.put(id, session);
            Field ready = sessionType.getDeclaredField("ready");
            ready.setAccessible(true);
            bridge.onPluginMessageReceived(OptionalClientBridge.HELLO, player, new byte[]{99, 0, 0, 0});
            assertFalse(ready.getBoolean(session), "Unknown protocol must remain rejected");
            bridge.onPluginMessageReceived(OptionalClientBridge.HELLO, player, new byte[]{2, 0, 0, 0});
            assertTrue(ready.getBoolean(session), "Supported server patch accepts negotiated acknowledgement");
            assertFalse(bridge.hasNativeBlocks(id), "No native or HUD capability was acknowledged");
        }
    }
    @Test
    void unsupportedMinecraftPatchIsRejectedBeforeSessionAcknowledgement() throws Exception {
        var plugin = mock(CraftEngineBridgePlugin.class);
        var config = mock(FileConfiguration.class);
        when(plugin.getConfig()).thenReturn(config);
        when(config.getBoolean("client-mod.enabled", true)).thenReturn(true);
        var player = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getMessenger).thenReturn(mock(Messenger.class));
            bukkit.when(Bukkit::getPluginManager).thenReturn(mock(PluginManager.class));
            bukkit.when(Bukkit::getBukkitVersion).thenReturn("1.20.6-R0.1-SNAPSHOT");
            var bridge = new OptionalClientBridge(plugin);
            Class<?> sessionType = Class.forName(OptionalClientBridge.class.getName() + "$Session");
            var constructor = sessionType.getDeclaredConstructor(long.class, boolean.class);
            constructor.setAccessible(true);
            Object session = constructor.newInstance(System.nanoTime(), false);
            Field sessionsField = OptionalClientBridge.class.getDeclaredField("sessions");
            sessionsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<UUID, Object> sessions = (Map<UUID, Object>) sessionsField.get(bridge);
            sessions.put(id, session);
            Field ready = sessionType.getDeclaredField("ready");
            ready.setAccessible(true);
            bridge.onPluginMessageReceived(OptionalClientBridge.HELLO, player, new byte[]{2, 0, 0, 0});
            assertFalse(ready.getBoolean(session), "Unverified server APIs must stay gated");
        }
    }

}

