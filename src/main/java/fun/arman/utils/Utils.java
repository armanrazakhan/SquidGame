package fun.arman.utils;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Map;

public class Utils {
    private static final int SCOREBOARD_PART_LIMIT = 16;
    private static final Map<Character, Character> SMALL_CAPS_MAP = new HashMap<>();
    
    static {
        SMALL_CAPS_MAP.put('A', 'ᴀ');
        SMALL_CAPS_MAP.put('B', 'ʙ');
        SMALL_CAPS_MAP.put('C', 'ᴄ');
        SMALL_CAPS_MAP.put('D', 'ᴅ');
        SMALL_CAPS_MAP.put('E', 'ᴇ');
        SMALL_CAPS_MAP.put('F', 'ꜰ');
        SMALL_CAPS_MAP.put('G', 'ɢ');
        SMALL_CAPS_MAP.put('H', 'ʜ');
        SMALL_CAPS_MAP.put('I', 'ɪ');
        SMALL_CAPS_MAP.put('J', 'ᴊ');
        SMALL_CAPS_MAP.put('K', 'ᴋ');
        SMALL_CAPS_MAP.put('L', 'ʟ');
        SMALL_CAPS_MAP.put('M', 'ᴍ');
        SMALL_CAPS_MAP.put('N', 'ɴ');
        SMALL_CAPS_MAP.put('O', 'ᴏ');
        SMALL_CAPS_MAP.put('P', 'ᴘ');
        SMALL_CAPS_MAP.put('Q', 'ǫ');
        SMALL_CAPS_MAP.put('R', 'ʀ');
        SMALL_CAPS_MAP.put('S', 'ꜱ');
        SMALL_CAPS_MAP.put('T', 'ᴛ');
        SMALL_CAPS_MAP.put('U', 'ᴜ');
        SMALL_CAPS_MAP.put('V', 'ᴠ');
        SMALL_CAPS_MAP.put('W', 'ᴡ');
        SMALL_CAPS_MAP.put('X', 'x');
        SMALL_CAPS_MAP.put('Y', 'ʏ');
        SMALL_CAPS_MAP.put('Z', 'ᴢ');
        SMALL_CAPS_MAP.put('a', 'ᴀ');
        SMALL_CAPS_MAP.put('b', 'ʙ');
        SMALL_CAPS_MAP.put('c', 'ᴄ');
        SMALL_CAPS_MAP.put('d', 'ᴅ');
        SMALL_CAPS_MAP.put('e', 'ᴇ');
        SMALL_CAPS_MAP.put('f', 'ꜰ');
        SMALL_CAPS_MAP.put('g', 'ɢ');
        SMALL_CAPS_MAP.put('h', 'ʜ');
        SMALL_CAPS_MAP.put('i', 'ɪ');
        SMALL_CAPS_MAP.put('j', 'ᴊ');
        SMALL_CAPS_MAP.put('k', 'ᴋ');
        SMALL_CAPS_MAP.put('l', 'ʟ');
        SMALL_CAPS_MAP.put('m', 'ᴍ');
        SMALL_CAPS_MAP.put('n', 'ɴ');
        SMALL_CAPS_MAP.put('o', 'ᴏ');
        SMALL_CAPS_MAP.put('p', 'ᴘ');
        SMALL_CAPS_MAP.put('q', 'ǫ');
        SMALL_CAPS_MAP.put('r', 'ʀ');
        SMALL_CAPS_MAP.put('s', 'ꜱ');
        SMALL_CAPS_MAP.put('t', 'ᴛ');
        SMALL_CAPS_MAP.put('u', 'ᴜ');
        SMALL_CAPS_MAP.put('v', 'ᴠ');
        SMALL_CAPS_MAP.put('w', 'ᴡ');
        SMALL_CAPS_MAP.put('x', 'x');
        SMALL_CAPS_MAP.put('y', 'ʏ');
        SMALL_CAPS_MAP.put('z', 'ᴢ');
    }
    
    public static String colorize(String msg) {
        if (msg == null) {
            return "";
        }

        String colored = ChatColor.translateAlternateColorCodes('&', msg);
        return toSmallCaps(colored);
    }

    public static String toSmallCaps(String text) {
        if (text == null) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§') {
                sb.append(c);
                if (i + 1 < text.length()) {
                    sb.append(text.charAt(i + 1));
                    i++; // skip the color code character
                }
            } else {
                sb.append(SMALL_CAPS_MAP.getOrDefault(c, c));
            }
        }
        return sb.toString();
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
