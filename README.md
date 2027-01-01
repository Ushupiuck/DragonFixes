Personal Fork of DragonFixes; a crude attempt at trying to make DApi + Chromaticraft work in GTNH, courtesy of some AI work. Original description below:



# DragonFixes

Various fixes for issues found in some of Reika's mods.
[GTNHLib](https://github.com/GTNewHorizons/GTNHLib) and [UniMixins](https://github.com/LegacyModdingMC/UniMixins) required.

The Daily 931 build targets GTNHLib 0.12.32, CodeChickenCore 1.5.3, NEI 2.9.45-GTNH and RWG alpha-1.6.1.
The development classpath uses UniMixins 0.3.1 or newer for Hodgepodge's long potion timers.
LiquidLogged 0.3.1 is a compile-only integration. A shared water predicate respects explicit fluid holders
and leaves decisions about other fluids to LiquidLogged.

Most credit goes to [gamrguy](https://github.com/gamrguy) a.k.a. "RobotLucca" a.k.a. "thegamemaster1234" for creating the original ASM-based ChromatiFixes

Fixes:
- On clients with Hodgepodge, logs a bounded `Missing textures by domain` summary with sample resource paths before the detailed texture report is suppressed.
- DragonAPI V33b skips the Ender Lily crop lookup when Extra Utilities has disabled the block. Enabled crops retain the usual registration checks.
- Disables the WAILA handlers for IFluidHandlers from Reika's mods, as WAILA provides its own handler for these (unilock)
- Ars Magica 2 Legacy (optional, compiled against [2.1.0](https://github.com/MrFuzzihead/ArsMagica-Legacy/releases/tag/2.1.0))
  - On 2.1.0 clients, registers spell icons relative to the item atlas so the bundled PNGs load without changing the icon order or saved spell indices.
  - With AM2 2.1.0 and MobsInfo 0.6.3, lists all 33 mage trades and their price ranges directly. Display weights use AM2's declared loot pools and average roll count. Installing or removing the provider changes the villager cache key once. AM2 keeps control of live trades.
  - The keyboard transformer and the ChromatiCraft OreClip workaround run only on clients with Player API. On Daily 921 and newer, AM2 keeps its own keyboard target.
  - On 2.0.2 and 2.1.0, runs AM2's Arcane Compendium frame check once per integrated server tick. AM2 still chooses the eligible blocks, counts progress and replaces the book. Reusing a newly placed frame cancels its pending removal, and completion particles stay on the client.
  - On 2.0.2 only, protects simulated players with missing extended properties in `ShrinkHandler` and corrects the pipe separator in dimension and biome spawn blacklists. AM2 2.1.0 includes both fixes.
  - With DragonAPI V33b and AM2 Legacy, preserves potion IDs above 255 when applying and removing effects. Vanilla removal packets still handle IDs 0–255. For higher IDs install this build on both ends so the client handles the `DF|RemoveEffect` payload. Older clients can miss early removal of those effects. Hodgepodge owns duration synchronization.
  - Restores integer-aligned potion icon texture rows in the crosshair HUD, for both positive and negative effects, without changing layout, texture selection or flashing.
  - Reconstructs missing Liquid Etherium swimming in Legacy: native single-pass travel with Etherium drag/lift, swim jump and ledge escape, impact cushioning, extinguishing, per-entity entry sounds and bounded client bubble/splash effects. Keeps Etherium distinct from water and leaves older builds with their existing movement handler alone.
  - Restores Waila disguises for illusions and Everstone, protects structures from Etherium generation, and keeps AM2 ingredients in GTNH's Forbidden Magic Witchwood research when the matching mods are present.
- RTG (optional enhancement module, independent of ChromatiCraft)
  - `rtg.restoreBopDesertQuicksand` (default false) enables the native Biomes O' Plenty quicksand feature in Desert and Desert Hills when RTG replaces their base decorations. Requires BoP's desert overrides. Keeps RTG's decorations and random sequence, respects Hodgepodge's quicksand switch, and skips population passes where RTG placed village blocks. Restart before exploring fresh chunks. Existing chunks are not retro-generated.
  - `rtg.enableClusteredVegetation` (default false) restores the commented-out clustering in `WorldGenGrass`. Disabled means the original single-placement path and RNG are untouched. Enabled uses the historical triangular offsets, skips duplicate candidates, preserves block placement predicates and selects random vegetation once per cluster.
  - `rtg.grassClusterAttempts=32`, `rtg.doublePlantClusterAttempts=16`, `rtg.leafClusterAttempts=16` and `rtg.vegetationScatterRadius=8` are moderate defaults. Set attempt counts to 128/64/64 for the historical budgets. Radius 8 means +/-7 horizontally; vertical offsets remain +/-3. These are candidate attempts per generator call, not guaranteed plants or a per-chunk count.
  - Does not change tree/shrub generation, river thresholds, biome IDs or terrain surfaces. Other RTG vegetation using WorldGenGrass is affected too. Restart and use fresh chunks; enabled mode changes the decoration RNG sequence. Existing chunks are not retro-generated.
- CaveControl
  - Prevents `CaveLoader#getEffectiveBiome` from ever returning a null biome, fixing crashes usually caused by pylon chunk loading (thegamemaster1234)
- World-generation performance and compatibility
  - Cave/ravine biome memoization, bounded cliff-neighborhood scanning and native biome-cache tile reuse are always enabled where applicable. They retain the original carving and cliff shaping rules.
  - Nature's Compass uses saved and pending biome data before generator prediction for supported ChromatiCraft biomes when the corresponding integration is enabled.
  - Pylon cache synchronization and thread-local ray tracers replace the old crash-workaround variants.
  - `general.optimizeRtgEndlessIdsMapGen` (default false) restores one map-generation pass per distinct biome in ascending ID order. Enable for new worlds; older chunks generated by EndlessIDs' repeated loop may differ.
  - `general.enableWorldStartupProfiler` remains opt-in for performance investigations. Temporary biome-registration, selection and first-generation probes were retired; earlier implementations are available in Git history.
- ChromatiCraft
  - Checks the live Java part list before accelerating a ProjectRed gate. Adding or removing a protected gate takes effect on the next check, including with ForgeMultipart 2.1.0.
  - Live-adjustable `visual.artefactZoneShaderStrength` (default `0.25`) softens the Unknown Artefact zone edge-glow shader; `0` disables it and `1` restores the original effect (client-side, no restart). Existing `general` values are automatically migrated.
  - New `visual.artefactZoneGlowBrightnessCeiling` (default `0.65`) caps the added UAZONE highlight brightness without darkening the original scene. Live-adjustable, separate from shader strength; `1.0` restores the original peak.
  - Prevents crashes in `ChromaClientEventController#updateGlowCliffRendering` (thegamemaster1234)
  - Fixes the loadTransferRects method in a few NEI handlers, making them able to load with GTNH!NEI (FlamingKetchup)
  - Adds support for Xaero's maps where appropriate (unilock)
  - Caches the world directory path used during dungeon generation to make it much faster (FlamingKetchup)
  - Ignores the order progress was made in `ProgressionManager#isProgressionEqual` (unilock)
  - Prevents random ConcurrentModificationExceptions during pylon overlay rendering (thegamemaster1234)
  - Prevents the Lumen Beacon from interfering with itself (thegamemaster1234)
  - Enable Lumen Alveary Humidity and Temperature controls when the Princess is unable to work (as these are designed to allow the Princess to work in the first place) (thegamemaster1234)
  - Allows Cave Crystals and Potion Crystals to work with the Player Imitation Core, even if the player isn't in the immediate vicinity (unilock)
  - Prevents crashes caused by Adjacency Cores on neighbor state updates (thegamemaster1234, unilock)
- DragonAPI
  - Defers two NBT type checks for builds such as Hodgepodge 2.8.34 that install compound size tracking with DragonAPI. Skips that patch when the tracking mixin is absent or Hodgepodge includes [its own DragonAPI exclusion](https://github.com/GTNewHorizons/Hodgepodge/pull/1174).
  - Isolates population changes in world-owned buffers with atomic snapshot/clear and cross-thread generation-to-population handoff. Client and Galacticraft recording are excluded; watcher callbacks run outside the buffer lock. Single-entry snapshots avoid a HashMap copy.
  - Prevents NullPointerExceptions caused by `AbstractSearch$FoundPath#getPath`, preventing ChromatiCraft's Bezier Crystals from causing an Internal Server Error (unilock)
- RotaryCraft
  - With `replaceRubberWithGemLatex` enabled, the Drying Bed produces latex instead of rubber, which is apparently helpful when playing with HBM's NTM (unilock)
  - Allows the Bedrock Breaker to break both types of Fractured Bedrock from Factorization (unilock)
- Satisforestry
  - Prevents a ClassCastException when removing a Slug item from slot 39 of any non-player inventory (unilock)
  - Allow Pressurizer multiblock to receive RotaryCraft power via Power Hub (thegamemaster1234)
- Void Monster
  - With `disableVoidMonsterHardcode` enabled, disables the hardcoded checks for Void Monster spawning in certain dimensions, instead always respecting the config (unilock)
- DragonRealmCore
  - With `disableTickInterceptASM` enabled, forcibly disables DragonRealmCore's "TickIntercept" class transformer - this prevents DRC's "PAUSEOFFLINE" config (disabled by default!) from functioning, but fixes compatibility with GTNHLib 0.6.19+ (unilock)
  - With `disableTerritoryStrongholdSystem` enabled, disables the TerritoryStrongholdSystem (unilock)
  - Prevents NullPointerExceptions caused by Hex Generators (thegamemaster1234)
  - With `energizationManagerFix` enabled, prevents crashes in `EnergizationManager#getEnergizationLevel` (however, the chosen fix prevents playing with the "Atmospheric Permeability Mediation" mechanic) (thegamemaster1234)
