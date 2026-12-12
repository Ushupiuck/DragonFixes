package cc.unilock.dragonfixes.mixin.early.am2;

import cc.unilock.dragonfixes.compat.am2.EtheriumCompat;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAISwimming;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityAISwimming.class)
public abstract class EtheriumSwimmingAIMixin {
    @WrapOperation(method = "shouldExecute",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLiving;isInWater()Z"),
            require = 1)
    private boolean dragonfixes$swimmingInEtherium(EntityLiving entity, Operation<Boolean> original) {
        return original.call(entity) || EtheriumCompat.isNavigatingEtherium(entity);
    }
}
