package me.score.flowermeal.utils;

import me.score.flowermeal.Main;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class FlowerUtils {

    // setup plugin
    private final Main plugin;

    // happy villager particle, resolved across versions
    private static final Particle HAPPY_PARTICLE = resolveHappyParticle();

    public FlowerUtils(Main plugin) {

        // init plugin
        this.plugin = plugin;
    }

    // get happy villager particle by name, handles the 1.20.5 rename
    private static Particle resolveHappyParticle() {

        // new name first
        try {
            return Particle.valueOf("HAPPY_VILLAGER");
        }

        // old name fallback
        catch (IllegalArgumentException ex) {
            return Particle.valueOf("VILLAGER_HAPPY");
        }
    }

    // get resolved happy villager particle
    public Particle getHappyParticle() {

        // get particle
        return HAPPY_PARTICLE;
    }

    public boolean isTwoHighFlower(Block block) {

        // get block data
        BlockData blockData = block.getBlockData();

        // check if the block data is bisected type
        if (blockData instanceof Bisected) {

            // get bisected data
            Bisected bisectedData = (Bisected) blockData;

            // bisected data is top or bottom half
            return bisectedData.getHalf() == Bisected.Half.TOP || bisectedData.getHalf() == Bisected.Half.BOTTOM;
        }

        // return false if block isn't bisected data or doesn't have 2 parts
        return false;
    }

    public boolean isValidSurface(Block block) {

        // get block type name
        String type = block.getType().name();

        // return material check
        return type.equalsIgnoreCase("GRASS_BLOCK") ||
               type.equalsIgnoreCase("DIRT") ||
               type.equalsIgnoreCase("COARSE_DIRT") ||
               type.equalsIgnoreCase("ROOTED_DIRT") ||
               type.equalsIgnoreCase("MUD") ||
               type.equalsIgnoreCase("MUDDY_MANGROVE_ROOTS") ||
               type.equalsIgnoreCase("FARMLAND") ||
               type.equalsIgnoreCase("MYCELIUM") ||
               type.equalsIgnoreCase("PODZOL") ||
               type.equalsIgnoreCase("MOSS_BLOCK") ||
               type.equalsIgnoreCase("PALE_MOSS_BLOCK");
    }

    // try to plant a flower on a valid surface near the origin
    public boolean plantFlowerNearby(World world, Location origin, Material flowerMaterial, boolean isTwoHighFlower) {

        // set radius for planting
        int radius = 3;

        // generate all possible locations within the radius
        List<Location> possibleLocations = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int y = -3; y <= 1; y++) {
                for (int z = -radius; z <= radius; z++) {
                    possibleLocations.add(origin.clone().add(x, y, z));
                }
            }
        }

        // shuffle the list to randomize the order
        Collections.shuffle(possibleLocations);

        // iterate through the shuffled locations
        for (Location checkLocation : possibleLocations) {

            // get the block
            Block checkBlock = world.getBlockAt(checkLocation);

            // block isn't valid surface
            if (!isValidSurface(checkBlock))
                continue;

            // get block above
            Block blockAbove = checkBlock.getRelative(BlockFace.UP);

            // two-high flower
            if (isTwoHighFlower) {

                // get block 2 above
                Block blockTwoAbove = blockAbove.getRelative(BlockFace.UP);

                // blocks above aren't air
                if (blockAbove.getType() != Material.AIR || blockTwoAbove.getType() != Material.AIR)
                    continue;

                // plant two-high flower
                blockAbove.setType(flowerMaterial, false);
                blockTwoAbove.setType(flowerMaterial, false);

                // get bisected block data
                Bisected dataLower = (Bisected) blockAbove.getBlockData();
                Bisected dataUpper = (Bisected) blockTwoAbove.getBlockData();

                // set bisected block data
                dataLower.setHalf(Bisected.Half.BOTTOM);
                dataUpper.setHalf(Bisected.Half.TOP);

                // apply bisected block data to flower
                blockAbove.setBlockData(dataLower);
                blockTwoAbove.setBlockData(dataUpper);

                return true;
            }

            // one-high flower
            else {

                // block above isn't air
                if (blockAbove.getType() != Material.AIR)
                    continue;

                // plant one-high flower
                blockAbove.setType(flowerMaterial, false);

                return true;
            }
        }

        // no spot found
        return false;
    }

    // simulates bedrock's multiple scatter planting behavior, complete with sunken flower trick!
    // i admit, some of this does feel a little cheesy, but mimics the bedrock mechanics quite well
    public void runBedrockGeneration(Block targetBlock, Material flowerMaterial, Random random) {

        // track total re-rolls to detect if we are trapped inside deep terrain
        int totalRerolls = 0;

        // trigger fallback if we hit solid walls too much
        int maxSafetyRerolls = 64;

        // prime fallback reference
        boolean triggerFallback = false;

        // track every coordinate successfully planted during the loop
        // because sometimes the world doesn't update fast enough and a check like this plantingBlock.getType() == flowerMaterial fails when it shouldn't
        java.util.Set<String> localPlants = new java.util.HashSet<>();

        // loop through the growth attempts 15 times, since that is the maximum flowers one can get
        for (int i = 0; i < 15; i++) {

            // if we hit solid walls and re-rolled too much
            if (totalRerolls >= maxSafetyRerolls) {

                // enable the fallback
                triggerFallback = true;
            }

            // generate random horizontal grid offsets (-3 to +3) inside the 7x7 perimeter
            int offsetX = random.nextInt(7) - 3;
            int offsetZ = random.nextInt(7) - 3;

            // prime Y level to check at
            int offsetY;

            // haven't re-rolled enough yet
            if (!triggerFallback) {

                // standard range of 0 to 1, as testing in bedrock it doesn't seem to plant flowers lower than the source flower
                offsetY = random.nextInt(2);
            }

            // too many attempts have been re-rolled
            else {

                // move up the Y range by 1, in bedrock it is possible for flowers to plant 2 levels higher than source, but at a slightly lower rate
                offsetY = random.nextInt(2) + 1;
            }

            // skip if targeting the initial block, could include && offsetY == 0, but this handles the full column
            if (offsetX == 0 && offsetZ == 0) continue;

            // generate a unique key for this block space
            String blockKey = offsetX + "," + offsetZ;

            // locate the block from the offset coordinates
            Block plantingBlock = targetBlock.getRelative(offsetX, offsetY, offsetZ);

            // get the block below this target
            Block blockBelow = plantingBlock.getRelative(BlockFace.DOWN);

            // the plantingBlock is safe to plant
            if (plantingBlock.getType() == Material.AIR && isValidSurface(blockBelow) && !localPlants.contains(blockKey)) {

                // plant a flower
                plantingBlock.setType(flowerMaterial, false);

                // add the block to the set
                localPlants.add(blockKey);
            }

            // if a plant was already planted here, or plantingBlock is air with air underneath
            else if (localPlants.contains(blockKey) || (plantingBlock.getType() == Material.AIR && blockBelow.getType() == Material.AIR)) {

                //do nothing here, let it consume an attempt
            }

            else {
                // we haven't failed enough yet
                if (!triggerFallback) {

                    // re-roll this attempt to try and save the bonemeal
                    i--;

                    // track the spent re-roll
                    totalRerolls++;
                }
            }
        }
    }
}
