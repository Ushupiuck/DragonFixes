package cc.unilock.dragonfixes.mixin.late.rtg;

import cc.unilock.dragonfixes.DragonFixesRtgConfig;
import cc.unilock.dragonfixes.compat.rtg.VegetationScatter;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rtg.world.gen.feature.WorldGenGrass;

import java.util.Random;

@Mixin(WorldGenGrass.class)
public abstract class ClusteredVegetationMixin {
    @Shadow(remap = false) protected abstract Block block();
    @Shadow(remap = false) protected abstract int metadata();
    @Shadow(remap = false) protected abstract void setBlock(Random random);

    @Inject(method = "generate", at = @At("HEAD"), cancellable = true, require = 1)
    private void dragonfixes$clusterVegetation(World world, Random random, int x, int y, int z,
            CallbackInfoReturnable<Boolean> cir) {
        // The mixin is only selected at startup when the module is enabled.
        // Retain RTG's original downward search and its once-per-cluster
        // random block selection (including WorldGenGrass.RandomType).
        y = Math.min(y, 255);
        while (y > 0) {
            if (!world.isAirBlock(x, y, z) || world.getBlock(x, y, z).isLeaves(world, x, y, z)) break;
            y--;
        }
        setBlock(random);
        Block selected = block();
        int meta = metadata();
        int attempts = selected == Blocks.double_plant
                ? Math.min(64, DragonFixesRtgConfig.doublePlantClusterAttempts)
                : selected == Blocks.leaves
                    ? Math.min(64, DragonFixesRtgConfig.leafClusterAttempts)
                    : DragonFixesRtgConfig.grassClusterAttempts;
        VegetationScatter.scatter(random, x, y, z, attempts, DragonFixesRtgConfig.vegetationScatterRadius,
                (px, py, pz) -> {
                    if (!world.isAirBlock(px, py, pz)) return;
                    if (selected == Blocks.double_plant) {
                        if (py < 254 && Blocks.double_plant.canPlaceBlockAt(world, px, py, pz)) {
                            Blocks.double_plant.func_149889_c(world, px, py, pz, meta, 0);
                        }
                    } else if (selected == Blocks.leaves) {
                        if (py > 0 && world.getBlock(px, py - 1, pz) == Blocks.grass) {
                            world.setBlock(px, py, pz, selected, meta, 0);
                        }
                    } else if (selected.canBlockStay(world, px, py, pz)) {
                        world.setBlock(px, py, pz, selected, meta, 0);
                    }
                });
        cir.setReturnValue(true);
    }
}
