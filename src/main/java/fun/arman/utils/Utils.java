package fun.arman.utils;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class Utils {
    private static final int SCOREBOARD_PART_LIMIT = 16;
    
    public static String colorize(String msg) {
        if (msg == null) {
            return "";
        }

        return ChatColor.translateAlternateColorCodes('&', msg);
    }

    public static String formatPing(Player player) {
        int ping = getPing(player);
        if (ping < 0) {
            return "N/A";
        }

        return ping + "ms";
    }

    public static int getPing(Player player) {
        if (player == null) {
            return -1;
        }

        return player.getPing();
    }

    public static String[] splitScoreboardText(String text) {
        String colored = colorize(text);
        if (colored.length() <= SCOREBOARD_PART_LIMIT) {
            return new String[] { colored, "" };
        }

        int splitIndex = SCOREBOARD_PART_LIMIT;
        if (colored.charAt(splitIndex - 1) == ChatColor.COLOR_CHAR) {
            splitIndex--;
        }

        String prefix = colored.substring(0, splitIndex);
        String suffix = ChatColor.getLastColors(prefix) + colored.substring(splitIndex);

        if (suffix.length() > SCOREBOARD_PART_LIMIT) {
            suffix = suffix.substring(0, SCOREBOARD_PART_LIMIT);
        }

        return new String[] { prefix, suffix };
    }

    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        player.sendTitle(colorize(title), colorize(subtitle), fadeIn, stay, fadeOut);
    }

    public static void sendActionBar(Player player, String message) {
        player.sendActionBar(colorize(message));
    }
}
