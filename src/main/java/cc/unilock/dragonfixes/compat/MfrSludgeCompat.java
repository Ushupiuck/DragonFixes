package cc.unilock.dragonfixes.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

/** Preserve the historical GT++ waste-water recipe only when upstream does not provide it. */
public final class MfrSludgeCompat {

    private MfrSludgeCompat() {}

    public static void apply() {
        if (!DragonFixesConfig.fixMfrSludgeProcessing || !Loader.isModLoaded("MineFactoryReloaded")
                || !Loader.isModLoaded("gregtech")) return;

        Fluid sludge = FluidRegistry.getFluid("sludge");
        if (sludge == null) {
            DragonFixes.LOGGER.warn("MFR sludge: sludge fluid unavailable; skipping fallback.");
            return;
        }

        try {
            Class<?> maps = Class.forName("gregtech.api.recipe.RecipeMaps");
            Class<?> mapClass = Class.forName("gregtech.api.recipe.RecipeMap");
            Class<?> recipe = Class.forName("gregtech.api.util.GTRecipe");
            Object map = maps.getField("chemicalDehydratorRecipes").get(null);
            Collection<?> existing = (Collection<?>) mapClass.getMethod("getAllRecipes").invoke(map);
            Field inputs = recipe.getField("mInputs");
            Field fluids = recipe.getField("mFluidInputs");
            Field fake = recipe.getField("mFakeRecipe");

            // Preserve native recipes (including rebalanced quantities and explicitly
            // disabled recipes). Never compete with an upstream sludge-only route.
            for (Object entry : existing) {
                if (entry == null || fake.getBoolean(entry)) continue;
                FluidStack[] in = (FluidStack[]) fluids.get(entry);
                if (in == null || in.length != 1 || in[0] == null
                        || in[0].getFluid() != sludge || in[0].amount <= 0) continue;
                ItemStack[] items = (ItemStack[]) inputs.get(entry);
                boolean hasItem = false;
                if (items != null) {
                    for (ItemStack item : items) {
                        if (item != null) {
                            hasItem = true;
                            break;
                        }
                    }
                }
                if (!hasItem) {
                    DragonFixes.LOGGER.info("MFR sludge: native dehydrator recipe present; no fallback needed.");
                    return;
                }
            }

            // Historical GT++ RecipesGregTech.dehydratorRecipes waste-water recipe.
            // https://github.com/GTNewHorizons/GT5-Unofficial/blob/master/src/main/java/gtPlusPlus/core/recipe/RecipesGregTech.java
            Class<?> materials = Class.forName("gregtech.api.enums.Materials");
            Method dust = materials.getMethod("getDust", int.class);
            String[] names = {"Clay", "Iron", "Copper", "Tin", "Nickel", "Aluminium", "Silver", "Gold"};
            ItemStack[] outputs = new ItemStack[names.length + 1];
            outputs[0] = new ItemStack(Blocks.dirt);
            for (int i = 0; i < names.length; i++) {
                outputs[i + 1] = (ItemStack) dust.invoke(materials.getField(names[i]).get(null), 1);
                if (outputs[i + 1] == null || outputs[i + 1].getItem() == null
                        || outputs[i + 1].stackSize != 1) {
                    DragonFixes.LOGGER.warn("MFR sludge: missing {} dust; skipping incomplete fallback.", names[i]);
                    return;
                }
            }

            FluidStack methane = (FluidStack) materials.getMethod("getGas", long.class)
                    .invoke(materials.getField("Methane").get(null), 100L);
            if (methane == null) {
                DragonFixes.LOGGER.warn("MFR sludge: methane unavailable; skipping fallback.");
                return;
            }

            Class<?> builder = Class.forName("gregtech.api.util.GTRecipeBuilder");
            Class<?> mapInterface = Class.forName("gregtech.api.interfaces.IRecipeMap");
            Object draft = builder.getMethod("builder").invoke(null);
            builder.getMethod("fluidInputs", FluidStack[].class)
                    .invoke(draft, (Object) new FluidStack[] {new FluidStack(sludge, 1000)});
            builder.getMethod("fluidOutputs", FluidStack[].class)
                    .invoke(draft, (Object) new FluidStack[] {methane});
            builder.getMethod("itemOutputs", ItemStack[].class).invoke(draft, (Object) outputs);
            builder.getMethod("outputChances", int[].class)
                    .invoke(draft, (Object) new int[] {2000, 500, 10, 7, 6, 5, 4, 3, 2});
            builder.getMethod("duration", int.class).invoke(draft, 40);
            builder.getMethod("eut", int.class).invoke(draft, 480);
            Collection<?> added = (Collection<?>) builder.getMethod("addTo", mapInterface).invoke(draft, map);
            if (added.isEmpty()) {
                DragonFixes.LOGGER.warn("MFR sludge: GT rejected the historical dehydrator fallback.");
            } else {
                DragonFixes.LOGGER.info("MFR sludge: restored historical GT++ dehydrator recipe.");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            DragonFixes.LOGGER.error("MFR sludge: incompatible GregTech recipe API.", e);
        }
    }
}
