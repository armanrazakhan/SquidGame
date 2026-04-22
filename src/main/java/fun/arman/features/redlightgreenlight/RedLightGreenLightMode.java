package fun.arman.features.redlightgreenlight;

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
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public class RedLightGreenLightMode implements Listener {
    private static final int START_X = 59;
    private static final int START_Y = 92;
    private static final int START_Z = 18;
    private static final int COUNTDOWN_SECONDS = 10;
    private static final int GAME_SECONDS = 150;

    private final JavaPlugin plugin;
    private final Map<Location, BlockData> barrierBlocks = new HashMap<Location, BlockData>();
    private final Map<UUID, Location> frozenPlayers = new HashMap<UUID, Location>();
    private final Map<UUID, Location> disconnectedAlivePlayers = new HashMap<UUID, Location>();
    private final Set<UUID> participants = new HashSet<UUID>();
    private final Set<UUID> finishedPlayers = new HashSet<UUID>();
    private final Set<UUID> eliminatedPlayers = new HashSet<UUID>();
    private BukkitTask countdownTask;
    private BukkitTask gameTask;
    private boolean active;
    private boolean redLight;
    private int secondsLeft;
    private int phaseSecondsLeft;

    public RedLightGreenLightMode(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        start(false);
    }

    public void startAtRedLightGreenLight(Set<UUID> playerIds) {
        start(true, playerIds);
    }

    private void start(boolean teleportToRedLightGreenLight) {
        start(teleportToRedLightGreenLight, null);
    }

    private void start(boolean teleportToRedLightGreenLight, Set<UUID> playerIds) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            Bukkit.broadcastMessage(Utils.colorize("&cSquidGame world is not loaded."));
            return;
        }

        stop();
        active = true;
        redLight = false;
        participants.clear();
        finishedPlayers.clear();
        eliminatedPlayers.clear();
        disconnectedAlivePlayers.clear();
        frozenPlayers.clear();

        buildBarrier(world);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (playerIds != null && !playerIds.contains(player.getUniqueId())) {
                continue;
            }

            participants.add(player.getUniqueId());
            player.setGameMode(GameMode.ADVENTURE);
            if (teleportToRedLightGreenLight) {
                player.teleport(getStartLocation(world));
                player.sendMessage(Utils.colorize("&c[SYSTEM] &fPlayers must move forward only when \"&eGreen Light&f\" is called and stop completely when \"&cRed Light&f\" is announced."));
            } else {
                player.teleport(GameWorldFeature.getRestRoomSpawn(world));
            }
            Utils.sendTitle(player, "&d&lRed Light Green Light", "&fStarting soon...", 5, 30, 5);
        }

        startCountdown(!teleportToRedLightGreenLight);
    }

    public void stop() {
        cancelTasks();
        removeBarrier();
        active = false;
        redLight = false;
        participants.clear();
        finishedPlayers.clear();
        eliminatedPlayers.clear();
        disconnectedAlivePlayers.clear();
        frozenPlayers.clear();
    }

    public boolean handleJoin(Player player) {
        if (!active) {
            return false;
        }

        UUID uuid = player.getUniqueId();
        if (eliminatedPlayers.contains(uuid)) {
            eliminatedPlayers.add(player.getUniqueId());
            makeSpectator(player, "You rejoined as spectator.");
            return true;
        }

        Location previousLocation = disconnectedAlivePlayers.remove(uuid);
        if (previousLocation != null) {
            player.setGameMode(GameMode.ADVENTURE);
            player.teleport(getSafeRejoinLocation(previousLocation));
            syncPhase(player);
            return true;
        }

        return false;
    }

    public void handleQuit(Player player) {
        if (!active || finishedPlayers.contains(player.getUniqueId()) || eliminatedPlayers.contains(player.getUniqueId())) {
            return;
        }

        disconnectedAlivePlayers.put(player.getUniqueId(), player.getLocation().clone());
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!active || !GameWorldFeature.isGameWorld(event.getPlayer().getWorld())) {
            return;
        }

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (!participants.contains(uuid)) {
            return;
        }

        if (finishedPlayers.contains(uuid)) {
            Location frozen = frozenPlayers.get(uuid);
            if (frozen != null && changedPosition(event.getFrom(), event.getTo())) {
                event.setTo(new Location(frozen.getWorld(), frozen.getX(), frozen.getY(), frozen.getZ(), event.getTo().getYaw(), event.getTo().getPitch()));
            }
            return;
        }

        if (eliminatedPlayers.contains(uuid) || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        if (isInFinishZone(player.getLocation())) {
            finish(player);
            return;
        }

        if (GameWorldFeature.isRestRoom(player.getLocation())) {
            return;
        }

        if (redLight && changedPosition(event.getFrom(), event.getTo())) {
            eliminate(player);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!active || !eliminatedPlayers.contains(player.getUniqueId()) || player.getGameMode() != GameMode.SPECTATOR) {
            return;
        }

        spectateNext(player);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.setDeathMessage(null);
        Player player = event.getEntity();
        if (!active || !GameWorldFeature.isGameWorld(player.getWorld())) {
            return;
        }

        eliminatedPlayers.add(player.getUniqueId());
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

        event.setRespawnLocation(GameWorldFeature.getGameSpawn(world));
        Bukkit.getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                Player player = event.getPlayer();
                if (player.isOnline()) {
                    clearAndSendToSpawn(player);
                }
            }
        }, 1L);
    }

    private void startCountdown(final boolean teleportToStartAfterCountdown) {
        secondsLeft = COUNTDOWN_SECONDS;
        countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    countdownTask.cancel();
                    countdownTask = null;
                    if (teleportToStartAfterCountdown) {
                        teleportPlayersToStart();
                    }
                    removeBarrier();
                    startGameTimer();
                    return;
                }

                showAll("&e&l" + secondsLeft, "&fGet ready!");
                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void startGameTimer() {
        secondsLeft = GAME_SECONDS;
        phaseSecondsLeft = 0;
        pickNextLight();

        gameTask = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    gameTask.cancel();
                    gameTask = null;
                    finishRound();
                    return;
                }

                if (phaseSecondsLeft <= 0) {
                    pickNextLight();
                }

                playAmbientSound();
                if (!redLight && phaseSecondsLeft <= 3) {
                    playGreenToRedTick();
                }

                showTimer();
                secondsLeft--;
                phaseSecondsLeft--;
            }
        }, 20L, 20L);
    }

    private void pickNextLight() {
        redLight = ThreadLocalRandom.current().nextBoolean();
        phaseSecondsLeft = ThreadLocalRandom.current().nextInt(3, 7);

        if (redLight) {
            showAll("&c&lRED LIGHT", "&fDo not move!");
            playPhaseSound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.75F, 0.45F);
        } else {
            showAll("&a&lGREEN LIGHT", "&fRun!");
            playPhaseSound(Sound.BLOCK_NOTE_BLOCK_PLING, 0.8F, 1.8F);
        }
    }

    private void syncPhase(Player player) {
        String title = redLight ? "&c&lRED LIGHT" : "&a&lGREEN LIGHT";
        String subtitle = redLight ? "&fDo not move!" : "&fRun!";
        Utils.sendTitle(player, title, subtitle, 5, 30, 5);
        Utils.sendActionBar(player, "&eTime: &f" + secondsLeft + "s");
    }

    private void finish(Player player) {
        UUID uuid = player.getUniqueId();
        finishedPlayers.add(uuid);
        frozenPlayers.put(uuid, player.getLocation().clone());
        Utils.sendTitle(player, "&a&lCONGRATS", "&fYou have finished the line!", 10, 60, 10);
        checkRoundComplete();
    }

    private void eliminate(Player player) {
        UUID uuid = player.getUniqueId();
        eliminatedPlayers.add(uuid);
        playEliminationEffect(player.getLocation());
        makeSpectator(player, "You moved on red light.");
        checkRoundComplete();
    }

    private void checkRoundComplete() {
        if (active && finishedPlayers.size() + eliminatedPlayers.size() >= participants.size()) {
            finishRound();
        }
    }

    private void finishRound() {
        if (!active) {
            return;
        }

        active = false;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (participants.contains(player.getUniqueId()) && !finishedPlayers.contains(player.getUniqueId()) && !eliminatedPlayers.contains(player.getUniqueId())) {
                eliminate(player);
            }
        }

        final int succeeded = finishedPlayers.size();
        final int eliminated = eliminatedPlayers.size();
        Bukkit.getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                teleportSurvivorsToRestRoom();
                PluginManager.getInstance().handleRedLightGreenLightComplete(succeeded, eliminated);
                stop();
            }
        }, 40L);
    }

    private void teleportSurvivorsToRestRoom() {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            return;
        }

        Location restRoom = GameWorldFeature.getRestRoomSpawn(world);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!finishedPlayers.contains(player.getUniqueId())) {
                continue;
            }

            player.setGameMode(GameMode.ADVENTURE);
            player.teleport(restRoom);
        }
    }

    private void teleportToSpawn(Player player) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world != null) {
            player.teleport(GameWorldFeature.getGameSpawn(world));
        }
    }

    private void teleportToRestRoom(Player player) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world != null) {
            player.teleport(GameWorldFeature.getRestRoomSpawn(world));
        }
    }

    private void teleportPlayersToStart() {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            return;
        }

        Location start = getStartLocation(world);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (participants.contains(player.getUniqueId()) && !eliminatedPlayers.contains(player.getUniqueId()) && player.getGameMode() != GameMode.SPECTATOR) {
                player.teleport(start);
            }
        }
    }

    private void buildBarrier(World world) {
        barrierBlocks.clear();
        for (int y = 92; y <= 113; y++) {
            for (int z = 5; z <= 37; z++) {
                Block block = world.getBlockAt(64, y, z);
                Location location = block.getLocation();
                barrierBlocks.put(location, block.getBlockData());
                block.setType(Material.BARRIER, false);
            }
        }
    }

    private void removeBarrier() {
        for (Map.Entry<Location, BlockData> entry : barrierBlocks.entrySet()) {
            entry.getKey().getBlock().setBlockData(entry.getValue(), false);
        }

        barrierBlocks.clear();
    }

    private void cancelTasks() {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }

        if (gameTask != null) {
            gameTask.cancel();
            gameTask = null;
        }
    }

    private boolean changedPosition(Location from, Location to) {
        if (to == null) {
            return false;
        }

        return from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ();
    }

    private boolean isInFinishZone(Location location) {
        return isBetween(location.getBlockX(), 162, 170)
            && isBetween(location.getBlockY(), 90, 95)
            && isBetween(location.getBlockZ(), 5, 37);
    }

    private boolean isBetween(int value, int first, int second) {
        return value >= Math.min(first, second) && value <= Math.max(first, second);
    }

    private Location getStartLocation(World world) {
        return new Location(world, START_X + 0.5D, START_Y, START_Z + 0.5D, 0.0F, 0.0F);
    }

    private Location getSafeRejoinLocation(Location previousLocation) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            return previousLocation;
        }

        if (!GameWorldFeature.isGameWorld(previousLocation.getWorld())) {
            return getStartLocation(world);
        }

        return previousLocation;
    }

    private void showAll(String title, String subtitle) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Utils.sendTitle(player, title, subtitle, 5, 25, 5);
        }
    }

    private void playPhaseSound(Sound sound, float volume, float pitch) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (shouldHearPhaseSound(player)) {
                player.playSound(player.getLocation(), sound, volume, pitch);
            }
        }
    }

    private void playGreenToRedTick() {
        playPhaseSound(Sound.BLOCK_NOTE_BLOCK_HAT, 0.45F, 1.2F);
    }

    private void playAmbientSound() {
        if (redLight) {
            playPhaseSound(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.25F, 0.55F);
        } else {
            playPhaseSound(Sound.BLOCK_NOTE_BLOCK_CHIME, 0.18F, 1.6F);
        }
    }

    private boolean shouldHearPhaseSound(Player player) {
        return player != null
            && player.isOnline()
            && GameWorldFeature.isGameWorld(player.getWorld())
            && !GameWorldFeature.isRestRoom(player.getLocation());
    }

    private void showTimer() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            String phase = redLight ? "&cRED LIGHT" : "&aGREEN LIGHT";
            Utils.sendActionBar(player, "&eTime: &f" + secondsLeft + "s &7| &fAlive: &a" + getAliveCount() + " &7| " + phase);
        }
    }

    public boolean spectate(Player spectator, Player target) {
        if (!active || !eliminatedPlayers.contains(spectator.getUniqueId()) || !isAlive(target)) {
            return false;
        }

        spectator.teleport(target.getLocation());
        Utils.sendActionBar(spectator, "&7Spectating &a" + target.getName());
        return true;
    }

    public boolean isActive() {
        return active;
    }

    public String getPhaseName() {
        if (!active) {
            return "Waiting";
        }

        return redLight ? "Red Light" : "Green Light";
    }

    public String getFormattedTimeLeft() {
        if (!active) {
            return "--";
        }

        return secondsLeft + "s";
    }

    public int getAlivePlayers() {
        return getAliveCount();
    }

    public String getPlayerStatus(Player player) {
        if (!active) {
            return "Waiting";
        }

        if (finishedPlayers.contains(player.getUniqueId())) {
            return "Finished";
        }

        if (eliminatedPlayers.contains(player.getUniqueId()) || player.getGameMode() == GameMode.SPECTATOR) {
            return "Spectator";
        }

        return "Alive";
    }

    private void spectateNext(Player spectator) {
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (isAlive(target)) {
                spectate(spectator, target);
                return;
            }
        }

        Utils.sendActionBar(spectator, "&cNo alive players to spectate.");
    }

    private boolean isAlive(Player player) {
        return active
            && player != null
            && player.isOnline()
            && participants.contains(player.getUniqueId())
            && GameWorldFeature.isGameWorld(player.getWorld())
            && !finishedPlayers.contains(player.getUniqueId())
            && !eliminatedPlayers.contains(player.getUniqueId())
            && player.getGameMode() != GameMode.SPECTATOR;
    }

    private int getAliveCount() {
        int alive = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isAlive(player)) {
                alive++;
            }
        }

        return alive;
    }

    private void makeSpectator(Player player, String reason) {
        clearAndSendToSpawn(player);
        Utils.sendTitle(player, "&c&lELIMINATED", "&f" + reason, 10, 50, 10);
        Utils.sendActionBar(player, "&cEliminated");
    }

    private void clearAndSendToSpawn(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        teleportToSpawn(player);
    }

    private void playEliminationEffect(Location location) {
        World world = location.getWorld();
        if (world == null) {
            return;
        }

        world.strikeLightningEffect(location);
        world.playSound(location, Sound.ENTITY_GENERIC_EXPLODE, 1.0F, 0.8F);
        world.playSound(location, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0F, 1.0F);
        world.spawnParticle(Particle.DUST, location.clone().add(0.0D, 1.0D, 0.0D), 80, 0.6D, 0.9D, 0.6D, new Particle.DustOptions(org.bukkit.Color.RED, 1.5F));
    }
}
