package cc.unilock.dragonfixes.mixin.early.am2;

import net.minecraft.network.play.server.S1DPacketEntityEffect;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

/** DragonAPI V33b widens the ID to an int but leaves the vanilla byte mask on the constructor input. */
@Mixin(S1DPacketEntityEffect.class)
public abstract class PotionPacketIdMixin {

    @ModifyConstant(
        method = "<init>(ILnet/minecraft/potion/PotionEffect;)V",
        slice = @Slice(
            from = @At(value = "INVOKE", target = "Lnet/minecraft/potion/PotionEffect;getPotionID()I"),
            to = @At(value = "INVOKE", target = "Lnet/minecraft/potion/PotionEffect;getAmplifier()I")),
        constant = @Constant(intValue = 255),
        require = 0,
        allow = 1)
    private static int dragonfixes$keepPotionId(int mask) {
        // id & -1 is the identity. Leave the amplifier mask and Hodgepodge duration hooks alone.
        return -1;
    }
}
