package cc.unilock.dragonfixes.compat.worldgen;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import cc.unilock.dragonfixes.compat.battletowers.TowerPlacement;

/** Shared structure-block classification for terrain-carving generators. */
public final class StructureBlocks {
    private static final int CHECK_TILE = 4;
    private final Map<Block, Integer> classification = new IdentityHashMap<>();

    public int flags(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        // Most of an above-ground tower's volume is air.
        if (block == Blocks.air) return 0;
        int flags = classification.computeIfAbsent(block, StructureBlocks::classify);
        if ((flags & CHECK_TILE) == 0) return flags;
        // Only the block identity is cached. The tile decision can differ by metadata.
        flags &= ~CHECK_TILE;
        if (block.hasTileEntity(world.getBlockMetadata(x, y, z))) flags |= TowerPlacement.PROTECTED;
        return flags;
    }

    private static int classify(Block block) {
        if (block == Blocks.stone || block == Blocks.grass || block == Blocks.sand
                || block == Blocks.sandstone || block == Blocks.gravel || block == Blocks.dirt) {
            return TowerPlacement.FOUNDATION_STOP | CHECK_TILE;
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
        if (name.startsWith("gregtech.common.blocks.")
                && (name.contains("GTBlockOre") || name.contains("BlockOres") || name.contains("Block_Ore"))) {
            return 0;
        }
        return CHECK_TILE;
    }
}
