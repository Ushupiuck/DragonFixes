package cc.unilock.dragonfixes.compat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

/** Optional MFR hardware progression; registry IDs and existing placed blocks are retained. */
public final class MfrHardwareCompat {

    private static final String MFR = "MineFactoryReloaded";

    private MfrHardwareCompat() {}

    @SuppressWarnings("unchecked")
    public static void apply() {
        if (!DragonFixesConfig.fixMfrHardware || !Loader.isModLoaded(MFR)
                || !Loader.isModLoaded("gregtech")) return;

        List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
        patchPrcHousing(recipes);
        try {
            Class<?> itemList = Class.forName("gregtech.api.enums.ItemList");
            Method get = itemList.getMethod("get", long.class, Object[].class);
            ItemStack motor = gtItem(itemList, get, "Electric_Motor_LV");
            ItemStack conveyor = gtItem(itemList, get, "Conveyor_Module_LV");
            ItemStack piston = gtItem(itemList, get, "Electric_Piston_LV");

            patchConveyor(recipes, motor, conveyor);

            ItemStack tank = stack("tank", 0);
            ItemStack base = stack("machineblock", 0);
            ItemStack cannon = stack("potatolauncher", 0);
            if (tank == null || base == null) {
                DragonFixes.LOGGER.warn("MFR hardware: tank or machine base missing; skipping retirement.");
                return;
            }

            if (cannon != null && piston != null) {
                replaceCannonTank(recipes, cannon, tank, piston);
            }

            // The Ender IO recipe set does not use the plain machine base in
            // its machines. Other recipe sets may, so do not strand them.
            boolean tankRetired = retireIfUnused(recipes, tank);
            boolean baseRetired = retireIfUnused(recipes, base);
            DragonFixes.LOGGER.info("MFR hardware: plastic tank retired={}, plain machine base retired={}.",
                    tankRetired, baseRetired);
        } catch (ReflectiveOperationException | LinkageError e) {
            DragonFixes.LOGGER.error("MFR hardware: incompatible GregTech API.", e);
        }
    }

    private static ItemStack gtItem(Class<?> itemList, Method get, String name)
            throws ReflectiveOperationException {
        ItemStack stack = (ItemStack) get.invoke(itemList.getField(name).get(null), 1L, new Object[0]);
        return stack == null || stack.getItem() == null || stack.stackSize != 1 ? null : stack;
    }

    private static ItemStack stack(String name, int meta) {
        Item item = GameRegistry.findItem(MFR, name);
        if (item == null) {
            net.minecraft.block.Block block = GameRegistry.findBlock(MFR, name);
            if (block != null) item = Item.getItemFromBlock(block);
        }
        return item == null ? null : new ItemStack(item, 1, meta);
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.getItem() == b.getItem()
                && a.getItemDamage() == b.getItemDamage();
    }

    private static boolean matches(ItemStack candidate, ItemStack target) {
        return same(candidate, target) || (candidate != null && target != null
                && candidate.getItem() == target.getItem()
                && candidate.getItemDamage() == OreDictionary.WILDCARD_VALUE);
    }

    private static boolean contains(Object ingredient, ItemStack target) {
        if (ingredient instanceof ItemStack) return matches((ItemStack) ingredient, target);
        if (ingredient instanceof List<?>) {
            for (Object option : (List<?>) ingredient) {
                if (option instanceof ItemStack && matches((ItemStack) option, target)) return true;
            }
        }
        return false;
    }

    private static Object[] ingredients(IRecipe recipe) {
        if (recipe instanceof ShapedOreRecipe) return ((ShapedOreRecipe) recipe).getInput();
        if (recipe instanceof ShapedRecipes) return ((ShapedRecipes) recipe).recipeItems;
        if (recipe instanceof ShapelessOreRecipe) return ((ShapelessOreRecipe) recipe).getInput().toArray();
        if (recipe instanceof ShapelessRecipes) return ((ShapelessRecipes) recipe).recipeItems.toArray();
        return new Object[0];
    }

