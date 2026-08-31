package me.score.flowermeal.listeners;

import com.gmail.nossr50.api.ExperienceAPI;
import me.score.flowermeal.Main;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Random;

public class UseBoneMealListener implements Listener {

    // setup plugin
    private final Main plugin;

    // setup randomizer
    private final Random random = new Random();

    public UseBoneMealListener(Main main) {

        // init plugin
        this.plugin = main;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerUseBoneMeal(PlayerInteractEvent event) {

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.hasItem() && event.hasBlock()) {

            // only handle main hand
            if (event.getHand() != EquipmentSlot.HAND)
                return;

            // get player
            Player player = event.getPlayer();

            // get world
            World world = player.getWorld();

            // get held item
            ItemStack itemStack = event.getItem();

            // get clicked block
            Block clickedBlock = event.getClickedBlock();

            // get clicked block material
            Material clickedMaterial = clickedBlock.getBlockData().getMaterial();

            // clicked block isn't flower
            if (!plugin.getConfigManager().getFlowers().contains(clickedMaterial.name()))
                return;

            // player not holding bone meal
            if (itemStack.getType() != Material.BONE_MEAL)
                return;

            // get player game mode
            String playerGameMode = player.getGameMode().name();

            // game mode not allowed
            if (!plugin.getConfigManager().getAllowedGameModes().contains(playerGameMode))
                return;

            // player doesn't have perms
            if (!player.hasPermission("flowermeal.use"))
                return;

            // cancel main event
            event.setCancelled(true);

            // get flower
            ItemStack flower = new ItemStack(clickedBlock.getBlockData().getMaterial());

            // set flower amount
            flower.setAmount(1);

            // get flower material
            Material flowerMaterial = flower.getType();

            // get two-high flower check
            boolean isTwoHighFlower = plugin.getFlowerUtils().isTwoHighFlower(clickedBlock);

            // get clicked block location
            Location location = clickedBlock.getLocation();

            // center location in block
            location.add(0.5, 0.5, 0.5);

            // particle spawning for two-high flower
            if (isTwoHighFlower) {

                // get block above
                Block blockAbove = clickedBlock.getRelative(BlockFace.UP);

                // used bone meal on top half
                if (blockAbove.getType() != flowerMaterial) {

                    // spawn particles on top half of flower
                    world.spawnParticle(plugin.getFlowerUtils().getHappyParticle(), location, 5, 0.3, 0.3, 0.3);

                    // get bottom half of flower
                    location.subtract(0, 1, 0);

                    // spawn particles on bottom half of flower
                    world.spawnParticle(plugin.getFlowerUtils().getHappyParticle(), location, 5, 0.3, 0.3, 0.3);
                }

                // used bone meal on bottom half
                else {

                    // spawn particles on bottom half of flower
                    world.spawnParticle(plugin.getFlowerUtils().getHappyParticle(), location, 5, 0.3, 0.3, 0.3);

                    // get top half of flower
                    location.add(0, 1, 0);

                    // spawn particles on top half of flower
                    world.spawnParticle(plugin.getFlowerUtils().getHappyParticle(), location, 5, 0.3, 0.3, 0.3);

                    // reset to bottom half of flower
                    location.subtract(0, 1, 0);
                }
            }

            // particle spawning for one-high flower
            else {

                // spawn particles on flower
                world.spawnParticle(plugin.getFlowerUtils().getHappyParticle(), location, 5, 0.3, 0.3, 0.3);
            }

            // play bone meal sound
            world.playSound(location, Sound.ITEM_BONE_MEAL_USE, 1, 1);

            // take bone meal from player
            itemStack.setAmount(itemStack.getAmount() - 1);

            // get random value 0 - 100
            double chance = random.nextDouble() * 100;

            // flower drop chance is greater than random value
            if (chance < plugin.getConfigManager().getFlowerDropChance()) {

                // get configured generation method
                String plantMethod = plugin.getConfigManager().getPlantGenerationMethod();

                // using original plugin behavior
                if (plantMethod.equalsIgnoreCase("flowermeal")) {

                    // get flower drop style
                    String flowerDropStyle = plugin.getConfigManager().getFlowerDropStyle();

                    // drop style
                    if (flowerDropStyle.equalsIgnoreCase("drop")) {

                        // drop flower
                        world.dropItemNaturally(location, flower);
                    }

                    // inventory style
                    else if (flowerDropStyle.equalsIgnoreCase("inventory")) {

                        // get player inventory
                        Inventory inventory = player.getInventory();

                        // inventory has a slot
                        if (inventory.firstEmpty() != -1) {

                            // add flower to empty slot
                            inventory.addItem(flower);
                        }

                        // inventory is full
                        else {

                            // send message to player
                            player.sendMessage("Your inventory is full, dropping the flower on the ground.");

                            // drop flower
                            world.dropItemNaturally(location, flower);
                        }
                    }

                    // plant style
                    else {

                        // try to plant flower nearby
                        boolean planted = plugin.getFlowerUtils().plantFlowerNearby(world, location, flowerMaterial, isTwoHighFlower);

                        // no spot found
                        if (!planted) {

                            // send message to player
                            player.sendMessage("No spot was found, dropping the flower on the ground.");

                            // drop flower
                            world.dropItemNaturally(location, flower);
                        }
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
                        plugin.getFlowerUtils().runBedrockGeneration(clickedBlock, flowerMaterial, random);
                    }
                }

                // mcMMO enabled
                if (plugin.getConfigManager().getEnableMcMMO() && plugin.isMcMMOEnabled()) {

                    // get herbalism xp
                    int herbalismXp = plugin.getConfigManager().getHerbalismXpGained();

                    // add experience to player
                    ExperienceAPI.addModifiedXP(player, "HERBALISM", herbalismXp, "UNKNOWN");
                }
            }
        }
    }
}
