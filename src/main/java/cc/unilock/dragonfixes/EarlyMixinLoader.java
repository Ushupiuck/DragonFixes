package cc.unilock.dragonfixes;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;
import com.gtnewhorizon.gtnhmixins.IEarlyMixinLoader;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.SortingIndex(1002) // DragonAPI and DragonRealmCore are 1001
public class EarlyMixinLoader implements IFMLLoadingPlugin, IEarlyMixinLoader {
    private static final String DRAGON_REALM_ASM = "Reika.DragonRealmCore.DragonRealmASM";
    private static final String REIKA_JVM_PARSER = "Reika.DragonAPI.Libraries.Java.ReikaJVMParser";
    private static final String DISABLE_TICK_INTERCEPT = "-DragonAPI_disable_ASM_TICKINTERCEPT";
    private static final String KEYBOARD_TRANSFORMER = "cc.unilock.dragonfixes.asm.am2.KeyboardInputMixinCompatASM";

    static {
        // DragonAPI constructs its MultiMap while installing its own transformers
        // (sorting index 1001), before our ordinary transformer list runs.
        Launch.classLoader.registerTransformer("cc.unilock.dragonfixes.asm.dragonapi.MultiMapNbtCompatASM");
        try {
            migrateArtefactZoneShaderStrength();
            ConfigurationManager.registerConfig(DragonFixesConfig.class);
            ConfigurationManager.registerConfig(DragonFixesVisualConfig.class);
            ConfigurationManager.registerConfig(DragonFixesRtgConfig.class);
        } catch (ConfigException e) {
            throw new RuntimeException(e);
        }
    }

    private static boolean hasClientPlayerApi() {
        // Coremod discovery may still be adding jars during static initialization.
        return cpw.mods.fml.relauncher.FMLLaunchHandler.side().isClient()
                && Launch.classLoader.getResource("api/player/forge/PlayerAPITransformer.class") != null;
    }

    @SuppressWarnings("unchecked")
    private static void registerKeyboardTransformer() {
        String key = "mixingasm.transformerInclusionList";
        List<String> inclusions = (List<String>) Launch.blackboard.computeIfAbsent(key, ignored -> new ArrayList<String>());
        if (!inclusions.contains(KEYBOARD_TRANSFORMER)) {
            inclusions.add(KEYBOARD_TRANSFORMER);
        }
    }

    /**
     * Preserve the user's existing strength when moving this live-editable
     * setting out of the restart-required "general" config category.
     * Called before registering the old config, which removes stale keys.
     */
    private static void migrateArtefactZoneShaderStrength() {
        File mcDir = Launch.minecraftHome != null ? Launch.minecraftHome : new File(".");
        File configFile = new File(new File(mcDir, "config"), "dragonfixes.cfg");
        if (!configFile.isFile()) {
            return;
        }

        Configuration config = new Configuration(configFile);
        config.load();
        if (!config.hasKey("general", "artefactZoneShaderStrength")
                || config.hasKey("visual", "artefactZoneShaderStrength")) {
            return;
        }

        Property original = config.getCategory("general").get("artefactZoneShaderStrength");
        double strength = original.getDouble(0.25D);
        if (Double.isNaN(strength)) {
            strength = 0.25D;
        }
        config.get("visual", "artefactZoneShaderStrength", 0.25D)
                .set(Math.max(0.0D, Math.min(1.0D, strength)));
        config.save();
    }

