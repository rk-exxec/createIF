package com.rk_exxec.creatif.util;

import java.util.List;
import java.util.function.Predicate;

import com.rk_exxec.creatif.filter.IngredientFilterItemStack;
import com.simibubi.create.content.logistics.filter.FilterItemStack;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

public class IngredientFilterRecipeCheck implements Predicate<FilterItemStack> {
    private final Level level;
    private final List<Ingredient> itemIngredients;
    private final List<SizedFluidIngredient> fluidIngredients;
    private final boolean rawFluidMode;

    public IngredientFilterRecipeCheck(Level level, List<Ingredient> itemIngredients,
        List<SizedFluidIngredient> fluidIngredients, boolean rawFluidMode) {
        this.level = level;
        this.itemIngredients = itemIngredients;
        this.fluidIngredients = fluidIngredients;
        this.rawFluidMode = rawFluidMode;
    }

    @Override
    public boolean test(FilterItemStack filterItem) {
        RawFluidIngredient rawFluid = filterItem.item().get(MyDataComponents.RAW_FLUID_INGREDIENT);
        if (rawFluid != null) {
            FluidStack fluid = rawFluid.toFluidStack();
            return rawFluidMode && fluidIngredients.stream().anyMatch(ingredient -> ingredient.test(fluid));
        }

        return itemIngredients.stream().anyMatch(ingredient -> ingredient.test(filterItem.item()))
            || !rawFluidMode && matchesFluid(filterItem);
    }

    private boolean matchesFluid(FilterItemStack filterItem) {
        var fluid = filterItem.fluid(level);
        return !fluid.isEmpty() && fluidIngredients.stream().anyMatch(ingredient -> ingredient.test(fluid));
    }
}
