/*=====================================================================
CreatIF - Create: Ingredient Filter
Adds a new filter type to select basin recipes based on input
Copyright (C) 2026  rk-exxec

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU Affero General Public License as
published by the Free Software Foundation, either version 3 of the
License, or (at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU Affero General Public License for more details.

You should have received a copy of the GNU Affero General Public License
along with this program.  If not, see <https://www.gnu.org/licenses/>.
=====================================================================*/

package com.rk_exxec.creatif.mixins;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.rk_exxec.creatif.filter.IngredientFilterItemStack;
import com.rk_exxec.creatif.interfaces.IFilteringBehaviourMixin;
import com.rk_exxec.creatif.util.IngredientFilterRecipeCheck;
import com.rk_exxec.creatif.util.RecipeCachedType;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities.FluidHandler;
import net.neoforged.neoforge.capabilities.Capabilities.ItemHandler;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.IItemHandler;

@Mixin(BasinOperatingBlockEntity.class)
public class BasinOperatingBlockEntityMixin {
    @Shadow(remap = false)
    protected Optional<BasinBlockEntity> getBasin() {
        throw new AssertionError("Shadow error");
    }

    @WrapMethod(method = "getMatchingRecipes", remap = false)
    public List<Recipe<?>> checkIngredients(Operation<List<Recipe<?>>> original) {
        Optional<BasinBlockEntity> basinOptional = getBasin();
        if (basinOptional.isEmpty() || basinOptional.get().isEmpty())
            return new ArrayList<>();

        BasinBlockEntity basin = basinOptional.get();
        FilteringBehaviour filterBehaviour = basin.getFilter();
        if (filterBehaviour == null)
            return original.call();

        FilterItemStack filterStack = ((IFilteringBehaviourMixin) (Object) filterBehaviour).getFilterStack();
        if (!(filterStack instanceof IngredientFilterItemStack inputFilter))
            return original.call();

        Level level = basin.getLevel();
        IItemHandler availableItems = level.getCapability(ItemHandler.BLOCK, basin.getBlockPos(), null);
        IFluidHandler availableFluids = level.getCapability(FluidHandler.BLOCK, basin.getBlockPos(), null);
        if (availableItems == null || availableFluids == null)
            return original.call();

        NonNullList<ItemStack> inputItems = NonNullList.create();
        for (int i = 0; i < availableItems.getSlots(); i++) {
            ItemStack stack = availableItems.getStackInSlot(i);
            if (!stack.isEmpty() && Item.getId(stack.getItem()) != 0)
                inputItems.add(stack);
        }

        NonNullList<FluidStack> inputFluids = NonNullList.create();
        for (int tank = 0; tank < availableFluids.getTanks(); tank++) {
            FluidStack stack = availableFluids.getFluidInTank(tank);
            if (!stack.isEmpty())
                inputFluids.add(stack);
        }

        if (!inputFilter.testIngredients(level, inputItems, inputFluids))
            return new ArrayList<>();
        return original.call();
    }

    @ModifyReturnValue(remap = false, method = "matchBasinRecipe", at = @At("TAIL"))
    public boolean validateSelectedRecipe(boolean original, @Local Recipe<?> recipe) {
        if (!original)
            return false;

        Optional<BasinBlockEntity> basinOptional = getBasin();
        if (basinOptional.isEmpty())
            return original;

        FilteringBehaviour filterBehaviour = basinOptional.get().getFilter();
        if (filterBehaviour == null)
            return original;

        FilterItemStack filterStack = ((IFilteringBehaviourMixin) (Object) filterBehaviour).getFilterStack();
        if (!(filterStack instanceof IngredientFilterItemStack filter))
            return original;

        RecipeCachedType cachedType = filter.cachedValue(recipe);
        if (cachedType == RecipeCachedType.VALID)
            return true;
        if (cachedType == RecipeCachedType.INVALID)
            return false;

        List<Ingredient> recipeItems = recipe.getIngredients().stream().distinct().toList();
        List<SizedFluidIngredient> recipeFluids = recipe instanceof BasinRecipe basinRecipe
            ? basinRecipe.getFluidIngredients().stream().distinct().toList()
            : List.of();
        List<FilterItemStack> filterItems = filter.getUniqueFilterItems();

        boolean matches;
        if (filterItems.isEmpty()) {
            matches = true;
        } else if (!filter.matchAny && filterItems.size() > recipeItems.size() + recipeFluids.size()) {
            matches = false;
        } else {
            var ingredientCheck = new IngredientFilterRecipeCheck(
                basinOptional.get().getLevel(), recipeItems, recipeFluids,
                filter.item().getOrDefault(com.rk_exxec.creatif.util.MyDataComponents.FILTER_RAW_FLUID, true));
            matches = filter.matchAny
                ? filterItems.stream().anyMatch(ingredientCheck)
                : filterItems.stream().allMatch(ingredientCheck);
        }

        filter.rememberRecipe(recipe, matches ? RecipeCachedType.VALID : RecipeCachedType.INVALID);
        return matches;
    }
}
