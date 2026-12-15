package cc.unilock.dragonfixes.mixin.late.chromaticraft.client;

import Reika.ChromatiCraft.Auxiliary.RecipeManagers.FabricationRecipes.FabricationRecipe;
import Reika.ChromatiCraft.GUI.Tile.Inventory.GuiItemFabricator;
import Reika.ChromatiCraft.Magic.ElementTagCompound;
import Reika.ChromatiCraft.ModInterface.NEI.FabricatorHandler;
import codechicken.nei.recipe.TemplateRecipeHandler;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.gui.inventory.GuiContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;

import java.awt.*;

@Mixin(value = FabricatorHandler.class, remap = false)
public abstract class FabricatorHandlerMixin extends TemplateRecipeHandler {
    // v33a reads one element per iteration from a fresh defensive copy. Keep a
    // single read-only copy for this draw only, never across pages or players.
    @WrapOperation(method = "drawExtras", at = @At(value = "INVOKE",
            target = "LReika/ChromatiCraft/Auxiliary/RecipeManagers/FabricationRecipes$FabricationRecipe;getCost()LReika/ChromatiCraft/Magic/ElementTagCompound;"),
            require = 0)
    private ElementTagCompound dragonfixes$drawCost(FabricationRecipe recipe, Operation<ElementTagCompound> original,
            @Share("drawCost") LocalRef<ElementTagCompound> cached) {
        ElementTagCompound cost = cached.get();
        if (cost == null) {
            cost = original.call(recipe);
            cached.set(cost);
        }
        return cost;
    }

    /**
     * @author FlamingKetchup
     * @reason Allow opening NEI from Item Fabricator UI
     */
    @ModifyReturnValue(method = "getGuiClass", at = @At("RETURN"))
    private Class<? extends GuiContainer> getGuiClass(Class<? extends GuiContainer> original) {
        if (original == null) {
            return GuiItemFabricator.class;
        }
        return original;
    }

    /**
     * @author FlamingKetchup
     * @reason Remove client player openContainer instanceof check and adjust to proper location and size; @Overwrite to fail hard
     */
    @Overwrite
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(new Rectangle(60, 4, 70, 56), "ccfabric"));
    }
}
