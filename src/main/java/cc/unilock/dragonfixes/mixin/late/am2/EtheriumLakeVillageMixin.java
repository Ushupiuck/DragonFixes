package cc.unilock.dragonfixes.mixin.late.am2;

import java.util.Random;

import cc.unilock.dragonfixes.DragonFixesConfig;
import cc.unilock.dragonfixes.compat.worldgen.LakeStructureProtection;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import cc.unilock.dragonfixes.compat.worldgen.VillageExclusion;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "am2.worldgen.WorldGenEssenceLakes", remap = false)
public abstract class EtheriumLakeVillageMixin {
    // The inherited vanilla generator method is SRG-named in production.
    // The original AM2 implementation shifts the center by -8 and carves a
    // 16x16 region. Include a two-block clearance outside that region.
    @Inject(method = {"generate(Lnet/minecraft/world/World;Ljava/util/Random;III)Z",
            "func_76484_a(Lnet/minecraft/world/World;Ljava/util/Random;III)Z"},
            at = @At("HEAD"), cancellable = true, require = 0)
    private void dragonfixes$avoidVillages(World world, Random random, int x, int y, int z,
            CallbackInfoReturnable<Boolean> cir) {
        if (DragonFixesConfig.preventEtheriumInVillages && VillageExclusion.overlaps(world, x - 10, z - 10, x + 9, z + 9)) {
            cir.setReturnValue(false);
        }
    }

    // At the first write the generator has already shifted x/z by -8, found
    // its ground level, and fully built the excavation mask. No writes yet.
    @Inject(method = {"generate(Lnet/minecraft/world/World;Ljava/util/Random;III)Z",
            "func_76484_a(Lnet/minecraft/world/World;Ljava/util/Random;III)Z"},
            at = {@At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/world/World;func_147465_d(IIILnet/minecraft/block/Block;II)Z"),
                    @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/world/World;setBlock(IIILnet/minecraft/block/Block;II)Z")},
            cancellable = true, require = 1)
    private void dragonfixes$protectExcavation(World world, Random random, int x, int y, int z,
            CallbackInfoReturnable<Boolean> cir, @Local(ordinal = 0) boolean[] mask,
            @Share("dragonfixesLakeChecked") LocalBooleanRef checked) {
        if (!DragonFixesConfig.protectLakesFromStructures || checked.get()) return;
        checked.set(true);
        if (!LakeStructureProtection.isClear(world, x, y, z, mask, false)) cir.setReturnValue(false);
    }
}
