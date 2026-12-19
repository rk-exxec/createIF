package com.rk_exxec.creatif.gui;

import java.util.ArrayList;
import java.util.List;

import com.rk_exxec.creatif.util.MyDataComponents;
import com.rk_exxec.creatif.util.RawFluidIngredient;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.ItemStackHandler;

public class IngredientStackHandler {
    private NonNullList<IngredientStack> stacks;

    public IngredientStackHandler(int size) {
        stacks = NonNullList.withSize(size, IngredientStack.EMPTY);
    }

    public int getSlots() {
        return stacks.size();
    }

    public IngredientStack getIngredientStackInSlot(int slot) {
        validateSlotIndex(slot);
        return stacks.get(slot);
    }

    public ItemStack getStackInSlot(int slot) {
        return getIngredientStackInSlot(slot).itemStack();
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        setStackInSlot(slot, IngredientStack.of(stack));
    }

    public void setStackInSlot(int slot, FluidStack stack) {
        setStackInSlot(slot, IngredientStack.of(stack));
    }

    public void setStackInSlot(int slot, IngredientStack stack) {
        validateSlotIndex(slot);
        stacks.set(slot, stack.copy());
    }

    public void setSize(int size) {
        NonNullList<IngredientStack> resized = NonNullList.withSize(size, IngredientStack.EMPTY);
        for (int i = 0; i < Math.min(size, stacks.size()); i++)
            resized.set(i, stacks.get(i));
        stacks = resized;
    }

    public void clear() {
        for (int i = 0; i < stacks.size(); i++)
            stacks.set(i, IngredientStack.EMPTY);
    }

    public void readFrom(ItemStackHandler source) {
        setSize(source.getSlots());
        for (int i = 0; i < source.getSlots(); i++) {
            ItemStack stack = source.getStackInSlot(i);
            RawFluidIngredient fluid = stack.get(MyDataComponents.RAW_FLUID_INGREDIENT);
            setStackInSlot(i, fluid == null ? IngredientStack.of(stack) : IngredientStack.of(fluid.toFluidStack()));
        }
    }

    public ItemStackHandler toItemStackHandler() {
        ItemStackHandler result = new ItemStackHandler(stacks.size());
        for (int i = 0; i < stacks.size(); i++) {
            IngredientStack ingredient = stacks.get(i);
            if (ingredient.isEmpty())
                continue;

            ItemStack item;
            if (ingredient.isFluid()) {
                FluidStack fluid = ingredient.getFluidStack().orElseThrow();
                item = FluidUtil.getFilledBucket(fluid);
                if (item.isEmpty())
                    item = new ItemStack(Items.BUCKET);
                item.set(MyDataComponents.RAW_FLUID_INGREDIENT, RawFluidIngredient.of(fluid));
            } else {
                item = ingredient.itemStack().copy();
            }
            result.setStackInSlot(i, item);
        }
        return result;
    }

    public List<ItemStack> getNonEmptyItemStacks() {
        List<ItemStack> items = new ArrayList<>();
        for (IngredientStack stack : stacks) {
            if (!stack.isEmpty() && !stack.isFluid())
                items.add(stack.itemStack());
        }
        return items;
    }

    private void validateSlotIndex(int slot) {
        if (slot < 0 || slot >= stacks.size())
            throw new IndexOutOfBoundsException("Slot " + slot + " outside range [0, " + stacks.size() + ")");
    }
}
