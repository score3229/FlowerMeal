package me.score.flowermeal.tabcompleters;

import me.score.flowermeal.Main;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FlowerMealTabCompleter implements TabCompleter {

    // setup plugin
    private final Main plugin;

    public FlowerMealTabCompleter(Main plugin) {

        // init plugin
        this.plugin = plugin;
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {

        // sender is console
        if (!(sender instanceof Player))
            return new ArrayList<String>();

        // get player
        Player player = (Player) sender;

        // arg 1 and has perms
        if (player.hasPermission("flowermeal.reload") && args.length == 1)
            return Arrays.asList("info", "reload");

        // return empty list
        return new ArrayList<String>();
    }
}