    private static void patchConveyor(List<IRecipe> recipes, ItemStack motor, ItemStack module) {
        ItemStack belt = stack("conveyor", 16);
        String rubber = "plateRubber";
        if (belt == null || motor == null || module == null || OreDictionary.getOres(rubber, false).isEmpty()) {
            DragonFixes.LOGGER.warn("MFR conveyor: missing belt, rubber plate or LV component; preserving original.");
            return;
        }

        List<IRecipe> old = new ArrayList<>();
        for (IRecipe recipe : recipes) {
            ItemStack output = recipe.getRecipeOutput();
            // Base 16-belt batch only. Colored belts and upgrades are separate.
            if (same(output, belt) && output.stackSize == 16) old.add(recipe);
        }
        if (old.isEmpty()) return;

        belt.stackSize = 16;
        IRecipe replacement = new ShapedOreRecipe(belt,
                "RRR", "MCM", "RRR",
                'R', rubber, 'M', motor.copy(), 'C', module.copy());
        recipes.removeAll(old);
        recipes.add(replacement);
        DragonFixes.LOGGER.info("MFR conveyor: replaced {} base recipes with LV hardware recipe.", old.size());
    }

    /** Replace only the PRC housing (metadata 1), not the retired plain machine block. */
    private static void patchPrcHousing(List<IRecipe> recipes) {
        ItemStack housing = stack("machineblock", 1);
        String plastic = "platePlastic";
        String wire = "wireGt01RedAlloy";
        String circuit = "circuitMV";
        String iron = "plateIron";
        if (housing == null) {
            DragonFixes.LOGGER.warn("MFR PRC housing: item unavailable; preserving original recipe.");
            return;
        }
        for (String ore : new String[] {plastic, wire, circuit, iron}) {
            if (OreDictionary.getOres(ore, false).isEmpty()) {
                DragonFixes.LOGGER.warn("MFR PRC housing: missing {}; preserving original recipe.", ore);
                return;
            }
        }

        List<IRecipe> originals = new ArrayList<>();
        for (IRecipe recipe : recipes) {
            if (same(recipe.getRecipeOutput(), housing)) originals.add(recipe);
        }
        // Respect installations that have already disabled the housing.
        if (originals.isEmpty()) return;

        IRecipe replacement = new ShapedOreRecipe(housing.copy(),
                "PWP", "WCW", "PIP",
                'P', plastic, 'W', wire, 'C', circuit, 'I', iron);
        recipes.removeAll(originals);
        recipes.add(replacement);
        DragonFixes.LOGGER.info("MFR PRC housing: replaced {} recipes with MV circuit housing recipe.", originals.size());
    }

    private static void replaceCannonTank(List<IRecipe> recipes, ItemStack cannon, ItemStack tank, ItemStack piston) {
        int changed = 0;
        for (IRecipe recipe : recipes) {
            if (!same(recipe.getRecipeOutput(), cannon)) continue;
            // The original cannon is shaped and uses a literal tank stack.
            // Mutate that slot only, retaining the shape, other ingredients and output.
            if (!(recipe instanceof ShapedOreRecipe) && !(recipe instanceof ShapedRecipes)) continue;
            Object[] inputs = ingredients(recipe);
            for (int i = 0; i < inputs.length; i++) {
                if (inputs[i] instanceof ItemStack && same((ItemStack) inputs[i], tank)) {
                    inputs[i] = piston.copy();
                    changed++;
                }
            }
        }
        DragonFixes.LOGGER.info("MFR potato cannon: replaced {} tank ingredients with LV electric pistons.", changed);
    }

    private static boolean retireIfUnused(List<IRecipe> recipes, ItemStack target) {
        for (IRecipe recipe : recipes) {
            if (same(recipe.getRecipeOutput(), target)) continue;
            for (Object ingredient : ingredients(recipe)) {
                if (contains(ingredient, target)) {
                    DragonFixes.LOGGER.warn("MFR hardware: retaining {} because it is still used by {}.",
                            target, recipe.getRecipeOutput());
                    return false;
                }
            }
        }

        int before = recipes.size();
        recipes.removeIf(recipe -> same(recipe.getRecipeOutput(), target));
        if (FMLCommonHandler.instance().getSide().isClient() && Loader.isModLoaded("NotEnoughItems")) {
            try {
                NeiHiding.hide(target);
            } catch (LinkageError e) {
                DragonFixes.LOGGER.warn("MFR hardware: NEI hiding unavailable.", e);
            }
        }
        DragonFixes.LOGGER.info("MFR hardware: retired {} ({} crafting recipes removed).",
                target, before - recipes.size());
        return true;
    }

    private static final class NeiHiding {

        private static void hide(ItemStack stack) {
            codechicken.nei.api.API.hideItem(stack);
        }
    }
}
