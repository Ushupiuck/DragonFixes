package cc.unilock.dragonfixes.mixin.late.dragonapi;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import Reika.DragonAPI.ModRegistry.ModCropList;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.LoaderState;

@Mixin(value = ModCropList.class, remap = false)
public abstract class ModCropListMixin {

    // V33b assumes every loaded Extra Utilities instance registered its Ender Lily.
    // Follow the existing absent-crop path only after XU has read its configuration.
    @ModifyExpressionValue(
        method = "<init>(Ljava/lang/String;ILReika/DragonAPI/ModList;ILjava/lang/String;IILReika/DragonAPI/ModRegistry/ModWoodList$VarType;)V",
        at = @At(value = "INVOKE", target = "LReika/DragonAPI/Interfaces/Registry/ModEntry;isLoaded()Z"),
        require = 0,
        allow = 1)
    private boolean dragonfixes$checkEnderLily(boolean loaded) {
        if (!loaded || !"ENDER".equals(((Enum<?>) (Object) this).name())
            || !Loader.instance()
                .hasReachedState(LoaderState.INITIALIZATION))
            return loaded;
        try {
            return Class.forName("com.rwtema.extrautils.ExtraUtils")
                .getField("enderLilyEnabled")
                .getBoolean(null);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // Unknown XU versions keep DragonAPI's original lookup and diagnostics.
            return loaded;
        }
    }
}
