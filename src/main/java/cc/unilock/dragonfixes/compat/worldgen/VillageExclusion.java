package cc.unilock.dragonfixes.compat.worldgen;

import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.gen.structure.MapGenStructureData;

public final class VillageExclusion {
    private VillageExclusion() {}

    public static boolean overlaps(World world, int minX, int minZ, int maxX, int maxZ) {
        if (world.isRemote || world.perWorldStorage == null) return false;
        // Forge stores generated structure plans per dimension, including RTG's
        // MapGenVillageRTG (whose structure name is also "Village").
        WorldSavedData data = world.perWorldStorage.loadData(MapGenStructureData.class, "Village");
        if (!(data instanceof VillageFootprintAccess)) return false;
        return ((VillageFootprintAccess) data).dragonfixes$overlapsVillage(minX, minZ, maxX, maxZ);
    }
}
