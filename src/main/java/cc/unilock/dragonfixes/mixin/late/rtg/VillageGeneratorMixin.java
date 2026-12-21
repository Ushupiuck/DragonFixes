package cc.unilock.dragonfixes.mixin.late.rtg;

import net.minecraftforge.event.terraingen.InitMapGenEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "rtg.event.EventManagerRTG$InitMapGenRTG", remap = false)
public abstract class VillageGeneratorMixin {
    @Inject(method = "initMapGenRTG", at = @At("HEAD"), cancellable = true, remap = false)
    private void dragonfixes$preserveVillageGenerator(InitMapGenEvent event, CallbackInfo ci) {
        // RTG and Village Names both subscribe at LOW priority.
        // Do not discard a generator already installed by another mod.
        if (event.type == InitMapGenEvent.EventType.VILLAGE && event.newGen != event.originalGen) {
            ci.cancel();
        }
    }
}
