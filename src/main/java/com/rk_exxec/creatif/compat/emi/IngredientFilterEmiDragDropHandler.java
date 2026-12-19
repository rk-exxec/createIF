package com.rk_exxec.creatif.compat.emi;

import com.rk_exxec.creatif.gui.IngredientFilterScreen;
import com.rk_exxec.creatif.gui.IngredientSlot;
import com.rk_exxec.creatif.gui.IngredientStack;
import com.rk_exxec.creatif.network.IngredientFilterScreenPacket;

import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

public class IngredientFilterEmiDragDropHandler extends EmiDragDropHandler.SlotBased<IngredientFilterScreen> {
    public IngredientFilterEmiDragDropHandler() {
        super((screen, slot) -> {
            int menuSlot = screen.getMenu().slots.indexOf(slot);
            return menuSlot >= 36 && menuSlot < 36 + screen.getMenu().ghostInventory.getSlots();
        }, (screen, slot, ingredient) -> {
            IngredientStack stack = toFilterIngredient(ingredient);
            if (stack.isEmpty())
                return;

            if (!(slot instanceof IngredientSlot ingredientSlot))
                return;
            ingredientSlot.setIngredientStack(stack.copyWithCount(1));
            slot.setChanged();
            screen.getMenu().saveCurrentData();
            CatnipServices.NETWORK.sendToServer(new IngredientFilterScreenPacket(
                screen.getMenu().createRecipeData()));
        });
    }

    private static IngredientStack toFilterIngredient(EmiIngredient ingredient) {
        if (ingredient.isEmpty() || ingredient.getEmiStacks().isEmpty())
            return IngredientStack.EMPTY;

        EmiStack emiStack = ingredient.getEmiStacks().get(0);
        if (emiStack.getKey() instanceof Fluid fluid)
            return IngredientStack.of(new FluidStack(fluid, 1000));
        return IngredientStack.of(emiStack.getItemStack().copyWithCount(1));
    }
}
