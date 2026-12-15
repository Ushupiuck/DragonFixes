package cc.unilock.dragonfixes.mixin.early.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenLakes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import cc.unilock.dragonfixes.compat.worldgen.LakeStructureProtection;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;

@Mixin(WorldGenLakes.class)
public abstract class VanillaLakeStructureMixin {
    @Shadow private Block field_150556_a;

    @Inject(method = "generate", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/World;setBlock(IIILnet/minecraft/block/Block;II)Z"),
            cancellable = true, require = 1)
    private void dragonfixes$protectExcavation(World world, Random random, int x, int y, int z,
            CallbackInfoReturnable<Boolean> cir, @Local(ordinal = 0) boolean[] mask,
            @Share("dragonfixesLakeChecked") LocalBooleanRef checked) {
        if (checked.get()) return;
        checked.set(true);
        // Lava lakes can replace their solid shell as well as the carved mask.
        if (!LakeStructureProtection.isClear(world, x, y, z, mask,
                field_150556_a.getMaterial() == Material.lava)) cir.setReturnValue(false);
    }
}
