package cc.unilock.dragonfixes.compat.worldgen;

import cc.unilock.dragonfixes.DragonFixesConfig;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.gen.structure.MapGenStructureData;

public final class VillageExclusion {
    private VillageExclusion() {}

    public static boolean overlaps(World world, int minX, int minZ, int maxX, int maxZ) {
        if (world.isRemote) return false;
        // Normal generation: use the real result published AFTER the village
        // generator runs, never AM2's synthetic hasVillageGenerated argument.
        if (VillagePopulationEvents.overlaps(world, minX, minZ, maxX, maxZ)) return true;
        if (!DragonFixesConfig.enableVillageFootprintFallback || world.perWorldStorage == null) return false;
        // Border/retrogen fallback: preserve known village footprints even if
        // their population event happened in another chunk or an earlier session.
        // Forge stores generated structure plans per dimension, including RTG's
        // MapGenVillageRTG (whose structure name is also "Village").
        WorldSavedData data = world.perWorldStorage.loadData(MapGenStructureData.class, "Village");
        if (!(data instanceof VillageFootprintAccess)) return false;
        return ((VillageFootprintAccess) data).dragonfixes$overlapsVillage(minX, minZ, maxX, maxZ);
    }
}
