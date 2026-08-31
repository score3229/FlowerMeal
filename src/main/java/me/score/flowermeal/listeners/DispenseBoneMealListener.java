package me.score.flowermeal.listeners;

import me.score.flowermeal.Main;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dispenser;
import org.bukkit.block.data.Directional;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Random;

public class DispenseBoneMealListener implements Listener {

    // setup plugin
    private final Main plugin;

    // setup randomizer
    private final Random random = new Random();

    public DispenseBoneMealListener(Main main) {

        // init plugin
        this.plugin = main;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDispenseBoneMeal(BlockDispenseEvent event) {

        // dispensers disabled
        if (!plugin.getConfigManager().getEnableDispensers())
            return;

        // dispensed item isn't bone meal
        if (event.getItem().getType() != Material.BONE_MEAL)
            return;

        // get dispenser block
        Block dispenserBlock = event.getBlock();

        // block isn't a dispenser
        if (dispenserBlock.getType() != Material.DISPENSER)
            return;

        // get dispenser facing
        BlockFace facing = ((Directional) dispenserBlock.getBlockData()).getFacing();

        // get target block
        Block targetBlock = dispenserBlock.getRelative(facing);

        // get target block material
        Material flowerMaterial = targetBlock.getBlockData().getMaterial();

        // target block isn't flower
        if (!plugin.getConfigManager().getFlowers().contains(flowerMaterial.name()))
            return;

        // cancel default dispense
        event.setCancelled(true);

        // get world
        World world = dispenserBlock.getWorld();

        // get two-high flower check
        boolean isTwoHighFlower = plugin.getFlowerUtils().isTwoHighFlower(targetBlock);

        // get target block location
        Location location = targetBlock.getLocation();

        // center location in block
        location.add(0.5, 0.5, 0.5);

        // spawn particles on flower
        world.spawnParticle(plugin.getFlowerUtils().getHappyParticle(), location, 5, 0.3, 0.3, 0.3);

        // two-high flower
        if (isTwoHighFlower) {

            // get block above
            Block blockAbove = targetBlock.getRelative(BlockFace.UP);

            // target is bottom half
            if (blockAbove.getType() == flowerMaterial) {

                // spawn particles on top half of flower
                location.add(0, 1, 0);
                world.spawnParticle(plugin.getFlowerUtils().getHappyParticle(), location, 5, 0.3, 0.3, 0.3);
                location.subtract(0, 1, 0);
            }

            // target is top half
            else {

                // spawn particles on bottom half of flower
                location.subtract(0, 1, 0);
                world.spawnParticle(plugin.getFlowerUtils().getHappyParticle(), location, 5, 0.3, 0.3, 0.3);
                location.add(0, 1, 0);
            }
        }

        // play bone meal sound
        world.playSound(location, Sound.ITEM_BONE_MEAL_USE, 1, 1);

        // get dispenser inventory
        Inventory inventory = ((Dispenser) dispenserBlock.getState()).getInventory();

        // take one bone meal next tick, after vanilla finishes the dispense
        Bukkit.getScheduler().runTask(plugin, () -> {

            // dispenser is still there
            if (dispenserBlock.getState() instanceof Dispenser) {

                // remove one bone meal
                ((Dispenser) dispenserBlock.getState()).getInventory().removeItem(new ItemStack(Material.BONE_MEAL, 1));
            }
        });

        // get random value 0 - 100
        double chance = random.nextDouble() * 100;

        // drop chance not met
        if (chance >= plugin.getConfigManager().getDispenserDropChance())
            return;

        // get flower
        ItemStack flower = new ItemStack(flowerMaterial, 1);

        // get configured generation method
        String plantMethod = plugin.getConfigManager().getPlantGenerationMethod();

        // using original plugin behavior
        if (plantMethod.equalsIgnoreCase("flowermeal")) {

            // get dispenser drop style
            String dropStyle = plugin.getConfigManager().getDispenserDropStyle();

            // plant style
            if (dropStyle.equalsIgnoreCase("plant")) {

                // try to plant flower nearby
                boolean planted = plugin.getFlowerUtils().plantFlowerNearby(world, location, flowerMaterial, isTwoHighFlower);

                // no spot found
                if (!planted) {

                    // drop flower
                    world.dropItemNaturally(location, flower);
                }
            }

            // inventory style
            else if (dropStyle.equalsIgnoreCase("inventory")) {

                // add flower to the dispenser
                HashMap<Integer, ItemStack> leftover = inventory.addItem(flower);

                // dispenser is full
                if (!leftover.isEmpty()) {

                    // drop flower
                    world.dropItemNaturally(location, flower);
                }
            }

            // drop style
            else {

                // drop flower
                world.dropItemNaturally(location, flower);
            }
        }

        // using bedrock generation
        // i left this inside the random chance to give server owners some options, but could work outside of it
        else if (plantMethod.equalsIgnoreCase("bedrock")) {

            // in bedrock two-high flowers drop instead of planting
            if (isTwoHighFlower) {

                // drop a two-high flower
                world.dropItemNaturally(location, flower);
            }

            // one-high flowers get planted a random amount
            else {

                // generate the multiple scattering plants effect found in bedrock
                plugin.getFlowerUtils().runBedrockGeneration(targetBlock, flowerMaterial, random);
            }
        }
    }
}
