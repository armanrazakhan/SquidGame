package fun.arman.features.glassbridge;

import fun.arman.features.gameworld.GameWorldFeature;
import fun.arman.managers.PluginManager;
import fun.arman.utils.Utils;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public class GlassBridgeMode implements Listener {
    private static final int REGION_MIN_X = 70;
    private static final int REGION_MAX_X = 113;
    private static final int REGION_MIN_Y = -7;
    private static final int REGION_MAX_Y = 47;
    private static final int REGION_MIN_Z = 58;
    private static final int REGION_MAX_Z = 128;
    private static final int FINISH_MIN_Z = 124;
    private static final int FALL_MAX_Y = 28;
    private static final int ROW_DEPTH = 2;
    private static final int ROWS = ((REGION_MAX_Z - REGION_MIN_Z) / ROW_DEPTH) + 1;

    private static final String[] START_LINES = {
        "&c[SYSTEM] &fChoose carefully between the two glass blocks each step. Only one is safe.",
        "&c[SYSTEM] &fStep on the wrong glass and you will fall and be eliminated.",
        "&c[SYSTEM] &fGood luck, fellows!"
    };

    private final JavaPlugin plugin;
    private final Set<UUID> participants = new HashSet<UUID>();
    private final Set<UUID> eliminatedPlayers = new HashSet<UUID>();
    private final Set<UUID> completedPlayers = new HashSet<UUID>();
    private final Map<UUID, Location> disconnectedAlivePlayers = new HashMap<UUID, Location>();
    private final Map<Integer, Boolean> safeRightByRow = new HashMap<Integer, Boolean>();
    private final Map<Location, BlockData> brokenGlassBlocks = new HashMap<Location, BlockData>();
    private BukkitTask announceTask;
    private boolean active;
    private boolean finalSafe;

    public GlassBridgeMode(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start(Set<UUID> playerIds) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            Bukkit.broadcastMessage(Utils.colorize("&cSquidGame world is not loaded."));
            return;
        }

        stop();
        active = true;
        finalSafe = false;
        participants.addAll(playerIds);
        generateSafePath();

        Location start = GameWorldFeature.getGlassBridgeSpawn(world);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!participants.contains(player.getUniqueId())) {
                continue;
            }

            player.setGameMode(GameMode.ADVENTURE);
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 20 * 300, 0, false, false, true));
            player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 20 * 300, 1, false, false, true));
            player.teleport(start);
            Utils.sendTitle(player, "&b&lGlass Bridge", "&fChoose the safe glass.", 10, 50, 10);
        }

        announceStartLine(0);
    }

    public void stop() {
        if (announceTask != null) {
            announceTask.cancel();
            announceTask = null;
        }

        restoreBrokenGlass();
        clearBridgeEffects();
        active = false;
        finalSafe = false;
        participants.clear();
        eliminatedPlayers.clear();
        completedPlayers.clear();
        disconnectedAlivePlayers.clear();
        safeRightByRow.clear();
    }

    public boolean handleJoin(Player player) {
        if (!active || !participants.contains(player.getUniqueId())) {
            return false;
        }

        if (eliminatedPlayers.contains(player.getUniqueId())) {
            makeSpectator(player, "You rejoined after being eliminated.");
            return true;
        }

        if (completedPlayers.contains(player.getUniqueId())) {
            player.setGameMode(GameMode.ADVENTURE);
            teleportToRestRoom(player);
            return true;
        }

        player.setGameMode(GameMode.ADVENTURE);
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 20 * 300, 0, false, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 20 * 300, 1, false, false, true));
        Location previousLocation = disconnectedAlivePlayers.remove(player.getUniqueId());
        if (previousLocation != null && GameWorldFeature.isGlassBridge(previousLocation)) {
            player.teleport(previousLocation);
        } else {
            World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
            if (world != null) {
                player.teleport(GameWorldFeature.getGlassBridgeSpawn(world));
            }
        }

        return true;
    }

    public void handleQuit(Player player) {
        if (!active || !isAliveParticipant(player)) {
            return;
        }

        disconnectedAlivePlayers.put(player.getUniqueId(), player.getLocation().clone());
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!active || !changedBlock(event.getFrom(), event.getTo())) {
            return;
        }

        Player player = event.getPlayer();
        if (!isAliveParticipant(player) || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        Location location = player.getLocation();
        updateFinalSafeRule();
        if (finalSafe && isFallRegion(location)) {
            completeAndSendToRestRoom(player);
            completeRemainingFinalSafePlayersToRestRoom();
            return;
        }

        if (isFinishRegion(location)) {
            complete(player);
            return;
        }

        if (isFallRegion(location)) {
            eliminate(player, "You fell from the bridge.");
            return;
        }

        if (!GameWorldFeature.isGlassBridge(location)) {
            return;
        }

        if (finalSafe) {
            return;
        }

        Block glassBlock = getSteppedGlassBlock(location);
        if (glassBlock == null) {
            return;
        }

        int row = getRow(glassBlock.getZ());
        if (row < 0 || row >= ROWS) {
            return;
        }

        boolean steppedRight = isRightSide(glassBlock.getX());
        boolean safeRight = safeRightByRow.containsKey(Integer.valueOf(row)) && safeRightByRow.get(Integer.valueOf(row)).booleanValue();
        if (steppedRight == safeRight) {
            return;
        }

        breakGlassStep(glassBlock);
        eliminatedPlayers.add(player.getUniqueId());
        updateFinalSafeRule();
        playEliminationEffect(player.getLocation());
        player.setVelocity(new Vector(0.0D, -0.8D, 0.0D));
        player.playSound(player.getLocation(), Sound.BLOCK_GLASS_BREAK, 1.0F, 0.65F);

        Bukkit.getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                if (player.isOnline()) {
                    makeSpectator(player, "You stepped on the wrong glass.");
                }

                if (finalSafe && getAliveCount() <= 1) {
                    completeRemainingFinalSafePlayersToRestRoom();
                }

                checkFinished();
            }
        }, 12L);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!active || !(event.getEntity() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getEntity();
        if (!isAliveParticipant(player)) {
            return;
        }

        updateFinalSafeRule();
        if (finalSafe && event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            event.setCancelled(true);
            completeAndSendToRestRoom(player);
            completeRemainingFinalSafePlayersToRestRoom();
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.setDeathMessage(null);
        Player player = event.getEntity();
        if (!active || !isAliveParticipant(player)) {
            return;
        }

        playEliminationEffect(player.getLocation());
        eliminatedPlayers.add(player.getUniqueId());
        updateFinalSafeRule();
        checkFinished();
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (!active || !eliminatedPlayers.contains(event.getPlayer().getUniqueId())) {
            return;
        }

        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            return;
        }

        event.setRespawnLocation(GameWorldFeature.getRestRoomSpawn(world));
        Bukkit.getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                Player player = event.getPlayer();
                if (player.isOnline()) {
                    makeSpectator(player, "You were eliminated.");
                }
            }
        }, 1L);
    }

    public boolean isActive() {
        return active;
    }

    public String getPhaseName() {
        if (!active) {
            return "Waiting";
        }

        return "Choose Glass";
    }

    public String getFormattedTimeLeft() {
        return "--";
    }

    public int getAlivePlayers() {
        return getAliveCount();
    }

    public String getPlayerStatus(Player player) {
        if (!active) {
            return "Waiting";
        }

        if (completedPlayers.contains(player.getUniqueId())) {
            return "Finished";
        }

        if (eliminatedPlayers.contains(player.getUniqueId()) || player.getGameMode() == GameMode.SPECTATOR) {
            return "Eliminated";
        }

        if (participants.contains(player.getUniqueId())) {
            return "Alive";
        }

        return "Waiting";
    }

    private void generateSafePath() {
        safeRightByRow.clear();
        for (int row = 0; row < ROWS; row++) {
            safeRightByRow.put(Integer.valueOf(row), Boolean.valueOf(ThreadLocalRandom.current().nextBoolean()));
        }
    }

    private void announceStartLine(final int index) {
        if (!active || index >= START_LINES.length) {
            return;
        }

        sendParticipantsMessage(START_LINES[index]);
        announceTask = Bukkit.getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                announceStartLine(index + 1);
            }
        }, 40L);
    }

    private void complete(Player player) {
        if (completedPlayers.contains(player.getUniqueId())) {
            return;
        }

        completedPlayers.add(player.getUniqueId());
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8F, 1.25F);
        Utils.sendTitle(player, "&a&lSAFE", "&fYou crossed the bridge.", 10, 50, 10);
        checkFinished();
    }

    private void completeAndSendToRestRoom(Player player) {
        complete(player);
        teleportToRestRoom(player);
    }

    private void completeRemainingFinalSafePlayersToRestRoom() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isAliveParticipant(player)) {
                completeAndSendToRestRoom(player);
            }
        }
    }

    private void eliminate(Player player, String reason) {
        if (eliminatedPlayers.contains(player.getUniqueId())) {
            return;
        }

        eliminatedPlayers.add(player.getUniqueId());
        playEliminationEffect(player.getLocation());
        makeSpectator(player, reason);
        updateFinalSafeRule();
        checkFinished();
    }

    private void checkFinished() {
        if (!active || completedPlayers.size() + eliminatedPlayers.size() < participants.size()) {
            return;
        }

        active = false;
        clearBridgeEffects();
        PluginManager.getInstance().handleGlassBridgeComplete(new HashSet<UUID>(completedPlayers), eliminatedPlayers.size());
        restoreBrokenGlass();
    }

    public void refreshFinalSafeRule() {
        if (active) {
            updateFinalSafeRule();
        }
    }

    private void updateFinalSafeRule() {
        int threshold = PluginManager.getInstance().getGlassBridgeFinalSafeSurvivors();
        if (!finalSafe && threshold > 0 && getAliveCount() <= threshold) {
            finalSafe = true;
        }
    }

    private int getAliveCount() {
        int alive = 0;
        for (UUID uuid : participants) {
            if (!eliminatedPlayers.contains(uuid) && !completedPlayers.contains(uuid)) {
                alive++;
            }
        }

        return alive;
    }

    private boolean isAliveParticipant(Player player) {
        return player != null
            && player.isOnline()
            && participants.contains(player.getUniqueId())
            && !eliminatedPlayers.contains(player.getUniqueId())
            && !completedPlayers.contains(player.getUniqueId());
    }

    private Block getSteppedGlassBlock(Location location) {
        Block below = location.clone().subtract(0.0D, 0.1D, 0.0D).getBlock();
        if (isGlassMaterial(below.getType())) {
            return below;
        }

        Block underFeet = location.clone().subtract(0.0D, 1.0D, 0.0D).getBlock();
        if (isGlassMaterial(underFeet.getType())) {
            return underFeet;
        }

        return null;
    }

    private void breakGlassStep(Block start) {
        World world = start.getWorld();
        int baseX = start.getX();
        int baseY = start.getY();
        int baseZ = start.getZ();
        for (int x = baseX - 1; x <= baseX + 1; x++) {
            for (int z = baseZ - 1; z <= baseZ + 1; z++) {
                for (int y = baseY - 1; y <= baseY + 1; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (isGlassMaterial(block.getType())) {
                        Location location = block.getLocation();
                        if (!brokenGlassBlocks.containsKey(location)) {
                            brokenGlassBlocks.put(location, block.getBlockData());
                        }

                        block.setType(Material.AIR, false);
                    }
                }
            }
        }
    }

    private void restoreBrokenGlass() {
        for (Map.Entry<Location, BlockData> entry : brokenGlassBlocks.entrySet()) {
            entry.getKey().getBlock().setBlockData(entry.getValue(), false);
        }

        brokenGlassBlocks.clear();
    }

    private boolean isGlassMaterial(Material material) {
        return material.name().endsWith("GLASS") || material.name().endsWith("STAINED_GLASS");
    }

    private int getRow(int z) {
        return (z - REGION_MIN_Z) / ROW_DEPTH;
    }

    private boolean isRightSide(int x) {
        int middle = (REGION_MIN_X + REGION_MAX_X) / 2;
        return x > middle;
    }

    private boolean isFinishRegion(Location location) {
        return isInGlassBridgeBox(location)
            && location.getBlockY() > FALL_MAX_Y
            && location.getBlockZ() >= FINISH_MIN_Z;
    }

    private boolean isFallRegion(Location location) {
        return isInGlassBridgeBox(location) && location.getBlockY() <= FALL_MAX_Y;
    }

    private boolean isInGlassBridgeBox(Location location) {
        return location != null
            && GameWorldFeature.isGameWorld(location.getWorld())
            && between(location.getBlockX(), REGION_MIN_X, REGION_MAX_X)
            && between(location.getBlockY(), REGION_MIN_Y, REGION_MAX_Y)
            && between(location.getBlockZ(), REGION_MIN_Z, REGION_MAX_Z);
    }

    private boolean between(int value, int min, int max) {
        return value >= Math.min(min, max) && value <= Math.max(min, max);
    }

    private boolean changedBlock(Location from, Location to) {
        return to != null
            && (from.getBlockX() != to.getBlockX()
            || from.getBlockY() != to.getBlockY()
            || from.getBlockZ() != to.getBlockZ());
    }

    private void makeSpectator(Player player, String reason) {
        clearAndSendToRestRoomSpectator(player);
        Utils.sendTitle(player, "&c&lELIMINATED", "&f" + reason, 10, 50, 10);
    }

    private void clearAndSendToRestRoomSpectator(Player player) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        clearBridgeEffects(player);
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        if (world != null) {
            player.teleport(GameWorldFeature.getRestRoomSpawn(world));
        }
        player.setGameMode(GameMode.SPECTATOR);
    }

    private void teleportToRestRoom(Player player) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        clearBridgeEffects(player);
        if (world != null) {
            player.teleport(GameWorldFeature.getRestRoomSpawn(world));
        }
    }

    private void clearBridgeEffects() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (participants.contains(player.getUniqueId())) {
                clearBridgeEffects(player);
            }
        }
    }

    private void clearBridgeEffects(Player player) {
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);
    }

    private void sendParticipantsMessage(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (participants.contains(player.getUniqueId())) {
                player.sendMessage(Utils.colorize(message));
            }
        }
    }

    private void playEliminationEffect(Location location) {
        World world = location.getWorld();
        if (world == null) {
            return;
        }

        world.strikeLightningEffect(location);
        world.playSound(location, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0F, 1.0F);
        world.spawnParticle(Particle.CLOUD, location, 35, 0.45D, 0.45D, 0.45D, 0.02D);
    }
}
