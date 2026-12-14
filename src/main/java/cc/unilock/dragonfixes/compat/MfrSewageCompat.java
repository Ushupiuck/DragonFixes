package cc.unilock.dragonfixes.compat;

import java.lang.reflect.Method;
import java.util.Collection;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

/** Restore useful agricultural waste recovery using existing MFR and GT materials. */
public final class MfrSewageCompat {
    private static final int SEWAGE_PER_BATCH = 2000;
    private static final int MV_POWER = 60;

    private MfrSewageCompat() {}

    public static void apply() {
        if (!DragonFixesConfig.fixMfrSewageRecovery || !Loader.isModLoaded("MineFactoryReloaded")
                || !Loader.isModLoaded("gregtech")) return;

        Fluid sewage = FluidRegistry.getFluid("sewage");
        if (sewage == null) {
            DragonFixes.LOGGER.warn("MFR sewage recovery: sewage fluid not found.");
            return;
        }

        try {
            Recipes gt = new Recipes();
            FluidStack biomass = gt.fluid("Biomass", 250);
            if (biomass != null) {
                // The existing GT Fermenter and Distillery handle fuel production;
                // do not duplicate or change their recipes.
                gt.registerPair("centrifugeRecipes", "centrifugeNonCellRecipes",
                        sewage, biomass, 10, new ItemStack[0], new int[0], 100);
            } else {
                DragonFixes.LOGGER.warn("MFR sewage recovery: GT biomass unavailable; skipping organic recovery.");
            }

            ItemStack[] minerals = {
                    gt.tinyDust("Phosphate"), gt.tinyDust("Calcite"),
                    gt.tinyDust("Carbon"), gt.tinyDust("Copper")
            };
            for (ItemStack mineral : minerals) {
                if (mineral == null) {
                    DragonFixes.LOGGER.warn("MFR sewage recovery: missing GT mineral dust; skipping mineral recovery.");
                    return;
                }
            }
            gt.registerPair("electrolyzerRecipes", "electrolyzerNonCellRecipes",
                    sewage, new FluidStack(FluidRegistry.WATER, 1500), -1,
                    minerals, new int[] {2500, 2500, 2000, 500}, 200);
        } catch (ReflectiveOperationException | LinkageError e) {
            DragonFixes.LOGGER.error("MFR sewage recovery: incompatible GregTech recipe API.", e);
        }
    }

    private static final class Recipes {
        private final Class<?> materials = Class.forName("gregtech.api.enums.Materials");
        private final Class<?> maps = Class.forName("gregtech.api.recipe.RecipeMaps");
        private final Class<?> builder = Class.forName("gregtech.api.util.GTRecipeBuilder");
        private final Class<?> mapInterface = Class.forName("gregtech.api.interfaces.IRecipeMap");
        private final Method create = builder.getMethod("builder");
        private final Method withFluidIn = builder.getMethod("fluidInputs", FluidStack[].class);
        private final Method withFluidOut = builder.getMethod("fluidOutputs", FluidStack[].class);
        private final Method withItems = builder.getMethod("itemOutputs", ItemStack[].class);
        private final Method withChances = builder.getMethod("outputChances", int[].class);
        private final Method withCircuit = builder.getMethod("circuit", int.class);
        private final Method duration = builder.getMethod("duration", int.class);
        private final Method eut = builder.getMethod("eut", int.class);
        private final Method add = builder.getMethod("addTo", mapInterface);
        private final Method getFluid = materials.getMethod("getFluid", long.class);
        private final Method getDustTiny = materials.getMethod("getDustTiny", int.class);

        Recipes() throws ReflectiveOperationException {}

        private FluidStack fluid(String material, long amount) throws ReflectiveOperationException {
            return (FluidStack) getFluid.invoke(materials.getField(material).get(null), amount);
        }

        private ItemStack tinyDust(String material) throws ReflectiveOperationException {
            return (ItemStack) getDustTiny.invoke(materials.getField(material).get(null), 1);
        }

        private void registerPair(String single, String multi, Fluid sewage, FluidStack output,
                int circuit, ItemStack[] minerals, int[] chances, int ticks) throws ReflectiveOperationException {
            Object singleMap = maps.getField(single).get(null);
            register(singleMap, single, sewage, output, circuit, minerals, chances, ticks);
            // GT++ normally copies cell-based maps to non-cell maps before our
            // load-complete hook. Register these already cell-free recipes in
            // both maps so industrial machines can process them as well.
            try {
                Object multiMap = maps.getField(multi).get(null);
                if (multiMap != singleMap) register(multiMap, multi, sewage, output, circuit, minerals, chances, ticks);
            } catch (NoSuchFieldException e) {
                DragonFixes.LOGGER.warn("MFR sewage recovery: optional industrial map {} unavailable.", multi);
            }
        }

        private void register(Object map, String name, Fluid sewage, FluidStack output, int circuit,
                ItemStack[] minerals, int[] chances, int ticks) throws ReflectiveOperationException {
            Object draft = create.invoke(null);
            withFluidIn.invoke(draft, (Object) new FluidStack[] {new FluidStack(sewage, SEWAGE_PER_BATCH)});
            withFluidOut.invoke(draft, (Object) new FluidStack[] {output.copy()});
            if (circuit >= 0) withCircuit.invoke(draft, circuit);
            if (minerals.length > 0) {
                ItemStack[] copies = new ItemStack[minerals.length];
                for (int i = 0; i < minerals.length; i++) copies[i] = minerals[i].copy();
                withItems.invoke(draft, (Object) copies);
                withChances.invoke(draft, (Object) chances.clone());
            }
            duration.invoke(draft, ticks);
            eut.invoke(draft, MV_POWER);
            Collection<?> registered = (Collection<?>) add.invoke(draft, map);
            if (registered.isEmpty()) {
                // Leave any pre-existing recipe or collision to GT's builder.
                DragonFixes.LOGGER.warn("MFR sewage recovery: {} did not accept a new recipe.", name);
            } else {
                DragonFixes.LOGGER.info("MFR sewage recovery: registered {} recipe in {}.", output, name);
            }
        }
    }
}
