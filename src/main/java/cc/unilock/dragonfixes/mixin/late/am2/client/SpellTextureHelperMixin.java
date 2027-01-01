package cc.unilock.dragonfixes.mixin.late.am2.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import am2.spell.SpellTextureHelper;

@Mixin(value = SpellTextureHelper.class, remap = false)
public abstract class SpellTextureHelperMixin {

    // Both the directory and jar branches build names relative to textures/items/.
    // The absolute /assets/... path used for discovery must keep its leading slash.
    @ModifyConstant(
        method = "getResourceListing",
        constant = @Constant(stringValue = "/spells/icons/"),
        expect = 2,
        require = 0)
    private static String dragonfixes$relativeSpellIconPrefix(String original) {
        return "spells/icons/";
    }
}
