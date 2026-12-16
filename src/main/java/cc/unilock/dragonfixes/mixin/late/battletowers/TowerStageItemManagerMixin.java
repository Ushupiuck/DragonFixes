package cc.unilock.dragonfixes.mixin.late.battletowers;

import cc.unilock.dragonfixes.compat.battletowers.TowerLootCursor;
import cc.unilock.dragonfixes.compat.battletowers.TowerLootPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "atomicstryker.battletowers.common.TowerStageItemManager", remap = false)
public abstract class TowerStageItemManagerMixin implements TowerLootCursor {
    @Shadow private int[] minAmount;
    @Shadow private int[] maxAmount;
    @Shadow private int curIndex;

    @Override
    public void dragonfixes$beginLootAttempt(int attempt) {
        curIndex = TowerLootPolicy.cursorForAttempt(curIndex, attempt);
    }

    @ModifyArg(method = "getStageItem", at = @At(value = "INVOKE",
            target = "Ljava/util/Random;nextInt(I)I", ordinal = 1), index = 0, require = 1)
    private int dragonfixes$correctItemRange(int bound) {
        return TowerLootPolicy.range(minAmount[curIndex], maxAmount[curIndex]);
    }

    @ModifyArg(method = "getStageItem", at = @At(value = "INVOKE",
            target = "Ljava/util/Random;nextInt(I)I", ordinal = 2), index = 0, require = 1)
    private int dragonfixes$correctBlockRange(int bound) {
        return TowerLootPolicy.range(minAmount[curIndex], maxAmount[curIndex]);
    }
}
