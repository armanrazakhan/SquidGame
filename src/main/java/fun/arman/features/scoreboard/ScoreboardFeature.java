package fun.arman.features.scoreboard;

import fun.arman.features.gameworld.GameWorldFeature;
import fun.arman.features.playerid.PlayerIdFeature;
import fun.arman.managers.PluginManager;
import fun.arman.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public class ScoreboardFeature {
    private static final String OBJECTIVE_NAME = "squidgame";
    private static final String HIDDEN_NAMETAG_TEAM = "sg_hidden_names";
    private static final String TITLE = "&6&lSquidGame";
    private static final long UPDATE_INTERVAL_TICKS = 20L;
    private static final String SERVER_IP_PATH = "server-ip";
    private static final String[] LINE_ENTRIES = {
        ChatColor.BLACK.toString(),
        ChatColor.DARK_BLUE.toString(),
        ChatColor.DARK_GREEN.toString(),
        ChatColor.DARK_AQUA.toString(),
        ChatColor.DARK_RED.toString(),
        ChatColor.DARK_PURPLE.toString(),
        ChatColor.GOLD.toString(),
        ChatColor.GRAY.toString(),
        ChatColor.DARK_GRAY.toString(),
        ChatColor.BLUE.toString(),
        ChatColor.GREEN.toString(),
        ChatColor.AQUA.toString(),
        ChatColor.RED.toString(),
        ChatColor.LIGHT_PURPLE.toString(),
        ChatColor.YELLOW.toString(),
        ChatColor.WHITE.toString()
    };

    private final JavaPlugin plugin;
    private final PlayerIdFeature playerIdFeature;
    private BukkitTask updateTask;

    public ScoreboardFeature(JavaPlugin plugin, PlayerIdFeature playerIdFeature) {
        this.plugin = plugin;
        this.playerIdFeature = playerIdFeature;
    }

    public void start() {
        if (updateTask != null) {
            return;
        }

        applyToOnlinePlayers();
        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                updateAll();
            }
        }, 0L, UPDATE_INTERVAL_TICKS);
    }

    public void stop() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            clear(player);
        }
    }

    public void apply(Player player) {
        Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = scoreboard.registerNewObjective(OBJECTIVE_NAME, "dummy");
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.setDisplayName(Utils.colorize(TITLE));

        String[] lines = getLines(player);
        for (int index = 0; index < lines.length && index < LINE_ENTRIES.length; index++) {
            int score = lines.length - index;
            setLine(scoreboard, objective, index, score, lines[index]);
        }

        hidePlayerNameTags(scoreboard);
        player.setScoreboard(scoreboard);
    }

    public void clear(Player player) {
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    public void update(Player player) {
        Scoreboard scoreboard = player.getScoreboard();
        Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            apply(player);
            return;
        }

        objective.setDisplayName(Utils.colorize(TITLE));

        String[] lines = getLines(player);
        for (int index = 0; index < lines.length && index < LINE_ENTRIES.length; index++) {
            int score = lines.length - index;
            updateLine(scoreboard, objective, index, score, lines[index]);
        }

        hidePlayerNameTags(scoreboard);
    }

    public void updateAll() {
        playerIdFeature.updateOnlineNameTags();
        PluginManager.getInstance().updateTabList();
        for (Player player : Bukkit.getOnlinePlayers()) {
            update(player);
        }
    }

    private void applyToOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            apply(player);
        }
    }

    private void setLine(Scoreboard scoreboard, Objective objective, int index, int score, String text) {
        Team team = scoreboard.getTeam(getTeamName(index));
        if (team == null) {
            team = scoreboard.registerNewTeam(getTeamName(index));
        }

        String entry = LINE_ENTRIES[index];
        if (!team.hasEntry(entry)) {
            team.addEntry(entry);
        }

        applyText(team, text);
        objective.getScore(entry).setScore(score);
    }

    private void updateLine(Scoreboard scoreboard, Objective objective, int index, int score, String text) {
        Team team = scoreboard.getEntryTeam(LINE_ENTRIES[index]);
        if (team == null) {
            setLine(scoreboard, objective, index, score, text);
            return;
        }

        applyText(team, text);
        objective.getScore(LINE_ENTRIES[index]).setScore(score);
    }

    private void applyText(Team team, String text) {
        String[] parts = Utils.splitScoreboardText(text);
        team.setPrefix(parts[0]);
        team.setSuffix(parts[1]);
    }

    private void hidePlayerNameTags(Scoreboard scoreboard) {
        Team team = scoreboard.getTeam(HIDDEN_NAMETAG_TEAM);
        if (team == null) {
            team = scoreboard.registerNewTeam(HIDDEN_NAMETAG_TEAM);
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
        }

        team.setAllowFriendlyFire(true);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!team.hasEntry(player.getName())) {
                team.addEntry(player.getName());
            }
        }
    }

    private String[] getLines(Player player) {
        PluginManager manager = PluginManager.getInstance();

        return new String[] {
            "&6&m--------------------",
            "&aName: &f" + player.getName(),
            "&aID: &f" + playerIdFeature.getFormattedId(player),
            "",
            "&aMode: &f" + manager.getDisplayModeName(),
            "&aPhase: &f" + manager.getDisplayPhaseName(),
            "&aTime: &f" + manager.getDisplayTimeLeft(),
            "&aStatus: &f" + manager.getDisplayStatus(player),
            "",
            "&aAlive: &f" + manager.getAliveGamePlayers() + "&7/&f" + Bukkit.getOnlinePlayers().size(),
            "&aRegion: &f" + GameWorldFeature.getRegionName(player.getLocation()),
            "&aPing: &f" + Utils.formatPing(player),
            "",
            "&6&m--------------------",
            "&aServer: &f" + getServerIp()
        };
    }

    private String getTeamName(int index) {
        return "sg_line_" + index;
    }

    private String getServerIp() {
        return plugin.getConfig().getString(SERVER_IP_PATH, "devtest.arman");
    }
}
