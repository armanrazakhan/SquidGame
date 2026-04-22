package fun.arman.commands;

import fun.arman.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class HealCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("squidgame.heal")) {
            sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
            return true;
        }

        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(Utils.colorize("&cUse /heal <player> from console."));
                return true;
            }

            target = (Player) sender;
        } else {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(Utils.colorize("&cPlayer not found."));
                return true;
            }
        }

        heal(target);
        target.sendMessage(Utils.colorize("&aYou have been healed."));
        if (!target.equals(sender)) {
            sender.sendMessage(Utils.colorize("&aHealed &f" + target.getName() + "&a."));
        }

        return true;
    }

    private void heal(Player player) {
        double maxHealth = player.getAttribute(Attribute.MAX_HEALTH) == null ? 20.0D : player.getAttribute(Attribute.MAX_HEALTH).getValue();
        player.setHealth(Math.min(maxHealth, player.getMaxHealth()));
        player.setFoodLevel(20);
        player.setSaturation(20.0F);
        player.setFireTicks(0);
    }
}
