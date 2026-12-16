package cc.unilock.dragonfixes;

import com.gtnewhorizon.gtnhlib.config.Config;

@Config(modid = "dragonfixes")
public class DragonFixesConfig {
    @Config.Comment("Prevents AM2 Etherium lakes and pools in village population areas, with a two-block clearance.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"arsmagica2"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean preventEtheriumInVillages;

    @Config.Comment("Prevents MFR sewage, sludge and mushroom soup lakes in village population areas.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"MineFactoryReloaded"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean preventMfrLakesInVillages;

    @Config.Comment("Rejects vanilla, AM2 and MFR lakes or pools before they carve through protected structure blocks or non-ore tile entities. Independent of village exclusion.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean protectLakesFromStructures;

    @Config.Comment("Rejects natural Battle Tower sites whose building volume or foundations overlap protected structure blocks or non-ore tile entities.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"BattleTowers"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean protectBattleTowerStructures;

    @Config.Comment("Replaces per-chunk Battle Tower attempts with seed-rotated expanding alternating pentagons and octagons, spaced 816 blocks in radius, with up to 320 blocks of seeded positional jitter and deterministic minimum 600-block candidate separation. With structure protection enabled, a collision schedules one retry about ten chunks away, without forcing chunk generation.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"BattleTowers"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean enablePentagonalBattleTowers;

    @Config.Comment("Percentage chance to intentionally abandon an otherwise valid natural Battle Tower site, including a collision retry. Evaluated after all placement checks. No replacement or further retry. Requires pentagonal tower distribution.")
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 0, max = 100)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"BattleTowers"}, mode = Config.RequiresMod.Mode.AND)
    public static int battleTowerSkipChance;

    @Config.Comment("Fixes Battle Towers chest overwrites and quantity ranges, and adds tiered loot from GTNH's installed Roguelike Dungeons loot_all settings if present.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"BattleTowers"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixBattleTowerLoot;

    @Config.Comment("Restore Battle Towers demolition sounds, particles, tick timing and actual tower bounds.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"BattleTowers"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixBattleTowerDemolition;

    @Config.Comment("Allows one Biomes O' Plenty persimmon to be crafted into one HarvestCraft persimmon for existing sapling recipes. Requires both mods.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"BiomesOPlenty", "harvestcraft"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixPersimmonConversion;

    @Config.Comment("Uses LV components for MFR conveyors and the potato cannon, an MV circuit for PRC housing, tiered logic expansion card recipes, and retires the plain machine block and plastic tank when no remaining crafting recipes require them. Requires MFR and GregTech.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"MineFactoryReloaded", "gregtech"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixMfrHardware;

    @Config.Comment("Retires MFR's duplicate sugar charcoal item and block in favor of GTNH's existing coke oven chain, with one-way conversion for old stacks and NEI hiding. Requires MFR and GregTech.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"MineFactoryReloaded", "gregtech"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixMfrSugarCharcoal;

    @Config.Comment("Registers MFR/shared GalaxySpace biofuel as a GregTech combustion fuel at 192 EU/L (ethanol equivalent), unless already registered. Requires MFR and GregTech.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"MineFactoryReloaded", "gregtech"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixMfrBiofuel;

    @Config.Comment("Preserves the historical GT++ sludge Chemical Dehydrator recipe if no native sludge-only recipe exists. Requires MFR and GregTech.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"MineFactoryReloaded", "gregtech"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixMfrSludgeProcessing;

    @Config.Comment("Recovers biomass and trace minerals from MFR sewage in GregTech centrifuges and electrolyzers, including industrial variants. Requires MFR and GregTech.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"MineFactoryReloaded", "gregtech"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixMfrSewageRecovery;

    @Config.Comment("Integrates MFR Industrial Fertilizer with GTNH thermal sewage processing and CropsNH (50 potency), removes its brown dye registration and crafting-grid production. Requires MFR and GregTech.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"MineFactoryReloaded", "gregtech"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixMfrFertilizer;

    @Config.Comment("Uses GregTech compressors for MFR meat packing and macerators for irreversible mincemeat recycling instead of crafting-grid conversions. Requires MFR and GregTech.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"MineFactoryReloaded", "gregtech"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixMfrMeatProcessing;

    @Config.Comment("Integrates MineFactory Reloaded raw rubber into GTNH resin processing, removes furnace rubber/plastic shortcuts and enables rubber-leaf extraction. Requires MFR, GregTech and IC2.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"MineFactoryReloaded", "gregtech", "IC2"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixMfrRubberProgression;

    @Config.Comment("Experimental RTG/EndlessIDs compatibility correction. EndlessIDs invokes RTG map generation once for every column (256 times per chunk); this restores one call per distinct biome in ascending ID order, reducing redundant volcano/map-generation work. Requires both mods. May change terrain features and RNG relative to old chunks; restart and test on new worlds.")
    @Config.DefaultBoolean(false)
    @Config.RequiresMcRestart
    public static boolean optimizeRtgEndlessIdsMapGen;

    @Config.Comment("Opt-in wall-clock stack sampling of the integrated/dedicated server during startup. Reports every five seconds and on startup completion. No per-chunk hooks or timings when disabled.")
    @Config.DefaultBoolean(false)
    @Config.RequiresMcRestart
    public static boolean enableWorldStartupProfiler;

    @Config.Comment("Disables the hardcoded checks for Void Monster spawning in certain dimensions, instead always respecting the config")
    @Config.DefaultBoolean(false)
    public static boolean disableVoidMonsterHardcode;

    @Config.Comment("Disables the hardcoded check for spawning the Void Monster on the Nether roof")
    @Config.DefaultBoolean(false)
    public static boolean disableVoidMonsterNetherRoof;

    @Config.Comment("Suppresses Reika's native fluid tank tooltip lines in ChromatiCraft, RotaryCraft and ReactorCraft to avoid duplicate information when WAILAPlugins' IFluidHandler provider is enabled.")
    @Config.DefaultBoolean(false)
    public static boolean disableWailaPlugins;

    @Config.Comment("Disables DragonRealmCore's TickIntercept ASM (pauses the server when no players are online; disabled by default in DragonRealmCore config)")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean disableTickInterceptASM;

    @Config.Comment("Disables the TerritoryZone-based Stronghold generation system from DragonRealmCore")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean disableTerritoryStrongholdSystem;

    @Config.Comment("Prevents crashes in `EnergizationManager#getEnergizationLevel`; breaks DragonRealmCore's \"Atmospheric Permeability Mediation\" mechanic")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean energizationManagerFix;

    @Config.Comment("Replaces \"rubber\" with \"gemLatex\" in `RecipesDryingBed#addPostLoadRecipes` - avoids a progression skip in HBM's NTM")
    @Config.DefaultBoolean(false)
    @Config.RequiresMcRestart
    public static boolean replaceRubberWithGemLatex;

    @Config.Comment("Uses DragonAPI's native ChromatiCraft biome registration in Climate Control, refreshes stale biome IDs, and forwards custom shoreline and river placement to DragonAPI events. Changing this can cause borders between old and new chunks.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"climatecontrol", "ChromatiCraft"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixClimateControlChromaBiomeIntegration;

    @Config.Comment("Registers ChromatiCraft realistic-biome wrappers in RTG, preserves native Luminous Cliffs/Shores footprints through RTG's river/beach/ocean repair, and forwards Rainbow Stream river selection to DragonAPI. Does not change ordinary desert vegetation. Requires RTG and ChromatiCraft; changing it can cause borders between old and new chunks.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"RTG", "ChromatiCraft"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixRtgChromaBiomeIntegration;

    @Config.Comment("Registers native ChromatiCraft biomes in RWG1, derives cliff shores from adjacent water, and forwards river placement to DragonAPI. Changes biome lists; use new worlds or expect chunk borders.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"RWG", "ChromatiCraft"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixRwg1ChromaBiomeIntegration;

    @Config.Comment("Restores ChromatiCraft's parent-dependent Luminous Cliffs Shores and custom river biome rules in RWG2. Changing this can cause borders between old and new chunks.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    @Config.RequiresMod(value = {"rwg2", "ChromatiCraft"}, mode = Config.RequiresMod.Mode.AND)
    public static boolean fixChromaBiomeIntegration;

    @Config.Comment("Overrides RWG1/RWG2's climate pools for ChromatiCraft biomes. Changing these settings can cause borders between old and new chunks. Disable to retain the original HOT climate category.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean overrideChromaClimate;

    @Config.Comment("RWG1/RWG2 climate pools for Rainbow Forest. Valid values: SNOW, COLD (includes temperate), HOT, WET. Multiple values are allowed. Empty or invalid lists retain RWG1/RWG2's original placement.")
    @Config.DefaultStringList({"COLD"})
    @Config.RequiresMcRestart
    public static String[] rainbowForestClimate;

    @Config.Comment("RWG1/RWG2 climate pools for Ender Forest. Valid values: SNOW, COLD (includes temperate), HOT, WET. Multiple values are allowed. Empty or invalid lists retain RWG1/RWG2's original placement.")
    @Config.DefaultStringList({"COLD"})
    @Config.RequiresMcRestart
    public static String[] enderForestClimate;

    @Config.Comment("RWG1/RWG2 climate pools for Luminous Cliffs. Shores follow their parent when the corresponding RWG integration fix is enabled. In RWG1, the climate override also requires fixRwg1ChromaBiomeIntegration. Valid values: SNOW, COLD (includes temperate), HOT, WET. Multiple values are allowed. Empty or invalid lists retain RWG1/RWG2's original placement.")
    @Config.DefaultStringList({"COLD"})
    @Config.RequiresMcRestart
    public static String[] luminousCliffsClimate;
}
