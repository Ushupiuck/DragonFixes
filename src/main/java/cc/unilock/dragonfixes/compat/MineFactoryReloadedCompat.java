package cc.unilock.dragonfixes.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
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

/** Optional, startup-only GTNH integration; no MFR or GT compile/runtime dependency. */
public final class MineFactoryReloadedCompat {

    private static final String MFR = "MineFactoryReloaded";
    private static final String RESIN_ORE = "itemRawRubber";

    private MineFactoryReloadedCompat() {}

    public static void apply() {
        if (!DragonFixesConfig.fixMfrRubberProgression || !Loader.isModLoaded(MFR)
                || !Loader.isModLoaded("gregtech") || !Loader.isModLoaded("IC2")) {
            return;
        }

        removePlasticBlockCrafting();

        ItemStack raw = stack(MFR, "rubber.raw", 0);
        ItemStack bar = stack(MFR, "rubber.bar", 0);
        ItemStack plastic = stack(MFR, "plastic.raw", 0);
        ItemStack leaves = stack(MFR, "rubberwood.leaves", OreDictionary.WILDCARD_VALUE);
        ItemStack resin = stack("IC2", "itemHarz", 0);
        ItemStack ic2Leaves = stack("IC2", "blockRubLeaves", 0);
        if (raw == null || bar == null || plastic == null || leaves == null || resin == null || ic2Leaves == null) {
            DragonFixes.LOGGER.warn("MFR rubber compatibility: required items not found; leaving recipes unchanged.");
            return;
        }

        // Resolve the optional GT API before making changes. FurnaceBackend reads
        // the vanilla smelting registry dynamically, including for steam furnaces.
        try {
            GtRecipes gt = new GtRecipes();
            int machines = gt.integrate(raw, resin, leaves, ic2Leaves);
            registerOreIfMissing(raw);
            registerOreIfMissing(resin);
            int furnace = removeSmelting(raw, bar, plastic);
            int crafting = patchCrafting(raw, resin);
            patchPlasticArmor();
            patchSunglasses();
            // Retain access to MFR's own raw plastic for recipes that require its
            // exact item. Use a finished plate, not dust, to avoid bypassing forming.
            String plate = firstOre("platePlastic", "platePolyethylene");
            if (plate != null) {
                GameRegistry.addRecipe(new ShapelessOreRecipe(plastic.copy(), plate));
            }
            DragonFixes.LOGGER.info("MFR rubber compatibility: {} machine aliases, {} furnace removals, {} crafting changes.",
                    machines, furnace, crafting);
        } catch (ReflectiveOperationException | LinkageError e) {
            DragonFixes.LOGGER.error("MFR rubber compatibility could not complete: incompatible GregTech API.", e);
        }
    }

    /**
     * MFR Vanilla.registerPlastics adds a four-sheet recipe for one plain
     * plastic block. Remove only that packing recipe, not decorative variants
     * or the reverse recipe used by existing blocks.
     */
    @SuppressWarnings("unchecked")
    private static void removePlasticBlockCrafting() {
        ItemStack sheet = stack(MFR, "plastic.sheet", 0);
        ItemStack block = stack(MFR, "plastic", 0);
        if (sheet == null || block == null) {
            DragonFixes.LOGGER.warn("MFR plastic block: missing sheet or block; skipping crafting removal.");
            return;
        }

        List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
        int before = recipes.size();
        recipes.removeIf(recipe -> {
            ItemStack output = recipe.getRecipeOutput();
            if (!same(output, block) || output.stackSize != 1 || output.getItemDamage() != 0) return false;

            Object[] ingredients;
            if (recipe instanceof ShapedOreRecipe) {
                ingredients = ((ShapedOreRecipe) recipe).getInput();
            } else if (recipe instanceof ShapedRecipes) {
                ingredients = ((ShapedRecipes) recipe).recipeItems;
            } else {
                return false;
            }
            if (ingredients.length != 4) return false;
            for (Object ingredient : ingredients) {
                if (!contains(new Object[] {ingredient}, sheet)) return false;
            }
            return true;
        });
        DragonFixes.LOGGER.info("MFR plastic block: removed {} four-sheet crafting recipes.", before - recipes.size());
    }

    private static ItemStack stack(String mod, String name, int meta) {
        Item item = GameRegistry.findItem(mod, name);
        if (item == null) {
            net.minecraft.block.Block block = GameRegistry.findBlock(mod, name);
            if (block != null) item = Item.getItemFromBlock(block);
        }
        return item == null ? null : new ItemStack(item, 1, meta);
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.getItem() == b.getItem()
                && (a.getItemDamage() == b.getItemDamage()
                    || a.getItemDamage() == OreDictionary.WILDCARD_VALUE
                    || b.getItemDamage() == OreDictionary.WILDCARD_VALUE);
    }

