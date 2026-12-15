package cc.unilock.dragonfixes.mixin.late.battletowers;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import cc.unilock.dragonfixes.compat.battletowers.TowerPentagonWorld;

@Pseudo
@Mixin(targets = "atomicstryker.battletowers.common.WorldGenHandler", remap = false)
public abstract class PentagonalWorldGenMixin {
    @Inject(method = "generate", at = @At("HEAD"), cancellable = true, require = 1)
    private void dragonfixes$gateCandidate(Random random, int chunkX, int chunkZ, World world,
            IChunkProvider generator, IChunkProvider provider, CallbackInfo ci) {
        if (!TowerPentagonWorld.allows(world, chunkX, chunkZ)) ci.cancel();
    }

    // Original 1.5.1 incorrectly queries the biome using raw chunk coordinates.
    @Redirect(method = "generate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;func_72807_a(II)Lnet/minecraft/world/biome/BiomeGenBase;"),
            require = 1)
    private BiomeGenBase dragonfixes$correctBiome(World world, int chunkX, int chunkZ) {
        return world.getBiomeGenForCoords((chunkX << 4) + 8, (chunkZ << 4) + 8);
    }

    @ModifyArgs(method = "generate", at = @At(value = "INVOKE",
            target = "Latomicstryker/battletowers/common/WorldGenHandler;generateSurface(Lnet/minecraft/world/World;Ljava/util/Random;II)V"),
            require = 1)
    private void dragonfixes$centerTower(Args args) {
        args.set(2, (int) args.get(2) + 8);
        args.set(3, (int) args.get(3) + 8);
    }
}
