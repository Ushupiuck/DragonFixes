package cc.unilock.dragonfixes.compat.worldgen;

import net.minecraft.world.World;

public final class VillageExclusion {
    private VillageExclusion() {}

    public static boolean overlaps(World world, int minX, int minZ, int maxX, int maxZ) {
        // Use the real result published after village placement, not AM2's synthetic flag.
        return !world.isRemote && VillagePopulationEvents.overlaps(world, minX, minZ, maxX, maxZ);
    }
}
