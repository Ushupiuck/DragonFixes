package cc.unilock.dragonfixes.mixin.early.client;

import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.google.common.collect.SetMultimap;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.compat.client.MissingTextureSummary;
import cpw.mods.fml.client.FMLClientHandler;

@Mixin(value = FMLClientHandler.class, remap = false)
public abstract class MissingTextureSummaryMixin {

    @Shadow
    private SetMultimap<String, ResourceLocation> missingTextures;

    // Hodgepodge can cancel the report and discard the sets inside logMissingTextureErrors.
    // Read them once at the caller so neither mixin depends on the other's priority.
    @Inject(
        method = "onInitializationComplete",
        at = @At(value = "INVOKE", target = "Lcpw/mods/fml/client/FMLClientHandler;logMissingTextureErrors()V"),
        require = 0)
    private void dragonfixes$reportMissingTextures(CallbackInfo ci) {
        if (!missingTextures.isEmpty()) {
            DragonFixes.LOGGER.info(
                "Missing textures by domain (count and sample) {}",
                MissingTextureSummary.describe(missingTextures.asMap()));
        }
    }
}
