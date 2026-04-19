package fun.arman.commands;

import fun.arman.managers.PluginManager;
import fun.arman.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SpectatorCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        Player player = (Player) sender;
        if (args.length != 1) {
            player.sendMessage(Utils.colorize("&cUse /spec <player>"));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            player.sendMessage(Utils.colorize("&cThat player is not online."));
            return true;
        }

        if (!PluginManager.getInstance().spectatePlayer(player, target)) {
            player.sendMessage(Utils.colorize("&cYou can only spectate alive players after elimination."));
        }

        return true;
    }
}
