package me.score.flowermeal.utils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import me.score.flowermeal.Main;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.scheduler.BukkitScheduler;

public class SpigotUpdater {

    // setup plugin
    private final Main plugin;

    // setup vars
    private int project;
    private URL spigotEndpoint;
    private String serverVersion;
    private String currentVersion;

    // initialize all vars
    public SpigotUpdater(Main main, int projectID) {
        plugin = main;
        currentVersion = plugin.getDescription().getVersion();
        project = projectID;
        try {
            spigotEndpoint = new URI("https://api.spigotmc.org/simple/0.1/index.php?action=getResource&id=" + projectID).toURL();
        }
        catch (URISyntaxException | MalformedURLException ex) {
            plugin.logError("There was an error checking for updates!");
        }
    }

    // get spigot resource url
    public String getResourceURL() {
        return "https://www.spigotmc.org/resources/" + project;
    }

    // call api and check for new version
    public void checkForUpdatesAsync() {
        BukkitScheduler scheduler = Bukkit.getServer().getScheduler();
        scheduler.runTaskAsynchronously(plugin, new Runnable() {
            @Override
            public void run() {
                try {

                    // call api endpoint
                    URLConnection con = spigotEndpoint.openConnection();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream()));
                    String jsonResponse = reader.readLine();

                    // output checking for updates
                    plugin.logInfo("Checking for updates...");

                    // convert response to json and extract version
                    Gson gson = new Gson();
                    JsonObject jsonObject = gson.fromJson(jsonResponse, JsonObject.class);
                    serverVersion = jsonObject.get("current_version").getAsString();

                    // convert versions to int
                    int serverVersionInt = convertVersionToNumber(serverVersion);
                    int currentVersionInt = convertVersionToNumber(currentVersion);

                    // server version is newer than current version
                    if (serverVersionInt > currentVersionInt) {
                        plugin.logInfo(ChatColor.GREEN + "A new version is available! Download: " + getResourceURL());
                    }

                    // server version is the same as current version
                    else {
                        plugin.logInfo("You are running the latest version.");
                    }
                }

                // error calling spigot api
                catch (Exception ex) {
                    plugin.logError("There was an error checking for updates: " + ex.getMessage());
                }
            }
        });
    }

    // convert version string to int
    private int convertVersionToNumber(String version) {
        String[] splitVersion = version.split("\\.");

        int numericValue = 0;
        int multiplier = 1;

        for (int i = splitVersion.length - 1; i >= 0; i--) {
            int componentValue = Integer.parseInt(splitVersion[i]);
            numericValue += componentValue * multiplier;
            multiplier *= 100;
        }

        return numericValue;
    }
}