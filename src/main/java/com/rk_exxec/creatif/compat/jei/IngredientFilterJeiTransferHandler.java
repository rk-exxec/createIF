package com.rk_exxec.creatif.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.rk_exxec.creatif.gui.IngredientFilterMenu;
import com.rk_exxec.creatif.gui.IngredientStack;
import com.rk_exxec.creatif.network.IngredientFilterScreenPacket;
import com.rk_exxec.creatif.util.MyMenuTypes;

import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IUniversalRecipeTransferHandler;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public class IngredientFilterJeiTransferHandler implements IUniversalRecipeTransferHandler<IngredientFilterMenu> {
    @Override
    public Class<? extends IngredientFilterMenu> getContainerClass() {
        return IngredientFilterMenu.class;
    }

    @Override
    public Optional<MenuType<IngredientFilterMenu>> getMenuType() {
        return Optional.of(MyMenuTypes.INGREDIENT_FILTER.get());
    }

    @Override
    public IRecipeTransferError transferRecipe(IngredientFilterMenu menu, Object recipe,
        IRecipeSlotsView recipeSlots, Player player, boolean maxTransfer, boolean doTransfer) {

        List<IngredientStack> inputs = readSlots(recipeSlots, RecipeIngredientRole.INPUT,
            menu.ghostInventory.getSlots());
        readSlots(recipeSlots, RecipeIngredientRole.CATALYST,
            menu.ghostInventory.getSlots() - inputs.size()).forEach(inputs::add);
        if (inputs.isEmpty())
            return null;

        List<IngredientStack> outputs = readSlots(recipeSlots, RecipeIngredientRole.OUTPUT,
            menu.outputGhostInventory.getSlots());
        if (outputs.isEmpty())
            return null;

        if (doTransfer) {
            menu.applyRecipe(inputs, outputs);
            CatnipServices.NETWORK.sendToServer(new IngredientFilterScreenPacket(menu.createRecipeData()));
        }
        return null;
    }

    private static List<IngredientStack> readSlots(IRecipeSlotsView slots, RecipeIngredientRole role, int maxSize) {
        List<IngredientStack> ingredients = new ArrayList<>();
        if (maxSize <= 0)
            return ingredients;

        for (IRecipeSlotView slot : slots.getSlotViews(role)) {
            List<ItemStack> items = slot.getItemStacks().toList();
            if (!items.isEmpty()) {
                readVariants(items, ingredients, maxSize);
            } else {
                List<FluidStack> fluids = slot.getIngredients(NeoForgeTypes.FLUID_STACK).toList();
                readVariants(fluids, ingredients, maxSize);
            }
            if (ingredients.size() >= maxSize)
                break;
        }
        return ingredients;
    }

    private static void readVariants(List<?> variants, List<IngredientStack> target, int maxSize) {
        for (Object variant : variants) {
            if (target.size() >= maxSize)
                return;
            IngredientStack candidate;
            if (variant instanceof ItemStack item)
                candidate = IngredientStack.of(item.copyWithCount(1));
            else if (variant instanceof FluidStack fluid)
                candidate = IngredientStack.of(fluid);
            else
                continue;

            if (target.stream().noneMatch(existing -> IngredientStack.matches(existing, candidate)))
                target.add(candidate);
            if (!Screen.hasShiftDown())
                break;
        }
    }
}
