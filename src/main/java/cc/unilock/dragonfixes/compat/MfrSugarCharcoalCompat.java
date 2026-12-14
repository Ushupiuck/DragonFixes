package cc.unilock.dragonfixes.compat;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

/** Retire only MFR's duplicate fuels; keep registry IDs and GTNH's existing coke chain. */
public final class MfrSugarCharcoalCompat {

    private static final String MFR = "MineFactoryReloaded";

    private MfrSugarCharcoalCompat() {}

    @SuppressWarnings("unchecked")
    public static void apply() {
        if (!DragonFixesConfig.fixMfrSugarCharcoal || !Loader.isModLoaded(MFR)
                || !Loader.isModLoaded("gregtech")) return;

        // MFR 1.7.10 Vanilla registers the charcoal and decorative brick metadata
        // 15 under these names. Filter by owner: GT++ shares itemCharcoalSugar.
        ItemStack oldCharcoal = findMfrOre("itemCharcoalSugar");
        ItemStack oldBlock = findMfrOre("blockCharcoalSugar");
        if (oldCharcoal == null || oldBlock == null || oldBlock.getItemDamage() != 15) {
            DragonFixes.LOGGER.warn("MFR sugar charcoal: duplicate items unavailable; leaving recipes unchanged.");
            return;
        }

        ItemStack charcoal;
        ItemStack block;
        try {
            Class<?> items = Class.forName("gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList");
            Method get = items.getMethod("get", long.class, Object[].class);
            charcoal = (ItemStack) get.invoke(items.getField("SugarCharcoal").get(null), 1L, new Object[0]);
            block = (ItemStack) get.invoke(items.getField("BlockSugarCharcoal").get(null), 1L, new Object[0]);
        } catch (ReflectiveOperationException | LinkageError e) {
            DragonFixes.LOGGER.error("MFR sugar charcoal: unable to resolve GTNH replacements.", e);
            return;
        }

        // Never hide a duplicate or remove its recipes without a valid migration
        // target. Also guard against ore unification returning MFR itself.
        if (!isGregTech(charcoal) || !isGregTech(block)) {
            DragonFixes.LOGGER.warn("MFR sugar charcoal: invalid GTNH replacements; leaving recipes unchanged.");
            return;
        }

        Map<ItemStack, ItemStack> smelting = FurnaceRecipes.smelting().getSmeltingList();
        int beforeSmelting = smelting.size();
        smelting.entrySet().removeIf(entry -> same(entry.getValue(), oldCharcoal)
                || same(entry.getValue(), oldBlock));

        List<IRecipe> crafting = CraftingManager.getInstance().getRecipeList();
        int beforeCrafting = crafting.size();
        crafting.removeIf(recipe -> same(recipe.getRecipeOutput(), oldCharcoal)
                || same(recipe.getRecipeOutput(), oldBlock));
        int removedCrafting = beforeCrafting - crafting.size();

        // Exact input stacks, not shared ore-dict names. Existing worlds can
        // migrate either form one-to-one, but cannot craft the retired variants.
        GameRegistry.addShapelessRecipe(charcoal.copy(), oldCharcoal.copy());
        GameRegistry.addShapelessRecipe(block.copy(), oldBlock.copy());

        // NEI is optional and only its client-side item panel needs hiding.
        if (FMLCommonHandler.instance().getSide().isClient() && Loader.isModLoaded("NotEnoughItems")) {
            try {
                NeiHiding.hide(oldCharcoal, oldBlock);
            } catch (LinkageError e) {
                DragonFixes.LOGGER.warn("MFR sugar charcoal: NEI hiding API unavailable.", e);
            }
        }
        DragonFixes.LOGGER.info("MFR sugar charcoal: removed {} smelting and {} crafting recipes; added migration recipes.",
                beforeSmelting - smelting.size(), removedCrafting);
    }

    private static ItemStack findMfrOre(String name) {
        for (ItemStack stack : OreDictionary.getOres(name, false)) {
            if (stack == null || stack.getItem() == null) continue;
            GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(stack.getItem());
            if (id != null && MFR.equals(id.modId) && stack.getItemDamage() != OreDictionary.WILDCARD_VALUE) {
                ItemStack result = stack.copy();
                result.stackSize = 1;
                return result;
            }
        }
        return null;
    }

    private static boolean isGregTech(ItemStack stack) {
        if (stack == null || stack.getItem() == null || stack.stackSize != 1) return false;
        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(stack.getItem());
        return id != null && ("gregtech".equals(id.modId) || "miscutils".equals(id.modId));
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage();
    }

    private static final class NeiHiding {
        private static void hide(ItemStack charcoal, ItemStack block) {
            codechicken.nei.api.API.hideItem(charcoal);
            codechicken.nei.api.API.hideItem(block);
        }
    }
}
