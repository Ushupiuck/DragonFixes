package cc.unilock.dragonfixes.mixin.late.battletowers;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import cc.unilock.dragonfixes.compat.battletowers.TowerCollapseAnchor;
import cc.unilock.dragonfixes.compat.battletowers.TowerCollapsePlan;
import cc.unilock.dragonfixes.compat.battletowers.TowerCollapseWorld;

@Pseudo
@Mixin(targets = "atomicstryker.battletowers.common.AS_EntityGolem", remap = false)
public abstract class TowerCollapseGolemMixin implements TowerCollapseAnchor {
    @Shadow private int towerX;
    @Shadow private int towerY;
    @Shadow private int towerZ;

    @Unique private TowerCollapsePlan dragonfixes$plan;
    @Unique private int dragonfixes$towerType;
    @Unique private boolean dragonfixes$handled;

    @Override
    public void dragonfixes$recordTower(int x, int z, TowerCollapsePlan plan, int type) {
        towerX = x;
        towerY = plan.y(0);
        towerZ = z;
        dragonfixes$plan = plan;
        dragonfixes$towerType = type;
    }

    @Inject(method = {"func_70645_a", "onDeath"}, at = @At("HEAD"), require = 1)
    private void dragonfixes$startCollapse(DamageSource damage, CallbackInfo ci) {
        Entity golem = (Entity) (Object) this;
        World world = golem.worldObj;
        if (world.isRemote || dragonfixes$handled) return;
        TowerCollapsePlan plan = dragonfixes$plan;
        int x = towerX, z = towerZ;
        int type = dragonfixes$towerType;
        if (plan == null && towerY >= 0) {
            // Old Battle Towers truncated negative coordinates towards zero.
            for (int dx = 0; dx >= -1 && plan == null; dx--) {
                for (int dz = 0; dz >= -1 && plan == null; dz--) {
                    plan = TowerCollapseWorld.infer(world, towerX + dx, towerY, towerZ + dz);
                    if (plan != null) {
                        x = towerX + dx;
                        z = towerZ + dz;
                        type = TowerCollapseWorld.inferType(world, x, towerY, z);
                    }
                }
            }
        }
        if (plan != null) {
            dragonfixes$handled = TowerCollapseWorld.start(world, x, z, plan,
                    type, damage.getEntity());
        }
    }

    // The original checks towerY > 50. Suppress only its demolition branch
    // once our replacement has handled the death; leave native drops untouched.
    @ModifyConstant(method = {"func_70645_a", "onDeath"}, constant = @Constant(intValue = 50), require = 1)
    private int dragonfixes$skipNativeCollapse(int cutoff) {
        return dragonfixes$handled ? Integer.MAX_VALUE : cutoff;
    }

    @Inject(method = {"func_70014_b", "writeEntityToNBT"}, at = @At("TAIL"), require = 1)
    private void dragonfixes$saveOrigin(NBTTagCompound nbt, CallbackInfo ci) {
        if (dragonfixes$plan == null) return;
        nbt.setInteger("DragonFixesTowerBottom", dragonfixes$plan.bottom);
        nbt.setInteger("DragonFixesTowerTop", dragonfixes$plan.top);
        nbt.setBoolean("DragonFixesTowerUnderground", dragonfixes$plan.underground);
        nbt.setInteger("DragonFixesTowerType", dragonfixes$towerType);
    }

    @Inject(method = {"func_70037_a", "readEntityFromNBT"}, at = @At("TAIL"), require = 1)
    private void dragonfixes$loadOrigin(NBTTagCompound nbt, CallbackInfo ci) {
        if (!nbt.hasKey("DragonFixesTowerBottom") || !nbt.hasKey("DragonFixesTowerTop")) return;
        try {
            dragonfixes$plan = new TowerCollapsePlan(nbt.getInteger("DragonFixesTowerBottom"),
                    nbt.getInteger("DragonFixesTowerTop"), nbt.getBoolean("DragonFixesTowerUnderground"));
            dragonfixes$towerType = nbt.getInteger("DragonFixesTowerType");
        } catch (IllegalArgumentException ignored) {
            dragonfixes$plan = null;
        }
    }
}
