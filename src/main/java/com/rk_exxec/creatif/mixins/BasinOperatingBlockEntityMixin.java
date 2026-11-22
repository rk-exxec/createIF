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
import java.util.stream.Stream;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.rk_exxec.creatif.CreatIF;
import com.rk_exxec.creatif.filter.IngredientFilterItemStack;
import com.rk_exxec.creatif.util.IngredientStackCheck;
import com.rk_exxec.creatif.util.RecipeCachedType;
import com.rk_exxec.creatif.gui.IngredientStack;
import com.rk_exxec.creatif.interfaces.IBasinBlockEntityMixin;
import com.rk_exxec.creatif.interfaces.IFilteringBehaviourMixin;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.fluid.FluidIngredient;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

/**
 * 
 * BasinOperatingBlockEntity
 * 
 * where the magic happens
 */
@Mixin(BasinOperatingBlockEntity.class)
public class BasinOperatingBlockEntityMixin {
    @Shadow(remap=false) 
    protected Optional<BasinBlockEntity> getBasin(){
        throw new AssertionError("Shadow error");
    }

    int numValidItems = 0;
    int numValidFluids = 0;

    // wrap to check if ingredient filter is used, and if yes if conditions satisfied.
    @WrapMethod(method="getMatchingRecipes", remap=false)
    public List<Recipe<?>> checkIngredients(Operation<List<Recipe<?>>> original){
        numValidItems = 0;
        numValidFluids = 0;
        // check basin validity, copied from wrapped method
		Optional<BasinBlockEntity> $basin = getBasin();
		BasinBlockEntity basin;
		if ($basin.isEmpty() || (basin = $basin.get()).isEmpty())
			return new ArrayList<>();


        CreatIF.LOGGER.debug("This is the custom filter mixin");

        FilteringBehaviour filter = basin.getFilter();
        if (filter == null){
            CreatIF.LOGGER.debug("filter is null");
            return original.call();
        }
        FilterItemStack filterStack = ((IFilteringBehaviourMixin) (Object) filter).getFilterStack();
        // Check if the filter is of my type
        CreatIF.LOGGER.debug("Filter has class " + filter.getFilter().getDescriptionId());
        if (!(filterStack instanceof IngredientFilterItemStack inputFilter)){
            CreatIF.LOGGER.debug("Not ingredient filter - vanilla times");
            return original.call();
        }
        // cast filter to make custom functions available
        // IngredientFilterItemStack inputFilter = IngredientFilterItemStack.of(filter.getFilter());
        IItemHandler availableItems = basin.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
        IFluidHandler availableFluids = basin.getCapability(ForgeCapabilities.FLUID_HANDLER).orElse(null);


        // build list of available liquids and fluids in the basin
        NonNullList<ItemStack> inputItems = NonNullList.create();
        for (int i = 0; i < availableItems.getSlots(); i++) {
            var stack = availableItems.getStackInSlot(i);
            if(stack.isEmpty() || Item.getId(stack.getItem()) == 0) continue;
            inputItems.add(stack);
        }
        NonNullList<FluidStack> inputFluids = NonNullList.create();
        for (int tank = 0; tank < availableFluids.getTanks(); tank++) {
            var stack = availableFluids.getFluidInTank(tank);
            if(stack.isEmpty()) continue;
            inputFluids.add(stack);
        }
        numValidItems = inputItems.size();
        numValidFluids = inputFluids.size();
        // test all liquids and fluids for requirement
        boolean ingredientsMatch = inputFilter.testIngredients(basin.getLevel(), inputItems, inputFluids);
        CreatIF.LOGGER.debug("Ingredients " + (ingredientsMatch?"match":"dont match"));

        // ((IBasinBlockEntityMixin)(Object)basin).setFilterIngredientStatus(ingredientsMatch);
        if (!ingredientsMatch)
            // required ingredients are not available, skip recipe check
            return new ArrayList<>();
        else{
            return original.call();
        }
           // after this function returns, the output match is done with the builtin functionality
    }

    //validate recipe ingredient count for matchAll type filtering
    @ModifyReturnValue(remap=false, method = "matchBasinRecipe", at = @At("TAIL"))
    public boolean validateSelectedRecipe(boolean original, @Local Recipe<?> recipe){
		BasinBlockEntity basin = getBasin().get();
          
        FilteringBehaviour filterBeh = basin.getFilter();
        FilterItemStack filterStack = ((IFilteringBehaviourMixin) (Object) filterBeh).getFilterStack();

        if(original && filterStack instanceof IngredientFilterItemStack filter){
            CreatIF.LOGGER.debug("Basin Has ingredient filter");
            CreatIF.LOGGER.debug("Checking recipe: " + recipe.getId()); 
            RecipeCachedType type = filter.cachedValue(recipe.getId());
            switch (type) {
                case VALID:
                    CreatIF.LOGGER.debug("Recipe cached as valid");
                    return true && original;
                case INVALID:
                    CreatIF.LOGGER.debug("Recipe cached as valid");
                    return false;            
                default: 
                    CreatIF.LOGGER.debug("Recipe not cached");
                    break;
            }
            boolean result;
            List<Ingredient> uniqueRecipeItems = recipe.getIngredients().stream().distinct().toList();
            List<FluidIngredient> uniqueRecipeFluids = null;// = new ArrayList<>();
            long numFilterItems = filter.getUniqueFilterItems().count();
            if(numFilterItems == 0) result = true;
            else{ 
                long numIngredients = recipe.getIngredients().stream().distinct().count();
                if(recipe instanceof BasinRecipe bRecipe){
                    numIngredients += bRecipe.getFluidIngredients().stream().distinct().count();
                    uniqueRecipeFluids = bRecipe.getFluidIngredients().stream().distinct().toList();
                }

                // if filter specifies more items, recipe cannot be valid
                if(!filter.matchAny && (numFilterItems > numIngredients)) result = false;
                else{
                    Stream<IngredientStack> filterItems = filter.getUniqueFilterItems().filter(t -> !t.isEmpty());
                    var pred = new IngredientStackCheck(uniqueRecipeItems, uniqueRecipeFluids, filter.rawFluid);
                    if(filter.matchAny) result = filterItems.parallel().anyMatch(pred);
                    else result = filterItems.parallel().allMatch(pred);
                }
            }
                
            filter.rememberRecipe(recipe.getId(), result?RecipeCachedType.VALID:RecipeCachedType.INVALID);
            // ((IBasinBlockEntityMixin) (Object) basin).setFilterRecipeStatus(result);
            CreatIF.LOGGER.debug("Recipe is" + (result?" ":" not ") + "valid");
            return result && original;
        }
        else{
            CreatIF.LOGGER.debug("Vanilla filtering");
            return original;
        }
    }
    
}