    @Override
    public String getMixinConfig() {
        return "mixins.dragonfixes.early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        fixReikaJavaVersion();
        if (DragonFixesConfig.disableTickInterceptASM && loadedCoreMods.contains(DRAGON_REALM_ASM)) {
            disableTickIntercept();
        }
        List<String> mixins = new ArrayList<>();
        mixins.add("world.WorldChunkManagerBiomeCacheAccessor");
        // The World class is loaded before late mixins. This hook is inert
        // unless the queried entity implements the optional cloud interface.
        mixins.add("world.GlowCloudEntityQueryMixin");
        // Shared DragonAPI helpers can be loaded before ordinary mod init.
        if (Launch.classLoader.getResource("Reika/DragonAPI/Libraries/ReikaEntityHelper.class") != null) {
            mixins.add("dragonapi.ReikaEntityNumericalSafetyMixin");
            mixins.add("dragonapi.ReikaPhysicsNumericalSafetyMixin");
            mixins.add("dragonapi.RayTracerNumericalSafetyMixin");
        }
        // AM2 Legacy is a coremod. EndlessIDs skips its network hooks when AMCore is present.
        // Restrict the fallback to DragonAPI's widened packet and this AM2 combination.
        if (Launch.classLoader.getResource("am2/AMCore.class") != null
                && Launch.classLoader.getResource("am2/mixins/EarlyMixinsLoader.class") != null
                && Launch.classLoader.getResource("Reika/DragonAPI/ASM/Patchers/Fixes/PotionPacketID1.class") != null) {
            mixins.add("am2.PotionPacketIdMixin");
            mixins.add("am2.PotionRemovalServerMixin");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side().isClient()) {
                mixins.add("am2.PotionRemovalClientMixin");
            }
        }
        // The movement hooks also cover older AM2 builds discovered after this phase.
        // Install vanilla hooks now; enable them only at loadComplete.
        mixins.add("am2.EtheriumMovementMixin");
        mixins.add("am2.EtheriumNavigationMixin");
        mixins.add("am2.EtheriumPathFinderMixin");
        mixins.add("am2.EtheriumSwimmingAIMixin");
        if (cpw.mods.fml.relauncher.FMLLaunchHandler.side().isClient()) {
            mixins.add("am2.EtheriumBubbleMixin");
            if (Launch.classLoader.getResource(
                    "com/mitchej123/hodgepodge/mixins/early/minecraft/shutup/MixinFMLClientHandler.class") != null) {
                mixins.add("client.MissingTextureSummaryMixin");
            }
        }
        if (Launch.classLoader.getResource(
                "Reika/DragonAPI/Auxiliary/WorldGenInterceptionRegistry.class") != null) {
            mixins.add("world.WorldPopulationStateMixin");
        }
        if (DragonFixesConfig.protectLakesFromStructures) {
            mixins.add("world.VanillaLakeStructureMixin");
        }
        mixins.add("world.MapGenCarvingScopeMixin");
        mixins.add("world.VanillaCarverBiomeMixin");
        // Ordinary mod jars may not be visible during early coremod discovery.
        // Install the observers before vanilla storage classes load; the hooks
        // themselves remain inactive when Nature's Compass is absent.
        if (DragonFixesConfig.fixRwg1ChromaBiomeIntegration || DragonFixesConfig.fixChromaBiomeIntegration
                || DragonFixesConfig.fixRtgChromaBiomeIntegration || DragonFixesConfig.fixClimateControlChromaBiomeIntegration) {
            mixins.add("world.AnvilChunkLoaderBiomeMixin");
            mixins.add("world.PendingChunkAccessor");
        }
        if (Launch.classLoader.getResource("com/colen/tempora/mixins/MixinWorldServer.class") != null
                && Launch.classLoader.getResource(
                        "Reika/DragonAPI/Instantiable/Event/BlockTickEvent.class") != null) {
            mixins.add("world.MixinWorldServerTemporaCompat");
        }

