package cc.unilock.dragonfixes.mixin.early.am2;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.potion.PotionEffect;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.llamalad7.mixinextras.sugar.Local;

import cc.unilock.dragonfixes.compat.am2.PotionRemoval;

@Mixin(EntityPlayerMP.class)
public abstract class PotionRemovalServerMixin {

    @ModifyArg(
        method = "onFinishedPotionEffect",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/NetHandlerPlayServer;sendPacket(Lnet/minecraft/network/Packet;)V"),
        index = 0,
        require = 1)
    private Packet dragonfixes$sendFullPotionId(Packet packet, @Local(argsOnly = true) PotionEffect effect) {
        return PotionRemoval.forPlayer(packet, ((EntityPlayerMP) (Object) this).getEntityId(), effect.getPotionID());
    }
}