    private static void registerOreIfMissing(ItemStack item) {
        for (ItemStack candidate : OreDictionary.getOres(RESIN_ORE)) {
            if (same(candidate, item)) return;
        }
        OreDictionary.registerOre(RESIN_ORE, item.copy());
    }

    private static boolean isRubber(ItemStack item, ItemStack bar) {
        if (same(item, bar)) return true;
        for (int id : OreDictionary.getOreIDs(item)) {
            String name = OreDictionary.getOreName(id);
            if ("itemRubber".equals(name) || "ingotRubber".equals(name)) return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static int removeSmelting(ItemStack raw, ItemStack bar, ItemStack plastic) {
        Map<ItemStack, ItemStack> recipes = FurnaceRecipes.smelting().getSmeltingList();
        int removed = 0;
        Iterator<Map.Entry<ItemStack, ItemStack>> it = recipes.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ItemStack, ItemStack> entry = it.next();
            if (same(entry.getKey(), raw)
                    || (same(entry.getValue(), plastic) && isRubber(entry.getKey(), bar))) {
                it.remove();
                removed++;
            }
        }
        return removed;
    }

    private static boolean contains(Object[] ingredients, ItemStack target) {
        for (Object ingredient : ingredients) {
            if (ingredient instanceof ItemStack && same((ItemStack) ingredient, target)) return true;
            if (ingredient instanceof List<?>) {
                for (Object option : (List<?>) ingredient) {
                    if (option instanceof ItemStack && same((ItemStack) option, target)) return true;
                }
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static int patchCrafting(ItemStack raw, ItemStack resin) {
        List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
        List<ItemStack> alternatives = OreDictionary.getOres(RESIN_ORE);
        int changes = 0;
        Iterator<IRecipe> it = recipes.iterator();
        while (it.hasNext()) {
            IRecipe recipe = it.next();
            Object[] inputs;
            if (recipe instanceof ShapedOreRecipe) {
                inputs = ((ShapedOreRecipe) recipe).getInput();
            } else if (recipe instanceof ShapelessOreRecipe) {
                inputs = ((ShapelessOreRecipe) recipe).getInput().toArray();
            } else if (recipe instanceof ShapedRecipes) {
                inputs = ((ShapedRecipes) recipe).recipeItems;
            } else if (recipe instanceof ShapelessRecipes) {
                inputs = ((ShapelessRecipes) recipe).recipeItems.toArray();
            } else {
                continue;
            }

            ItemStack output = recipe.getRecipeOutput();
            // MFR's native resin-as-coal torch recipe must not bypass GTNH's string cost.
            if (output != null && output.getItem() == Item.getItemFromBlock(Blocks.torch)
                    && contains(inputs, raw) && !contains(inputs, new ItemStack(Items.string))) {
                it.remove();
                changes++;
                continue;
            }

            // GT's shaped/shapeless recipes extend the Forge classes. Modify only
            // literal resin ingredients, preserving recipe class, shape and flags.
            for (int i = 0; i < inputs.length; i++) {
                if (!(inputs[i] instanceof ItemStack) || !same((ItemStack) inputs[i], resin)) continue;
                if (recipe instanceof ShapedOreRecipe) {
                    inputs[i] = alternatives;
                    changes++;
                } else if (recipe instanceof ShapelessOreRecipe) {
                    ((ShapelessOreRecipe) recipe).getInput().set(i, alternatives);
                    changes++;
                }
            }
        }
        return changes;
    }

    /**
     * Match the existing MFR plastic-only armor recipes by output ownership, armor
     * slot and sheet count. Do not guess registry names or enable recipes that MFR
     * has disabled. Other armor (including sunglasses) is deliberately excluded.
     */
    @SuppressWarnings("unchecked")
    private static void patchPlasticArmor() {
        ItemStack sheet = stack(MFR, "plastic.sheet", 0);
        String mallet = firstOre("craftingToolSoftMallet", "craftingToolSoftHammer");
        if (sheet == null || OreDictionary.getOres("sheetPlastic", false).isEmpty() || mallet == null) {
            DragonFixes.LOGGER.warn("MFR plastic armor: missing sheet or soft mallet ingredient; leaving recipes unchanged.");
            return;
        }

        String[][] patterns = {
                {"PPP", "PMP"},
                {"PMP", "PPP", "PPP"},
                {"PPP", "PMP", "P P"},
                {"P P", "PMP"}
        };
        int[] sheetCounts = {5, 8, 7, 4};
        List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
        List<IRecipe> replaced = new ArrayList<>();
        List<IRecipe> replacements = new ArrayList<>();
        List<ItemStack> seen = new ArrayList<>();

        for (IRecipe recipe : recipes) {
            ItemStack output = recipe.getRecipeOutput();
            if (output == null || !(output.getItem() instanceof ItemArmor)) continue;
            GameRegistry.UniqueIdentifier owner = GameRegistry.findUniqueIdentifierFor(output.getItem());
            if (owner == null || !MFR.equals(owner.modId)) continue;
            int slot = ((ItemArmor) output.getItem()).armorType;
            if (slot < 0 || slot >= patterns.length) continue;

            Object[] ingredients;
            if (recipe instanceof ShapedOreRecipe) {
                ingredients = ((ShapedOreRecipe) recipe).getInput();
            } else if (recipe instanceof ShapedRecipes) {
                ingredients = ((ShapedRecipes) recipe).recipeItems;
            } else {
                continue;
            }

            int count = 0;
            boolean plasticOnly = true;
            for (Object ingredient : ingredients) {
                if (ingredient == null) continue;
                if (!contains(new Object[] {ingredient}, sheet)) {
                    plasticOnly = false;
                    break;
                }
                count++;
            }
            if (!plasticOnly || count != sheetCounts[slot]) continue;

            replaced.add(recipe);
            if (contains(seen.toArray(), output)) continue;
            seen.add(output.copy());
            List<Object> definition = new ArrayList<>();
            for (String row : patterns[slot]) definition.add(row);
            definition.add('P');
            definition.add("sheetPlastic");
            definition.add('M');
            definition.add(mallet);
            replacements.add(new ShapedOreRecipe(output.copy(), definition.toArray()));
        }

        // Construct all replacements before removing the originals.
        recipes.removeAll(replaced);
        recipes.addAll(replacements);
        DragonFixes.LOGGER.info("MFR plastic armor: replaced {} original recipes with {} soft-mallet recipes.",
                replaced.size(), replacements.size());
    }

    private static String firstOre(String... names) {
        for (String name : names) {
            if (!OreDictionary.getOres(name, false).isEmpty()) return name;
        }
        return null;
    }

    /**
     * Use the GTNH BiblioCraft reading-glasses layout with polyethylene
     * hardware and MFR's original black stained glass panes.
     */
    @SuppressWarnings("unchecked")
    private static void patchSunglasses() {
        ItemStack sunglasses = stack(MFR, "glass.helm", 0);
        if (sunglasses == null) return;

        // The modern display name is Polyethylene, but its GT internal
        // material name is still Plastic. Accept the explicit name as a fallback.
        String rod = firstOre("stickPlastic", "stickPolyethylene");
        String ring = firstOre("ringPlastic", "ringPolyethylene");
        String screw = firstOre("screwPlastic", "screwPolyethylene");
        String bolt = firstOre("boltPlastic", "boltPolyethylene");
        String driver = firstOre("craftingToolScrewdriver");
        if (rod == null || ring == null || screw == null || bolt == null || driver == null) {
            DragonFixes.LOGGER.warn("MFR sunglasses: missing polyethylene component or screwdriver; leaving recipes unchanged.");
            return;
        }

        List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
        List<IRecipe> originals = new ArrayList<>();
        for (IRecipe recipe : recipes) {
            if (same(recipe.getRecipeOutput(), sunglasses)) originals.add(recipe);
        }
        // Do not re-enable an item whose crafting recipe was disabled.
        if (originals.isEmpty()) return;

        // Black is metadata 15 on the vanilla stained glass pane.
        ItemStack blackPane = new ItemStack(Blocks.stained_glass_pane, 1, 15);
        IRecipe replacement = new ShapedOreRecipe(sunglasses.copy(),
                "RSR", "OBO", "GDG",
                'R', rod, 'S', screw, 'O', ring, 'B', bolt,
                'G', blackPane, 'D', driver);

        recipes.removeAll(originals);
        recipes.add(replacement);
        DragonFixes.LOGGER.info("MFR sunglasses: replaced {} crafting recipes with the polyethylene hardware recipe.",
                originals.size());
    }

    /** Keep GT-specific names isolated; DragonFixes still loads without GregTech. */
    private static final class GtRecipes {
        private final Class<?> recipeClass = Class.forName("gregtech.api.util.GTRecipe");
        private final Class<?> mapsClass = Class.forName("gregtech.api.recipe.RecipeMaps");
        private final Class<?> mapClass = Class.forName("gregtech.api.recipe.RecipeMap");
        private final Field inputs = recipeClass.getField("mInputs");
        private final Field outputs = recipeClass.getField("mOutputs");
        private final Field enabled = recipeClass.getField("mEnabled");
        private final Field fake = recipeClass.getField("mFakeRecipe");
        private final Method copy = recipeClass.getMethod("copy");
        private final Method all = mapClass.getMethod("getAllRecipes");
        private final Method add = mapClass.getMethod("addRecipe", recipeClass);
        private final Method backend = mapClass.getMethod("getBackend");
        private final Method remove = Class.forName("gregtech.api.recipe.RecipeMapBackend")
                .getMethod("removeRecipe", recipeClass);

        GtRecipes() throws ReflectiveOperationException {}

        private int integrate(ItemStack raw, ItemStack resin, ItemStack leaves, ItemStack ic2Leaves)
                throws ReflectiveOperationException {
            Object extractor = mapsClass.getField("extractorRecipes").get(null);
            List<?> templates = snapshot(extractor);
            Object resinRecipe = singleInputTemplate(templates, resin, 1);
            Object leafRecipe = singleInputTemplate(templates, ic2Leaves, 16);
            if (resinRecipe == null || leafRecipe == null) {
                throw new NoSuchMethodException("GTNH resin/leaf extractor templates not found");
            }

            int count = replaceExtraction(extractor, resinRecipe, raw);
            count += replaceExtraction(extractor, leafRecipe, leaves);
            // These are GTNH's other known hardcoded resin consumers. Copy the
            // original recipe rather than hardcoding processing times or outputs.
            for (String name : new String[] {"assemblerRecipes", "centrifugeRecipes", "mixerRecipes"}) {
                Object map = mapsClass.getField(name).get(null);
                for (Object recipe : snapshot(map)) {
                    if (!usable(recipe)) continue;
                    ItemStack[] in = (ItemStack[]) inputs.get(recipe);
                    if (!contains(in, resin)) continue;
                    count += addAlias(map, recipe, resin, raw);
                }
            }
            return count;
        }

        private boolean usable(Object recipe) throws IllegalAccessException {
            // Do not flatten recipes with specialized alternate-input semantics.
            return recipe.getClass() == recipeClass && enabled.getBoolean(recipe) && !fake.getBoolean(recipe);
        }

        private List<?> snapshot(Object map) throws ReflectiveOperationException {
            return new ArrayList<>((Collection<?>) all.invoke(map));
        }

        private Object singleInputTemplate(List<?> recipes, ItemStack target, int amount)
                throws IllegalAccessException {
            for (Object recipe : recipes) {
                if (!usable(recipe)) continue;
                ItemStack[] in = (ItemStack[]) inputs.get(recipe);
                if (in.length == 1 && same(in[0], target) && in[0].stackSize == amount) return recipe;
            }
            return null;
        }

        private int replaceExtraction(Object map, Object template, ItemStack replacement)
                throws ReflectiveOperationException {
            ItemStack original = ((ItemStack[]) inputs.get(template))[0];
            ItemStack[] wantedOutputs = (ItemStack[]) outputs.get(template);
            for (Object existing : snapshot(map)) {
                if (!usable(existing)) continue;
                ItemStack[] in = (ItemStack[]) inputs.get(existing);
                if (in.length != 1 || !same(in[0], replacement) || in[0].stackSize != original.stackSize) continue;
                if (equalStacks((ItemStack[]) outputs.get(existing), wantedOutputs)) return 0;
                // IC2/MFR integration can have supplied a pre-vulcanized rubber
                // extractor result. Replace that conflicting raw-material route.
                remove.invoke(backend.invoke(map), existing);
            }
            return addAlias(map, template, original, replacement);
        }

        private int addAlias(Object map, Object template, ItemStack from, ItemStack to)
                throws ReflectiveOperationException {
            Object clone = copy.invoke(template);
            ItemStack[] in = ((ItemStack[]) inputs.get(clone)).clone();
            for (int i = 0; i < in.length; i++) {
                if (!same(in[i], from)) continue;
                ItemStack substitute = to.copy();
                substitute.stackSize = in[i].stackSize;
                in[i] = substitute;
            }
            inputs.set(clone, in);
            for (Object existing : snapshot(map)) {
                if (usable(existing) && equalStacks((ItemStack[]) inputs.get(existing), in)
                        && equalStacks((ItemStack[]) outputs.get(existing), (ItemStack[]) outputs.get(clone))) {
                    return 0;
                }
            }
            return add.invoke(map, clone) == null ? 0 : 1;
        }

        private static boolean equalStacks(ItemStack[] a, ItemStack[] b) {
            if (a.length != b.length) return false;
            for (int i = 0; i < a.length; i++) {
                if (a[i] == null && b[i] == null) continue;
                if (!same(a[i], b[i]) || a[i].stackSize != b[i].stackSize
                        || !ItemStack.areItemStackTagsEqual(a[i], b[i])) return false;
            }
            return true;
        }
    }
}
