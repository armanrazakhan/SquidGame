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
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

public class RedLightGreenLightMode implements Listener {
    private static final int START_X = 59;
    private static final int START_Y = 92;
    private static final int START_Z = 18;
    private static final int COUNTDOWN_SECONDS = 10;
    private static final int GAME_SECONDS = 150;
    private static final int DOLL_MIN_X = 164;
    private static final int DOLL_MAX_X = 167;
    private static final int DOLL_Y = 103;
    private static final int DOLL_MIN_Z = 19;
    private static final int DOLL_MAX_Z = 23;
    private static final String DOLL_GREEN_STRUCTURE = "minecraft:doll_head_1";
    private static final String DOLL_RED_STRUCTURE = "minecraft:doll_head_2";
    private static final int BLACKBOARD_Z = -25;
    private static final int BLACKBOARD_MIN_Y = 89;
    private static final int BLACKBOARD_MAX_Y = 93;
    private static final Material BLACKBOARD_BACKGROUND = Material.BLACK_CONCRETE;
    private static final Material BLACKBOARD_SEGMENT = Material.WHITE_CONCRETE;
    private static final String ALLOW_CAMERA_MOVE_PATH = "red-light-green-light.allow-camera-move";
    private static final String RED_LIGHT_GRACE_ENABLED_PATH = "red-light-green-light.red-light-grace-enabled";
    private static final String RED_LIGHT_GRACE_SECONDS_PATH = "red-light-green-light.red-light-grace-seconds";

    private final JavaPlugin plugin;
    private final Map<Location, BlockData> barrierBlocks = new HashMap<Location, BlockData>();
    private final Map<UUID, Location> frozenPlayers = new HashMap<UUID, Location>();
    private final Map<UUID, Location> redLightGraceLocations = new HashMap<UUID, Location>();
    private final Map<UUID, Location> disconnectedAlivePlayers = new HashMap<UUID, Location>();
    private final Set<UUID> participants = new HashSet<UUID>();
    private final Set<UUID> finishedPlayers = new HashSet<UUID>();
    private final Set<UUID> eliminatedPlayers = new HashSet<UUID>();
    private BukkitTask countdownTask;
    private BukkitTask gameTask;
    private boolean active;
    private boolean redLight;
    private boolean redLightGraceActive;
    private int secondsLeft;
    private int phaseSecondsLeft;
    private String currentDollStructure;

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
        currentDollStructure = null;
        participants.clear();
        finishedPlayers.clear();
        eliminatedPlayers.clear();
        disconnectedAlivePlayers.clear();
        frozenPlayers.clear();
        redLightGraceLocations.clear();
        redLightGraceActive = false;

        buildBarrier(world);
        updateDollHead(world);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (playerIds != null && !playerIds.contains(player.getUniqueId())) {
                continue;
            }

