package fun.arman.listeners;

import fun.arman.managers.PluginManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class PlayerListener implements Listener {

    @EventHandler
    public void onPlayerLogin(PlayerLoginEvent event) {
        if (!PluginManager.getInstance().canPlayerJoin(event.getPlayer().getUniqueId())) {
            event.disallow(PlayerLoginEvent.Result.KICK_FULL, PluginManager.getInstance().getJoinDenyMessage(event.getPlayer().getUniqueId()));
        }
    }
    
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        event.setJoinMessage(null);
        PluginManager.getInstance().handleJoin(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        event.setQuitMessage(null);
        PluginManager.getInstance().handleQuit(event.getPlayer());
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        PluginManager.getInstance().handleInventoryClick(event);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        event.setDeathMessage(null);
        PluginManager.getInstance().handleDeath(event);
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        PluginManager.getInstance().handleMove(event);
    }

    @EventHandler
    public void onEntityDismount(EntityDismountEvent event) {
        PluginManager.getInstance().handleDismount(event);
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        if (PluginManager.getInstance().getGameSpawnLocation() != null) {
            event.setRespawnLocation(PluginManager.getInstance().getGameSpawnLocation());
        }

        PluginManager.getInstance().refreshPlayerNameTag(event.getPlayer());
        PluginManager.getInstance().handleRespawn(event.getPlayer());
    }
}