        // ChromatiCraft assumes that merely having PlayerAPI installed means it
        // renamed EntityPlayerSP's push-out method. Modern combinations do not.
        if (hasClientPlayerApi() && Launch.classLoader.getResource(
                "Reika/ChromatiCraft/Auxiliary/ChromaASMHandler.class") != null
                && replaceBrokenChromaPushoutPatch()) {
            mixins.add("chromaticraft.MixinEntityPlayerSPOreClip");
        }
        // A virtual StructureLib/GuideNH placement can have no actual player.
        // Do not dispatch a PlayerPlaceBlockEvent to listeners which expect
        // player inventory, abilities or dimension progression.
        if (Launch.classLoader.getResource(
                "Reika/DragonAPI/Instantiable/Event/PlayerPlaceBlockEvent.class") != null) {
            mixins.add("dragonapi.MixinPlayerPlaceBlockEventNullPlayer");
        }

        // Reika's book GUI restores the last internal-navigation mouse position
        // unconditionally, even on an initial open when it is still (0, 0).
        // Preserve navigation cursor placement without warping on normal opens.
        if (Launch.classLoader.getResource(
                "Reika/ChromatiCraft/Base/ChromaBookGui.class") != null) {
            mixins.add("chromaticraft.MixinChromaBookGuiMouseRestore");
        }

        // ChromatiCraft's Data Crystal assumes durability requests always have
        // NBT. NEI legitimately probes a clean ItemStack without NBT.
        if (Launch.classLoader.getResource(
                "Reika/ChromatiCraft/Items/Tools/ItemDataCrystal.class") != null) {
            mixins.add("chromaticraft.MixinItemDataCrystalGuard");
        }

