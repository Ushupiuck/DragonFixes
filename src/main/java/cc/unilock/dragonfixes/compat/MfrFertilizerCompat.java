package cc.unilock.dragonfixes.compat;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

/** Thermal sewage processing and optional CropsNH integration, at load completion. */
public final class MfrFertilizerCompat {
    private static final String MFR = "MineFactoryReloaded";
    private static final int POTENCY = 50;

    private MfrFertilizerCompat() {}

    public static void apply() {
        if (!DragonFixesConfig.fixMfrFertilizer || !Loader.isModLoaded(MFR)
                || !Loader.isModLoaded("gregtech")) return;

        ItemStack fertilizer = findFertilizer();
        if (fertilizer == null) {
            DragonFixes.LOGGER.warn("MFR fertilizer: item not found; leaving recipes unchanged.");
            return;
        }

        if (Loader.isModLoaded("cropsnh")) registerCrops(fertilizer);
        for (int id : OreDictionary.getOreIDs(fertilizer)) {
            if ("dyeBrown".equals(OreDictionary.getOreName(id))) {
                // Removing only Forge's list entry here would leave inverse
                // indices and GT's derived dye recipes stale. Report it instead.
                DragonFixes.LOGGER.warn("MFR fertilizer is still registered as brown dye; check the MFR ore-dict mixin.");
            }
        }

        Fluid sewage = FluidRegistry.getFluid("sewage");
        if (sewage == null) {
            DragonFixes.LOGGER.warn("MFR fertilizer: sewage not found; retaining crafting fallback.");
            return;
        }
        try {
            ThermalRecipes recipes = new ThermalRecipes();
            // MFR sewage production is gated behind Ender IO machinery in GTNH.
            boolean heater = recipes.ensure("fluidHeaterRecipes", sewage, fertilizer, 200, 60);
            // Both recipes start at MV; specialization doubles throughput and saves 20% EU per item.
            boolean dehydrator = recipes.ensure("chemicalDehydratorRecipes", sewage, fertilizer, 100, 96);
            int removed = heater && dehydrator ? removeCrafting(fertilizer) : 0;
            DragonFixes.LOGGER.info("MFR fertilizer: heater={}, dehydrator={}, crafting recipes removed={}.",
                    heater, dehydrator, removed);
        } catch (ReflectiveOperationException | LinkageError e) {
            DragonFixes.LOGGER.error("MFR fertilizer: incompatible GregTech recipe API; retaining crafting fallback.", e);
        }
    }

    private static ItemStack findFertilizer() {
        for (ItemStack candidate : OreDictionary.getOres("fertilizerOrganic", false)) {
            GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(candidate.getItem());
            if (id != null && MFR.equals(id.modId)) {
                ItemStack result = candidate.copy();
                result.stackSize = 1;
                if (result.getItemDamage() == OreDictionary.WILDCARD_VALUE) result.setItemDamage(0);
                return result;
            }
        }
        return null;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage();
    }

    @SuppressWarnings("unchecked")
    private static int removeCrafting(ItemStack fertilizer) {
        List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
        int before = recipes.size();
        recipes.removeIf(recipe -> same(recipe.getRecipeOutput(), fertilizer));
        return before - recipes.size();
    }

    private static void registerCrops(ItemStack fertilizer) {
        try {
            String base = "com.gtnewhorizon.cropsnh.";
            Class<?> registry = Class.forName(base + "farming.registries.FertilizerRegistry");
            Class<?> potencyType = Class.forName(base + "api.IPotencyData");
            Object potency = Class.forName(base + "farming.PotencyData").getConstructor(int.class).newInstance(POTENCY);
            Object instance = registry.getField("instance").get(null);
            registry.getMethod("register", Item.class, int.class, potencyType)
                    .invoke(instance, fertilizer.getItem(), fertilizer.getItemDamage(), potency);
            DragonFixes.LOGGER.info("MFR fertilizer: registered {} CropsNH potency per item.", POTENCY);
        } catch (ReflectiveOperationException | LinkageError e) {
            DragonFixes.LOGGER.error("MFR fertilizer: incompatible CropsNH potency API.", e);
        }
    }

    private static final class ThermalRecipes {
        private final Class<?> maps = Class.forName("gregtech.api.recipe.RecipeMaps");
        private final Class<?> mapClass = Class.forName("gregtech.api.recipe.RecipeMap");
        private final Class<?> mapInterface = Class.forName("gregtech.api.interfaces.IRecipeMap");
        private final Class<?> builder = Class.forName("gregtech.api.util.GTRecipeBuilder");
        private final Class<?> recipe = Class.forName("gregtech.api.util.GTRecipe");
        private final Method create = builder.getMethod("builder");
        private final Method withFluid = builder.getMethod("fluidInputs", FluidStack[].class);
        private final Method withOutput = builder.getMethod("itemOutputs", ItemStack[].class);
        private final Method duration = builder.getMethod("duration", int.class);
        private final Method eut = builder.getMethod("eut", int.class);
        private final Method add = builder.getMethod("addTo", mapInterface);
        private final Method all = mapClass.getMethod("getAllRecipes");

        ThermalRecipes() throws ReflectiveOperationException {}

        private boolean ensure(String mapName, Fluid sewage, ItemStack fertilizer, int ticks, int power)
                throws ReflectiveOperationException {
            Object map = maps.getField(mapName).get(null);
            if (exists(map, sewage, fertilizer)) return true;
            Object draft = create.invoke(null);
            withFluid.invoke(draft, (Object) new FluidStack[] {new FluidStack(sewage, 2000)});
            withOutput.invoke(draft, (Object) new ItemStack[] {fertilizer.copy()});
            duration.invoke(draft, ticks);
            eut.invoke(draft, power);
            Collection<?> registered = (Collection<?>) add.invoke(draft, map);
            return !registered.isEmpty() || exists(map, sewage, fertilizer);
        }

        private boolean exists(Object map, Fluid sewage, ItemStack fertilizer) throws ReflectiveOperationException {
            for (Object entry : (Collection<?>) all.invoke(map)) {
                if (!recipe.getField("mEnabled").getBoolean(entry) || recipe.getField("mFakeRecipe").getBoolean(entry)) continue;
                FluidStack[] fluids = (FluidStack[]) recipe.getField("mFluidInputs").get(entry);
                ItemStack[] inputs = (ItemStack[]) recipe.getField("mInputs").get(entry);
                ItemStack[] outputs = (ItemStack[]) recipe.getField("mOutputs").get(entry);
                if (inputs.length == 0 && fluids.length == 1 && fluids[0] != null
                        && fluids[0].getFluid() == sewage && fluids[0].amount == 2000
                        && outputs.length == 1 && same(outputs[0], fertilizer) && outputs[0].stackSize == 1) return true;
            }
            return false;
        }
    }
}
