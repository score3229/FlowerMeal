package me.score.flowermeal.utils;

import me.score.flowermeal.Main;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ConfigManager {

    // setup plugin
    private final Main plugin;

    // current config version
    private static final int CURRENT_CONFIG_VERSION = 2;

    // setup config file
    private FileConfiguration config;
    private File configFile;

    public ConfigManager(Main plugin) {

        // init plugin
        this.plugin = plugin;

        // init config file
        this.configFile = new File(plugin.getDataFolder(), "config.yml");

        // load config
        loadConfig();

        // check if old config
        checkOldConfig();

        // upgrade config if outdated
        upgradeConfig();

        // validate configured flowers
        validateFlowers();
    }

    public void loadConfig() {

        // config file doesn't exist
        if (!configFile.exists()) {

            try {

                // ensure data folder exists
                plugin.getDataFolder().mkdirs();

                // get the default config from resources
                InputStream defaultConfigStream = plugin.getResource("config.yml");

                // default config exists
                if (defaultConfigStream != null) {

                    // copy the default config to the data folder
                    Files.copy(defaultConfigStream, configFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }

                // default config doesn't exist
                else {

                    // create an empty config file
                    configFile.createNewFile();
                }
            }

            catch (IOException ex) {

                // log error to console
                plugin.logError("Error creating config file: " + ex.getMessage());
            }
        }

        // load the config
        config = YamlConfiguration.loadConfiguration(configFile);
    }

    public void saveConfig() {

        try {

            // save config file
            config.save(configFile);
        }

        catch (IOException ex) {

            // log error to console
            plugin.logError("Error saving config file: " + ex.getMessage());
        }
    }

    public void reloadConfig() {

        // load config
        loadConfig();

        // validate configured flowers
        validateFlowers();
    }

    private void validateFlowers() {

        // get configured flowers
        List<String> flowers = config.getStringList("flowers");

        // no flowers configured
        if (flowers.isEmpty()) {

            // log to console
            plugin.logInfo("No flowers set in config, using the default list.");

            return;
        }

        // check each configured flower
        for (String flower : flowers) {

            // flower name isn't a known material
            if (Material.getMaterial(flower.toUpperCase()) == null) {

                // log to console
                plugin.logWarn("Unknown flower in config: " + flower + " (not a valid block on this version)");
            }
        }
    }

    public FileConfiguration getConfig() {

        // get config
        return config;
    }

    private void checkOldConfig() {

        // check if old config values are present
        boolean autoUpdateCheckPresent = config.contains("Automatic-Update-Check");
        boolean mcmmoEnabledPresent = config.contains("mcMMO-Enabled");
        boolean herbalismXpGainedPresent = config.contains("Herbalism-XP-Gained");
        boolean flowerDropChancePresent = config.contains("Flower-Drop-Chance");
        boolean flowersPresent = config.contains("Flowers");

        // old config values found
        if (autoUpdateCheckPresent || mcmmoEnabledPresent || herbalismXpGainedPresent || flowerDropChancePresent || flowersPresent) {

            // log to console
            plugin.logInfo("Old config values detected, getting old values.");

            // retrieve old config values
            boolean autoUpdateCheck = config.getBoolean("Automatic-Update-Check", true);
            boolean mcmmoEnabled = config.getBoolean("mcMMO-Enabled", true);
            int herbalismXpGained = config.getInt("Herbalism-XP-Gained", 50);
            String flowerDropChance = config.getString("Flower-Drop-Chance", "30%");
            List<String> flowers = config.getStringList("Flowers");

            // delete old config
            if (configFile.delete()) {

                // log to console
                plugin.logInfo("Old config file deleted successfully.");
            }

            // error deleting old config
            else {

                // log to console
                plugin.logWarn("Failed to delete old config file.");
            }

            // regenerate the config with default values
            loadConfig();

            // update new config with old values
            config.set("enable-auto-update-check", autoUpdateCheck);
            config.set("enable-mcmmo", mcmmoEnabled);
            config.set("herbalism-xp-gained", herbalismXpGained);
            config.set("flower-drop-chance", flowerDropChance);

            // flowers aren't empty
            if (!flowers.isEmpty()) {

                // add flowers to new config
                config.set("flowers", flowers);
            }

            try {

                // save new config
                config.save(configFile);

                // log to console
                plugin.logInfo("New config file updated with old values.");
            }

            catch (IOException ex) {

                // log to console
                plugin.logError("Error saving new config file: " + ex.getMessage());
            }
        }
    }

    private void upgradeConfig() {

        // get config version from file
        int fileVersion = config.getInt("config-version", 1);

        // config is up to date
        if (fileVersion >= CURRENT_CONFIG_VERSION)
            return;

        // log to console
        plugin.logInfo("Old config detected (v" + fileVersion + "), upgrading to v" + CURRENT_CONFIG_VERSION + ".");

        // capture existing values
        Map<String, Object> oldValues = new LinkedHashMap<>();
        for (String key : config.getKeys(false)) {

            // skip the version key
            if (key.equals("config-version"))
                continue;

            // store old value
            oldValues.put(key, config.get(key));
        }

        // back up the old config
        backupConfig();

        // delete old config
        if (configFile.delete()) {

            // log to console
            plugin.logInfo("Old config file deleted successfully.");
        }

        // error deleting old config
        else {

            // log to console
            plugin.logWarn("Failed to delete old config file.");
        }

        // regenerate the config with default values
        loadConfig();

        // re-apply old values for keys that still exist
        for (Map.Entry<String, Object> entry : oldValues.entrySet()) {

            // key still exists in new config
            if (config.contains(entry.getKey())) {

                // restore old value
                config.set(entry.getKey(), entry.getValue());
            }
        }

        // stamp new config version
        config.set("config-version", CURRENT_CONFIG_VERSION);

        try {

            // save upgraded config
            config.save(configFile);

            // log to console
            plugin.logInfo("Config upgraded to v" + CURRENT_CONFIG_VERSION + ", your settings were kept.");
        }

        catch (IOException ex) {

            // log to console
            plugin.logError("Error saving upgraded config file: " + ex.getMessage());
        }
    }

    private void backupConfig() {

        // set backup file
        File backupFile = new File(plugin.getDataFolder(), "config-old.yml");

        try {

            // copy current config to backup
            Files.copy(configFile.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

            // log to console
            plugin.logInfo("Backed up old config to config-old.yml.");
        }

        catch (IOException ex) {

            // log to console
            plugin.logError("Error backing up config file: " + ex.getMessage());
        }
    }

    public boolean getEnableAutoUpdateCheck() {
        return config.getBoolean("enable-auto-update-check", true);
    }

    public boolean getEnableBstats() {
        return config.getBoolean("enable-bstats", true);
    }

    public boolean getEnableMcMMO() {
        return config.getBoolean("enable-mcmmo", true);
    }

    public int getHerbalismXpGained() {
        return config.getInt("herbalism-xp-gained", 50);
    }

    public List<String> getAllowedGameModes() {

        // get list of game modes
        List<String> gameModes = config.getStringList("allowed-game-modes");

        // no game modes found
        if (gameModes.isEmpty()) {

            // get default game modes
            gameModes = getDefaultGameModes();
        }

        // return game modes in uppercase
        return gameModes.stream()
                .map(String::toUpperCase)
                .collect(Collectors.toList());
    }

	//how to generate the cloned flowers, options are flowermeal or bedrock
    public String getPlantGenerationMethod() {
        return config.getString("plant-generation-method", "flowermeal").toLowerCase();
    }

    public String getFlowerDropStyle() {
        return config.getString("flower-drop-style", "plant").toLowerCase();
    }

    public float getFlowerDropChance() {

        // get string value
        String dropChance = config.getString("flower-drop-chance", "30%");

        try {

            // return converted float
            return Float.parseFloat(dropChance.replace("%", ""));
        }

        // fall back on invalid value
        catch (NumberFormatException ex) {

            // log to console
            plugin.logError("Invalid flower-drop-chance value: " + dropChance + ", using 30%.");

            return 30;
        }
    }

    public boolean getEnableDispensers() {
        return config.getBoolean("enable-dispensers", true);
    }

    public String getDispenserDropStyle() {
        return config.getString("dispenser-drop-style", "drop").toLowerCase();
    }

    public float getDispenserDropChance() {

        // get string value
        String dropChance = config.getString("dispenser-drop-chance", "30%");

        try {

            // return converted float
            return Float.parseFloat(dropChance.replace("%", ""));
        }

        // fall back on invalid value
        catch (NumberFormatException ex) {

            // log to console
            plugin.logError("Invalid dispenser-drop-chance value: " + dropChance + ", using 30%.");

            return 30;
        }
    }

    public List<String> getFlowers() {

        // get list of flowers
        List<String> flowers = config.getStringList("flowers");

        // no flowers found
        if (flowers.isEmpty()) {

            // get default flowers
            flowers = getDefaultFlowers();
        }

        // return flowers in uppercase
        return flowers.stream()
                .map(String::toUpperCase)
                .collect(Collectors.toList());
    }

    private List<String> getDefaultGameModes() {

        // setup list of default game modes
        List<String> defaultGameModes = new ArrayList<>();

        // add default game modes
        defaultGameModes.add("SURVIVAL");

        // return list of default game modes
        return defaultGameModes;
    }

    private List<String> getDefaultFlowers() {

        // setup list of default flowers
        List<String> defaultFlowers = new ArrayList<>();

        // add default flowers
        defaultFlowers.add("DANDELION");
        defaultFlowers.add("POPPY");
        defaultFlowers.add("BLUE_ORCHID");
        defaultFlowers.add("ALLIUM");
        defaultFlowers.add("AZURE_BLUET");
        defaultFlowers.add("RED_TULIP");
        defaultFlowers.add("ORANGE_TULIP");
        defaultFlowers.add("WHITE_TULIP");
        defaultFlowers.add("PINK_TULIP");
        defaultFlowers.add("OXEYE_DAISY");
        defaultFlowers.add("CORNFLOWER");
        defaultFlowers.add("LILY_OF_THE_VALLEY");
        defaultFlowers.add("SUNFLOWER");
        defaultFlowers.add("LILAC");
        defaultFlowers.add("ROSE_BUSH");
        defaultFlowers.add("PEONY");
        defaultFlowers.add("TORCHFLOWER");
        defaultFlowers.add("PITCHER_PLANT");
        defaultFlowers.add("OPEN_EYEBLOSSOM");
        defaultFlowers.add("CLOSED_EYEBLOSSOM");
        defaultFlowers.add("WILDFLOWERS");
        defaultFlowers.add("CACTUS_FLOWER");

        // return list of default flowers
        return defaultFlowers;
    }
}
