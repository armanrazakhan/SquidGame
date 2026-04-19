package fun.arman.features.playerid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public class PlayerIdFeature {
    public static final int MIN_ID = 1;
    public static final int MAX_ID = 50;

    private final Map<UUID, Integer> playerIds = new HashMap<UUID, Integer>();
    private final Map<UUID, ArmorStand> nameTags = new HashMap<UUID, ArmorStand>();

    public void assign(Player player) {
        if (playerIds.containsKey(player.getUniqueId())) {
            updateNameTag(player);
            return;
        }

        Integer nextId = findAvailableId();
        if (nextId != null) {
            playerIds.put(player.getUniqueId(), nextId);
            updateNameTag(player);
        }
    }

    public void clear() {
        playerIds.clear();
        clearNameTags();
    }

    public void randomizeOnlinePlayers() {
        List<Integer> ids = new ArrayList<Integer>();
        for (int id = MIN_ID; id <= MAX_ID; id++) {
            ids.add(id);
        }

        Collections.shuffle(ids);
        playerIds.clear();

        int index = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (index >= ids.size()) {
                return;
            }

            playerIds.put(player.getUniqueId(), ids.get(index));
            updateNameTag(player);
            index++;
        }
    }

    public void updateOnlineNameTags() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            updateNameTag(player);
        }
    }

    public void removeNameTag(Player player) {
        if (player == null) {
            return;
        }

        ArmorStand nameTag = nameTags.remove(player.getUniqueId());
        if (nameTag != null && !nameTag.isDead()) {
            nameTag.remove();
        }
    }

    public int getId(Player player) {
        Integer id = playerIds.get(player.getUniqueId());
        if (id == null) {
            assign(player);
            id = playerIds.get(player.getUniqueId());
        }

        return id == null ? -1 : id.intValue();
    }

    public String getFormattedId(Player player) {
        int id = getId(player);
        if (id < MIN_ID) {
            return "N/A";
        }

        return String.valueOf(id);
    }

    public boolean isServerFull() {
        return Bukkit.getOnlinePlayers().size() >= MAX_ID;
    }

    public boolean canJoin(UUID uniqueId) {
        if (Bukkit.getOnlinePlayers().size() >= MAX_ID) {
            return false;
        }

        return playerIds.containsKey(uniqueId) || findAvailableId() != null;
    }

    private Integer findAvailableId() {
        Set<Integer> usedIds = new HashSet<Integer>(playerIds.values());
        for (int id = MIN_ID; id <= MAX_ID; id++) {
            if (!usedIds.contains(id)) {
                return id;
            }
        }

        return null;
    }

    private void updateNameTag(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }

        String id = getFormattedId(player);
        ArmorStand nameTag = nameTags.get(player.getUniqueId());
        if (!isValidNameTag(player, nameTag)) {
            removeNameTag(player);
            nameTag = spawnNameTag(player);
            nameTags.put(player.getUniqueId(), nameTag);
        }

        nameTag.setCustomName(id);
        nameTag.setCustomNameVisible(true);
    }

    private ArmorStand spawnNameTag(Player player) {
        Location location = player.getLocation();
        ArmorStand nameTag = (ArmorStand) location.getWorld().spawnEntity(location, EntityType.ARMOR_STAND);
        nameTag.setVisible(false);
        nameTag.setMarker(true);
        nameTag.setGravity(false);
        nameTag.setInvulnerable(true);
        nameTag.setCollidable(false);
        nameTag.setSmall(true);
        nameTag.setPersistent(false);
        player.addPassenger(nameTag);
        return nameTag;
    }

    private boolean isValidNameTag(Player player, ArmorStand nameTag) {
        if (nameTag == null || nameTag.isDead() || !nameTag.isValid()) {
            return false;
        }

        if (nameTag.getWorld() != player.getWorld()) {
            return false;
        }

        for (Entity passenger : player.getPassengers()) {
            if (passenger.getUniqueId().equals(nameTag.getUniqueId())) {
                return true;
            }
        }

        return false;
    }

    private void clearNameTags() {
        for (ArmorStand nameTag : nameTags.values()) {
            if (nameTag != null && !nameTag.isDead()) {
                nameTag.remove();
            }
        }

        nameTags.clear();
    }
}
