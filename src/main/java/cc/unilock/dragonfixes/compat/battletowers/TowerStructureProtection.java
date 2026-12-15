package cc.unilock.dragonfixes.compat.battletowers;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

/** Reject a whole natural tower rather than clipping it around existing structures. */
public final class TowerStructureProtection {
    private TowerStructureProtection() {}

    public static boolean isClear(World world, int x, int y, int z, boolean underground) {
        Map<Block, Integer> classification = new IdentityHashMap<>();
        return TowerPlacement.isClear(x, y, z, underground, world.getActualHeight(), (bx, by, bz) -> {
            Block block = world.getBlock(bx, by, bz);
            int flags = classification.computeIfAbsent(block, TowerStructureProtection::classify);
            if ((flags & TowerPlacement.PROTECTED) != 0) return flags;
            // GregTech's natural ores are tile-backed, but are not structures.
            if (!isNaturalOre(block) && block.hasTileEntity(world.getBlockMetadata(bx, by, bz))) {
                flags |= TowerPlacement.PROTECTED;
            }
            return flags;
        });
    }

    private static int classify(Block block) {
        if (block == Blocks.stone || block == Blocks.grass || block == Blocks.sand
                || block == Blocks.sandstone || block == Blocks.gravel || block == Blocks.dirt) {
            return TowerPlacement.FOUNDATION_STOP;
        }
        if (block == Blocks.cobblestone || block == Blocks.mossy_cobblestone || block == Blocks.stonebrick
                || block == Blocks.brick_block || block == Blocks.nether_brick || block == Blocks.quartz_block
                || block == Blocks.planks || block == Blocks.glass || block == Blocks.glass_pane
                || block == Blocks.iron_bars || block == Blocks.bookshelf || block == Blocks.crafting_table
                || block instanceof BlockDoor || block instanceof BlockFence
                || block instanceof BlockSlab || block instanceof BlockStairs) {
            return TowerPlacement.PROTECTED;
        }

        String name = block.getClass().getName();
        if (name.startsWith("Reika.ChromatiCraft.")) {
            if (name.contains("BlockPylonStructure") || name.contains("BlockCrystalRune")
                    || name.contains("BlockCrystalPylon") || name.contains("BlockStructureShield")
                    || name.contains("BlockChromaTile")) return TowerPlacement.PROTECTED;
        }
        if (name.startsWith("thaumcraft.")) {
            if (name.contains("BlockCosmetic") || name.contains("BlockEldritch")
                    || name.contains("BlockStoneDevice") || name.contains("BlockWoodenDevice")
                    || name.contains("BlockMetalDevice") || name.contains("BlockLoot")
                    || name.contains("BlockCandle")) return TowerPlacement.PROTECTED;
        }
        return 0;
    }

    private static boolean isNaturalOre(Block block) {
        String name = block.getClass().getName();
        return name.startsWith("gregtech.common.blocks.")
                && (name.contains("GTBlockOre") || name.contains("BlockOres") || name.contains("Block_Ore"));
    }
}
