package cc.unilock.dragonfixes.mixin.late.chromaticraft.client;

import Reika.ChromatiCraft.Base.CrystalBlock;
import Reika.ChromatiCraft.Registry.ChromaBlocks;
import Reika.ChromatiCraft.Render.ISBRH.CrystalRenderer;
import cc.unilock.dragonfixes.compat.client.CrystalColumn;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CrystalRenderer.class, remap = false)
public abstract class CrystalRendererMixin {
    @Unique private static final int dragonfixes$CAVE_FLAGS = 8;

    @WrapOperation(method = "renderWorldBlock", at = @At(value = "INVOKE",
            target = "LReika/ChromatiCraft/Render/ISBRH/CrystalRenderer;renderSpike(DDDDIZZ)V"), require = 1)
    private void dragonfixes$connectShaft(CrystalRenderer renderer, double u, double v, double xu, double xv,
            int width, boolean above, boolean flip, Operation<Void> original,
            @Local(argsOnly = true) IBlockAccess world, @Local(argsOnly = true, ordinal = 0) int x,
            @Local(argsOnly = true, ordinal = 1) int y, @Local(argsOnly = true, ordinal = 2) int z,
            @Local(argsOnly = true) Block block, @Share("crystalColumn") LocalIntRef column) {
        if (block == ChromaBlocks.CRYSTAL.getBlockInstance()) {
            int flags = CrystalColumn.resolve(y, offset -> {
                int sampleY = y + offset;
                Block neighbor = world.getBlock(x, sampleY, z);
                if (neighbor == block) return CrystalColumn.CAVE_CRYSTAL;
                int result = neighbor instanceof CrystalBlock ? CrystalColumn.OTHER_CRYSTAL : 0;
                ForgeDirection face = offset < 0 ? ForgeDirection.UP : ForgeDirection.DOWN;
                if (neighbor.isSideSolid(world, x, sampleY, z, face)) result |= CrystalColumn.SUPPORT;
                return result;
            });
            column.set(flags | dragonfixes$CAVE_FLAGS);
            above = (flags & CrystalColumn.EXTEND_TIP) != 0;
            flip = (flags & CrystalColumn.FLIP) != 0;
        }
        original.call(renderer, u, v, xu, xv, width, above, flip);
    }

    @WrapOperation(method = "renderWorldBlock", at = @At(value = "INVOKE",
            target = "LReika/ChromatiCraft/Render/ISBRH/CrystalRenderer;renderXAngledSpike(DDDDDIZZ)V"), require = 2)
    private void dragonfixes$connectXArm(CrystalRenderer renderer, double u, double v, double xu, double xv,
            double out, int width, boolean below, boolean flip, Operation<Void> original,
            @Share("crystalColumn") LocalIntRef column) {
        int flags = column.get();
        if ((flags & dragonfixes$CAVE_FLAGS) != 0) {
            below = (flags & CrystalColumn.JOIN_BASE) != 0;
            flip = (flags & CrystalColumn.FLIP) != 0;
        }
        original.call(renderer, u, v, xu, xv, out, width, below, flip);
    }

    @WrapOperation(method = "renderWorldBlock", at = @At(value = "INVOKE",
            target = "LReika/ChromatiCraft/Render/ISBRH/CrystalRenderer;renderZAngledSpike(DDDDDIZZ)V"), require = 2)
    private void dragonfixes$connectZArm(CrystalRenderer renderer, double u, double v, double xu, double xv,
            double out, int width, boolean below, boolean flip, Operation<Void> original,
            @Share("crystalColumn") LocalIntRef column) {
        int flags = column.get();
        if ((flags & dragonfixes$CAVE_FLAGS) != 0) {
            below = (flags & CrystalColumn.JOIN_BASE) != 0;
            flip = (flags & CrystalColumn.FLIP) != 0;
        }
        original.call(renderer, u, v, xu, xv, out, width, below, flip);
    }
}
