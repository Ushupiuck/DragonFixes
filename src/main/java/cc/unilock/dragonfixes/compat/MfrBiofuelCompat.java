package cc.unilock.dragonfixes.compat;

import java.util.Collection;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

/** Integrate the shared biofuel fluid without changing its ownership or production. */
public final class MfrBiofuelCompat {
    // MFR's native generator accepts biofuel and bioethanol at the same rate.
    // Match GT's ethanol fuel value, below the more refined biodiesel.
    private static final int FUEL_VALUE = 192;

    private MfrBiofuelCompat() {}

    public static void apply() {
        if (!DragonFixesConfig.fixMfrBiofuel || !Loader.isModLoaded("MineFactoryReloaded")
                || !Loader.isModLoaded("gregtech")) return;

        Fluid biofuel = FluidRegistry.getFluid("biofuel");
        if (biofuel == null) {
            DragonFixes.LOGGER.warn("MFR biofuel: shared biofuel fluid unavailable.");
            return;
        }

        try {
            Class<?> maps = Class.forName("gregtech.api.recipe.RecipeMaps");
            Class<?> mapClass = Class.forName("gregtech.api.recipe.RecipeMap");
            Class<?> backendClass = Class.forName("gregtech.api.recipe.maps.FuelBackend");
            Object map = maps.getField("dieselFuels").get(null);
            Object backend = mapClass.getMethod("getBackend").invoke(map);
            java.lang.reflect.Method find = backendClass.getMethod("findFuel", Fluid.class);
            if (find.invoke(backend, biofuel) != null) {
                DragonFixes.LOGGER.info("MFR biofuel: existing combustion fuel preserved.");
                return;
            }

            // Use the same filled-container registration path as GT's native
            // diesel fuels. The backend indexes the actual shared fluid and the
            // standard builder transformer handles derived boiler entries.
            ItemStack bucket = FluidContainerRegistry.fillFluidContainer(
                    new FluidStack(biofuel, 1000), new ItemStack(Items.bucket));
            FluidStack contents = bucket == null ? null : FluidContainerRegistry.getFluidForFilledItem(bucket);
            if (contents == null || contents.getFluid() != biofuel || contents.amount != 1000) {
                DragonFixes.LOGGER.warn("MFR biofuel: no registered 1000 L bucket; skipping combustion fuel.");
                return;
            }

            Class<?> builder = Class.forName("gregtech.api.util.GTRecipeBuilder");
            Class<?> constants = Class.forName("gregtech.api.util.GTRecipeConstants");
            Class<?> key = Class.forName("gregtech.api.recipe.RecipeMetadataKey");
            Class<?> mapInterface = Class.forName("gregtech.api.interfaces.IRecipeMap");
            Object draft = builder.getMethod("builder").invoke(null);
            builder.getMethod("itemInputs", ItemStack[].class).invoke(draft, (Object) new ItemStack[] {bucket});
            builder.getMethod("duration", int.class).invoke(draft, 0);
            builder.getMethod("eut", int.class).invoke(draft, 0);
            builder.getMethod("metadata", key, Object.class)
                    .invoke(draft, constants.getField("FUEL_VALUE").get(null), FUEL_VALUE);
            Collection<?> added = (Collection<?>) builder.getMethod("addTo", mapInterface).invoke(draft, map);
            Object registered = find.invoke(backend, biofuel);
            if (registered != null) {
                DragonFixes.LOGGER.info("MFR biofuel: combustion fuel registered at {} EU/L.",
                        registered.getClass().getField("mSpecialValue").getInt(registered));
            } else {
                DragonFixes.LOGGER.warn("MFR biofuel: GT did not index the combustion fuel ({} recipes added).",
                        added.size());
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            DragonFixes.LOGGER.error("MFR biofuel: incompatible GregTech fuel API.", e);
        }
    }
}
