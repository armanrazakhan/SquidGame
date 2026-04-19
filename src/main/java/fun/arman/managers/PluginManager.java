package fun.arman.managers;

import fun.arman.features.gameworld.GameWorldFeature;
import fun.arman.features.playerid.PlayerIdFeature;
import fun.arman.features.redlightgreenlight.RedLightGreenLightMode;
import fun.arman.features.scoreboard.ScoreboardFeature;
import fun.arman.utils.Utils;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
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
    private static final int[] HONEYCOMB_PATTERN_SLOTS = { 4, 10, 12, 14, 16, 22 };
    private static final String[] REST_ROOM_GUARD_LINES = {
        "&e[SYSTEM] &fPlayers must compete in a series of games.",
        "&e[SYSTEM] &fThose who fail will be eliminated.",
        "&e[SYSTEM] &fThe total prize money increases with every elimination"
    };
    private static final String[] RED_LIGHT_GREEN_LIGHT_COMPLETE_LINES = {
        "&c[SYSTEM]&f:&e Congratulations, survivors.",
        "&c[SYSTEM]&f:&e You have passed &cRed Light &aGreen Light&e.",
        "&c[SYSTEM]&f:&e There will be a vote to decide whether the games continue."
    };
    private static final String[] HONEYCOMB_START_LINES = {
        "&c[SYSTEM]&f:&e Welcome to the next phase.",
        "&c[SYSTEM]&f:&e You must remember the pattern.",
        "&c[SYSTEM]&f:&e Then you must recreate the same pattern.",
        "&c[SYSTEM]&f:&e If you fail more than 3 times, you will be eliminated.",
        "&c[SYSTEM]&f:&e GOOD LUCK!"
    };
    private static final String[] HONEYCOMB_COMPLETE_LINES = {
        "&c[SYSTEM]&f:&e Congratulations, survivors.",
        "&c[SYSTEM]&f:&e {eliminated} players have been eliminated.",
        "&c[SYSTEM]&f:&e But you are built different",
        "&c[SYSTEM]&f:&e There will be a vote for the next game.",
        "&c[SYSTEM]&f:&e Use your precious vote for yourself and your family's future."
    };

    private static PluginManager instance;
    private GameWorldFeature gameWorldFeature;
    private PlayerIdFeature playerIdFeature;
    private RedLightGreenLightMode redLightGreenLightMode;
    private ScoreboardFeature scoreboardFeature;
    private final Set<UUID> gamePlayers = new HashSet<UUID>();
    private final Map<UUID, Boolean> continueVotes = new HashMap<UUID, Boolean>();
    private final Set<UUID> nightEliminatedPlayers = new HashSet<UUID>();
    private final Map<UUID, Integer> honeycombMistakes = new HashMap<UUID, Integer>();
    private final Map<UUID, Set<Integer>> honeycombCorrectSlots = new HashMap<UUID, Set<Integer>>();
    private final Set<UUID> honeycombCompletedPlayers = new HashSet<UUID>();
    private final Set<UUID> honeycombEliminatedPlayers = new HashSet<UUID>();
    private BukkitTask startTask;
    private boolean gameStarted;
    private boolean continueVoteActive;
    private boolean nightPvpActive;
    private boolean honeycombActive;
    private int voteStage;
    private String displayTimeLeft = "--";
    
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
        scoreboardFeature = new ScoreboardFeature(plugin, playerIdFeature);
        scoreboardFeature.start();
    }

    public void shutdown() {
        cancelStartTask();
        gameStarted = false;
        continueVoteActive = false;
        nightPvpActive = false;
        honeycombActive = false;
        voteStage = 0;
        gamePlayers.clear();
        continueVotes.clear();
        nightEliminatedPlayers.clear();
        honeycombMistakes.clear();
        honeycombCorrectSlots.clear();
        honeycombCompletedPlayers.clear();
        honeycombEliminatedPlayers.clear();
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

        gameWorldFeature = null;
    }

    public void handleJoin(Player player) {
        if (playerIdFeature != null) {
            playerIdFeature.assign(player);
        }

        boolean handledByMode = redLightGreenLightMode != null && redLightGreenLightMode.handleJoin(player);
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
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setPlayerListName(Utils.colorize(getTabListName(player)));
        }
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

        if (playerIdFeature != null) {
            return "&7[" + playerIdFeature.getFormattedId(player) + "] &f" + player.getName();
        }

        return "&f" + player.getName();
    }

    public String getDisplayModeName() {
        if (redLightGreenLightMode != null && redLightGreenLightMode.isActive()) {
            return "Red Light Green Light";
        }

        if (honeycombActive || !honeycombCompletedPlayers.isEmpty() || !honeycombEliminatedPlayers.isEmpty()) {
            return "Shape Honeycomb";
        }

        if (nightPvpActive) {
            return "Night Fight";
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

        if (honeycombActive) {
            return "Pattern";
        }

        if (nightPvpActive) {
            return "PVP";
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

        return displayTimeLeft;
    }

    public String getDisplayStatus(Player player) {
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
        if (!nightPvpActive || !gamePlayers.contains(player.getUniqueId())) {
            return;
        }

        nightEliminatedPlayers.add(player.getUniqueId());
    }

    public boolean isNightPvpActive() {
        return nightPvpActive;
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
            sendGameMessage("&c[SYSTEM]&f:&e Thanks for playing!");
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
            sendGameMessage("&c[SYSTEM]&f:&e We hope you enjoy the upcoming games!");
            Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                @Override
                public void run() {
                    sendGameMessage("&c[SYSTEM]&f:&e Be aware, this night will be dark.");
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
            sendGameMessage("&c[SYSTEM]&f:&e Some people are not brave enough.");
            Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                @Override
                public void run() {
                    sendGameMessage("&c[SYSTEM]&f:&e But the brave have chosen correctly.");
                    Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                        @Override
                        public void run() {
                            sendGameMessage("&c[SYSTEM]&f:&e Let's continue the game.");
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
        for (int patternSlot : HONEYCOMB_PATTERN_SLOTS) {
            if (patternSlot == slot) {
                return true;
            }
        }

        return false;
    }

    private void prepareNightPvp() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!gamePlayers.contains(player.getUniqueId())) {
                continue;
            }

            player.setGameMode(GameMode.ADVENTURE);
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
        nightPvpActive = true;
        displayTimeLeft = NIGHT_PVP_SECONDS + "s";
        nightEliminatedPlayers.clear();
        setGameWorldPvp(true);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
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
                sendGameActionBar("&cNight fight: &f" + secondsLeft + "s");
                secondsLeft--;
            }
        }, 0L, 20L);
    }

    private void finishNightPvp() {
        nightPvpActive = false;
        setGameWorldPvp(false);
        sendGameMessage("&c[SYSTEM]&f:&e STOP!");
        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
            @Override
            public void run() {
                sendGameMessage("&c[SYSTEM]&f:&e " + nightEliminatedPlayers.size() + " players have been eliminated.");
                Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                    @Override
                    public void run() {
                        sendGameMessage("&c[SYSTEM]&f:&e Congratulations. You survived and are ready for the next game.");
                        Bukkit.getScheduler().runTaskLater(gameWorldFeature.getPlugin(), new Runnable() {
                            @Override
                            public void run() {
                                sendGameMessage("&c[SYSTEM]&f:&e I will be back soon.");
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
                    sendGameActionBar("&eWaiting for next game...");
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

        for (int slot : HONEYCOMB_PATTERN_SLOTS) {
            inventory.setItem(slot, createGuiItem(Material.HONEYCOMB, "&ePattern"));
        }

        return inventory;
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
            if (correctSlots.size() >= HONEYCOMB_PATTERN_SLOTS.length) {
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
        player.setGameMode(GameMode.SPECTATOR);
        Location location = player.getLocation();
        if (location.getWorld() != null) {
            location.getWorld().strikeLightningEffect(location);
            location.getWorld().playSound(location, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0F, 1.0F);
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

    private void sendGameActionBar(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (gamePlayers.contains(player.getUniqueId())) {
                Utils.sendActionBar(player, message);
            }
        }
    }

    private void setGameWorldPvp(boolean enabled) {
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        if (world != null) {
            world.setPVP(enabled);
        }
    }

    private void cancelStartTask() {
        if (startTask != null) {
            startTask.cancel();
            startTask = null;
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

    public void startMode(int mode) {
        if (mode == 1 && redLightGreenLightMode != null) {
            redLightGreenLightMode.start();
        }
    }

    public RedLightGreenLightMode getRedLightGreenLightMode() {
        return redLightGreenLightMode;
    }

    public boolean spectatePlayer(Player spectator, Player target) {
        return redLightGreenLightMode != null && redLightGreenLightMode.spectate(spectator, target);
    }

    public RedLightGreenLightMode getModeStatus() {
        return redLightGreenLightMode;
    }

}
