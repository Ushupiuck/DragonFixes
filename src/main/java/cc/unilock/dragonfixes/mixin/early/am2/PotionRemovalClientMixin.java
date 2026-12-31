package cc.unilock.dragonfixes.mixin.early.am2;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.potion.Potion;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import cc.unilock.dragonfixes.compat.am2.PotionRemoval;

@Mixin(NetHandlerPlayClient.class)
public abstract class PotionRemovalClientMixin {

    @Shadow
    public abstract void handleRemoveEntityEffect(S1EPacketRemoveEntityEffect packet);

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true, require = 1)
    private void dragonfixes$removeExtendedEffect(S3FPacketCustomPayload packet, CallbackInfo ci) {
        if (!PotionRemoval.CHANNEL.equals(packet.func_149169_c())) return;
        S1EPacketRemoveEntityEffect removal = PotionRemoval.decode(packet.func_149168_d(), Potion.potionTypes.length);
        if (removal != null) handleRemoveEntityEffect(removal);
        ci.cancel();
    }
}
