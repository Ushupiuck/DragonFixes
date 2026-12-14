package cc.unilock.dragonfixes.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;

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

/** Optional startup-only integration. The Meat Packer and furnace are untouched. */
public final class MfrMeatCompat {
    private static final String MFR = "MineFactoryReloaded";

    private MfrMeatCompat() {}

    public static void apply() {
        if (!DragonFixesConfig.fixMfrMeatProcessing || !Loader.isModLoaded(MFR)
                || !Loader.isModLoaded("gregtech")) return;

        ItemStack[] raw = {item("meat.nugget.raw", 0), item("meat.ingot.raw", 0), block("blockMeatRaw", 12)};
        ItemStack[] cooked = {item("meat.nugget.cooked", 0), item("meat.ingot.cooked", 0), block("blockMeat", 13)};
        ItemStack[] dustRaw = {dust("dustTinyMeatRaw", 1), dust("dustMeatRaw", 1), dust("dustMeatRaw", 9)};
        ItemStack[] dustCooked = {dust("dustTinyMeatCooked", 1), dust("dustMeatCooked", 1), dust("dustMeatCooked", 9)};
        for (ItemStack[] group : new ItemStack[][] {raw, cooked, dustRaw, dustCooked}) {
            for (ItemStack stack : group) {
                if (stack == null) {
                    DragonFixes.LOGGER.warn("MFR meat: missing item or GT mincemeat; preserving crafting conversions.");
                    return;
                }
            }
        }

        try {
            MachineRecipes gt = new MachineRecipes();
            Object rawBlockTemplate = gt.find(gt.compressor, amount(raw[1], 9), raw[2]);
            int duration = rawBlockTemplate == null ? 300 : gt.duration.getInt(rawBlockTemplate);
            int eut = rawBlockTemplate == null ? 2 : gt.eut.getInt(rawBlockTemplate);
            // Missing maceration recipes use ordinary steam-compatible processing.
            Object minceTemplate = gt.find(gt.macerator, raw[1], dustRaw[1]);
            int minceDuration = minceTemplate == null ? 300 : gt.duration.getInt(minceTemplate);
            int minceEUt = minceTemplate == null ? 2 : gt.eut.getInt(minceTemplate);

            int removed = 0;
            int added = 0;
            for (ItemStack[] meat : new ItemStack[][] {raw, cooked}) {
                ItemStack[] mince = meat == raw ? dustRaw : dustCooked;
                boolean[] recycled = new boolean[3];
                for (int i = 0; i < meat.length; i++) {
                    int result = gt.ensure(gt.macerator, meat[i], mince[i], minceDuration, minceEUt);
                    recycled[i] = result >= 0;
                    if (result > 0) added++;
                }
                for (int i = 0; i < meat.length - 1; i++) {
                    int result = gt.ensure(gt.compressor, amount(meat[i], 9), meat[i + 1], duration, eut);
                    if (result > 0) added++;
                    // Remove only the exact packing/unpacking recipes and only
                    // after the replacement machine routes have been confirmed.
                    if (result >= 0) removed += removeConversion(meat[i], 9, meat[i + 1], 1);
                    if (recycled[i + 1]) removed += removeConversion(meat[i + 1], 1, meat[i], 9);
                }
            }
            DragonFixes.LOGGER.info("MFR meat: added {} machine recipes, removed {} crafting conversions.", added, removed);
        } catch (ReflectiveOperationException | LinkageError e) {
            DragonFixes.LOGGER.error("MFR meat integration could not complete: incompatible GregTech API.", e);
        }
    }

    private static ItemStack item(String name, int meta) {
        return GameRegistry.findItem(MFR, name) == null ? null
                : new ItemStack(GameRegistry.findItem(MFR, name), 1, meta);
    }

    private static ItemStack block(String ore, int meta) {
        for (ItemStack candidate : OreDictionary.getOres(ore, false)) {
            GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(candidate.getItem());
            if (id != null && MFR.equals(id.modId) && candidate.getItemDamage() == meta) {
                return amount(candidate, 1);
            }
        }
        net.minecraft.block.Block brick = GameRegistry.findBlock(MFR, "brick");
        return brick == null ? null : new ItemStack(brick, 1, meta);
    }

    private static ItemStack dust(String ore, int count) {
        for (ItemStack candidate : OreDictionary.getOres(ore, false)) {
            GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(candidate.getItem());
            if (id != null && "gregtech".equals(id.modId)) return amount(candidate, count);
        }
        return null;
    }

    private static ItemStack amount(ItemStack stack, int count) {
        ItemStack copy = stack.copy();
        copy.stackSize = count;
        return copy;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.getItem() == b.getItem()
                && a.getItemDamage() == b.getItemDamage();
    }

    private static boolean matches(ItemStack a, ItemStack b) {
        return same(a, b) && a.stackSize == b.stackSize && ItemStack.areItemStackTagsEqual(a, b);
    }