        // If LiquidLogged actually stores the fluid, don't let Reika paint a
        // second, visual-only water surface over the same block.
        if (Launch.classLoader.getResource(
                "com/gtnewhorizons/liquidlogged/api/LiquidLoggedAPI.class") != null
                && Launch.classLoader.getResource(
                        "Reika/DragonAPI/Auxiliary/DragonAPIEventWatcher.class") != null) {
            mixins.add("dragonapi.MixinDragonAPIEventWatcherLiquidLogged");
        }
        return mixins;
    }

    private static boolean replaceBrokenChromaPushoutPatch() {
        try {
            Class<?> transformer = Class.forName(
                    "Reika.ChromatiCraft.Auxiliary.ChromaASMHandler$ASMExecutor", true, Launch.classLoader);
            Field classesField = transformer.getDeclaredField("classes");
            classesField.setAccessible(true);
            Object value = classesField.get(null);
            if (!(value instanceof Map)) {
                DragonFixes.LOGGER.warn("ChromatiCraft patcher table is not a Map; leaving it alone");
                return false;
            }

            Map<?, ?> patches = (Map<?, ?>) value;
            Iterator<? extends Map.Entry<?, ?>> iterator = patches.entrySet().iterator();
            while (iterator.hasNext()) {
                Object patch = iterator.next().getValue();
                if (patch instanceof Enum && "ENTITYPUSHOUT".equals(((Enum<?>) patch).name())) {
                    iterator.remove();
                    DragonFixes.LOGGER.info("Replacing ChromatiCraft ENTITYPUSHOUT ASM "
                            + "with a targeted OreClip Mixin");
                    return true;
                }
            }
            DragonFixes.LOGGER.warn("ChromatiCraft ENTITYPUSHOUT patch was not present in the table");
        } catch (ReflectiveOperationException | SecurityException e) {
            DragonFixes.LOGGER.warn("Unable to replace ChromatiCraft's PlayerAPI-sensitive patch", e);
        }
        return false;
    }

    /**
     * ReikaJVMParser assumes all JVM versions start with "1." and drops the first
     * component. On Java 26 this turns [26, 0, 2, 1] into [0, 2, 1].
     * Correct its existing mutable cache without altering Reika's class bytecode.
     */
    private static void fixReikaJavaVersion() {
        String specification = System.getProperty("java.specification.version", "1.8");
        int major;
        try {
            major = Integer.parseInt(specification.startsWith("1.")
                    ? specification.substring(2) : specification.split("\\.")[0]);
        } catch (NumberFormatException e) {
            DragonFixes.LOGGER.warn("Unrecognized Java specification version: {}", specification, e);
            return;
        }
        if (major <= 8) {
            return; // Reika's legacy 1.x parser already handles Java 8 correctly.
        }

        try {
            String version = System.getProperty("java.version", "");
            String[] components = version.replaceAll("[^0-9.]", ".").split("\\.");
            Class<?> parser = Class.forName(REIKA_JVM_PARSER, true, Launch.classLoader);
            Field versionField = parser.getDeclaredField("version");
            versionField.setAccessible(true);
            int[] cached = (int[]) versionField.get(null);
            if (cached == null || cached.length == 0) {
                DragonFixes.LOGGER.warn("ReikaJVMParser.version is empty; skipping correction");
                return;
            }
            int[] before = cached.clone();
            cached[0] = major;
            for (int i = 1; i < cached.length && i < components.length; i++) {
                cached[i] = Integer.parseInt(components[i]);
            }
            if (!Arrays.equals(before, cached)) {
                DragonFixes.LOGGER.info("Corrected Reika JVM version {} -> {} (runtime {})",
                        Arrays.toString(before), Arrays.toString(cached), version);
            }
        } catch (ReflectiveOperationException | SecurityException | NumberFormatException e) {
            DragonFixes.LOGGER.warn("Unable to correct Reika's cached Java version", e);
        }
    }

    private static void disableTickIntercept() {
        try {
            // Resolve Reika's class from the Minecraft launch classloader rather than linking it
            // while this early loading plugin itself is being initialized.
            Class<?> parser = Class.forName(REIKA_JVM_PARSER, false, Launch.classLoader);
            Field argsField = parser.getDeclaredField("args");
            argsField.setAccessible(true);
            Object value = argsField.get(null);
            if (!(value instanceof Set)) {
                throw new IllegalStateException("ReikaJVMParser.args is not a Set");
            }

            @SuppressWarnings("unchecked")
            Set<String> args = (Set<String>) value;
            args.add(DISABLE_TICK_INTERCEPT);
        } catch (ReflectiveOperationException | SecurityException e) {
            throw new IllegalStateException("Could not disable DragonRealmCore's TickIntercept ASM", e);
        }
    }

    @Override
    public String[] getASMTransformerClass() {
        String[] transformers = {
            "cc.unilock.dragonfixes.asm.dragonapi.ReikaJavaLibraryASM",
            "cc.unilock.dragonfixes.asm.dragonapi.OptionalIntegrationInitASM",
            "cc.unilock.dragonfixes.asm.dragonapi.WorldServerTemporaCompatASM",
            "cc.unilock.dragonfixes.asm.dragonapi.BlockLiquidLiquidLoggedCompatASM",
            "cc.unilock.dragonfixes.asm.dragonapi.WorldRendererLiquidLoggedCompatASM",
            "cc.unilock.dragonfixes.asm.dragonapi.ReikaOreDictionaryLogASM",
            "cc.unilock.dragonfixes.asm.dragonapi.AE2CSVExportCompatASM",
            "cc.unilock.dragonfixes.asm.dragonapi.AE2CSVItemNameCompatASM",
            "cc.unilock.dragonfixes.asm.dragonapi.ForestryReflectionCompatASM",
            "cc.unilock.dragonfixes.asm.dragonapi.TwilightNagastoneCompatASM",
            "cc.unilock.dragonfixes.asm.dragonapi.PlayerPlaceBlockSideCompatASM"
        };
        if (!hasClientPlayerApi()) return transformers;

        // Only PlayerAPI moves AM2's injection target to localOnLivingUpdate.
        // MixingASM also needs this transformer in its preprocessing inclusion list.
        registerKeyboardTransformer();
        String[] withKeyboard = Arrays.copyOf(transformers, transformers.length + 1);
        withKeyboard[transformers.length] = KEYBOARD_TRANSFORMER;
        return withKeyboard;
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
        // NO-OP
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
