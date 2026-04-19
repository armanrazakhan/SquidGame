package fun.arman;

import fun.arman.commands.PlayerIdCommand;
import fun.arman.commands.SpectatorCommand;
import fun.arman.commands.SquidGameCommand;
import fun.arman.features.gameworld.GameWorldProtectionListener;
import fun.arman.listeners.PlayerListener;
import fun.arman.managers.PluginManager;
import java.io.File;
import org.bukkit.plugin.java.JavaPlugin;

public class SquidGame extends JavaPlugin {
    
    @Override
    public void onEnable() {
        setupConfig();
        
        // Initialize managers
        PluginManager.getInstance().initialize(this);
        
        // Register listeners
        getServer().getPluginManager().registerEvents(new PlayerListener(), this);
        getServer().getPluginManager().registerEvents(new GameWorldProtectionListener(), this);
        getServer().getPluginManager().registerEvents(PluginManager.getInstance().getRedLightGreenLightMode(), this);

        // Register commands
        getCommand("squidgame").setExecutor(new SquidGameCommand(this));
        getCommand("sgid").setExecutor(new PlayerIdCommand());
        getCommand("spec").setExecutor(new SpectatorCommand());
        
        getLogger().info("SquidGame has been enabled!");
    }

    @Override
    public void onDisable() {
        PluginManager.getInstance().shutdown();
        getLogger().info("SquidGame has been disabled!");
    }

    private void setupConfig() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }

        File configFile = new File(getDataFolder(), "config.yml");
        if (!configFile.exists()) {
            saveResource("config.yml", false);
        }

        reloadConfig();
    }
    
}
