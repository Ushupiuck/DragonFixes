package cc.unilock.dragonfixes.mixin.late.battletowers;

import java.lang.reflect.Field;
import java.util.Random;

import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;
import cc.unilock.dragonfixes.compat.battletowers.TowerStructureProtection;
import cc.unilock.dragonfixes.compat.battletowers.TowerPentagonWorld;

@Pseudo
@Mixin(targets = "atomicstryker.battletowers.common.WorldGenHandler", remap = false)
public abstract class WorldGenHandlerPlacementMixin {
    // The natural-generation caller removes its tentative TowerPosition on false.
    // Explicit administrative spawn/regenerate/delete commands remain unchanged.
    @Inject(method = "attemptToSpawnTower", at = @At(value = "INVOKE",
            target = "Latomicstryker/battletowers/common/AS_WorldGenTower;generate(Lnet/minecraft/world/World;IIIIZ)V"),
            cancellable = true, require = 1)
    private void dragonfixes$rejectOccupiedSite(World world, @Coerce Object position, Random random,
            int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (DragonFixesConfig.protectBattleTowerStructures) {
            boolean underground;
            try {
                Field field = position.getClass().getDeclaredField("underground");
                field.setAccessible(true);
                underground = field.getBoolean(position);
            } catch (ReflectiveOperationException | RuntimeException e) {
                DragonFixes.LOGGER.warn("Battle Towers placement: could not read tower orientation; rejecting site.", e);
                cir.setReturnValue(false);
                return;
            }
            if (!TowerStructureProtection.isClear(world, x, y, z, underground)) {
                TowerPentagonWorld.collision(world, x, z);
                DragonFixes.LOGGER.info("Battle Towers placement: rejected occupied site at {}, {}, {} in dimension {}.",
                        x, y, z, world.provider.dimensionId);
                cir.setReturnValue(false);
                return;
            }
        }
        // This is intentionally LAST: biome, native spacing, terrain, tower
        // choice and optional structure checks have already passed.
        // False makes the original caller remove its tentative registration.
        // Unlike a collision, a random skip does not schedule a retry.
        if (TowerPentagonWorld.skipPlacement(world, x, z)) {
            DragonFixes.LOGGER.debug("Battle Towers placement: intentionally skipped valid site at {}, {}, {}.",
                    x, y, z);
            cir.setReturnValue(false);
        }
    }
}
