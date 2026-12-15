package cc.unilock.dragonfixes.mixin.late.am2;

import java.util.Random;

import cc.unilock.dragonfixes.compat.worldgen.VillageExclusion;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "am2.worldgen.AM2PoolGen", remap = false)
public abstract class EtheriumPoolVillageMixin {
    @Inject(method = "generate(Lnet/minecraft/world/World;Ljava/util/Random;III)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void dragonfixes$avoidVillages(World world, Random random, int x, int y, int z, CallbackInfo ci) {
        // 2x2 pool extends one block in the negative directions, plus clearance.
        if (VillageExclusion.overlaps(world, x - 3, z - 3, x + 2, z + 2)) {
            ci.cancel();
        }
    }
}
