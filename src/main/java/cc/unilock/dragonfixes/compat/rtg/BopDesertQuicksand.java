package cc.unilock.dragonfixes.compat.rtg;

import java.util.Random;

import net.minecraft.world.World;

import biomesoplenty.common.biome.overridden.BiomeGenBOPDesert;
import biomesoplenty.common.world.generation.IBOPWorldGenerator;
import biomesoplenty.common.world.generation.WorldGenFieldAssociation;
import rtg.api.biome.BiomeConfig;
import rtg.config.rtg.ConfigRTG;
import rtg.util.CellNoise;
import rtg.util.OpenSimplexNoise;
import rtg.world.biome.deco.DecoBase;
import rtg.world.biome.deco.DecoBaseBiomeDecorations;
import rtg.world.biome.realistic.RealisticBiomeBase;
import rtg.world.biome.realistic.vanilla.RealisticBiomeVanillaBase;

/** Adds just the missing BoP feature after RTG has registered its desert decorations. */
public final class BopDesertQuicksand extends DecoBase {
    private static final String FEATURE = "generateQuicksand";
    private final IBOPWorldGenerator generator;

    private BopDesertQuicksand(IBOPWorldGenerator generator) {
        this.generator = generator;
    }

    public static void register() {
        if (!ConfigRTG.enableRTGBiomeDecorations) return;
        WorldGenFieldAssociation.WorldFeature feature = WorldGenFieldAssociation.getAssociatedFeature(FEATURE);
        if (feature == null) return;
        IBOPWorldGenerator generator = feature.getBOPWorldGenerator();
        if (generator == null) return;
        addTo(RealisticBiomeVanillaBase.vanillaDesert, generator);
        addTo(RealisticBiomeVanillaBase.vanillaDesertHills, generator);
    }

    private static void addTo(RealisticBiomeBase biome, IBOPWorldGenerator generator) {
        if (biome == null || !(biome.baseBiome instanceof BiomeGenBOPDesert)
                || !biome.config._boolean(BiomeConfig.useRTGDecorationsId)) return;
        for (DecoBase deco : biome.decos) {
            if (deco instanceof BopDesertQuicksand || (deco instanceof DecoBaseBiomeDecorations && deco.allowed)) {
                return;
            }
        }
        biome.addDeco(new BopDesertQuicksand(generator));
    }

    @Override
    public void generate(RealisticBiomeBase biome, World world, Random rand, int blockX, int blockZ,
            OpenSimplexNoise simplex, CellNoise cell, float strength, float river, boolean hasPlacedVillageBlocks) {
        if (strength <= 0.3f || hasPlacedVillageBlocks) return;

        // RTG passes block origins. Use the same positions on both sides of a mixed desert chunk
        // without advancing RTG's shared decoration RNG. BoP checks its own feature flag here.
        long chunkSeed = (blockX >> 4) * 341873128712L + (blockZ >> 4) * 132897987541L;
        long seed = world.getSeed() ^ chunkSeed ^ 0x424F505153L;
        generator.setupGeneration(world, new Random(seed), (BiomeGenBOPDesert) biome.baseBiome,
                FEATURE, blockX, blockZ);
    }
}
