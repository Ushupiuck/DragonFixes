package cc.unilock.dragonfixes.compat.battletowers;

import net.minecraft.world.World;

import cc.unilock.dragonfixes.compat.worldgen.StructureBlocks;

/** Reject a whole natural tower rather than clipping it around existing structures. */
public final class TowerStructureProtection {
    private TowerStructureProtection() {}

    public static boolean isClear(World world, int x, int y, int z, boolean underground) {
        StructureBlocks blocks = new StructureBlocks();
        return TowerPlacement.isClear(x, y, z, underground, world.getActualHeight(),
                (bx, by, bz) -> blocks.flags(world, bx, by, bz));
    }
}
