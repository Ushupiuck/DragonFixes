package cc.unilock.dragonfixes.mixin.late.am2;

import am2.ItemFrameWatcher;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.entity.item.EntityItemFrame;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;

@Mixin(value = ItemFrameWatcher.class, remap = false)
public abstract class ItemFrameWatcherMixin {
    @Shadow @Final private List<?> queuedRemoveFrames;

    // The server queues removal of an empty frame. If a book goes in before
    // the next tick, AM2 processes the new watch first, then deletes it.
    // Cancel only that stale removal, under AM2's lock, using its side-aware key.
    @ModifyArg(method = "startWatchingFrame(Lnet/minecraft/entity/item/EntityItemFrame;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"),
            index = 0, require = 1)
    private Object dragonfixes$keepRenewedWatch(Object key) {
        queuedRemoveFrames.remove(key);
        return key;
    }

    // Both sides drain their removal queues. The particle method is stripped
    // on a dedicated server and must never run on the integrated server thread.
    @WrapWithCondition(method = "updateQueuedChanges(Z)V", at = @At(value = "INVOKE",
            target = "Lam2/ItemFrameWatcher;spawnCompendiumCompleteParticles(Lnet/minecraft/entity/item/EntityItemFrame;)V"),
            require = 1)
    private boolean dragonfixes$clientParticlesOnly(ItemFrameWatcher watcher, EntityItemFrame frame) {
        return frame.worldObj.isRemote;
    }
}
