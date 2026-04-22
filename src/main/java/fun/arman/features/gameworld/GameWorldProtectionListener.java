package fun.arman.features.gameworld;

import fun.arman.managers.PluginManager;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.minecart.CommandMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.projectiles.ProjectileSource;

public class GameWorldProtectionListener implements Listener {
    private final Set<String> fallbackDamage = new HashSet<String>();
    private final Set<String> cancelledFallbackOriginals = new HashSet<String>();

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (GameWorldFeature.isGameWorld(event.getBlock().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (isCommandBlockItem(event.getItemInHand().getType()) || isCommandBlockItem(event.getBlockPlaced().getType())) {
            event.setCancelled(true);
            return;
        }

        if (GameWorldFeature.isGameWorld(event.getBlock().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                && event.getEntity() instanceof Player
                && GameWorldFeature.isGameWorld(event.getEntity().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        Player damager = getPlayerDamager(event);
        if (damager == null) {
            return;
        }

        PluginManager manager = PluginManager.getInstance();
        manager.ensureCombatWorldPvp();
        if (manager.isCombatPvpActive() && GameWorldFeature.isGameWorld(event.getEntity().getWorld())) {
            if (event.getEntity() instanceof Player) {
                Player target = (Player) event.getEntity();
                manager.ensureCombatSurvival(damager);
                manager.ensureCombatSurvival(target);
                if (consumeFallbackDamage(target, damager)) {
                    event.setCancelled(false);
                    return;
                }

                if (!target.getWorld().getPVP()) {
                    event.setCancelled(true);
                    cancelledFallbackOriginals.add(getFallbackDamageKey(target, damager));
                    applyFallbackDamage(target, damager, event.getDamage());
                    return;
                }

                event.setCancelled(false);
                return;
            }
        }

        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player target = (Player) event.getEntity();
        if (manager.isCombatPvpActive() && GameWorldFeature.isGameWorld(target.getWorld())) {
            manager.ensureCombatSurvival(damager);
            manager.ensureCombatSurvival(target);
            if (consumeFallbackDamage(target, damager)) {
                event.setCancelled(false);
                return;
            }

            if (!target.getWorld().getPVP()) {
                event.setCancelled(true);
                cancelledFallbackOriginals.add(getFallbackDamageKey(target, damager));
                applyFallbackDamage(target, damager, event.getDamage());
                return;
            }

            event.setCancelled(false);
            return;
        }

        if (GameWorldFeature.isGameWorld(target.getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void forceCombatPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player damager = getPlayerDamager(event);
        if (damager == null) {
            return;
        }

        Player target = (Player) event.getEntity();
        if (cancelledFallbackOriginals.remove(getFallbackDamageKey(target, damager))) {
            event.setCancelled(true);
            return;
        }

        if (PluginManager.getInstance().isCombatPvpActive() && GameWorldFeature.isGameWorld(target.getWorld())) {
            PluginManager.getInstance().ensureCombatSurvival(damager);
            PluginManager.getInstance().ensureCombatSurvival(target);
            event.setCancelled(false);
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

    @EventHandler
    public void onCommandBlockCommand(ServerCommandEvent event) {
        if (event.getSender() instanceof BlockCommandSender || event.getSender() instanceof CommandMinecart) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCommandMinecartSpawn(EntitySpawnEvent event) {
        if (event.getEntity() instanceof CommandMinecart) {
            event.setCancelled(true);
        }
    }

    private Player getPlayerDamager(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            return (Player) event.getDamager();
        }

        if (event.getDamager() instanceof Projectile) {
            ProjectileSource shooter = ((Projectile) event.getDamager()).getShooter();
            if (shooter instanceof Player) {
                return (Player) shooter;
            }
        }

        return null;
    }

    private void applyFallbackDamage(Player target, Player damager, double damage) {
        fallbackDamage.add(getFallbackDamageKey(target, damager));
        target.damage(Math.max(1.0D, damage), damager);
    }

    private boolean consumeFallbackDamage(Player target, Player damager) {
        return fallbackDamage.remove(getFallbackDamageKey(target, damager));
    }

    private String getFallbackDamageKey(Player target, Player damager) {
        return target.getUniqueId().toString() + ":" + damager.getUniqueId().toString();
    }

    private boolean isCommandBlockItem(Material material) {
        return material == Material.COMMAND_BLOCK
                || material == Material.CHAIN_COMMAND_BLOCK
                || material == Material.REPEATING_COMMAND_BLOCK
                || material == Material.COMMAND_BLOCK_MINECART;
    }
}
