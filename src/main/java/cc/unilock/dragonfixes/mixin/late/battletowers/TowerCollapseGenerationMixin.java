package cc.unilock.dragonfixes.mixin.late.battletowers;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import cc.unilock.dragonfixes.compat.battletowers.TowerCollapseAnchor;
import cc.unilock.dragonfixes.compat.battletowers.TowerCollapsePlan;

@Pseudo
@Mixin(targets = "atomicstryker.battletowers.common.AS_WorldGenTower", remap = false)
public abstract class TowerCollapseGenerationMixin {
    @Redirect(method = "generate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;func_72838_d(Lnet/minecraft/entity/Entity;)Z"), require = 1)
    private boolean dragonfixes$recordGolemOrigin(World world, Entity entity,
            World generatorWorld, int x, int surface, int z, int type, boolean underground) {
        if (entity instanceof TowerCollapseAnchor) {
            TowerCollapsePlan plan = TowerCollapsePlan.generated(surface, underground);
            if (plan != null) ((TowerCollapseAnchor) entity).dragonfixes$recordTower(x, z, plan, type);
        }
        return world.spawnEntityInWorld(entity);
    }
}