    private static boolean ingredientMatches(Object ingredient, ItemStack input) {
        if (ingredient instanceof ItemStack) return same((ItemStack) ingredient, input);
        if (ingredient instanceof List<?>) {
            for (Object option : (List<?>) ingredient) {
                if (option instanceof ItemStack && same((ItemStack) option, input)) return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static int removeConversion(ItemStack input, int inputCount, ItemStack output, int outputCount) {
        List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
        int before = recipes.size();
        recipes.removeIf(recipe -> {
            ItemStack result = recipe.getRecipeOutput();
            if (!same(result, output) || result.stackSize != outputCount) return false;
            Object[] ingredients;
            if (recipe instanceof ShapedOreRecipe) ingredients = ((ShapedOreRecipe) recipe).getInput();
            else if (recipe instanceof ShapelessOreRecipe) ingredients = ((ShapelessOreRecipe) recipe).getInput().toArray();
            else if (recipe instanceof ShapedRecipes) ingredients = ((ShapedRecipes) recipe).recipeItems;
            else if (recipe instanceof ShapelessRecipes) ingredients = ((ShapelessRecipes) recipe).recipeItems.toArray();
            else return false;
            int count = 0;
            for (Object ingredient : ingredients) {
                if (ingredient == null) continue;
                if (!ingredientMatches(ingredient, input)) return false;
                count++;
            }
            return count == inputCount;
        });
        return before - recipes.size();
    }

    private static final class MachineRecipes {
        private final Class<?> recipe = Class.forName("gregtech.api.util.GTRecipe");
        private final Class<?> maps = Class.forName("gregtech.api.recipe.RecipeMaps");
        private final Class<?> builder = Class.forName("gregtech.api.util.GTRecipeBuilder");
        private final Class<?> map = Class.forName("gregtech.api.recipe.RecipeMap");
        private final Class<?> mapInterface = Class.forName("gregtech.api.interfaces.IRecipeMap");
        private final Field inputs = recipe.getField("mInputs");
        private final Field outputs = recipe.getField("mOutputs");
        private final Field fluidInputs = recipe.getField("mFluidInputs");
        private final Field fluidOutputs = recipe.getField("mFluidOutputs");
        private final Field enabled = recipe.getField("mEnabled");
        private final Field fake = recipe.getField("mFakeRecipe");
        private final Field duration = recipe.getField("mDuration");
        private final Field eut = recipe.getField("mEUt");
        private final Method all = map.getMethod("getAllRecipes");
        private final Method create = builder.getMethod("builder");
        private final Method withInputs = builder.getMethod("itemInputs", ItemStack[].class);
        private final Method withOutputs = builder.getMethod("itemOutputs", ItemStack[].class);
        private final Method withDuration = builder.getMethod("duration", int.class);
        private final Method withEUt = builder.getMethod("eut", int.class);
        private final Method add = builder.getMethod("addTo", mapInterface);
        private final Object compressor = maps.getField("compressorRecipes").get(null);
        private final Object macerator = maps.getField("maceratorRecipes").get(null);

        MachineRecipes() throws ReflectiveOperationException {}

        private Object find(Object machine, ItemStack input, ItemStack output) throws ReflectiveOperationException {
            for (Object candidate : (Collection<?>) all.invoke(machine)) {
                if (!enabled.getBoolean(candidate) || fake.getBoolean(candidate)) continue;
                ItemStack[] in = (ItemStack[]) inputs.get(candidate);
                ItemStack[] out = (ItemStack[]) outputs.get(candidate);
                if (in.length == 1 && matches(in[0], input) && out.length == 1 && matches(out[0], output)
                        && java.lang.reflect.Array.getLength(fluidInputs.get(candidate)) == 0
                        && java.lang.reflect.Array.getLength(fluidOutputs.get(candidate)) == 0) return candidate;
            }
            return null;
        }

        // 0 = already available, 1 = added, -1 = registration rejected.
        private int ensure(Object machine, ItemStack input, ItemStack output, int ticks, int power)
                throws ReflectiveOperationException {
            if (find(machine, input, output) != null) return 0;
            Object recipeBuilder = create.invoke(null);
            withInputs.invoke(recipeBuilder, (Object) new ItemStack[] {input.copy()});
            withOutputs.invoke(recipeBuilder, (Object) new ItemStack[] {output.copy()});
            withDuration.invoke(recipeBuilder, ticks);
            withEUt.invoke(recipeBuilder, power);
            Collection<?> registered = (Collection<?>) add.invoke(recipeBuilder, machine);
            if (!registered.isEmpty()) return 1;
            if (find(machine, input, output) != null) return 0;
            DragonFixes.LOGGER.warn("MFR meat: could not register {} -> {}; preserving its crafting fallback.", input, output);
            return -1;
        }
    }
}
