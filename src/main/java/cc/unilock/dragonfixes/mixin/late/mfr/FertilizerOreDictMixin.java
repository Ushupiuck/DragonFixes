package cc.unilock.dragonfixes.mixin.late.mfr;

import net.minecraft.item.Item;
import net.minecraftforge.oredict.OreDictionary;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Prevent the dye registration at its source, before other mods cache it. */
@Pseudo
@Mixin(targets = "powercrystals.minefactoryreloaded.setup.recipe.Vanilla", remap = false)
public abstract class FertilizerOreDictMixin {
    @Redirect(method = "registerOredict",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/oredict/OreDictionary;registerOre(Ljava/lang/String;Lnet/minecraft/item/Item;)V"),
            require = 0, remap = false)
    private static void dragonfixes$skipBrownFertilizer(String name, Item item) {
        // In this MFR method the only dyeBrown registration is fertilizer.
        if (!"dyeBrown".equals(name)) OreDictionary.registerOre(name, item);
    }
}
