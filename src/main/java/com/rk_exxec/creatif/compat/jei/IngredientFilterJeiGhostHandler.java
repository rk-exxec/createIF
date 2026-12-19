package com.rk_exxec.creatif.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.rk_exxec.creatif.gui.IngredientFilterMenu;
import com.rk_exxec.creatif.gui.IngredientFilterScreen;
import com.rk_exxec.creatif.gui.IngredientSlot;
import com.rk_exxec.creatif.gui.IngredientStack;
import com.rk_exxec.creatif.network.IngredientFilterScreenPacket;

import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.neoforge.NeoForgeTypes;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public class IngredientFilterJeiGhostHandler implements IGhostIngredientHandler<IngredientFilterScreen> {
    @Override
    public <I> List<Target<I>> getTargetsTyped(IngredientFilterScreen screen,
        ITypedIngredient<I> ingredient, boolean doStart) {
        Optional<ItemStack> itemStack = ingredient.getItemStack();
        Optional<FluidStack> fluidStack = ingredient.getIngredient(NeoForgeTypes.FLUID_STACK);
        if (itemStack.isEmpty() && fluidStack.isEmpty())
            return List.of();

        IngredientFilterMenu menu = screen.getMenu();
        List<Target<I>> targets = new ArrayList<>();
        for (int i = 0; i < menu.ghostInventory.getSlots(); i++) {
            Slot slot = menu.slots.get(36 + i);
            int x = screen.getGuiLeft() + slot.x;
            int y = screen.getGuiTop() + slot.y;
            targets.add(new Target<>() {
                @Override
                public Rect2i getArea() {
                    return new Rect2i(x, y, 18, 18);
                }

                @Override
                public void accept(I value) {
                    IngredientStack stack = toFilterIngredient(value);
                    if (stack.isEmpty())
                        return;
                    if (!(slot instanceof IngredientSlot ingredientSlot))
                        return;
                    ingredientSlot.setIngredientStack(stack.copyWithCount(1));
                    slot.setChanged();
                    menu.saveCurrentData();
                    CatnipServices.NETWORK.sendToServer(new IngredientFilterScreenPacket(
                        menu.createRecipeData()));
                }
            });
        }
        return targets;
    }

    @Override
    public void onComplete() {
    }

    private static IngredientStack toFilterIngredient(Object ingredient) {
        if (ingredient instanceof ItemStack itemStack)
            return IngredientStack.of(itemStack.copyWithCount(1));
        if (ingredient instanceof FluidStack fluidStack)
            return IngredientStack.of(fluidStack);
        return IngredientStack.EMPTY;
    }
}
