package cc.unilock.dragonfixes.mixin.early.am2;

import net.minecraft.client.entity.EntityPlayerSP;
import org.spongepowered.asm.mixin.Mixin;

/** Anchors the compatibility plugin to the transformed client player. */
@Mixin(EntityPlayerSP.class)
public abstract class PlayerAPIKeyboardCompatMixin {}
