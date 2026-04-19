package fun.arman.managers;

import fun.arman.utils.Utils;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public class ScoreboardManager {
    private static final String OBJECTIVE_NAME = "squidgame";
    private static final String HEADER_ENTRY = ChatColor.LIGHT_PURPLE.toString();
    private static final String DASH_ENTRY = ChatColor.GRAY.toString();
    private static final String PING_ENTRY = ChatColor.AQUA.toString();
    private static final String DASH_ENTRY1 = ChatColor.GRAY.toString();
    private static final String IP_ENTRY = ChatColor.DARK_PURPLE.toString();


    private final JavaPlugin plugin;
    private final String serverVersion;
    private BukkitTask updateTask;

    public ScoreboardManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.serverVersion = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
    }

    public void start() {
        applyToOnlinePlayers();
        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                updateAll();
            }
        }, 0L, 20L);
    }

    public void stop() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            updateTab(player, "", "");
        }
    }

    public void apply(Player player) {
        Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = scoreboard.registerNewObjective(OBJECTIVE_NAME, "dummy");
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.setDisplayName(Utils.colorize("&d&lSquidGame"));

        setLine(scoreboard, objective, 3, DASH_ENTRY, "&7 ");
        setLine(scoreboard, objective, 2, PING_ENTRY, "&bPing: &a" + formatPing(player));
        setLine(scoreboard, objective, 1, DASH_ENTRY1, "&7 ");
        setLine(scoreboard, objective, 0, IP_ENTRY, "&dDevTest.arman");

        player.setScoreboard(scoreboard);
        updateTab(player);
    }

    public void remove(Player player) {
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    public void update(Player player) {
        Scoreboard scoreboard = player.getScoreboard();
        Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            apply(player);
            return;
        }

        objective.setDisplayName(Utils.colorize("&d&lSquidGame"));
        updateLine(scoreboard, DASH_ENTRY, "&7 ");
        updateLine(scoreboard, PING_ENTRY, "&bPing: &a" + formatPing(player));
        updateLine(scoreboard, DASH_ENTRY1, "&7 ");
        updateLine(scoreboard, IP_ENTRY, "&dDevTest.arman");
        updateTab(player);
    }

    public void updateAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            update(player);
        }
    }

    private void applyToOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            apply(player);
        }
    }

    private void setLine(Scoreboard scoreboard, Objective objective, int score, String entry, String text) {
        Team team = scoreboard.registerNewTeam("line" + score);
        team.addEntry(entry);
        applyText(team, text);
        objective.getScore(entry).setScore(score);
    }

    private void updateLine(Scoreboard scoreboard, String entry, String text) {
        Team team = scoreboard.getEntryTeam(entry);
        if (team != null) {
            applyText(team, text);
        }
    }

    private void applyText(Team team, String text) {
        String colored = Utils.colorize(text);
        int splitIndex = Math.min(16, colored.length());
        String prefix = colored.substring(0, splitIndex);
        String suffix = "";

        if (colored.length() > splitIndex) {
            suffix = ChatColor.getLastColors(prefix) + colored.substring(splitIndex, Math.min(colored.length(), splitIndex + 16));
        }

        team.setPrefix(prefix);
        team.setSuffix(suffix);
    }

    private String formatPing(Player player) {
        int ping = getPing(player);
        if (ping < 0) {
            return "N/A";
        }

        return ping + "ms";
    }

    private int getPing(Player player) {
        try {
            Method getHandle = player.getClass().getMethod("getHandle");
            Object handle = getHandle.invoke(player);
            Field ping = handle.getClass().getField("ping");
            return ping.getInt(handle);
        } catch (Exception ignored) {
            return -1;
        }
    }

    private void updateTab(Player player) {
        updateTab(player, "&d&lSquidGame", "&bPing: &a" + formatPing(player));
    }

    private void updateTab(Player player, String header, String footer) {
        try {
            Class<?> chatSerializer = Class.forName("net.minecraft.server." + serverVersion + ".IChatBaseComponent$ChatSerializer");
            Class<?> packetClass = Class.forName("net.minecraft.server." + serverVersion + ".PacketPlayOutPlayerListHeaderFooter");
            Object headerComponent = chatSerializer.getMethod("a", String.class).invoke(null, toJsonText(Utils.colorize(header)));
            Object footerComponent = chatSerializer.getMethod("a", String.class).invoke(null, toJsonText(Utils.colorize(footer)));
            Object packet = packetClass.getConstructor(Class.forName("net.minecraft.server." + serverVersion + ".IChatBaseComponent")).newInstance(headerComponent);

            Field footerField = packetClass.getDeclaredField("b");
            footerField.setAccessible(true);
            footerField.set(packet, footerComponent);

            Object handle = player.getClass().getMethod("getHandle").invoke(player);
            Object playerConnection = handle.getClass().getField("playerConnection").get(handle);
            playerConnection.getClass().getMethod("sendPacket", Class.forName("net.minecraft.server." + serverVersion + ".Packet")).invoke(playerConnection, packet);
        } catch (Exception ignored) {
            // Tab headers are cosmetic, so scoreboard updates should continue if a fork changes packet internals.
        }
    }

    private String toJsonText(String text) {
        return "{\"text\":\"" + escapeJson(text) + "\"}";
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
