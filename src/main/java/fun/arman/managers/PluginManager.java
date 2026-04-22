package fun.arman.managers;

import fun.arman.features.gameworld.GameWorldFeature;
import fun.arman.features.glassbridge.GlassBridgeMode;
import fun.arman.features.playerid.PlayerIdFeature;
import fun.arman.features.redlightgreenlight.RedLightGreenLightMode;
import fun.arman.features.scoreboard.ScoreboardFeature;
import fun.arman.utils.Utils;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.HorseInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Particle;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public class PluginManager {
    private static final int START_COUNTDOWN_SECONDS = 15;
    private static final long REST_ROOM_DIALOGUE_DELAY_TICKS = 100L;
    private static final long GUARD_DIALOGUE_DELAY_TICKS = 40L;
    private static final long GUARD_DIALOGUE_LINE_DELAY_TICKS = 40L;
    private static final int RED_LIGHT_GREEN_LIGHT_WAIT_SECONDS = 30;
    private static final int NIGHT_PREPARE_SECONDS = 30;
    private static final int NIGHT_PVP_SECONDS = 60;
    private static final String VOTE_GUI_TITLE = "&dContinue Playing?";
    private static final String HONEYCOMB_PATTERN_TITLE = "&6Remember The Pattern";
    private static final String HONEYCOMB_GAME_TITLE = "&6Shape Cutting Honeycomb";
    private static final int VOTE_YES_SLOT = 3;
    private static final int VOTE_NO_SLOT = 5;
    private static final int HONEYCOMB_PREVIEW_SECONDS = 5;
    private static final int HONEYCOMB_GAME_SECONDS = 60;
    private static final int HONEYCOMB_START_COUNTDOWN_SECONDS = 10;
    private static final int HONEYCOMB_NEXT_COUNTDOWN_SECONDS = 20;
    private static final int MAX_HONEYCOMB_MISTAKES = 3;
    private static final int HONEYCOMB_PATTERN_SIZE = 6;
    private static final String GLASS_BRIDGE_FINAL_SAFE_SURVIVORS_PATH = "glass-bridge-final-safe-survivors";
    private static final String FINAL_FIGHT_REWARD_COMMANDS_PATH = "final-fight.reward-commands";
    private static final String FINAL_FIGHT_BUNGEE_SERVER_PATH = "final-fight.bungee-server";
    private static final String FINAL_FIGHT_TELEPORT_SPAWN_PATH = "final-fight.teleport-winner-to-spawn";
    private static final String SERVER_NAME_PATH = "server-name";
    private static final String SERVER_IP_PATH = "server-ip";
    private static final String FINAL_FIGHT_HORSE_NAME = "&cFinal Fight Horse";
    private static final int FINAL_FIGHT_START_COUNTDOWN_SECONDS = 11;
    private static final String[] REST_ROOM_GUARD_LINES = {
        "&c[SYSTEM] &fPlayers must compete in a series of games.",
        "&c[SYSTEM] &fThose who fail will be eliminated.",
        "&c[SYSTEM] &fThe total prize money increases with every elimination"
    };
    private static final String[] RED_LIGHT_GREEN_LIGHT_COMPLETE_LINES = {
        "&c[SYSTEM] &fCongratulations, survivors.",
        "&c[SYSTEM] &fYou have passed &cRed Light &aGreen Light&f.",
        "&c[SYSTEM] &fThere will be a vote to decide whether the games continue."
    };
    private static final String[] HONEYCOMB_START_LINES = {
        "&c[SYSTEM] &fWelcome to the next phase.",
        "&c[SYSTEM] &fYou must remember the pattern.",
        "&c[SYSTEM] &fThen you must recreate the same pattern.",
        "&c[SYSTEM] &fIf you fail more than 3 times, you will be eliminated.",
        "&c[SYSTEM] &fGOOD LUCK!"
    };
    private static final String[] HONEYCOMB_COMPLETE_LINES = {
        "&c[SYSTEM] &fCongratulations, survivors.",
        "&c[SYSTEM] &f{eliminated} players have been eliminated.",
        "&c[SYSTEM] &fBut you are built different.",
        "&c[SYSTEM] &fThere will be a vote for the next game.",
        "&c[SYSTEM] &fUse your precious vote for yourself and your family's future."
    };
    private static final String[] FINAL_FIGHT_INTRO_LINES = {
        "&c[SYSTEM] &fDear player, welcome to the final fight.",
        "&c[SYSTEM] &fHere you have to fight for your own.",
        "&c[SYSTEM] &fThis will be a final spear fight.",
        "&c[SYSTEM] &fHere you have to fight for yourself.",
        "&c[SYSTEM] &fThis will decide your future.",
        "&c[SYSTEM] &fPrepare yourself.",
        "&c[SYSTEM] &fDo you want to live as a billionaire or die like a coward?",
        "&c[SYSTEM] &fThe fight will begin in 5 seconds."
    };
    private static final String[] FINAL_FIGHT_WIN_LINES = {
        "&c[SYSTEM] &fCongratulations, {player}.",
        "&c[SYSTEM] &fYou have come too far.",
        "&c[SYSTEM] &fYou have won.",
        "&c[SYSTEM] &fAll 49 are eliminated.",
        "&c[SYSTEM] &fBut you are built different.",
        "&c[SYSTEM] &fYou are a true legend.",
        "&c[SYSTEM] &fGet your reward.",
        "&c[SYSTEM] &fYou are a true legend.",
        "&c[SYSTEM] &fThanks for playing.",
        "&c[SYSTEM] &fEnjoy your precious life."
    };
    private static final String[] FINAL_FIGHT_COMMENTARY_LINES = {
        "&c[SYSTEM] &fThe final clash has begun.",
        "&c[SYSTEM] &fEvery strike matters now.",
        "&c[SYSTEM] &fOnly one future can survive.",
        "&c[SYSTEM] &fThe horses thunder through the arena.",
        "&c[SYSTEM] &fHold your spear steady."
    };

    private static PluginManager instance;
    private GameWorldFeature gameWorldFeature;
    private PlayerIdFeature playerIdFeature;
    private RedLightGreenLightMode redLightGreenLightMode;
    private GlassBridgeMode glassBridgeMode;
    private ScoreboardFeature scoreboardFeature;
    private final Set<UUID> gamePlayers = new HashSet<UUID>();
    private final Map<UUID, Boolean> continueVotes = new HashMap<UUID, Boolean>();
    private final Set<UUID> nightEliminatedPlayers = new HashSet<UUID>();
    private final Map<UUID, Integer> honeycombMistakes = new HashMap<UUID, Integer>();
    private final Map<UUID, Set<Integer>> honeycombCorrectSlots = new HashMap<UUID, Set<Integer>>();
    private final Set<UUID> honeycombCompletedPlayers = new HashSet<UUID>();
    private final Set<UUID> honeycombEliminatedPlayers = new HashSet<UUID>();
    private final Set<Integer> currentHoneycombPatternSlots = new HashSet<Integer>();
    private BukkitTask startTask;
    private BukkitTask sleepTask;
    private BukkitTask finalFightTask;
    private BukkitTask finalFightCommentaryTask;
    private BukkitTask finalFightMusicTask;
    private BukkitTask droppedItemCleanupTask;
    private BukkitTask combatPvpTask;
    private boolean gameStarted;
    private boolean continueVoteActive;
    private boolean nightPvpActive;
    private boolean nightPreparing;
    private boolean honeycombActive;
    private boolean finalFightPreparing;
    private boolean finalFightPvpActive;
    private boolean pvpDebug;
    private int voteStage;
    private int finalFightCommentaryIndex;
    private String displayTimeLeft = "--";
    private final Map<UUID, Horse> finalFightHorses = new HashMap<UUID, Horse>();
    private final Set<UUID> finalFightPlayers = new HashSet<UUID>();
    private final Set<UUID> spawnCleanupAfterRespawn = new HashSet<UUID>();
    
    public static PluginManager getInstance() {
        if (instance == null) {
            instance = new PluginManager();
        }
        return instance;
    }
    
    public void initialize(JavaPlugin plugin) {
        shutdown();

        gameWorldFeature = new GameWorldFeature(plugin);
        gameWorldFeature.applyWorldRules();
        playerIdFeature = new PlayerIdFeature();
        redLightGreenLightMode = new RedLightGreenLightMode(plugin);
        glassBridgeMode = new GlassBridgeMode(plugin);
        scoreboardFeature = new ScoreboardFeature(plugin, playerIdFeature);
        scoreboardFeature.start();
        startDroppedItemCleanup();
    }

    public void shutdown() {
        cancelStartTask();
        cancelSleepTask();
        cancelDroppedItemCleanup();
        cancelCombatPvpTask();
        stopFinalFightTasks();
        removeFinalFightHorses();
        gameStarted = false;
        continueVoteActive = false;
        nightPvpActive = false;
        nightPreparing = false;
        honeycombActive = false;
        finalFightPreparing = false;
        finalFightPvpActive = false;
        pvpDebug = false;
        voteStage = 0;
        finalFightCommentaryIndex = 0;
        gamePlayers.clear();
        continueVotes.clear();
        finalFightPlayers.clear();
        spawnCleanupAfterRespawn.clear();
        nightEliminatedPlayers.clear();
        honeycombMistakes.clear();
        honeycombCorrectSlots.clear();
        honeycombCompletedPlayers.clear();
        honeycombEliminatedPlayers.clear();
        currentHoneycombPatternSlots.clear();
        setGameWorldPvp(false);

        if (scoreboardFeature != null) {
            scoreboardFeature.stop();
            scoreboardFeature = null;
        }

        if (playerIdFeature != null) {
            playerIdFeature.clear();
            playerIdFeature = null;
        }

        if (redLightGreenLightMode != null) {
            redLightGreenLightMode.stop();
            redLightGreenLightMode = null;
        }

        if (glassBridgeMode != null) {
            glassBridgeMode.stop();
            glassBridgeMode = null;
        }

        gameWorldFeature = null;
    }

    public void handleJoin(Player player) {
        if (playerIdFeature != null) {
            playerIdFeature.assign(player);
        }

        boolean handledByMode = redLightGreenLightMode != null && redLightGreenLightMode.handleJoin(player);
        if (!handledByMode && glassBridgeMode != null) {
            handledByMode = glassBridgeMode.handleJoin(player);
        }
        if (!handledByMode && gameStarted && gamePlayers.contains(player.getUniqueId()) && gameWorldFeature != null) {
            gameWorldFeature.teleportToRestRoom(player);
        } else if (!handledByMode && gameWorldFeature != null) {
            gameWorldFeature.teleportToSpawn(player);
        }

        if (scoreboardFeature != null) {
            scoreboardFeature.apply(player);
            scoreboardFeature.updateAll();
        }

        updateTabList();
        Bukkit.broadcastMessage(Utils.colorize("&d&lSquidGame &8>> &fPlayer &e" + player.getName() + " &fhas entered the arena."));
    }

    public void handleQuit(Player player) {
        if (playerIdFeature != null) {
            playerIdFeature.removeNameTag(player);
        }

        if (redLightGreenLightMode != null) {
            redLightGreenLightMode.handleQuit(player);
        }

        if (glassBridgeMode != null) {
            glassBridgeMode.handleQuit(player);
        }

        if (scoreboardFeature != null) {
            scoreboardFeature.clear(player);
            scoreboardFeature.updateAll();
        }

        if (gameWorldFeature == null) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                updateTabList();
            }
        }, 1L);
    }

    public void refreshScoreboard() {
        if (scoreboardFeature != null) {
            scoreboardFeature.updateAll();
        }
    }

    public void updateTabList() {
        String header = Utils.colorize(getConfigString(SERVER_NAME_PATH, "&c&lSquidGame"));
        String footer = Utils.colorize("&7IP: &f" + getConfigString(SERVER_IP_PATH, "devtest.arman"));
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setPlayerListName(Utils.colorize(getTabListName(player)));
            player.setPlayerListHeaderFooter(header, footer);
        }
    }

    private String getConfigString(String path, String fallback) {
        if (gameWorldFeature == null) {
            return fallback;
        }

        return gameWorldFeature.getPlugin().getConfig().getString(path, fallback);
    }

    private String getTabListName(Player player) {
        if (continueVoteActive) {
            Boolean vote = continueVotes.get(player.getUniqueId());
            if (vote == null) {
                return "&7[--] &f" + player.getName();
            }

            if (vote.booleanValue()) {
                return "&a[YES] &f" + player.getName();
            }

            return "&c[NO] &f" + player.getName();
        }

        String status = getDisplayStatus(player);
        if ("Spectator".equalsIgnoreCase(status) || "Eliminated".equalsIgnoreCase(status)) {
            return "&8[SPEC] &7" + player.getName();
        }

        if ("Finished".equalsIgnoreCase(status)) {
            return "&b[SAFE] &f" + player.getName();
        }

        if ("Final Safe".equalsIgnoreCase(status)) {
            return "&d[FINAL] &f" + player.getName();
        }

        if ("Alive".equalsIgnoreCase(status)) {
            return "&a[ALIVE] &f" + player.getName();
        }

        if ("Mounted".equalsIgnoreCase(status)) {
            return "&6[MOUNT] &f" + player.getName();
        }

        if ("Fighting".equalsIgnoreCase(status)) {
            return "&c[FIGHT] &f" + player.getName();
        }

        if (playerIdFeature != null) {
            return "&7[" + playerIdFeature.getFormattedId(player) + "] &f" + player.getName();
        }

        return "&f" + player.getName();
    }

    public String getDisplayModeName() {
        if (redLightGreenLightMode != null && redLightGreenLightMode.isActive()) {
            return "Red Light Green Light";
        }

        if (glassBridgeMode != null && glassBridgeMode.isActive()) {
            return "Glass Bridge";
        }

        if (finalFightPreparing || finalFightPvpActive) {
            return "Final Fight";
        }

        if (nightPreparing || nightPvpActive) {
            return "Night Fight";
        }

        if (honeycombActive || !honeycombCompletedPlayers.isEmpty() || !honeycombEliminatedPlayers.isEmpty()) {
            return "Shape Honeycomb";
        }

        if (continueVoteActive) {
            return "Vote";
        }

        if (gameStarted) {
            return "SquidGame";
        }

        return "Waiting";
    }

    public String getDisplayPhaseName() {
        if (redLightGreenLightMode != null && redLightGreenLightMode.isActive()) {
            return redLightGreenLightMode.getPhaseName();
        }

        if (glassBridgeMode != null && glassBridgeMode.isActive()) {
            return glassBridgeMode.getPhaseName();
        }

        if (finalFightPreparing) {
            return "Preparing";
        }

        if (finalFightPvpActive) {
            return "Spear Fight";
        }

        if (nightPreparing) {
            return "Preparing";
        }

        if (nightPvpActive) {
            return "PVP";
        }

        if (honeycombActive) {
            return "Pattern";
        }

        if (continueVoteActive) {
            return "Voting";
        }

        if (gameStarted) {
            return "Preparing";
        }

        return "Waiting";
    }

    public String getDisplayTimeLeft() {
        if (redLightGreenLightMode != null && redLightGreenLightMode.isActive()) {
            return redLightGreenLightMode.getFormattedTimeLeft();
        }

        if (glassBridgeMode != null && glassBridgeMode.isActive()) {
            return glassBridgeMode.getFormattedTimeLeft();
        }

        return displayTimeLeft;
    }

    public String getDisplayStatus(Player player) {
        if (glassBridgeMode != null && glassBridgeMode.isActive()) {
            return glassBridgeMode.getPlayerStatus(player);
        }

        if ((finalFightPreparing || finalFightPvpActive) && finalFightPlayers.contains(player.getUniqueId())) {
            return finalFightPvpActive ? "Fighting" : "Mounted";
        }

        if ((nightPreparing || nightPvpActive) && gamePlayers.contains(player.getUniqueId())) {
            return nightEliminatedPlayers.contains(player.getUniqueId()) || player.getGameMode() == GameMode.SPECTATOR ? "Eliminated" : "Alive";
        }

        if (honeycombEliminatedPlayers.contains(player.getUniqueId())) {
            return "Eliminated";
        }

        if (honeycombCompletedPlayers.contains(player.getUniqueId())) {
            return "Finished";
        }

        if (redLightGreenLightMode != null && redLightGreenLightMode.isActive()) {
            return redLightGreenLightMode.getPlayerStatus(player);
        }

        if (continueVoteActive) {
            Boolean vote = continueVotes.get(player.getUniqueId());
            if (vote == null) {
                return "Vote needed";
            }

            return vote.booleanValue() ? "Voted YES" : "Voted NO";
        }

        if (!gameStarted) {
            return "Waiting";
        }

        return "Playing";
    }

    public int getAliveGamePlayers() {
        if (redLightGreenLightMode != null && redLightGreenLightMode.isActive()) {
            return redLightGreenLightMode.getAlivePlayers();
        }

        if (glassBridgeMode != null && glassBridgeMode.isActive()) {
            return glassBridgeMode.getAlivePlayers();
        }

        if (finalFightPreparing || finalFightPvpActive) {
            return finalFightPlayers.size();
        }

        int alive = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())
                && player.getGameMode() != GameMode.SPECTATOR
                && !honeycombEliminatedPlayers.contains(player.getUniqueId())) {
                alive++;
            }
        }

        return gameStarted ? alive : Bukkit.getOnlinePlayers().size();
    }

    public boolean isPlayerLimitReached() {
        return playerIdFeature != null && playerIdFeature.isServerFull();
    }

    public boolean canPlayerJoin(java.util.UUID uniqueId) {
        if (gameStarted) {
            return gamePlayers.contains(uniqueId);
        }

        return playerIdFeature == null || playerIdFeature.canJoin(uniqueId);
    }

    public String getJoinDenyMessage(UUID uniqueId) {
        if (gameStarted && !gamePlayers.contains(uniqueId)) {
            return "There is already a game running. Please try again later.";
        }

        return "SquidGame is full. Only 50 players can join.";
    }

    public void randomizePlayerIds() {
        if (playerIdFeature != null) {
            playerIdFeature.randomizeOnlinePlayers();
            playerIdFeature.updateOnlineNameTags();
        }

        refreshScoreboard();
        showAllPlayerIds();
    }

    public void refreshPlayerNameTag(Player player) {
        if (playerIdFeature != null) {
            playerIdFeature.assign(player);
        }
    }

    public boolean startGame() {
        if (gameWorldFeature == null) {
            return false;
        }

        if (gameStarted) {
            return false;
        }

        gameStarted = true;
        displayTimeLeft = START_COUNTDOWN_SECONDS + "s";
        gamePlayers.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            gamePlayers.add(player.getUniqueId());
        }

        startRestRoomCountdown(START_COUNTDOWN_SECONDS);
        return true;
    }

    private void startRestRoomCountdown(final int totalSeconds) {
        cancelStartTask();

        startTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int secondsLeft = totalSeconds;

            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    cancelStartTask();
                    displayTimeLeft = "--";
                    teleportGamePlayersToRestRoom();
                    announceGuardDialogueLater();
                    return;
                }

                displayTimeLeft = secondsLeft + "s";
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (gamePlayers.contains(player.getUniqueId())) {
                        Utils.sendTitle(player, "&d&lSquidGame", "&fTeleporting in &e" + secondsLeft + "s", 5, 20, 5);
                    }
                }

                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void teleportGamePlayersToRestRoom() {
        if (gameWorldFeature == null) {
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                gameWorldFeature.teleportToRestRoom(player);
            }
        }
    }

    private void announceGuardDialogueLater() {
        if (gameWorldFeature == null) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceGuardDialogueLine(0);
            }
        }, REST_ROOM_DIALOGUE_DELAY_TICKS + GUARD_DIALOGUE_DELAY_TICKS);
    }

    private void announceGuardDialogueLine(final int lineIndex) {
        if (lineIndex >= REST_ROOM_GUARD_LINES.length) {
            preparePlayersAfterGuardDialogue();
            startRedLightGreenLightWait();
            return;
        }

        sendGameMessage(REST_ROOM_GUARD_LINES[lineIndex]);
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceGuardDialogueLine(lineIndex + 1);
            }
        }, GUARD_DIALOGUE_LINE_DELAY_TICKS);
    }

    private void preparePlayersAfterGuardDialogue() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!gamePlayers.contains(player.getUniqueId())) {
                continue;
            }

            player.setFoodLevel(Math.max(0, player.getFoodLevel() - 2));
            player.getInventory().addItem(new ItemStack(Material.BREAD, 1));
        }
    }

    private void startRedLightGreenLightWait() {
        if (gameWorldFeature == null || redLightGreenLightMode == null) {
            return;
        }

        startTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int secondsLeft = RED_LIGHT_GREEN_LIGHT_WAIT_SECONDS;

            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    cancelStartTask();
                    redLightGreenLightMode.startAtRedLightGreenLight(new HashSet<UUID>(gamePlayers));
                    return;
                }

                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (gamePlayers.contains(player.getUniqueId())) {
                        Utils.sendTitle(player, "&d&lNext Game", "&fStarting in &e" + secondsLeft + "s", 5, 20, 5);
                    }
                }

                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void sendGameMessage(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                player.sendMessage(Utils.colorize(message));
            }
        }
    }

    public void handleRedLightGreenLightComplete(int succeeded, int eliminated) {
        continueVoteActive = true;
        voteStage = 1;
        continueVotes.clear();
        displayTimeLeft = "--";
        updateTabList();
        refreshScoreboard();

        announceRedLightGreenLightCompleteLine(0);
    }

    private void announceRedLightGreenLightCompleteLine(final int lineIndex) {
        if (lineIndex >= RED_LIGHT_GREEN_LIGHT_COMPLETE_LINES.length) {
            openContinueVoteGuiForAll();
            return;
        }

        sendGameMessage(RED_LIGHT_GREEN_LIGHT_COMPLETE_LINES[lineIndex]);
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceRedLightGreenLightCompleteLine(lineIndex + 1);
            }
        }, 40L);
    }

    private void openContinueVoteGuiForAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                openContinueVoteGui(player);
            }
        }
    }

    public void handleInventoryClick(InventoryClickEvent event) {
        if (event.getView() == null) {
            return;
        }

        String title = event.getView().getTitle();
        if (isVoteGuiTitle(title)) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player) || event.getClickedInventory() == null || event.getClickedInventory().getType() == InventoryType.PLAYER) {
                return;
            }

            Player player = (Player) event.getWhoClicked();
            if (event.getSlot() == VOTE_YES_SLOT) {
                player.closeInventory();
                voteContinue(player, true);
                return;
            }

            if (event.getSlot() == VOTE_NO_SLOT) {
                player.closeInventory();
                voteContinue(player, false);
            }
            return;
        }

        if (isHoneycombTitle(title)) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player && event.getClickedInventory() != null && event.getClickedInventory().getType() != InventoryType.PLAYER) {
                handleHoneycombClick((Player) event.getWhoClicked(), event.getInventory(), event.getSlot());
            }
            return;
        }
    }

    public void handleDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (finalFightPvpActive && finalFightPlayers.contains(player.getUniqueId())) {
            spawnCleanupAfterRespawn.add(player.getUniqueId());
            handleFinalFightDeath(player);
            return;
        }

        if (!nightPvpActive || !gamePlayers.contains(player.getUniqueId())) {
            return;
        }

        nightEliminatedPlayers.add(player.getUniqueId());
        spawnCleanupAfterRespawn.add(player.getUniqueId());
        playDeathEffect(player.getLocation());
    }

    public void handleRespawn(final Player player) {
        if (!spawnCleanupAfterRespawn.remove(player.getUniqueId()) || gameWorldFeature == null) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                resetPlayerAtSpawn(player);
            }
        }, 1L);
    }

    public boolean isNightPvpActive() {
        return nightPvpActive;
    }

    public boolean isFinalFightPvpActive() {
        return finalFightPvpActive;
    }

    public boolean isCombatPvpActive() {
        return nightPvpActive || finalFightPvpActive;
    }

    public void ensureCombatWorldPvp() {
        if (isCombatPvpActive()) {
            setGameWorldPvp(true);
        }
    }

    public boolean forceGameWorldPvp(boolean enabled) {
        setGameWorldPvp(enabled);
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        return world != null && world.getPVP() == enabled;
    }

    public boolean isPvpDebugEnabled() {
        return pvpDebug;
    }

    public boolean togglePvpDebug() {
        pvpDebug = !pvpDebug;
        return pvpDebug;
    }

    public boolean isNightPreparing() {
        return nightPreparing;
    }

    public boolean isFinalFightPreparing() {
        return finalFightPreparing;
    }

    public boolean isFinalFightParticipant(Player player) {
        return player != null && finalFightPlayers.contains(player.getUniqueId());
    }

    public boolean isCombatParticipant(Player player) {
        if (player == null) {
            return false;
        }

        UUID uniqueId = player.getUniqueId();
        if (finalFightPvpActive) {
            return finalFightPlayers.contains(uniqueId);
        }

        return nightPvpActive && gamePlayers.contains(uniqueId) && !nightEliminatedPlayers.contains(uniqueId);
    }

    public void ensureCombatSurvival(Player player) {
        if (isCombatParticipant(player) && player.getGameMode() != GameMode.SURVIVAL) {
            player.setGameMode(GameMode.SURVIVAL);
        }
    }

    private void resetPlayerAtSpawn(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }

        gameWorldFeature.teleportToSpawn(player);
        updateTabList();
        refreshScoreboard();
    }

    public int getGlassBridgeFinalSafeSurvivors() {
        if (gameWorldFeature == null) {
            return 2;
        }

        int value = gameWorldFeature.getPlugin().getConfig().getInt(GLASS_BRIDGE_FINAL_SAFE_SURVIVORS_PATH, 2);
        return Math.max(0, Math.min(10, value));
    }

    public void setGlassBridgeFinalSafeSurvivors(int survivorCount) {
        if (gameWorldFeature == null) {
            return;
        }

        int value = Math.max(0, Math.min(10, survivorCount));
        gameWorldFeature.getPlugin().getConfig().set(GLASS_BRIDGE_FINAL_SAFE_SURVIVORS_PATH, Integer.valueOf(value));
        gameWorldFeature.getPlugin().saveConfig();
        if (glassBridgeMode != null) {
            glassBridgeMode.refreshFinalSafeRule();
        }
    }

    public void voteContinue(Player player, boolean voteYes) {
        if (!continueVoteActive || !gamePlayers.contains(player.getUniqueId())) {
            player.sendMessage(Utils.colorize("&cThere is no active continue vote."));
            return;
        }

        continueVotes.put(player.getUniqueId(), Boolean.valueOf(voteYes));
        sendGameMessage("&e" + player.getName() + " &fvoted &a" + (voteYes ? "YES" : "NO") + "&f.");
        updateTabList();
        refreshScoreboard();
        checkContinueVoteMajority();
    }

    private void checkContinueVoteMajority() {
        int total = getOnlineGamePlayerCount();
        int yes = getVoteCount(true);
        int no = getVoteCount(false);
        int needed = (total / 2) + 1;

        if (yes >= needed) {
            continueVoteActive = false;
            updateTabList();
            refreshScoreboard();
            handleVoteYesMajority();
            return;
        }

        if (no >= needed) {
            continueVoteActive = false;
            updateTabList();
            refreshScoreboard();
            sendGameMessage("&c[SYSTEM] &fThanks for playing!");
            Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                @Override
                public void run() {
                    teleportGamePlayersToSpawn();
                }
            }, 40L);
        }
    }

    private void handleVoteYesMajority() {
        if (voteStage == 1) {
            sendGameMessage("&c[SYSTEM] &fWe hope you enjoy the upcoming games!");
            Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                @Override
                public void run() {
                    sendGameMessage("&c[SYSTEM] &fBe aware, this night will be dark.");
                    Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                        @Override
                        public void run() {
                            prepareNightPvp();
                        }
                    }, 40L);
                }
            }, 40L);
            return;
        }

        if (voteStage == 2) {
            sendGameMessage("&c[SYSTEM] &fSome people are not brave enough.");
            Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                @Override
                public void run() {
                    sendGameMessage("&c[SYSTEM] &fBut the brave have chosen correctly.");
                    Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                        @Override
                        public void run() {
                            sendGameMessage("&c[SYSTEM] &fLet's continue the game.");
                            prepareAfterHoneycombVoteYes();
                        }
                    }, 40L);
                }
            }, 40L);
        }
    }

    private int getVoteCount(boolean voteYes) {
        int count = 0;
        for (Boolean vote : continueVotes.values()) {
            if (vote.booleanValue() == voteYes) {
                count++;
            }
        }

        return count;
    }

    private int getOnlineGamePlayerCount() {
        int count = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                count++;
            }
        }

        return Math.max(1, count);
    }

    private void teleportGamePlayersToSpawn() {
        if (gameWorldFeature == null) {
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                player.setGameMode(GameMode.ADVENTURE);
                gameWorldFeature.teleportToSpawn(player);
            }
        }

        gameStarted = false;
        displayTimeLeft = "--";
        gamePlayers.clear();
        continueVotes.clear();
        updateTabList();
    }

    private void openContinueVoteGui(Player player) {
        Inventory inventory = Bukkit.createInventory(null, 9, Utils.colorize(VOTE_GUI_TITLE));
        inventory.setItem(VOTE_YES_SLOT, createVoteItem(Material.LIME_WOOL, "&a&lYES", "&fContinue playing"));
        inventory.setItem(VOTE_NO_SLOT, createVoteItem(Material.RED_WOOL, "&c&lNO", "&fReturn to spawn"));
        player.openInventory(inventory);
    }

    private ItemStack createVoteItem(Material material, String name, String lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Utils.colorize(name));
        meta.setLore(java.util.Collections.singletonList(Utils.colorize(lore)));
        item.setItemMeta(meta);
        return item;
    }

    private boolean isVoteGuiTitle(String title) {
        return ChatColor.stripColor(title).equalsIgnoreCase(ChatColor.stripColor(Utils.colorize(VOTE_GUI_TITLE)));
    }

    private boolean isHoneycombTitle(String title) {
        String strippedTitle = ChatColor.stripColor(title);
        return strippedTitle.equalsIgnoreCase(ChatColor.stripColor(Utils.colorize(HONEYCOMB_PATTERN_TITLE)))
            || strippedTitle.equalsIgnoreCase(ChatColor.stripColor(Utils.colorize(HONEYCOMB_GAME_TITLE)));
    }

    private ItemStack createGuiItem(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Utils.colorize(name));
        item.setItemMeta(meta);
        return item;
    }

    private void updateHoneycombChances(Inventory inventory, Player player) {
        int mistakes = honeycombMistakes.containsKey(player.getUniqueId()) ? honeycombMistakes.get(player.getUniqueId()).intValue() : 0;
        int remaining = Math.max(0, MAX_HONEYCOMB_MISTAKES - mistakes);
        inventory.setItem(26, createGuiItem(Material.PAPER, "&eChances: &f" + remaining + "&7/&f" + MAX_HONEYCOMB_MISTAKES));
    }

    private Set<Integer> getHoneycombCorrectSlots(Player player) {
        Set<Integer> slots = honeycombCorrectSlots.get(player.getUniqueId());
        if (slots == null) {
            slots = new HashSet<Integer>();
            honeycombCorrectSlots.put(player.getUniqueId(), slots);
        }

        return slots;
    }

    private boolean isHoneycombPatternSlot(int slot) {
        return currentHoneycombPatternSlots.contains(Integer.valueOf(slot));
    }

    private void prepareNightPvp() {
        nightPreparing = true;
        nightPvpActive = false;
        refreshScoreboard();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!gamePlayers.contains(player.getUniqueId())) {
                continue;
            }

            player.setGameMode(GameMode.SURVIVAL);
            player.setFoodLevel(Math.max(0, player.getFoodLevel() - 3));
            player.getInventory().addItem(new ItemStack(Material.BREAD, 2));
            player.getInventory().addItem(new ItemStack(Material.STICK, 1));
        }

        startNightPrepareTimer();
    }

    private void startNightPrepareTimer() {
        cancelStartTask();
        startTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int secondsLeft = NIGHT_PREPARE_SECONDS;

            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    cancelStartTask();
                    displayTimeLeft = "--";
                    startNightPvp();
                    return;
                }

                displayTimeLeft = secondsLeft + "s";
                sendGameActionBar("&eNight starts in &f" + secondsLeft + "s");
                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void startNightPvp() {
        nightPreparing = false;
        nightPvpActive = true;
        displayTimeLeft = NIGHT_PVP_SECONDS + "s";
        nightEliminatedPlayers.clear();
        setGameWorldPvp(true);
        startCombatPvpEnforcer();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                player.setGameMode(GameMode.SURVIVAL);
                player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, (NIGHT_PVP_SECONDS + 5) * 20, 0, false, false, true));
            }
        }

        startTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int secondsLeft = NIGHT_PVP_SECONDS;

            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    cancelStartTask();
                    displayTimeLeft = "--";
                    finishNightPvp();
                    return;
                }

                displayTimeLeft = secondsLeft + "s";
                setGameWorldPvp(true);
                enforceCombatParticipantsSurvival();
                sendGameActionBar("&cNight fight: &f" + secondsLeft + "s");
                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void finishNightPvp() {
        nightPreparing = false;
        nightPvpActive = false;
        cancelCombatPvpTask();
        setGameWorldPvp(false);
        sendGameMessage("&c[SYSTEM] &fSTOP!");
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                sendGameMessage("&c[SYSTEM] &f" + nightEliminatedPlayers.size() + " players have been eliminated.");
                Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                    @Override
                    public void run() {
                        sendGameMessage("&c[SYSTEM] &fCongratulations. You survived and are ready for the next game.");
                        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                            @Override
                            public void run() {
                                sendGameMessage("&c[SYSTEM] &fI will be back soon.");
                                prepareNextGameWait();
                            }
                        }, 40L);
                    }
                }, 40L);
            }
        }, 40L);
    }

    private void prepareNextGameWait() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!gamePlayers.contains(player.getUniqueId())) {
                continue;
            }

            player.setGameMode(GameMode.ADVENTURE);
            player.getInventory().remove(Material.STICK);
            player.setFoodLevel(Math.max(0, player.getFoodLevel() - 2));
            player.getInventory().addItem(new ItemStack(Material.BREAD, 1));
        }

        startNextGameActionBarTimer();
    }

    private void prepareAfterHoneycombVoteYes() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!gamePlayers.contains(player.getUniqueId())) {
                continue;
            }

            player.setFoodLevel(Math.max(0, player.getFoodLevel() - 2));
            player.getInventory().addItem(new ItemStack(Material.BREAD, 1));
        }

        startHoneycombNextCountdown();
    }

    private void startHoneycombNextCountdown() {
        cancelStartTask();
        startTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int secondsLeft = HONEYCOMB_NEXT_COUNTDOWN_SECONDS;

            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    cancelStartTask();
                    displayTimeLeft = "--";
                    if (glassBridgeMode != null) {
                        glassBridgeMode.start(new HashSet<UUID>(gamePlayers));
                    }
                    return;
                }

                displayTimeLeft = secondsLeft + "s";
                sendGameActionBar("&eNext game starts in &f" + secondsLeft + "s");
                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void startNextGameActionBarTimer() {
        cancelStartTask();
        startTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int secondsLeft = 30;

            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    cancelStartTask();
                    displayTimeLeft = "--";
                    startHoneycombPhase();
                    return;
                }

                displayTimeLeft = secondsLeft + "s";
                sendGameActionBar("&eNext game starts in &f" + secondsLeft + "s");
                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void startHoneycombPhase() {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                player.setGameMode(GameMode.ADVENTURE);
                player.teleport(GameWorldFeature.getHoneycombSpawn(world));
            }
        }

        startHoneycombStartCountdown();
    }

    private void startHoneycombStartCountdown() {
        cancelStartTask();
        startTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int secondsLeft = HONEYCOMB_START_COUNTDOWN_SECONDS;

            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    cancelStartTask();
                    displayTimeLeft = "--";
                    announceHoneycombStartLine(0);
                    return;
                }

                displayTimeLeft = secondsLeft + "s";
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (gamePlayers.contains(player.getUniqueId())) {
                        Utils.sendTitle(player, "&6&lHoneycomb", "&fStarting in &e" + secondsLeft + "s", 5, 20, 5);
                    }
                }

                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void announceHoneycombStartLine(final int lineIndex) {
        if (lineIndex >= HONEYCOMB_START_LINES.length) {
            startHoneycombPreview();
            return;
        }

        sendGameMessage(HONEYCOMB_START_LINES[lineIndex]);
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceHoneycombStartLine(lineIndex + 1);
            }
        }, 40L);
    }

    private void startHoneycombPreview() {
        honeycombActive = false;
        honeycombMistakes.clear();
        honeycombCorrectSlots.clear();
        honeycombCompletedPlayers.clear();
        honeycombEliminatedPlayers.clear();
        generateHoneycombPattern();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                player.openInventory(createHoneycombPatternInventory());
            }
        }

        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                startHoneycombGame();
            }
        }, HONEYCOMB_PREVIEW_SECONDS * 20L);
    }

    private void startHoneycombGame() {
        honeycombActive = true;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                honeycombMistakes.put(player.getUniqueId(), Integer.valueOf(0));
                honeycombCorrectSlots.put(player.getUniqueId(), new HashSet<Integer>());
                player.openInventory(createHoneycombGameInventory(player));
            }
        }

        startHoneycombTimer();
    }

    private Inventory createHoneycombPatternInventory() {
        Inventory inventory = Bukkit.createInventory(null, 27, Utils.colorize(HONEYCOMB_PATTERN_TITLE));
        ItemStack filler = createGuiItem(Material.GRAY_STAINED_GLASS_PANE, "&7Remember");
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }

        for (Integer slot : currentHoneycombPatternSlots) {
            inventory.setItem(slot.intValue(), createGuiItem(Material.HONEYCOMB, "&ePattern"));
        }

        return inventory;
    }

    private void generateHoneycombPattern() {
        currentHoneycombPatternSlots.clear();
        List<Integer> slots = new ArrayList<Integer>();
        for (int slot = 0; slot < 26; slot++) {
            slots.add(Integer.valueOf(slot));
        }

        Collections.shuffle(slots);
        for (int index = 0; index < HONEYCOMB_PATTERN_SIZE && index < slots.size(); index++) {
            currentHoneycombPatternSlots.add(slots.get(index));
        }
    }

    private Inventory createHoneycombGameInventory(Player player) {
        Inventory inventory = Bukkit.createInventory(null, 27, Utils.colorize(HONEYCOMB_GAME_TITLE));
        ItemStack blank = createGuiItem(Material.WHITE_STAINED_GLASS_PANE, "&fClick pattern slots");
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, blank);
        }

        for (Integer slot : getHoneycombCorrectSlots(player)) {
            inventory.setItem(slot.intValue(), createGuiItem(Material.LIME_STAINED_GLASS_PANE, "&aCorrect"));
        }

        updateHoneycombChances(inventory, player);
        return inventory;
    }

    private void handleHoneycombClick(final Player player, final Inventory inventory, final int slot) {
        if (!honeycombActive || honeycombCompletedPlayers.contains(player.getUniqueId()) || honeycombEliminatedPlayers.contains(player.getUniqueId())) {
            return;
        }

        if (slot == 26 || slot < 0 || slot >= inventory.getSize()) {
            return;
        }

        Set<Integer> correctSlots = getHoneycombCorrectSlots(player);
        if (isHoneycombPatternSlot(slot)) {
            correctSlots.add(Integer.valueOf(slot));
            inventory.setItem(slot, createGuiItem(Material.LIME_STAINED_GLASS_PANE, "&aCorrect"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7F, 1.7F);
            if (correctSlots.size() >= currentHoneycombPatternSlots.size()) {
                completeHoneycombPlayer(player);
            }
            return;
        }

        int mistakes = honeycombMistakes.containsKey(player.getUniqueId()) ? honeycombMistakes.get(player.getUniqueId()).intValue() + 1 : 1;
        honeycombMistakes.put(player.getUniqueId(), Integer.valueOf(mistakes));
        inventory.setItem(slot, createGuiItem(Material.RED_STAINED_GLASS_PANE, "&cWrong"));
        updateHoneycombChances(inventory, player);
        player.sendMessage(Utils.colorize("&cWrong slot! Chances left: &f" + Math.max(0, MAX_HONEYCOMB_MISTAKES - mistakes) + "&7/&f" + MAX_HONEYCOMB_MISTAKES));
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8F, 0.8F);

        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                if (honeycombActive && !honeycombCompletedPlayers.contains(player.getUniqueId()) && !honeycombEliminatedPlayers.contains(player.getUniqueId())) {
                    inventory.setItem(slot, createGuiItem(Material.WHITE_STAINED_GLASS_PANE, "&fClick pattern slots"));
                }
            }
        }, 10L);

        if (mistakes > MAX_HONEYCOMB_MISTAKES) {
            eliminateHoneycombPlayer(player);
        }
    }

    private void startHoneycombTimer() {
        cancelStartTask();
        startTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int secondsLeft = HONEYCOMB_GAME_SECONDS;

            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    cancelStartTask();
                    displayTimeLeft = "--";
                    finishHoneycombTimeouts();
                    finishHoneycombRound();
                    return;
                }

                displayTimeLeft = secondsLeft + "s";
                sendGameActionBar("&eHoneycomb time: &f" + secondsLeft + "s");
                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void completeHoneycombPlayer(Player player) {
        honeycombCompletedPlayers.add(player.getUniqueId());
        player.closeInventory();
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8F, 1.2F);
        player.sendMessage(Utils.colorize("&aPattern complete!"));
        checkHoneycombFinished();
    }

    private void eliminateHoneycombPlayer(Player player) {
        if (honeycombEliminatedPlayers.contains(player.getUniqueId())) {
            return;
        }

        honeycombEliminatedPlayers.add(player.getUniqueId());
        player.closeInventory();
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        Location location = player.getLocation();
        if (location.getWorld() != null) {
            location.getWorld().strikeLightningEffect(location);
            location.getWorld().playSound(location, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0F, 1.0F);
        }
        if (gameWorldFeature != null) {
            gameWorldFeature.teleportToSpawn(player);
        }
        player.sendMessage(Utils.colorize("&cYou failed the pattern."));
        checkHoneycombFinished();
    }

    private void finishHoneycombTimeouts() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())
                && !honeycombCompletedPlayers.contains(player.getUniqueId())
                && !honeycombEliminatedPlayers.contains(player.getUniqueId())) {
                eliminateHoneycombPlayer(player);
            }
        }
    }

    private void checkHoneycombFinished() {
        if (honeycombCompletedPlayers.size() + honeycombEliminatedPlayers.size() >= getOnlineGamePlayerCount()) {
            cancelStartTask();
            finishHoneycombRound();
        }
    }

    private void finishHoneycombRound() {
        if (!honeycombActive) {
            return;
        }

        honeycombActive = false;
        teleportHoneycombSurvivorsToRestRoom();
        announceHoneycombCompleteLine(0);
    }

    private void teleportHoneycombSurvivorsToRestRoom() {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            return;
        }

        Location restRoom = GameWorldFeature.getRestRoomSpawn(world);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (honeycombCompletedPlayers.contains(player.getUniqueId())) {
                player.setGameMode(GameMode.ADVENTURE);
                player.teleport(restRoom);
            }
        }
    }

    private void announceHoneycombCompleteLine(final int lineIndex) {
        if (lineIndex >= HONEYCOMB_COMPLETE_LINES.length) {
            continueVoteActive = true;
            voteStage = 2;
            continueVotes.clear();
            displayTimeLeft = "--";
            updateTabList();
            refreshScoreboard();
            openContinueVoteGuiForAll();
            return;
        }

        String message = HONEYCOMB_COMPLETE_LINES[lineIndex].replace("{eliminated}", String.valueOf(honeycombEliminatedPlayers.size()));
        sendGameMessage(message);
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceHoneycombCompleteLine(lineIndex + 1);
            }
        }, 40L);
    }

    public void handleGlassBridgeComplete(Set<UUID> survivors, int eliminated) {
        gamePlayers.clear();
        gamePlayers.addAll(survivors);
        displayTimeLeft = "--";
        teleportGlassBridgeSurvivorsToRestRoom(survivors);
        announceGlassBridgeCompleteLine(0, survivors, eliminated);
    }

    private void teleportGlassBridgeSurvivorsToRestRoom(Set<UUID> survivors) {
        if (gameWorldFeature == null) {
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (survivors.contains(player.getUniqueId())) {
                player.setGameMode(GameMode.ADVENTURE);
                gameWorldFeature.teleportToRestRoom(player);
            }
        }
    }

    private void announceGlassBridgeCompleteLine(final int lineIndex, final Set<UUID> survivors, final int eliminated) {
        final String[] lines = {
            "&c[SYSTEM] &fCongratulations, survivors. You were brave enough to come this far.",
            "&c[SYSTEM] &fThe others also played very well.",
            "&c[SYSTEM] &fBut not better than you all.",
            "&c[SYSTEM] &fNow enjoy a good lunch and sleep well.",
            "&c[SYSTEM] &fI will come back tomorrow to see you."
        };

        if (lineIndex >= lines.length) {
            prepareGlassBridgeNight(survivors);
            return;
        }

        sendGameMessage(lines[lineIndex]);
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceGlassBridgeCompleteLine(lineIndex + 1, survivors, eliminated);
            }
        }, 40L);
    }

    private void prepareGlassBridgeNight(Set<UUID> survivors) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world != null) {
            world.setTime(13000L);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (survivors.contains(player.getUniqueId())) {
                player.getInventory().addItem(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
            }
        }

        startSleepReminder(survivors);
    }

    private void startSleepReminder(final Set<UUID> survivors) {
        cancelSleepTask();
        sleepTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
                if (world != null && world.getTime() < 12300L) {
                    cancelSleepTask();
                    announceGlassBridgeMorningLine(0, survivors);
                    return;
                }

                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (survivors.contains(player.getUniqueId())) {
                        Utils.sendActionBar(player, "&ePlease sleep to continue.");
                    }
                }
            }
        }, 0L, 20L);
    }

    private void announceGlassBridgeMorningLine(final int lineIndex, final Set<UUID> survivors) {
        final String[] lines = {
            "&c[SYSTEM] &fGood morning, survivors.",
            "&c[SYSTEM] &fWe hope you enjoyed last night's food and everything.",
            "player-chat",
            "&c[SYSTEM] &fWe hope you will enjoy our last game.",
            "&c[SYSTEM] &fThis will be our last game, and then you will go home.",
            "&c[SYSTEM] &fSo let's continue."
        };

        if (lineIndex >= lines.length) {
            startFinalFightStartCountdown(survivors);
            return;
        }

        if ("player-chat".equals(lines[lineIndex])) {
            makeSurvivorsChat(survivors, "Yes, we enjoyed it.");
        } else {
            sendGameMessage(lines[lineIndex]);
        }

        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceGlassBridgeMorningLine(lineIndex + 1, survivors);
            }
        }, 40L);
    }

    private void makeSurvivorsChat(Set<UUID> survivors, String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (survivors.contains(player.getUniqueId())) {
                player.chat(message);
            }
        }
    }

    private void startFinalFightStartCountdown(final Set<UUID> survivors) {
        cancelStartTask();
        finalFightPreparing = true;
        finalFightPvpActive = false;
        gamePlayers.clear();
        gamePlayers.addAll(survivors);
        refreshScoreboard();

        startTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int secondsLeft = FINAL_FIGHT_START_COUNTDOWN_SECONDS;

            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    cancelStartTask();
                    displayTimeLeft = "--";
                    prepareFinalFight(survivors);
                    return;
                }

                displayTimeLeft = secondsLeft + "s";
                sendFinalFightTimer("&cFinal fight starts in &f" + secondsLeft + "s", "&c&lFINAL FIGHT", "&fMounting in &e" + secondsLeft + "s");
                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void prepareFinalFight(Set<UUID> survivors) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            return;
        }

        List<Player> finalists = getOnlinePlayers(survivors);
        if (finalists.size() < 2) {
            if (!finalists.isEmpty()) {
                finishFinalFight(finalists.get(0));
            }
            return;
        }

        stopFinalFightTasks();
        removeFinalFightHorses();
        finalFightPlayers.clear();
        finalFightPlayers.add(finalists.get(0).getUniqueId());
        finalFightPlayers.add(finalists.get(1).getUniqueId());
        finalFightPreparing = true;
        finalFightPvpActive = false;
        setGameWorldPvp(false);

        prepareFinalist(finalists.get(0), new Location(world, 85.5D, 92.0D, 20.5D, -90.0F, 0.0F));
        prepareFinalist(finalists.get(1), new Location(world, 101.5D, 92.0D, 20.5D, 90.0F, 0.0F));
        announceFinalFightIntroLine(0);
    }

    private void prepareFinalist(Player player, Location location) {
        player.setGameMode(GameMode.SURVIVAL);
        player.teleport(location);
        player.getInventory().clear();
        player.getInventory().setArmorContents(createFinalFightArmor());
        player.getInventory().addItem(createDiamondSpear());

        Horse horse = (Horse) location.getWorld().spawnEntity(location, EntityType.HORSE);
        horse.setTamed(true);
        horse.setOwner(player);
        horse.setAdult();
        horse.setAI(false);
        horse.setInvulnerable(true);
        horse.setCustomName(Utils.colorize(FINAL_FIGHT_HORSE_NAME));
        horse.setCustomNameVisible(false);
        if (horse.getAttribute(Attribute.MAX_HEALTH) != null) {
            horse.getAttribute(Attribute.MAX_HEALTH).setBaseValue(40.0D);
            horse.setHealth(40.0D);
        }

        HorseInventory inventory = horse.getInventory();
        inventory.setSaddle(new ItemStack(Material.SADDLE));
        finalFightHorses.put(player.getUniqueId(), horse);
        horse.addPassenger(player);
    }

    private ItemStack[] createFinalFightArmor() {
        ItemStack helmet = createProtectedArmor(Material.DIAMOND_HELMET);
        ItemStack chestplate = createProtectedArmor(Material.DIAMOND_CHESTPLATE);
        ItemStack leggings = createProtectedArmor(Material.DIAMOND_LEGGINGS);
        ItemStack boots = createProtectedArmor(Material.DIAMOND_BOOTS);
        return new ItemStack[] { boots, leggings, chestplate, helmet };
    }

    private ItemStack createProtectedArmor(Material material) {
        ItemStack item = new ItemStack(material);
        item.addUnsafeEnchantment(Enchantment.PROTECTION, 2);
        return item;
    }

    private ItemStack createDiamondSpear() {
        ItemStack item = new ItemStack(Material.DIAMOND_SPEAR);
        item.addUnsafeEnchantment(Enchantment.SHARPNESS, 2);
        Enchantment lunge = Enchantment.getByKey(NamespacedKey.minecraft("wind_burst"));
        if (lunge != null) {
            item.addUnsafeEnchantment(lunge, 3);
        }

        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Utils.colorize("&b&lDiamond Spear"));
        List<String> lore = new ArrayList<String>();
        lore.add(Utils.colorize("&7Lunge III"));
        lore.add(Utils.colorize("&7Sharpness II"));
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private void announceFinalFightIntroLine(final int lineIndex) {
        if (lineIndex >= FINAL_FIGHT_INTRO_LINES.length) {
            startFinalFightCombatCountdown(5);
            return;
        }

        sendFinalFightMessage(FINAL_FIGHT_INTRO_LINES[lineIndex]);
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceFinalFightIntroLine(lineIndex + 1);
            }
        }, 40L);
    }

    private void startFinalFightCombatCountdown(final int secondsLeft) {
        if (secondsLeft <= 0) {
            sendFinalFightMessage("&c[SYSTEM] &fFIGHTTTTTTT");
            startFinalFightCombat();
            return;
        }

        String message = "&c[SYSTEM] &f" + secondsLeft;
        sendFinalFightMessage(message);
        sendFinalFightTimer("&cFight begins in &f" + secondsLeft + "s", "&c&l" + secondsLeft, "&fPrepare yourself");
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                startFinalFightCombatCountdown(secondsLeft - 1);
            }
        }, 40L);
    }

    private void startFinalFightCombat() {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world != null) {
            world.setTime(18000L);
            world.setStorm(true);
            world.setThundering(true);
        }

        finalFightPreparing = false;
        finalFightPvpActive = true;
        setGameWorldPvp(true);
        startCombatPvpEnforcer();
        displayTimeLeft = "--";

        removeFinalFightHorses();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (finalFightPlayers.contains(player.getUniqueId())) {
                player.setGameMode(GameMode.SURVIVAL);
            }
        }

        startFinalFightCommentary();
        startFinalFightMusic();
        startFinalFightSurvivalEnforcer();
        refreshScoreboard();
    }

    private void startFinalFightSurvivalEnforcer() {
        if (finalFightTask != null) {
            finalFightTask.cancel();
        }

        finalFightTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                if (!finalFightPvpActive) {
                    return;
                }

                setGameWorldPvp(true);
                enforceCombatParticipantsSurvival();
            }
        }, 0L, 20L);
    }

    private void enforceCombatParticipantsSurvival() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            ensureCombatSurvival(player);
        }
    }

    private void startFinalFightCommentary() {
        finalFightCommentaryIndex = 0;
        finalFightCommentaryTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                if (!finalFightPvpActive || FINAL_FIGHT_COMMENTARY_LINES.length == 0) {
                    return;
                }

                sendFinalFightMessage(FINAL_FIGHT_COMMENTARY_LINES[finalFightCommentaryIndex % FINAL_FIGHT_COMMENTARY_LINES.length]);
                finalFightCommentaryIndex++;
            }
        }, 100L, 200L);
    }

    private void startFinalFightMusic() {
        final float[] pitches = { 0.7F, 0.85F, 1.0F, 1.2F, 0.95F, 0.8F };
        finalFightMusicTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            private int noteIndex;

            @Override
            public void run() {
                if (!finalFightPvpActive) {
                    return;
                }

                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (finalFightPlayers.contains(player.getUniqueId())) {
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.65F, pitches[noteIndex % pitches.length]);
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.25F, 1.5F);
                    }
                }

                noteIndex++;
            }
        }, 0L, 10L);
    }

    private void handleFinalFightDeath(Player defeated) {
        if (!finalFightPvpActive) {
            return;
        }

        finalFightPvpActive = false;
        finalFightPreparing = false;
        cancelCombatPvpTask();
        finalFightPlayers.remove(defeated.getUniqueId());
        Player winner = getFinalFightWinner();
        if (winner == null) {
            cleanupFinalFightArena(null);
            return;
        }

        strikeFinalFightLightning(winner.getLocation());
        cleanupFinalFightArena(winner);
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceFinalFightWinLine(winner, 0);
            }
        }, 40L);
    }

    private void finishFinalFight(Player winner) {
        finalFightPvpActive = false;
        finalFightPreparing = false;
        cancelCombatPvpTask();
        finalFightPlayers.clear();
        finalFightPlayers.add(winner.getUniqueId());
        cleanupFinalFightArena(winner);
        announceFinalFightWinLine(winner, 0);
    }

    private Player getFinalFightWinner() {
        for (UUID uuid : finalFightPlayers) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                return player;
            }
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId()) && player.getGameMode() != GameMode.SPECTATOR) {
                return player;
            }
        }

        return null;
    }

    private void strikeFinalFightLightning(Location survivorLocation) {
        if (survivorLocation == null || survivorLocation.getWorld() == null) {
            return;
        }

        World world = survivorLocation.getWorld();
        for (int strike = 0; strike < 100; strike++) {
            double angle = (Math.PI * 2.0D / 100.0D) * strike;
            double radius = 20.0D + (strike % 8);
            Location location = survivorLocation.clone().add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
            world.strikeLightningEffect(location);
        }
    }

    private void cleanupFinalFightArena(Player winner) {
        stopFinalFightTasks();
        cancelCombatPvpTask();
        removeFinalFightHorses();
        setGameWorldPvp(false);

        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world != null) {
            world.setStorm(false);
            world.setThundering(false);
            world.setTime(12000L);
        }

        if (winner != null) {
            winner.setGameMode(GameMode.ADVENTURE);
            winner.getInventory().clear();
            winner.getInventory().setArmorContents(null);
        }
    }

    private void announceFinalFightWinLine(final Player winner, final int lineIndex) {
        if (lineIndex >= FINAL_FIGHT_WIN_LINES.length) {
            rewardFinalFightWinner(winner);
            finishGameForWinner(winner);
            return;
        }

        sendGameMessage(FINAL_FIGHT_WIN_LINES[lineIndex].replace("{player}", winner.getName()));
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                announceFinalFightWinLine(winner, lineIndex + 1);
            }
        }, 40L);
    }

    private void rewardFinalFightWinner(Player winner) {
        List<String> commands = gameWorldFeature.getPlugin().getConfig().getStringList(FINAL_FIGHT_REWARD_COMMANDS_PATH);
        for (String command : commands) {
            String parsedCommand = command.replace("{player}", winner.getName()).replace("{uuid}", winner.getUniqueId().toString());
            if (parsedCommand.startsWith("/")) {
                parsedCommand = parsedCommand.substring(1);
            }

            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsedCommand);
        }
    }

    private void finishGameForWinner(Player winner) {
        if (gameWorldFeature.getPlugin().getConfig().getBoolean(FINAL_FIGHT_TELEPORT_SPAWN_PATH, true)) {
            gameWorldFeature.teleportToSpawn(winner);
        }

        String server = gameWorldFeature.getPlugin().getConfig().getString(FINAL_FIGHT_BUNGEE_SERVER_PATH, "");
        if (server != null && !server.trim().isEmpty()) {
            sendPlayerToBungeeServer(winner, server.trim());
        }

        gameStarted = false;
        finalFightPlayers.clear();
        gamePlayers.clear();
        displayTimeLeft = "--";
        updateTabList();
        refreshScoreboard();
    }

    private void sendPlayerToBungeeServer(Player player, String server) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeUTF("Connect");
            output.writeUTF(server);
            player.sendPluginMessage(gameWorldFeature.getPlugin(), "BungeeCord", bytes.toByteArray());
        } catch (IOException exception) {
            gameWorldFeature.getPlugin().getLogger().warning("Could not send " + player.getName() + " to Bungee server " + server + ": " + exception.getMessage());
        }
    }

    public void handleMove(PlayerMoveEvent event) {
        if (!finalFightPreparing || !finalFightPlayers.contains(event.getPlayer().getUniqueId()) || event.getTo() == null) {
            return;
        }

        if (event.getFrom().getBlockX() != event.getTo().getBlockX()
            || event.getFrom().getBlockY() != event.getTo().getBlockY()
            || event.getFrom().getBlockZ() != event.getTo().getBlockZ()) {
            event.setTo(new Location(event.getFrom().getWorld(), event.getFrom().getX(), event.getFrom().getY(), event.getFrom().getZ(), event.getTo().getYaw(), event.getTo().getPitch()));
        }
    }

    public void handleDismount(EntityDismountEvent event) {
        if (!finalFightPreparing || !(event.getEntity() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getEntity();
        if (finalFightPlayers.contains(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    private void sendGameActionBar(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                Utils.sendActionBar(player, message);
            }
        }
    }

    private void sendFinalFightMessage(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (finalFightPlayers.contains(player.getUniqueId())) {
                player.sendMessage(Utils.colorize(message));
            }
        }
    }

    private void sendFinalFightTimer(String actionBar, String title, String subtitle) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (finalFightPlayers.contains(player.getUniqueId()) || gamePlayers.contains(player.getUniqueId())) {
                Utils.sendActionBar(player, actionBar);
                Utils.sendTitle(player, title, subtitle, 5, 20, 5);
            }
        }
    }

    private List<Player> getOnlinePlayers(Set<UUID> playerIds) {
        List<Player> players = new ArrayList<Player>();
        for (UUID uuid : playerIds) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                players.add(player);
            }
        }

        return players;
    }

    private void stopFinalFightTasks() {
        if (finalFightTask != null) {
            finalFightTask.cancel();
            finalFightTask = null;
        }

        if (finalFightCommentaryTask != null) {
            finalFightCommentaryTask.cancel();
            finalFightCommentaryTask = null;
        }

        if (finalFightMusicTask != null) {
            finalFightMusicTask.cancel();
            finalFightMusicTask = null;
        }
    }

    private void removeFinalFightHorses() {
        for (Horse horse : finalFightHorses.values()) {
            if (horse != null && !horse.isDead()) {
                horse.remove();
            }
        }

        finalFightHorses.clear();

        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            return;
        }

        for (Horse horse : world.getEntitiesByClass(Horse.class)) {
            if (isNamedFinalFightHorse(horse)) {
                horse.remove();
            }
        }
    }

    private boolean isNamedFinalFightHorse(Horse horse) {
        if (horse == null || horse.getCustomName() == null) {
            return false;
        }

        return ChatColor.stripColor(horse.getCustomName()).equalsIgnoreCase(ChatColor.stripColor(Utils.colorize(FINAL_FIGHT_HORSE_NAME)));
    }

    private void playDeathEffect(Location location) {
        if (location == null || location.getWorld() == null) {
            return;
        }

        location.getWorld().strikeLightningEffect(location);
        location.getWorld().playSound(location, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0F, 1.0F);
    }

    private void setGameWorldPvp(boolean enabled) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world != null) {
            // Keep world PVP enabled. Game protection is handled by EntityDamageByEntityEvent.
            world.setPVP(true);
        }
    }

    private void cancelStartTask() {
        if (startTask != null) {
            startTask.cancel();
            startTask = null;
        }
    }

    private void cancelSleepTask() {
        if (sleepTask != null) {
            sleepTask.cancel();
            sleepTask = null;
        }
    }

    private void startDroppedItemCleanup() {
        cancelDroppedItemCleanup();
        if (gameWorldFeature == null) {
            return;
        }

        droppedItemCleanupTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                removeDroppedItems();
            }
        }, 300L, 300L);
    }

    private void cancelDroppedItemCleanup() {
        if (droppedItemCleanupTask != null) {
            droppedItemCleanupTask.cancel();
            droppedItemCleanupTask = null;
        }
    }

    private void startCombatPvpEnforcer() {
        cancelCombatPvpTask();
        if (gameWorldFeature == null) {
            return;
        }

        combatPvpTask = Bukkit.getScheduler().runTaskTimer(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                if (!isCombatPvpActive()) {
                    cancelCombatPvpTask();
                    return;
                }

                setGameWorldPvp(true);
                enforceCombatParticipantsSurvival();
            }
        }, 0L, 1L);
    }

    private void cancelCombatPvpTask() {
        if (combatPvpTask != null) {
            combatPvpTask.cancel();
            combatPvpTask = null;
        }
    }

    private void removeDroppedItems() {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world == null) {
            return;
        }

        for (Item item : world.getEntitiesByClass(Item.class)) {
            item.remove();
        }
    }

    private void showAllPlayerIds() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            showPlayerId(player);
        }
    }

    private void showPlayerId(Player player) {
        if (playerIdFeature == null) {
            return;
        }

        Utils.sendTitle(player, "&d&lPLAYER " + playerIdFeature.getFormattedId(player), "", 10, 50, 10);
    }

    public Location getGameSpawnLocation() {
        if (gameWorldFeature == null) {
            return null;
        }

        return gameWorldFeature.getSpawnLocation();
    }

    public boolean startMode(int mode) {
        if (!prepareDirectModeStart()) {
            return false;
        }

        if (mode == 1 && redLightGreenLightMode != null) {
            redLightGreenLightMode.start();
            return true;
        }

        if (mode == 2) {
            nightPreparing = false;
            nightPvpActive = false;
            nightEliminatedPlayers.clear();
            setGameWorldPvp(false);
            prepareNightPvp();
            return true;
        }

        if (mode == 3) {
            nightPreparing = false;
            nightPvpActive = false;
            setGameWorldPvp(false);
            startHoneycombPhase();
            return true;
        }

        if (mode == 4 && glassBridgeMode != null) {
            nightPreparing = false;
            nightPvpActive = false;
            setGameWorldPvp(false);
            glassBridgeMode.start(new HashSet<UUID>(gamePlayers));
            return true;
        }

        return false;
    }

    private boolean prepareDirectModeStart() {
        if (gameWorldFeature == null) {
            return false;
        }

        cancelStartTask();
        stopFinalFightTasks();
        removeFinalFightHorses();
        if (redLightGreenLightMode != null && redLightGreenLightMode.isActive()) {
            redLightGreenLightMode.stop();
        }

        if (glassBridgeMode != null && glassBridgeMode.isActive()) {
            glassBridgeMode.stop();
        }

        honeycombActive = false;
        nightPreparing = false;
        finalFightPreparing = false;
        finalFightPvpActive = false;
        finalFightPlayers.clear();
        continueVoteActive = false;
        continueVotes.clear();

        if (!gameStarted || gamePlayers.isEmpty()) {
            gameStarted = true;
            gamePlayers.clear();
            for (Player player : Bukkit.getOnlinePlayers()) {
                gamePlayers.add(player.getUniqueId());
            }
        }

        displayTimeLeft = "--";
        updateTabList();
        refreshScoreboard();
        return true;
    }

    public RedLightGreenLightMode getRedLightGreenLightMode() {
        return redLightGreenLightMode;
    }

    public GlassBridgeMode getGlassBridgeMode() {
        return glassBridgeMode;
    }

    public boolean spectatePlayer(Player spectator, Player target) {
        return redLightGreenLightMode != null && redLightGreenLightMode.spectate(spectator, target);
    }

    public RedLightGreenLightMode getModeStatus() {
        return redLightGreenLightMode;
    }

}
