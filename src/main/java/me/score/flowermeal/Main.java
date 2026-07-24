package me.score.flowermeal;

import me.score.flowermeal.commands.FlowerMealCommand;
import me.score.flowermeal.listeners.DispenseBoneMealListener;
import me.score.flowermeal.listeners.UseBoneMealListener;
import me.score.flowermeal.tabcompleters.FlowerMealTabCompleter;
import me.score.flowermeal.utils.ConfigManager;
import me.score.flowermeal.utils.FlowerUtils;
import me.score.flowermeal.utils.SpigotUpdater;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class Main extends JavaPlugin {

    // setup utils
    private ConfigManager configManager;
    private FlowerUtils flowerUtils;
    private SpigotUpdater spigotUpdater;
    private Metrics metrics;
    private boolean isMcMMOEnabled;

    @Override
    public void onEnable() {

        // init utils
        configManager = new ConfigManager(this);
        flowerUtils = new FlowerUtils(this);

        // init listeners
        Bukkit.getServer().getPluginManager().registerEvents(new UseBoneMealListener(this), this);
        Bukkit.getServer().getPluginManager().registerEvents(new DispenseBoneMealListener(this), this);

        // init commands
        getCommand("flowermeal").setExecutor(new FlowerMealCommand(this));

        // init tab completers
        getCommand("flowermeal").setTabCompleter(new FlowerMealTabCompleter(this));

        // auto update check enabled
        if (configManager.getEnableAutoUpdateCheck()) {

            // set spigot project id
            int projectId = 103720;

            // init spigot updater
            spigotUpdater = new SpigotUpdater(this, projectId);

            // check for update
            spigotUpdater.checkForUpdatesAsync();
        }

        // bStats enabled
        if (configManager.getEnableBstats()) {

            // set bStats project id
            int projectId = 23167;

            // init bStats
            metrics = new Metrics(this, projectId);
        }

        // get mcMMO plugin
        Plugin mcMMO = getServer().getPluginManager().getPlugin("mcMMO");

        // mcMMO enabled
        if (mcMMO != null && mcMMO.isEnabled()) {

            // set mcMMO enabled status
            isMcMMOEnabled = true;
        }

        // mcMMO not enabled
        else {

            // set mcMMO enabled status
            isMcMMOEnabled = false;
        }
    }

    public ConfigManager getConfigManager() {

        // get config manager
        return configManager;
    }

    public FlowerUtils getFlowerUtils() {

        // get flower utils
        return flowerUtils;
    }

    public Metrics getMetrics() {

        // get metrics
        return metrics;
    }

    public SpigotUpdater getSpigotUpdater() {

        // get spigot updater
        return spigotUpdater;
    }

    public boolean isMcMMOEnabled() {

        // get mcmmo enabled status
        return isMcMMOEnabled;
    }

    // log info to console
    public void logInfo(String msg) {
        log(ChatColor.GRAY, msg);
    }

    // log warning to console
    public void logWarn(String msg) {
        log(ChatColor.YELLOW, msg);
    }

    // log error to console
    public void logError(String msg) {
        log(ChatColor.RED, msg);
    }

    // send a prefixed, coloured message to the console
    private void log(ChatColor color, String msg) {
        Bukkit.getConsoleSender().sendMessage(ChatColor.WHITE + "[" + ChatColor.LIGHT_PURPLE + "FlowerMeal" + ChatColor.WHITE + "] " + color + msg);
    }
}
