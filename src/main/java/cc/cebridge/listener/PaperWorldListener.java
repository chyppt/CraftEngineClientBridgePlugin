package cc.cebridge.listener;

import cc.cebridge.CraftEngineBridgePlugin;
import io.papermc.paper.event.packet.PlayerChunkUnloadEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/** Optional events supplied by Paper and its forks. */
public final class PaperWorldListener implements Listener {
    private final CraftEngineBridgePlugin plugin;

    private PaperWorldListener(CraftEngineBridgePlugin plugin) {
        this.plugin = plugin;
    }

    public static void registerIfAvailable(CraftEngineBridgePlugin plugin) {
        try {
            ClassLoader loader = plugin.getClass().getClassLoader();
            Class.forName("io.papermc.paper.event.packet.PlayerChunkUnloadEvent", false, loader);
            Class.forName("com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent", false, loader);
        } catch (ClassNotFoundException absent) {
            return;
        }
        plugin.getServer().getPluginManager().registerEvents(new PaperWorldListener(plugin), plugin);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkHidden(PlayerChunkUnloadEvent event) {
        plugin.carriers().releaseViewerChunk(event.getPlayer().getUniqueId(), event.getWorld().getUID(),
                event.getChunk().getX(), event.getChunk().getZ());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityRemoved(EntityRemoveFromWorldEvent event) {
        plugin.carriers().onCarrierRemoved(event.getEntity());
    }
}
