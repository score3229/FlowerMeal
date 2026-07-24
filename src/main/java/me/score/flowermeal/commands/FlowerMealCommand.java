package me.score.flowermeal.commands;

import me.score.flowermeal.Main;
import me.score.flowermeal.utils.ConfigManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class FlowerMealCommand implements CommandExecutor {

    // setup plugin
    private final Main plugin;

    public FlowerMealCommand(Main main) {

        // init plugin
        this.plugin = main;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {

        // no args or info arg
        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {

            // send info to sender
            sendInfo(sender);

            return true;
        }

        // not reload arg
        if (!args[0].equalsIgnoreCase("reload"))
            return true;

        // sender is console
        if (!(sender instanceof Player)) {

            // reload config
            plugin.getConfigManager().reloadConfig();

            // log to console
            plugin.logInfo("Config reloaded!");
        }

        // sender is player
        else {

            // get player
            Player player = (Player) sender;

            // player doesn't have perms
            if (!player.hasPermission("flowermeal.reload")) {

                // send error message to player
                player.sendMessage(ChatColor.RED + "You do not have permission to perform this command.");

                return true;
            }

            // reload config
            plugin.getConfigManager().reloadConfig();

            // send success message to player
            sender.sendMessage(ChatColor.WHITE + ">> " + ChatColor.LIGHT_PURPLE + "FlowerMeal " + ChatColor.WHITE + "config reloaded!");
        }

        return true;
    }

    // send current settings to the sender
    private void sendInfo(CommandSender sender) {

        // get config manager
        ConfigManager config = plugin.getConfigManager();

        // send header
        sender.sendMessage(ChatColor.WHITE + ">> " + ChatColor.LIGHT_PURPLE + "FlowerMeal " + ChatColor.GRAY + "v" + plugin.getDescription().getVersion());

        // send flower settings
        sender.sendMessage(ChatColor.GRAY + "Flower drop style: " + ChatColor.WHITE + config.getFlowerDropStyle());
        sender.sendMessage(ChatColor.GRAY + "Flower drop chance: " + ChatColor.WHITE + config.getConfig().getString("flower-drop-chance", "30%"));

        // send dispenser settings
        sender.sendMessage(ChatColor.GRAY + "Dispensers: " + status(config.getEnableDispensers()));
        sender.sendMessage(ChatColor.GRAY + "Dispenser drop style: " + ChatColor.WHITE + config.getDispenserDropStyle());
        sender.sendMessage(ChatColor.GRAY + "Dispenser drop chance: " + ChatColor.WHITE + config.getConfig().getString("dispenser-drop-chance", "30%"));

        // send integration settings
        sender.sendMessage(ChatColor.GRAY + "mcMMO support: " + status(config.getEnableMcMMO()));
        sender.sendMessage(ChatColor.GRAY + "Flowers configured: " + ChatColor.WHITE + config.getFlowers().size());
    }

    // colour an enabled/disabled status
    private String status(boolean enabled) {

        // green when on, red when off
        return enabled ? ChatColor.GREEN + "enabled" : ChatColor.RED + "disabled";
    }
}
