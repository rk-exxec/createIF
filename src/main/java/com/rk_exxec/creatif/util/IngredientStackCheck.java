package com.rk_exxec.creatif.util;

import java.util.List;
import java.util.function.Predicate;

import com.rk_exxec.creatif.gui.IngredientStack;
import com.simibubi.create.foundation.fluid.FluidIngredient;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

public class IngredientStackCheck implements Predicate<IngredientStack>{
    private final List<Ingredient> ingredients;
    private final List<FluidIngredient> fluids;
    private final boolean rawFluid;

    public IngredientStackCheck(List<Ingredient> ingr, List<FluidIngredient> fld, boolean rawFluid){
        ingredients = ingr;
        fluids = fld;
        this.rawFluid = rawFluid;
    }

    public IngredientStackCheck(NonNullList<Ingredient> ingr, NonNullList<FluidIngredient> fld, boolean rawFluid){
        ingredients = ingr;
        fluids = fld;
        this.rawFluid = rawFluid;
    }

    @Override
    public boolean test(IngredientStack stack) {
        if(!rawFluid && !stack.isFluid()){
            FluidStack fluid = FluidUtil.getFluidContained(stack.getItemStack().orElseThrow()).orElse(FluidStack.EMPTY);
            if(!fluid.isEmpty()){
                if(fluids == null) return false;
                return fluids.stream().anyMatch(fluidIngredient ->
                    fluidIngredient.test(fluid));
            }
        }
        if (stack.isFluid()) {
            if(fluids == null) return false;
            FluidStack fluid = stack.getFluidStack().orElseThrow();
            if(!fluid.isEmpty()){
                return fluids.stream().anyMatch(fluidIngredient ->
                    fluidIngredient.test(fluid));
            }
        }

        ItemStack item = stack.getItemStack().orElseThrow();
        return ingredients.stream().anyMatch(ingredient ->
            ingredient.test(item));

    }
    
}
