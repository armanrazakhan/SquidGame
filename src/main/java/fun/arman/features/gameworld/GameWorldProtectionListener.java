package fun.arman.features.gameworld;

import fun.arman.managers.PluginManager;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.World;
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
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        Player damager = getPlayerDamager(event);
        if (damager == null) {
            return;
        }

        PluginManager manager = PluginManager.getInstance();
        manager.ensureCombatWorldPvp();
        sendPvpDebug(event, damager, "before");
        if (manager.isCombatPvpActive() && GameWorldFeature.isGameWorld(event.getEntity().getWorld())) {
            if (event.getEntity() instanceof Player) {
                Player target = (Player) event.getEntity();
                manager.ensureCombatSurvival(damager);
                manager.ensureCombatSurvival(target);
                if (consumeFallbackDamage(target, damager)) {
                    event.setCancelled(false);
                    sendPvpDebug(event, damager, "fallback-pass");
                    return;
                }

                if (!target.getWorld().getPVP()) {
                    event.setCancelled(true);
                    cancelledFallbackOriginals.add(getFallbackDamageKey(target, damager));
                    applyFallbackDamage(target, damager, event.getDamage());
                    sendPvpDebug(event, damager, "fallback-damage");
                    return;
                }

                event.setCancelled(false);
                sendPvpDebug(event, damager, "after-allow");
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
                sendPvpDebug(event, damager, "fallback-pass");
                return;
            }

            if (!target.getWorld().getPVP()) {
                event.setCancelled(true);
                cancelledFallbackOriginals.add(getFallbackDamageKey(target, damager));
                applyFallbackDamage(target, damager, event.getDamage());
                sendPvpDebug(event, damager, "fallback-damage");
                return;
            }

            event.setCancelled(false);
            sendPvpDebug(event, damager, "after-allow");
            return;
        }

        if (GameWorldFeature.isGameWorld(target.getWorld())) {
            event.setCancelled(true);
            sendPvpDebug(event, damager, "after-block");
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
            sendPvpDebug(event, damager, "monitor-fallback-original-cancelled");
            return;
        }

        if (PluginManager.getInstance().isCombatPvpActive() && GameWorldFeature.isGameWorld(target.getWorld())) {
            PluginManager.getInstance().ensureCombatSurvival(damager);
            PluginManager.getInstance().ensureCombatSurvival(target);
            event.setCancelled(false);
            sendPvpDebug(event, damager, "monitor-allow");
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

    private void sendPvpDebug(EntityDamageByEntityEvent event, Player damager, String stage) {
        PluginManager manager = PluginManager.getInstance();
        if (!manager.isPvpDebugEnabled()) {
            return;
        }

        String targetName = event.getEntity() instanceof Player ? ((Player) event.getEntity()).getName() : event.getEntity().getType().name();
        String targetMode = event.getEntity() instanceof Player ? ((Player) event.getEntity()).getGameMode().name() : "entity";
        World world = event.getEntity().getWorld();
        damager.sendMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&',
                "&c[PVPDEBUG] &f" + stage
                + " &7target=&f" + targetName
                + " &7combat=&f" + manager.isCombatPvpActive()
                + " &7world=&f" + world.getName()
                + " &7worldPvp=&f" + world.getPVP()
                + " &7damagerMode=&f" + damager.getGameMode().name()
                + " &7targetMode=&f" + targetMode
                + " &7cancelled=&f" + event.isCancelled()
                + " &7damage=&f" + event.getDamage()));
    }

    private boolean isCommandBlockItem(Material material) {
        return material == Material.COMMAND_BLOCK
                || material == Material.CHAIN_COMMAND_BLOCK
                || material == Material.REPEATING_COMMAND_BLOCK
                || material == Material.COMMAND_BLOCK_MINECART;
    }
}
