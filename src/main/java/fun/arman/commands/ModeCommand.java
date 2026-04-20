package fun.arman.commands;

import fun.arman.managers.PluginManager;
import fun.arman.utils.Utils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class ModeCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("squidgame.mode")) {
            sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
            return true;
        }

        if (args.length != 1) {
            sender.sendMessage(Utils.colorize("&cUse /mode 1, /mode 2, /mode 3, or /mode 4."));
            return true;
        }

        int mode = parseMode(args[0]);
        if (mode == -1 || !PluginManager.getInstance().startMode(mode)) {
            sender.sendMessage(Utils.colorize("&cUse /mode 1, /mode 2, /mode 3, or /mode 4."));
            return true;
        }

        sender.sendMessage(Utils.colorize("&aStarted " + getModeName(mode) + "."));
        return true;
    }

    private int parseMode(String input) {
        try {
            int mode = Integer.parseInt(input);
            return mode >= 1 && mode <= 4 ? mode : -1;
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private String getModeName(int mode) {
        if (mode == 1) {
            return "Red Light Green Light";
        }

        if (mode == 2) {
            return "Dark Night";
        }

        if (mode == 3) {
            return "Honeycomb";
        }

        return "Glass Bridge";
    }
}
