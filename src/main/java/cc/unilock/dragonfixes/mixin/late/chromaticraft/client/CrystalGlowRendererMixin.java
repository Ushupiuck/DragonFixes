package cc.unilock.dragonfixes.mixin.late.chromaticraft.client;

import Reika.ChromatiCraft.Render.ISBRH.CrystalGlowRenderer;
import Reika.DragonAPI.Instantiable.Rendering.TessellatorVertexList;
import cc.unilock.dragonfixes.DragonFixesVisualConfig;
import cc.unilock.dragonfixes.compat.client.CrystalGlowBatch;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CrystalGlowRenderer.class, remap = false)
public class CrystalGlowRendererMixin {
    @WrapOperation(method = "renderWorldBlock", at = @At(value = "NEW",
            target = "()LReika/DragonAPI/Instantiable/Rendering/TessellatorVertexList;"), require = 0)
    private TessellatorVertexList dragonfixes$borrowVertices(Operation<TessellatorVertexList> original,
            @Share("glowBatch") LocalRef<CrystalGlowBatch> borrowed) {
        if (!DragonFixesVisualConfig.batchCrystalGlowVertices) return original.call();
        CrystalGlowBatch batch = CrystalGlowBatch.acquire();
        borrowed.set(batch);
        return batch;
    }

    // A failed render abandons its detached buffer for GC instead of recycling partial data.
    @Inject(method = "renderWorldBlock", at = @At("RETURN"))
    private void dragonfixes$returnVertices(CallbackInfoReturnable<Boolean> cir,
            @Share("glowBatch") LocalRef<CrystalGlowBatch> borrowed) {
        CrystalGlowBatch batch = borrowed.get();
        if (batch != null) batch.release();
    }

    @Definition(id = "metadata", local = @Local(type = int.class, argsOnly = true, ordinal = 0))
    @Expression("metadata / 16")
    @ModifyExpressionValue(method = "renderInventoryBlock", at = @At("MIXINEXTRAS:EXPRESSION"))
    private int renderInventoryBlock(int original) {
        if (original > 5) {
            return original % 6;
        }
        return original;
    }

    @ModifyExpressionValue(method = "renderWorldBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/IBlockAccess;getBlockMetadata(III)I", remap = true))
    private int renderWorldBlock(int original) {
        if (original > 15) {
            return original % 16;
        }
        return original;
    }
}