            participants.add(player.getUniqueId());
            player.setGameMode(GameMode.ADVENTURE);
            updateLightIndicator(player);
            if (teleportToRedLightGreenLight) {
                player.teleport(getStartLocation(world));
                player.sendMessage(Utils.colorize("&c[SYSTEM] &fPlayers must move forward only when \"&eGreen Light&f\" is called and stop completely when \"&cRed Light&f\" is announced."));
            } else {
                player.teleport(GameWorldFeature.getRestRoomSpawn(world));
            }
            Utils.sendTitle(player, "&d&lRed Light Green Light", "&fStarting soon...", 5, 30, 5);
        }

        updateBlackboardAliveCounter(world);
        startCountdown(!teleportToRedLightGreenLight);
    }

    public void stop() {
        cancelTasks();
        removeBarrier();
        active = false;
        redLight = false;
        currentDollStructure = null;
        participants.clear();
        finishedPlayers.clear();
        eliminatedPlayers.clear();
        disconnectedAlivePlayers.clear();
        frozenPlayers.clear();
        redLightGraceLocations.clear();
        redLightGraceActive = false;
        clearLightIndicators();
    }

    public boolean handleJoin(Player player) {
        if (!active) {
            return false;
        }

        UUID uuid = player.getUniqueId();
        if (eliminatedPlayers.contains(uuid)) {
            eliminatedPlayers.add(player.getUniqueId());
            makeSpectator(player, "You rejoined after being eliminated.");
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

        if (redLight && changedPosition(event.getFrom(), event.getTo()) && !redLightGraceActive) {
            eliminate(player);
            return;
        }

        if (redLight && !allowsCameraMove() && changedCamera(event.getFrom(), event.getTo())) {
            event.setTo(event.getFrom());
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (!active || !participants.contains(event.getPlayer().getUniqueId()) || !isLightIndicator(event.getItemDrop().getItemStack())) {
            return;
        }

        event.setCancelled(true);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!active || !(event.getWhoClicked() instanceof Player) || !participants.contains(event.getWhoClicked().getUniqueId())) {
            return;
        }

        if (event.getHotbarButton() == 0 || isLightIndicator(event.getCurrentItem())) {
            event.setCancelled(true);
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

        event.setRespawnLocation(GameWorldFeature.getRestRoomSpawn(world));
        Bukkit.getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                Player player = event.getPlayer();
                if (player.isOnline()) {
                    clearAndSendToRestRoomSpectator(player);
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
                applyCatchUpBoosts();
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
            startRedLightGrace();
        } else {
            redLightGraceActive = false;
            redLightGraceLocations.clear();
            showAll("&a&lGREEN LIGHT", "&fRun!");
            playPhaseSound(Sound.BLOCK_NOTE_BLOCK_PLING, 0.8F, 1.8F);
        }

        updateDollHead(Bukkit.getWorld(GameWorldFeature.WORLD_NAME));
        updateLightIndicators();
    }

    private void syncPhase(Player player) {
        String title = redLight ? "&c&lRED LIGHT" : "&a&lGREEN LIGHT";
        String subtitle = redLight ? "&fDo not move!" : "&fRun!";
        Utils.sendTitle(player, title, subtitle, 5, 30, 5);
        Utils.sendActionBar(player, "&eTime: &f" + secondsLeft + "s");
        updateLightIndicator(player);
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
        if (active && getRemainingUnfinishedPlayers() == 1) {
            Player survivor = getLastUnfinishedPlayer();
            if (survivor != null) {
                finish(survivor);
                return;
            }
        }

        if (active && finishedPlayers.size() + eliminatedPlayers.size() >= participants.size()) {
            finishRound();
        }
    }

    private int getRemainingUnfinishedPlayers() {
        int remaining = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isAlive(player)) {
                remaining++;
            }
        }

        return remaining;
    }

    private Player getLastUnfinishedPlayer() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isAlive(player)) {
                return player;
            }
        }

        return null;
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
            clearLightIndicator(player);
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
                updateLightIndicator(player);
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

    private boolean changedCamera(Location from, Location to) {
        return to != null && (from.getYaw() != to.getYaw() || from.getPitch() != to.getPitch());
    }

    private boolean allowsCameraMove() {
        return plugin.getConfig().getBoolean(ALLOW_CAMERA_MOVE_PATH, true);
    }

    private boolean isRedLightGraceEnabled() {
        return plugin.getConfig().getBoolean(RED_LIGHT_GRACE_ENABLED_PATH, true);
    }

    private long getRedLightGraceTicks() {
        double seconds = plugin.getConfig().getDouble(RED_LIGHT_GRACE_SECONDS_PATH, 1.2D);
        return Math.max(1L, Math.round(seconds * 20.0D));
    }

    private void startRedLightGrace() {
        redLightGraceLocations.clear();
        if (!isRedLightGraceEnabled()) {
            redLightGraceActive = false;
            return;
        }

        redLightGraceActive = true;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isAlive(player)) {
                redLightGraceLocations.put(player.getUniqueId(), player.getLocation().clone());
                Utils.sendActionBar(player, "&cRed Light &7| &fStop now!");
            }
        }

        Bukkit.getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                finishRedLightGrace();
            }
        }, getRedLightGraceTicks());
    }

    private void finishRedLightGrace() {
        if (!active || !redLight || !redLightGraceActive) {
            return;
        }

        redLightGraceActive = false;
        for (Player player : Bukkit.getOnlinePlayers()) {
            Location start = redLightGraceLocations.get(player.getUniqueId());
            if (start != null && isAlive(player) && changedPosition(start, player.getLocation())) {
                eliminate(player);
            }
        }

        redLightGraceLocations.clear();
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
        updateBlackboardAliveCounter(Bukkit.getWorld(GameWorldFeature.WORLD_NAME));
        for (Player player : Bukkit.getOnlinePlayers()) {
            String phase = redLight ? "&cRED LIGHT" : "&aGREEN LIGHT";
            if (redLightGraceActive) {
                phase = "&cSTOP!";
            }
            Utils.sendActionBar(player, "&eTime: &f" + secondsLeft + "s &7| &fAlive: &a" + getAliveCount() + " &7| " + phase);
        }
    }

    private void applyCatchUpBoosts() {
        if (redLight) {
            return;
        }

        double averageX = 0.0D;
        int alive = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isAlive(player)) {
                averageX += player.getLocation().getX();
                alive++;
            }
        }

        if (alive <= 1) {
            return;
        }

        averageX /= alive;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isAlive(player) && player.getLocation().getX() + 8.0D < averageX) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 45, 0, false, false, true));
                Utils.sendActionBar(player, "&aCatch-up boost &7| &fKeep moving.");
            }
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
            return "Eliminated";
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

    private void updateDollHead(World world) {
        if (world == null) {
            return;
        }

        String structure = redLight ? DOLL_RED_STRUCTURE : DOLL_GREEN_STRUCTURE;
        if (structure.equals(currentDollStructure)) {
            return;
        }

        clearCuboid(world, DOLL_MIN_X, DOLL_Y, DOLL_MIN_Z, DOLL_MAX_X, DOLL_Y, DOLL_MAX_Z, Material.AIR);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "place template " + structure + " " + DOLL_MIN_X + " " + DOLL_Y + " " + DOLL_MIN_Z);
        currentDollStructure = structure;
    }

    private void updateBlackboardAliveCounter(World world) {
        if (world == null) {
            return;
        }

        int alive = Math.max(0, Math.min(99, getAliveCount()));
        String text = String.format("%02d", alive);
        drawSevenSegmentDigit(world, 41, 43, BLACKBOARD_MIN_Y, BLACKBOARD_MAX_Y, BLACKBOARD_Z, text.charAt(0) - '0');
        drawSevenSegmentDigit(world, 36, 39, BLACKBOARD_MIN_Y, BLACKBOARD_MAX_Y, BLACKBOARD_Z, text.charAt(1) - '0');
    }

    private void drawSevenSegmentDigit(World world, int minX, int maxX, int minY, int maxY, int z, int digit) {
        clearCuboid(world, minX, minY, z, maxX, maxY, z, BLACKBOARD_BACKGROUND);
        boolean[] segments = getDigitSegments(digit);
        int midY = (minY + maxY) / 2;

        drawSegment(world, minX, maxX, maxY, maxY, z, segments[0]);
        drawSegment(world, maxX, maxX, midY, maxY, z, segments[1]);
        drawSegment(world, maxX, maxX, minY, midY, z, segments[2]);
        drawSegment(world, minX, maxX, minY, minY, z, segments[3]);
        drawSegment(world, minX, minX, minY, midY, z, segments[4]);
        drawSegment(world, minX, minX, midY, maxY, z, segments[5]);
        drawSegment(world, minX, maxX, midY, midY, z, segments[6]);
    }

    private boolean[] getDigitSegments(int digit) {
        switch (digit) {
            case 0:
                return new boolean[] {true, true, true, true, true, true, false};
            case 1:
                return new boolean[] {false, true, true, false, false, false, false};
            case 2:
                return new boolean[] {true, true, false, true, true, false, true};
            case 3:
                return new boolean[] {true, true, true, true, false, false, true};
            case 4:
                return new boolean[] {false, true, true, false, false, true, true};
            case 5:
                return new boolean[] {true, false, true, true, false, true, true};
            case 6:
                return new boolean[] {true, false, true, true, true, true, true};
            case 7:
                return new boolean[] {true, true, true, false, false, false, false};
            case 8:
                return new boolean[] {true, true, true, true, true, true, true};
            case 9:
                return new boolean[] {true, true, true, true, false, true, true};
            default:
                return new boolean[] {false, false, false, false, false, false, false};
        }
    }

    private void drawSegment(World world, int minX, int maxX, int minY, int maxY, int z, boolean enabled) {
        if (!enabled) {
            return;
        }

        clearCuboid(world, minX, minY, z, maxX, maxY, z, BLACKBOARD_SEGMENT);
    }

    private void clearCuboid(World world, int x1, int y1, int z1, int x2, int y2, int z2, Material material) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    world.getBlockAt(x, y, z).setType(material, false);
                }
            }
        }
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
        clearAndSendToRestRoomSpectator(player);
        Utils.sendTitle(player, "&c&lELIMINATED", "&f" + reason, 10, 50, 10);
        Utils.sendActionBar(player, "&cEliminated");
    }

    private void clearAndSendToRestRoomSpectator(Player player) {
        clearLightIndicator(player);
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        teleportToRestRoom(player);
        player.setGameMode(GameMode.SPECTATOR);
    }

    private void updateLightIndicators() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (participants.contains(player.getUniqueId()) && !eliminatedPlayers.contains(player.getUniqueId())) {
                updateLightIndicator(player);
            }
        }
    }

    private void updateLightIndicator(Player player) {
        if (player == null || !player.isOnline() || !participants.contains(player.getUniqueId())) {
            return;
        }

        player.getInventory().setItem(0, new org.bukkit.inventory.ItemStack(redLight ? Material.RED_WOOL : Material.GREEN_WOOL, 1));
    }

    private void clearLightIndicators() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            clearLightIndicator(player);
        }
    }

    private void clearLightIndicator(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }

        if (isLightIndicator(player.getInventory().getItem(0))) {
            player.getInventory().setItem(0, null);
        }
    }

    private boolean isLightIndicator(org.bukkit.inventory.ItemStack item) {
        return item != null && (item.getType() == Material.RED_WOOL || item.getType() == Material.GREEN_WOOL);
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
