package cc.unilock.dragonfixes.mixin.late.am2;

import net.minecraft.potion.Potion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = "am2.configuration.AMConfig", remap = false)
public abstract class PotionIdCapacityMixin {

    @ModifyConstant(
            method = "validatePotionId(II)I",
            constant = @Constant(intValue = 128),
            require = 2)
    private static int dragonfixes$validatePotionCapacity(int original) {
        return Potion.potionTypes.length;
    }

    @ModifyConstant(
            method = "resolvePotionId(IILjava/util/function/IntPredicate;)I",
            constant = @Constant(intValue = 128),
            require = 1)
    private static int dragonfixes$resolvePotionCapacity(int original) {
        return Potion.potionTypes.length;
    }
}
