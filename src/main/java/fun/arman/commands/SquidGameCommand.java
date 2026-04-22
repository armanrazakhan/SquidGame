package fun.arman.commands;

import fun.arman.managers.PluginManager;
import fun.arman.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import fun.arman.features.gameworld.GameWorldFeature;

public class SquidGameCommand implements CommandExecutor {
    private final JavaPlugin plugin;

    public SquidGameCommand(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("help")) {
            sendHelp(sender, label);
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("squidgame.reload")) {
                sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
                return true;
            }

            plugin.reloadConfig();
            PluginManager.getInstance().refreshScoreboard();
            sender.sendMessage(Utils.colorize("&aSquidGame config reloaded."));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("pvpdebug")) {
            if (!sender.hasPermission("squidgame.mode")) {
                sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
                return true;
            }

            boolean enabled = PluginManager.getInstance().togglePvpDebug();
            sender.sendMessage(Utils.colorize("&aPVP debug is now " + (enabled ? "&fON" : "&cOFF") + "&a."));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("pvpstatus")) {
            if (!sender.hasPermission("squidgame.mode")) {
                sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
                return true;
            }

            sendPvpStatus(sender);
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("pvpon")) {
            if (!sender.hasPermission("squidgame.mode")) {
                sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
                return true;
            }

            boolean accepted = PluginManager.getInstance().forceGameWorldPvp(true);
            sender.sendMessage(Utils.colorize("&aForced game world PVP on. Accepted by Bukkit: &f" + accepted));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("start")) {
            if (!sender.hasPermission("squidgame.start")) {
                sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
                return true;
            }

            if (!PluginManager.getInstance().startGame()) {
                sender.sendMessage(Utils.colorize("&cA game is already running."));
                return true;
            }

            sender.sendMessage(Utils.colorize("&aSquidGame starting in 15 seconds."));
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("mode")) {
            if (!sender.hasPermission("squidgame.mode")) {
                sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
                return true;
            }

            int mode = parseMode(args[1]);
            if (mode == -1 || !PluginManager.getInstance().startMode(mode)) {
                sender.sendMessage(Utils.colorize("&cUse /" + label + " mode 1, /" + label + " mode 2, /" + label + " mode 3, or /" + label + " mode 4."));
                return true;
            }

            sender.sendMessage(Utils.colorize("&aStarted " + getModeName(mode) + "."));
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("gb")) {
            if (!sender.hasPermission("squidgame.mode")) {
                sender.sendMessage(Utils.colorize("&cYou do not have permission to use this command."));
                return true;
            }

            int survivorCount = parseGlassBridgeSurvivors(args[1]);
            if (survivorCount == -1) {
                sender.sendMessage(Utils.colorize("&cUse /" + label + " gb <0-10>. 0 means everyone must pass on their own."));
                return true;
            }

            PluginManager.getInstance().setGlassBridgeFinalSafeSurvivors(survivorCount);
            sender.sendMessage(Utils.colorize("&aGlass Bridge final safe survivor count set to &f" + survivorCount + "&a."));
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("vote")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(Utils.colorize("&cOnly players can vote."));
                return true;
            }

            if (args[1].equalsIgnoreCase("yes")) {
                PluginManager.getInstance().voteContinue((Player) sender, true);
                return true;
            }

            if (args[1].equalsIgnoreCase("no")) {
                PluginManager.getInstance().voteContinue((Player) sender, false);
                return true;
            }

            sender.sendMessage(Utils.colorize("&cUse /" + label + " vote yes or /" + label + " vote no."));
            return true;
        }

        sendHelp(sender, label);
        return true;
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(Utils.colorize("&7&m--------------------"));
        sender.sendMessage(Utils.colorize("&d&lSquidGame &fCommands"));
        sender.sendMessage(Utils.colorize("&b/" + label + " help &7- &fShow this command list."));
        sender.sendMessage(Utils.colorize("&b/" + label + " reload &7- &fReload config and scoreboard IP."));
        sender.sendMessage(Utils.colorize("&b/" + label + " start &7- &fStart a 15 second Rest Room countdown."));
        sender.sendMessage(Utils.colorize("&b/" + label + " mode 1 &7- &fStart Red Light Green Light."));
        sender.sendMessage(Utils.colorize("&b/" + label + " mode 2 &7- &fStart Dark Night."));
        sender.sendMessage(Utils.colorize("&b/" + label + " mode 3 &7- &fStart Honeycomb."));
        sender.sendMessage(Utils.colorize("&b/" + label + " mode 4 &7- &fStart Glass Bridge."));
        sender.sendMessage(Utils.colorize("&b/" + label + " gb <0-10> &7- &fSet Glass Bridge final safe count."));
        sender.sendMessage(Utils.colorize("&b/" + label + " pvpdebug &7- &fToggle PVP hit diagnostics."));
        sender.sendMessage(Utils.colorize("&b/" + label + " pvpstatus &7- &fShow current PVP state."));
        sender.sendMessage(Utils.colorize("&b/" + label + " pvpon &7- &fForce game world PVP on."));
        sender.sendMessage(Utils.colorize("&b/" + label + " vote yes/no &7- &fVote after a game."));
        sender.sendMessage(Utils.colorize("&b/sgid random &7- &fRandomize online player IDs."));
        sender.sendMessage(Utils.colorize("&7&m--------------------"));
    }

    private int parseMode(String input) {
        try {
            int mode = Integer.parseInt(input);
            return mode >= 1 && mode <= 4 ? mode : -1;
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private int parseGlassBridgeSurvivors(String input) {
        try {
            int survivorCount = Integer.parseInt(input);
            return survivorCount >= 0 && survivorCount <= 10 ? survivorCount : -1;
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

    private void sendPvpStatus(CommandSender sender) {
        PluginManager manager = PluginManager.getInstance();
        World beforeWorld = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        boolean beforePvp = beforeWorld != null && beforeWorld.getPVP();
        manager.ensureCombatWorldPvp();
        World world = Bukkit.getWorld(GameWorldFeature.WORLD_NAME);
        boolean afterPvp = world != null && world.getPVP();
        sender.sendMessage(Utils.colorize("&7&m--------------------"));
        sender.sendMessage(Utils.colorize("&c&lPVP Status"));
        sender.sendMessage(Utils.colorize("&7Mode: &f" + manager.getDisplayModeName()));
        sender.sendMessage(Utils.colorize("&7Phase: &f" + manager.getDisplayPhaseName()));
        sender.sendMessage(Utils.colorize("&7Combat active: &f" + manager.isCombatPvpActive()));
        sender.sendMessage(Utils.colorize("&7Night preparing: &f" + manager.isNightPreparing()));
        sender.sendMessage(Utils.colorize("&7Night PVP: &f" + manager.isNightPvpActive()));
        sender.sendMessage(Utils.colorize("&7Final preparing: &f" + manager.isFinalFightPreparing()));
        sender.sendMessage(Utils.colorize("&7Final PVP: &f" + manager.isFinalFightPvpActive()));
        sender.sendMessage(Utils.colorize("&7World loaded: &f" + (world != null)));
        sender.sendMessage(Utils.colorize("&7World PVP before force: &f" + beforePvp));
        sender.sendMessage(Utils.colorize("&7World PVP after force: &f" + afterPvp));

        if (sender instanceof Player) {
            Player player = (Player) sender;
            sender.sendMessage(Utils.colorize("&7Your world: &f" + player.getWorld().getName()));
            sender.sendMessage(Utils.colorize("&7Your gamemode: &f" + player.getGameMode().name()));
            sender.sendMessage(Utils.colorize("&7You are combat participant: &f" + manager.isCombatParticipant(player)));
            sender.sendMessage(Utils.colorize("&7Your region: &f" + GameWorldFeature.getRegionName(player.getLocation())));
        }

        sender.sendMessage(Utils.colorize("&7Online players:"));
        for (Player player : Bukkit.getOnlinePlayers()) {
            sender.sendMessage(Utils.colorize("&8- &f" + player.getName()
                    + " &7world=&f" + player.getWorld().getName()
                    + " &7gm=&f" + player.getGameMode().name()
                    + " &7combat=&f" + manager.isCombatParticipant(player)));
        }
        sender.sendMessage(Utils.colorize("&7&m--------------------"));
    }
}
