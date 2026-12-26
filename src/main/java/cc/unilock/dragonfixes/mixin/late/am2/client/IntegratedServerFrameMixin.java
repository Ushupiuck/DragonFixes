package cc.unilock.dragonfixes.mixin.late.am2.client;

import am2.AMCore;
import am2.proxy.tick.ClientTickHandler;
import cpw.mods.fml.common.gameevent.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientTickHandler.class, remap = false)
public abstract class IntegratedServerFrameMixin {
    // ClientProxy registers this handler instead of ServerTickHandler. FML
    // delivers ServerTickEvent here on the integrated server thread only.
    // Mirror the dedicated server's START call, leaving client particles alone.
    @Inject(method = "onServerTick(Lcpw/mods/fml/common/gameevent/TickEvent$ServerTickEvent;)V",
            at = @At("HEAD"), require = 1)
    private void dragonfixes$tickServerFrames(TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (event.phase == TickEvent.Phase.START) {
            AMCore.proxy.itemFrameWatcher.checkWatchedFrames(false);
        }
    }
}
