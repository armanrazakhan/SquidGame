package fun.arman.features.gameworld;

import fun.arman.managers.PluginManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class GameWorldProtectionListener implements Listener {
    private static final String BYPASS_PLAYER = "BrokenHearts";

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (GameWorldFeature.isGameWorld(event.getBlock().getWorld()) && !canBypass(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (GameWorldFeature.isGameWorld(event.getBlock().getWorld()) && !canBypass(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player) || !(event.getDamager() instanceof Player)) {
            return;
        }

        Player damager = (Player) event.getDamager();
        Player target = (Player) event.getEntity();
        if (PluginManager.getInstance().isNightPvpActive() && GameWorldFeature.isGameWorld(target.getWorld())) {
            return;
        }

        if (GameWorldFeature.isGameWorld(target.getWorld()) && !canBypass(damager)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) {
            return;
        }

        if (GameWorldFeature.isGameWorld(event.getLocation().getWorld())) {
            event.setCancelled(true);
        }
    }

    private boolean canBypass(Player player) {
        return player != null && BYPASS_PLAYER.equalsIgnoreCase(player.getName());
    }
}
