/*=====================================================================
CreatIF- Create: Ingredient Filter 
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

package com.rk_exxec.creatif.compat.emi;

import java.util.ArrayList;
import java.util.List;

import com.rk_exxec.creatif.CreatIF;
import com.rk_exxec.creatif.gui.IngredientFilterMenu;
import com.rk_exxec.creatif.gui.IngredientStack;
import com.rk_exxec.creatif.network.IngredientFilterScreenPacket;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;



public class IngredientFilterRecipeHandler implements EmiRecipeHandler<IngredientFilterMenu> {
	@Override
	public EmiPlayerInventory getInventory(AbstractContainerScreen<IngredientFilterMenu> screen) {
		List<EmiStack> stacks = new ArrayList<>();
		if (Minecraft.getInstance().player != null) {
			for (ItemStack stack : Minecraft.getInstance().player.getInventory().items)
				stacks.add(EmiStack.of(stack));
		}
		return new EmiPlayerInventory(stacks);
	}

	@Override
	public boolean supportsRecipe(EmiRecipe recipe) {
		return !recipe.getInputs().isEmpty() && !recipe.getOutputs().isEmpty();
	}

	@Override
	public boolean canCraft(EmiRecipe recipe, EmiCraftContext<IngredientFilterMenu> context) {
		return supportsRecipe(recipe);
	}


	@Override
	public boolean craft(EmiRecipe recipe, EmiCraftContext<IngredientFilterMenu> context) {
		IngredientFilterMenu menu = context.getScreenHandler();
		List<IngredientStack> ingredients = readIngredients(recipe.getInputs(), menu.ghostInventory.getSlots());
		List<IngredientStack> outputs = readIngredients(recipe.getOutputs(), menu.outputGhostInventory.getSlots());
		if (ingredients.isEmpty() || outputs.isEmpty())
			return false;

		menu.applyRecipe(ingredients, outputs);
		CatnipServices.NETWORK.sendToServer(new IngredientFilterScreenPacket(menu.createRecipeData()));
		return true;
	}

	private List<IngredientStack> readIngredients(List<? extends EmiIngredient> recipeIngredients, int maxSize) {
		List<IngredientStack> result = new ArrayList<>();
		for (EmiIngredient ingredient : recipeIngredients) {
			if (ingredient.isEmpty())
				continue;
			for (EmiStack stack : ingredient.getEmiStacks()) {
				if (result.size() >= maxSize)
					break;
				IngredientStack candidate = stack.getKey() instanceof Fluid fluid
					? IngredientStack.of(new FluidStack(fluid, 1000))
					: IngredientStack.of(stack.getItemStack().copyWithCount(1));
				if (result.stream().noneMatch(existing -> IngredientStack.matches(existing, candidate)))
					result.add(candidate);
				if (!Screen.hasShiftDown())
					break;
			}
			if (result.size() >= maxSize)
				break;
		}
		return result;
	}
}