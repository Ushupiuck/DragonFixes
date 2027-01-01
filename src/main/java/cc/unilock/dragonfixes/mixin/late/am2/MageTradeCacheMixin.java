package cc.unilock.dragonfixes.mixin.late.am2;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.kuba6000.mobsinfo.loader.VillagerTradesLoader;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Mixin(value = VillagerTradesLoader.class, remap = false)
public abstract class MageTradeCacheMixin {

    // MobsInfo hashes the mods owning trade handlers. Adding a provider to AM2 leaves that hash unchanged.
    // Separate the two formats so either installing or removing the provider refreshes villager data once.
    @ModifyExpressionValue(
        method = "generateVillagerTrades",
        at = @At(
            value = "INVOKE",
            target = "Lcom/kuba6000/mobsinfo/api/utils/ModUtils;getModListVersionForVillagerRecipes(Z)Ljava/lang/String;"),
        require = 2)
    private static String dragonfixes$mageTradeCache(String version) {
        return version + "-df-am2-mage-v1";
    }
}
