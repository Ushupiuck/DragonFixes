package cc.unilock.dragonfixes.compat.worldgen;

import net.minecraft.world.World;

import cc.unilock.dragonfixes.compat.battletowers.TowerPlacement;

public final class LakeStructureProtection {
    private LakeStructureProtection() {}

    public static boolean isClear(World world, int x, int y, int z, boolean[] mask, boolean lavaShell) {
        StructureBlocks blocks = new StructureBlocks();
        return LakeExcavation.isClear(mask, lavaShell, (dx, dy, dz) ->
                (blocks.flags(world, x + dx, y + dy, z + dz) & TowerPlacement.PROTECTED) != 0);
    }

    public static boolean poolClear(World world, int x, int y, int z) {
        StructureBlocks blocks = new StructureBlocks();
        for (int dx = -1; dx <= 0; dx++) {
            for (int dz = -1; dz <= 0; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if ((blocks.flags(world, x + dx, y + dy, z + dz) & TowerPlacement.PROTECTED) != 0) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
