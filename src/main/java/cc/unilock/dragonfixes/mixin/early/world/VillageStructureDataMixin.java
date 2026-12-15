package cc.unilock.dragonfixes.mixin.early.world;

import cc.unilock.dragonfixes.compat.worldgen.VillageFootprintAccess;
import cc.unilock.dragonfixes.compat.worldgen.VillageFootprints;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.gen.structure.MapGenStructureData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MapGenStructureData.class)
public abstract class VillageStructureDataMixin implements VillageFootprintAccess {
    @Unique private VillageFootprints dragonfixes$villageIndex;

    @Override
    public synchronized boolean dragonfixes$overlapsVillage(int minX, int minZ, int maxX, int maxZ) {
        // Only Village data is queried. Other structure data never allocates an index.
        if (dragonfixes$villageIndex == null) {
            VillageFootprints index = new VillageFootprints();
            NBTTagCompound features = ((MapGenStructureData) (Object) this).func_143041_a();
            for (Object rawKey : features.func_150296_c()) {
                String key = (String) rawKey;
                NBTTagCompound feature = features.getCompoundTag(key);
                index.update(key, feature.getBoolean("Valid"), feature.getIntArray("BB"));
            }
            dragonfixes$villageIndex = index;
        }
        return dragonfixes$villageIndex.overlaps(minX, minZ, maxX, maxZ);
    }

    @Inject(method = "func_143043_a", at = @At("RETURN"), require = 1)
    private synchronized void dragonfixes$refreshVillage(NBTTagCompound feature, int x, int z, CallbackInfo ci) {
        if (dragonfixes$villageIndex != null) {
            dragonfixes$villageIndex.update("[" + x + "," + z + "]",
                    feature.getBoolean("Valid"), feature.getIntArray("BB"));
        }
    }

    @Inject(method = "readFromNBT", at = @At("RETURN"), require = 1)
    private synchronized void dragonfixes$resetVillageIndex(NBTTagCompound tag, CallbackInfo ci) {
        dragonfixes$villageIndex = null;
    }
}
