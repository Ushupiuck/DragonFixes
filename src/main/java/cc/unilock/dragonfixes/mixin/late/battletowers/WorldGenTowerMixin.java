package cc.unilock.dragonfixes.mixin.late.battletowers;

import cc.unilock.dragonfixes.compat.battletowers.TowerLootCompat;
import cc.unilock.dragonfixes.compat.battletowers.TowerLootPolicy;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "atomicstryker.battletowers.common.AS_WorldGenTower", remap = false)
public abstract class WorldGenTowerMixin {
    // The 1.7.10 release creates each chest half before entering its attempt loop.
    @Inject(method = "generate", at = @At(value = "INVOKE",
            target = "Latomicstryker/battletowers/common/TowerStageItemManager;getStageItem(Ljava/util/Random;)Lnet/minecraft/item/ItemStack;"),
            require = 1)
    private void dragonfixes$addTierLoot(World world, int x, int y, int z, int type, boolean underground,
            CallbackInfo ci, @Local(index = 14) int floor, @Local(index = 15) boolean topFloor,
            @Local(index = 16) int builderHeight, @Local(index = 18) int half, @Local(index = 19) int attempt) {
        if (attempt != 0) return;
        TileEntity tile = world.getTileEntity(x - half, builderHeight + 7, z + 3);
        if (tile instanceof TileEntityChest) {
            TowerLootCompat.populate((TileEntityChest) tile,
                    TowerLootPolicy.stage(floor, underground, topFloor), world.rand);
        }
    }

    // Target the SRG name present in the distributed, non-development Battle Towers JAR.
    @Redirect(method = "generate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/tileentity/TileEntityChest;func_70299_a(ILnet/minecraft/item/ItemStack;)V"),
            require = 1)
    private void dragonfixes$preventOverwrite(TileEntityChest chest, int slot, ItemStack stack) {
        TowerLootCompat.putInEmptySlot(chest, slot, stack);
    }
}
