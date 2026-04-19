package fun.arman.commands;

import fun.arman.managers.PluginManager;
import fun.arman.utils.Utils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class PlayerIdCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("random")) {
            if (!sender.hasPermission("squidgame.playerid.random")) {
                sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
                return true;
            }

            PluginManager.getInstance().randomizePlayerIds();
            sender.sendMessage(Utils.colorize("&aRandomized online player IDs."));
            return true;
        }

        sender.sendMessage(Utils.colorize("&dSquidGame &7- &fUse &b/" + label + " random"));
        return true;
    }
}
