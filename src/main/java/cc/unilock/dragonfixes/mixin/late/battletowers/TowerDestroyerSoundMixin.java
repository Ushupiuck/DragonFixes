package cc.unilock.dragonfixes.mixin.late.battletowers;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Fix sound names even if an old tower cannot be safely identified by the replacement. */
@Pseudo
@Mixin(targets = "atomicstryker.battletowers.common.AS_TowerDestroyer", remap = false)
public abstract class TowerDestroyerSoundMixin {
    @ModifyConstant(method = "<init>", constant = @Constant(stringValue = "towerbreakstart"), require = 1)
    private String dragonfixes$warningSound(String original) {
        return "battletowers:towerbreakstart";
    }

    @ModifyConstant(method = "createSFX", constant = @Constant(stringValue = "towercrumble"), require = 1)
    private String dragonfixes$crumbleSound(String original) {
        return "battletowers:towercrumble";
    }
}
