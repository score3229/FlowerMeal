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
}
