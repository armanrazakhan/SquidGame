package fun.arman.features.gameworld;

import fun.arman.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class GameWorldFeature {
    public static final String WORLD_NAME = "world";
    private static final double SPAWN_X = 100.0D;
    private static final double SPAWN_Y = 100.0D;
    private static final double SPAWN_Z = -198.0D;
    private static final double REST_ROOM_X = 40.5D;
    private static final double REST_ROOM_Y = 70.0D;
    private static final double REST_ROOM_Z = -44.5D;
    private static final double HONEYCOMB_X = 118.0D;
    private static final double HONEYCOMB_Y = 31.0D;
    private static final double HONEYCOMB_Z = -31.0D;
    private static final double GLASS_BRIDGE_X = 91.0D;
    private static final double GLASS_BRIDGE_Y = 37.0D;
    private static final double GLASS_BRIDGE_Z = 56.0D;
    private static final String DEFAULT_REGION = "Spawn";
    private static final String UNKNOWN_REGION = "null";
    private static final String REST_ROOM_REGION = "Rest Room";
    private static final String RED_LIGHT_GREEN_LIGHT_REGION = "Red Light Green Light";
    private static final String HONEYCOMB_REGION = "Shape Cutting Honeycomb";
    private static final String GLASS_BRIDGE_REGION = "Glass Bridge";

    private final JavaPlugin plugin;

    public GameWorldFeature(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public JavaPlugin getPlugin() {
        return plugin;
    }

    public void applyWorldRules() {
        World world = Bukkit.getWorld(WORLD_NAME);
        if (world == null) {
            return;
        }

        world.setPVP(false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
    }

    public void teleportToSpawn(Player player) {
        World world = Bukkit.getWorld(WORLD_NAME);
        if (world == null) {
            player.sendMessage(Utils.colorize("&cSquidGame world is not loaded."));
            player.sendMessage(Utils.colorize("&7Add/load a world named &f" + WORLD_NAME + " &7first."));
            return;
        }

        player.teleport(getGameSpawn(world));
    }

    public void teleportToRestRoom(Player player) {
        World world = Bukkit.getWorld(WORLD_NAME);
        if (world == null) {
            player.sendMessage(Utils.colorize("&cSquidGame world is not loaded."));
            player.sendMessage(Utils.colorize("&7Add/load a world named &f" + WORLD_NAME + " &7first."));
            return;
        }

        player.teleport(getRestRoomSpawn(world));
    }

    public Location getSpawnLocation() {
        World world = Bukkit.getWorld(WORLD_NAME);
        if (world == null) {
            return null;
        }

        return getGameSpawn(world);
    }

    public static boolean isGameWorld(World world) {
        return world != null && WORLD_NAME.equalsIgnoreCase(world.getName());
    }

    public static Location getGameSpawn(World world) {
        return new Location(world, SPAWN_X, SPAWN_Y, SPAWN_Z, 0.0F, 0.0F);
    }

    public static Location getRestRoomSpawn(World world) {
        return new Location(world, REST_ROOM_X, REST_ROOM_Y, REST_ROOM_Z, 0.0F, 0.0F);
    }

    public static Location getHoneycombSpawn(World world) {
        return new Location(world, HONEYCOMB_X, HONEYCOMB_Y, HONEYCOMB_Z, 0.0F, 0.0F);
    }

    public static Location getGlassBridgeSpawn(World world) {
        return new Location(world, GLASS_BRIDGE_X + 0.5D, GLASS_BRIDGE_Y, GLASS_BRIDGE_Z + 0.5D, 0.0F, 0.0F);
    }

    public static String getRegionName(Location location) {
        if (location == null || !isGameWorld(location.getWorld())) {
            return UNKNOWN_REGION;
        }

        if (isSpawn(location)) {
            return DEFAULT_REGION;
        }

        if (isInside(location, 16, 70, -25, 63, 95, -74)) {
            return REST_ROOM_REGION;
        }

        if (isInside(location, 55, 113, 37, 170, 92, 5)) {
            return RED_LIGHT_GREEN_LIGHT_REGION;
        }

        if (isHoneycomb(location)) {
            return HONEYCOMB_REGION;
        }

        if (isGlassBridge(location)) {
            return GLASS_BRIDGE_REGION;
        }

        return UNKNOWN_REGION;
    }

    public static boolean isSpawn(Location location) {
        return location != null
            && isGameWorld(location.getWorld())
            && isInside(location, 111, 110, -177, 89, 99, -218);
    }

    public static boolean isRestRoom(Location location) {
        return location != null
            && isGameWorld(location.getWorld())
            && isInside(location, 16, 70, -25, 63, 95, -74);
    }

    public static boolean isHoneycomb(Location location) {
        return location != null
            && isGameWorld(location.getWorld())
            && isInside(location, 122, 54, -9, 78, 30, -53);
    }

    public static boolean isGlassBridge(Location location) {
        return location != null
            && isGameWorld(location.getWorld())
            && isInside(location, 70, 47, 128, 113, -7, 58);
    }

    private static boolean isInside(Location location, int x1, int y1, int z1, int x2, int y2, int z2) {
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();

        return x >= Math.min(x1, x2) && x <= Math.max(x1, x2)
            && y >= Math.min(y1, y2) && y <= Math.max(y1, y2)
            && z >= Math.min(z1, z2) && z <= Math.max(z1, z2);
    }
}
