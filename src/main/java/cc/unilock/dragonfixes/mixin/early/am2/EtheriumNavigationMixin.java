package cc.unilock.dragonfixes.mixin.early.am2;

import cc.unilock.dragonfixes.compat.am2.EtheriumCompat;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathNavigate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PathNavigate.class)
public abstract class EtheriumNavigationMixin {
    @Shadow @Final private EntityLiving theEntity;

    @Inject(method = "canNavigate", at = @At("RETURN"), cancellable = true, require = 1)
    private void dragonfixes$allowEtheriumNavigation(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && EtheriumCompat.isNavigatingEtherium(theEntity)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getPathableYPos", at = @At("HEAD"), cancellable = true, require = 1)
    private void dragonfixes$etheriumSurface(CallbackInfoReturnable<Integer> cir) {
        if (EtheriumCompat.isNavigatingEtherium(theEntity)) {
            cir.setReturnValue(EtheriumCompat.surfaceY(theEntity));
        }
    }
}
