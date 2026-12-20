package cc.unilock.dragonfixes;

import com.gtnewhorizon.gtnhlib.config.Config;

/** Optional RTG-only enhancements, independent of ChromatiCraft integration. */
@Config(modid = "dragonfixes", category = "rtg")
public class DragonFixesRtgConfig {
    @Config.Comment("Run Biomes O' Plenty's native quicksand feature in RTG Desert and Desert Hills when RTG skips the base biome decorations. Respects BoP biome overrides and Hodgepodge's quicksand setting. Affects new terrain after restart.")
    @Config.DefaultBoolean(false)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"RTG", "BiomesOPlenty"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean restoreBopDesertQuicksand;

    @Config.Comment("Restore clustered placement in RTG's WorldGenGrass generator (ordinary grass, double plants, leaf patches and other blocks using that generator). False preserves RTG's current single-placement behavior and random sequence. True scatters multiple candidate placements around each existing decoration origin; biome decoration frequency and existing river checks are unchanged. Only affects newly generated terrain, can change subsequent decoration RNG, and requires a Minecraft/server restart.")
    @Config.DefaultBoolean(false)
    @Config.RequiresMcRestart
    public static boolean enableClusteredVegetation;

    @Config.Comment("Maximum candidate placements per ordinary grass/other single-block vegetation generator invocation, not per chunk. Each candidate still needs suitable ground and empty space; repeated coordinates are skipped. 32 is a moderate starting value; 128 restores the historical attempt budget. Higher values increase decoration work and density.")
    @Config.DefaultInt(32)
    @Config.RangeInt(min = 1, max = 128)
    @Config.RequiresMcRestart
    public static int grassClusterAttempts;

    @Config.Comment("Maximum candidate placements per double-height plant generator invocation (e.g. tall grass or large flowers). Both blocks must fit according to vanilla placement rules. 16 is a moderate starting value; 64 is the historical attempt budget.")
    @Config.DefaultInt(16)
    @Config.RangeInt(min = 1, max = 64)
    @Config.RequiresMcRestart
    public static int doublePlantClusterAttempts;

    @Config.Comment("Maximum candidate placements per RTG leaf-patch generator invocation (not tree canopies or the separate shrub generator). Leaves still require grass underneath. 16 is a moderate starting value; 64 is the historical attempt budget.")
    @Config.DefaultInt(16)
    @Config.RangeInt(min = 1, max = 64)
    @Config.RequiresMcRestart
    public static int leafClusterAttempts;

    @Config.Comment("Horizontal random-scatter bound for every cluster: offsets are the difference of two random integers in [0, bound), so 1 stays in the original column and 8 scatters up to 7 blocks in each direction, favoring the center. The historical vertical scatter remains +/-3 blocks. Capped at 8 to avoid expanding the original population footprint.")
    @Config.DefaultInt(8)
    @Config.RangeInt(min = 1, max = 8)
    @Config.RequiresMcRestart
    public static int vegetationScatterRadius;
}
