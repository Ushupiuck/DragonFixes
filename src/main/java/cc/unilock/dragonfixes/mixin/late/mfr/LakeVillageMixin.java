package cc.unilock.dragonfixes.mixin.late.mfr;

import java.util.Random;

import cc.unilock.dragonfixes.compat.worldgen.VillageExclusion;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "powercrystals.minefactoryreloaded.world.WorldGenLakesMeta", remap = false)
public abstract class LakeVillageMixin {
    // MFR uses this generator for sludge, sewage and mushroom soup.
    // Its lake coordinates use the same -8 offset and 16x16 mask as vanilla.
    @Inject(method = {"generate(Lnet/minecraft/world/World;Ljava/util/Random;III)Z",
            "func_76484_a(Lnet/minecraft/world/World;Ljava/util/Random;III)Z"},
            at = @At("HEAD"), cancellable = true, require = 1)
    private void dragonfixes$avoidVillages(World world, Random random, int x, int y, int z,
            CallbackInfoReturnable<Boolean> cir) {
        if (VillageExclusion.overlaps(world, x - 10, z - 10, x + 9, z + 9)) {
            cir.setReturnValue(false);
        }
    }
}
