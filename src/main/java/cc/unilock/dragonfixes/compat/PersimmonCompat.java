package cc.unilock.dragonfixes.compat;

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

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

/** Allows the Biomes O' Plenty fruit to use HarvestCraft's existing sapling recipe. */
public final class PersimmonCompat {
    private static final String BOP = "BiomesOPlenty";
    private static final String PAM = "harvestcraft";

    private PersimmonCompat() {}

    public static void apply() {
        if (!DragonFixesConfig.fixPersimmonConversion || !Loader.isModLoaded(BOP)
                || !Loader.isModLoaded(PAM)) return;

        Item bop = GameRegistry.findItem(BOP, "food");
        Item pam = GameRegistry.findItem(PAM, "persimmonItem");
        if (bop == null || pam == null) {
            DragonFixes.LOGGER.warn("Persimmon compatibility: fruit registry entry missing; skipping.");
            return;
        }

        // GTNH's existing juice and smoothie recipes use food metadata 8.
        ItemStack source = new ItemStack(bop, 1, 8);
        ItemStack target = new ItemStack(pam, 1, 0);
        for (Object entry : CraftingManager.getInstance().getRecipeList()) {
            if (!(entry instanceof IRecipe)) continue;
            IRecipe recipe = (IRecipe) entry;
            ItemStack output = recipe.getRecipeOutput();
            if (output == null || output.stackSize != 1 || !output.isItemEqual(target)
                    || !ItemStack.areItemStackTagsEqual(output, target)) continue;
            if (acceptsSingleFruit(recipe, source)) {
                DragonFixes.LOGGER.info("Persimmon compatibility: native conversion present; no fallback needed.");
                return;
            }
        }

        GameRegistry.addShapelessRecipe(target, source);
        DragonFixes.LOGGER.info("Persimmon compatibility: registered BoP -> HarvestCraft 1:1 conversion.");
    }

    private static boolean acceptsSingleFruit(IRecipe recipe, ItemStack source) {
        Object[] inputs;
        if (recipe instanceof ShapelessOreRecipe) {
            inputs = ((ShapelessOreRecipe) recipe).getInput().toArray();
        } else if (recipe instanceof ShapelessRecipes) {
            inputs = ((ShapelessRecipes) recipe).recipeItems.toArray();
        } else if (recipe instanceof ShapedOreRecipe) {
            inputs = ((ShapedOreRecipe) recipe).getInput();
        } else if (recipe instanceof ShapedRecipes) {
            inputs = ((ShapedRecipes) recipe).recipeItems;
        } else {
            return false;
        }

        Object fruit = null;
        for (Object input : inputs) {
            if (input == null) continue;
            if (fruit != null) return false;
            fruit = input;
        }
        if (fruit instanceof ItemStack) {
            return OreDictionary.itemMatches((ItemStack) fruit, source, false);
        }
        if (fruit instanceof List<?>) {
            for (Object option : (List<?>) fruit) {
                if (option instanceof ItemStack && OreDictionary.itemMatches((ItemStack) option, source, false)) {
                    return true;
                }
            }
        }
        return false;
    }
}
