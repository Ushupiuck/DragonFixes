package cc.unilock.dragonfixes.mixin.early.am2;

import cc.unilock.dragonfixes.compat.am2.EtheriumCompat;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PathFinder.class)
public abstract class EtheriumPathFinderMixin {
    // Vanilla's water escape branch temporarily disables the avoid-water flag.
    // Enable it for immersed mobs without permanently changing navigator flags.
    @WrapOperation(method = "createEntityPathTo(Lnet/minecraft/entity/Entity;DDDF)Lnet/minecraft/pathfinding/PathEntity;",
            at = @At(value = "FIELD", target = "Lnet/minecraft/pathfinding/PathFinder;canEntityDrown:Z"),
            require = 1)
    private boolean dragonfixes$canSurface(PathFinder finder, Operation<Boolean> original, Entity entity) {
        return original.call(finder) || EtheriumCompat.isNavigatingEtherium(entity);
    }

    @WrapOperation(method = "createEntityPathTo(Lnet/minecraft/entity/Entity;DDDF)Lnet/minecraft/pathfinding/PathEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isInWater()Z"),
            require = 1)
    private boolean dragonfixes$inSwimmableLiquid(Entity entity, Operation<Boolean> original) {
        return original.call(entity) || EtheriumCompat.isNavigatingEtherium(entity);
    }

    // This alias is local to the native surface scan; no actual block changes.
    @WrapOperation(method = "createEntityPathTo(Lnet/minecraft/entity/Entity;DDDF)Lnet/minecraft/pathfinding/PathEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/IBlockAccess;getBlock(III)Lnet/minecraft/block/Block;"),
            require = 2)
    private Block dragonfixes$surfaceBlock(IBlockAccess world, int x, int y, int z,
            Operation<Block> original, Entity entity) {
        Block block = original.call(world, x, y, z);
        if (EtheriumCompat.usesSwimNavigation(entity) && EtheriumCompat.isEtherium(block.getMaterial())) {
            return Blocks.water;
        }
        return block;
    }

    // Only the candidate block in vanilla's node classification is aliased.
    // Its existing avoid-water policy still applies when a mob is on dry land.
    @WrapOperation(method = "func_82565_a",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBlock(III)Lnet/minecraft/block/Block;", ordinal = 0),
            require = 1)
    private static Block dragonfixes$swimmableNode(World world, int x, int y, int z,
            Operation<Block> original, Entity entity) {
        Block block = original.call(world, x, y, z);
        if (EtheriumCompat.usesSwimNavigation(entity) && EtheriumCompat.isEtherium(block.getMaterial())) {
            return Blocks.water;
        }
        return block;
    }
}
