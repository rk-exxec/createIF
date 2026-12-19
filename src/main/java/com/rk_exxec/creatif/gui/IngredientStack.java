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

package com.rk_exxec.creatif.gui;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rk_exxec.creatif.util.MyIcons;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * Combines item and fluid stacks for the filter's mixed ingredient slots.
 */
public class IngredientStack {
    public static final Codec<IngredientStack> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(IngredientStack::getItem),
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(IngredientStack::getFluid),
            Codec.INT.fieldOf("count").forGetter(IngredientStack::getCount),
            Codec.BOOL.fieldOf("isFluid").forGetter(IngredientStack::isFluid),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY)
                .forGetter(IngredientStack::getComponentsPatch)
        ).apply(instance, IngredientStack::new)
    );

    public static final IngredientStack EMPTY = new IngredientStack();

    final ItemStack itemStack;
    final FluidStack fluidStack;
    final boolean isFluid;
    boolean emptied;
    FluidStack emptiedStack;

    public IngredientStack(ItemStack itemStack) {
        this.itemStack = itemStack;
        fluidStack = FluidStack.EMPTY;
        isFluid = false;
    }

    public IngredientStack(FluidStack fluidStack) {
        itemStack = ItemStack.EMPTY;
        this.fluidStack = fluidStack;
        isFluid = true;
    }

    public IngredientStack(Item item) {
        this(item, 1);
    }

    public IngredientStack(Fluid fluid) {
        this(fluid, 1);
    }

    public IngredientStack(Item item, int amount) {
        itemStack = new ItemStack(item, amount);
        fluidStack = FluidStack.EMPTY;
        isFluid = false;
    }

    public IngredientStack(Fluid fluid, int amount) {
        itemStack = ItemStack.EMPTY;
        fluidStack = new FluidStack(fluid, amount);
        isFluid = true;
    }

    public IngredientStack(Item item, int amount, Optional<DataComponentPatch> components) {
        this(new ItemStack(item.builtInRegistryHolder(), amount, components.orElse(DataComponentPatch.EMPTY)));
    }

    public IngredientStack(Fluid fluid, int amount, Optional<DataComponentPatch> components) {
        this(new FluidStack(fluid.builtInRegistryHolder(), amount, components.orElse(DataComponentPatch.EMPTY)));
    }

    public IngredientStack(IngredientStack other) {
        itemStack = other.itemStack.copy();
        fluidStack = other.fluidStack.copy();
        isFluid = other.isFluid;
    }

    public IngredientStack() {
        itemStack = ItemStack.EMPTY;
        fluidStack = FluidStack.EMPTY;
        isFluid = false;
    }

    private IngredientStack(Item item, Fluid fluid, Integer count, Boolean isFluid, DataComponentPatch components) {
        if (isFluid) {
            itemStack = ItemStack.EMPTY;
            fluidStack = new FluidStack(fluid.builtInRegistryHolder(), count, components);
            this.isFluid = true;
        } else {
            itemStack = new ItemStack(item.builtInRegistryHolder(), count, components);
            fluidStack = FluidStack.EMPTY;
            this.isFluid = false;
        }
    }

    private DataComponentPatch getComponentsPatch() {
        return isFluid ? fluidStack.getComponentsPatch() : itemStack.getComponentsPatch();
    }

    public Tag save(HolderLookup.Provider registries) {
        return CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this).getOrThrow();
    }

    public static IngredientStack of(HolderLookup.Provider registries, Tag tag) {
        return CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow();
    }

    public static IngredientStack of(ItemStack itemStack) {
        return itemStack.isEmpty() ? EMPTY : new IngredientStack(itemStack);
    }

    public static IngredientStack of(FluidStack fluidStack) {
        return fluidStack.isEmpty() ? EMPTY : new IngredientStack(fluidStack);
    }

    public boolean isFluid() {
        return fluidStack != FluidStack.EMPTY && itemStack == ItemStack.EMPTY;
    }

    public Optional<ItemStack> getItemStack() {
        if (isEmpty() || isFluid())
            return Optional.empty();
        return Optional.of(itemStack);
    }

    public ItemStack itemStack() {
        return itemStack;
    }

    public Optional<FluidStack> getFluidStack() {
        if (isEmpty() || !isFluid())
            return Optional.empty();
        return Optional.of(fluidStack);
    }

    public int getMaxStackSize() {
        return isFluid() ? 0 : itemStack.getMaxStackSize();
    }

    public boolean isEmpty() {
        return itemStack.isEmpty() && fluidStack.isEmpty();
    }

    public Item getItem() {
        return isEmpty() || isFluid() ? Items.AIR : itemStack.getItem();
    }

    public Fluid getFluid() {
        return isEmpty() || !isFluid() ? Fluids.EMPTY : fluidStack.getFluid();
    }

    public Fluid getRawFluid() {
        return fluidStack.getFluid();
    }

    public IngredientStack copy() {
        if (isEmpty())
            return EMPTY;
        return new IngredientStack(this);
    }

    public IngredientStack copyWithCount(int count) {
        if (isEmpty())
            return EMPTY;
        IngredientStack copy = copy();
        copy.setCount(count);
        return copy;
    }

    public void grow(int amount) {
        if (isFluid())
            fluidStack.grow(amount);
        else
            itemStack.grow(amount);
    }

    public void shrink(int amount) {
        if (isFluid())
            fluidStack.shrink(amount);
        else
            itemStack.shrink(amount);
    }

    public FluidStack tryGetFluid(Level level) {
        if (!emptied) {
            emptied = true;
            emptiedStack = GenericItemEmptying.canItemBeEmptied(level, itemStack)
                ? GenericItemEmptying.emptyItem(level, itemStack, true).getFirst().copy()
                : FluidStack.EMPTY;
        }
        return emptiedStack;
    }

    public String toString() {
        return getCount() + " " + (isFluid() ? getFluid() : getItem());
    }

    public String getDescriptionId() {
        return isFluid()
            ? getFluid().getFluidType().getDescriptionId()
            : getItem().getDescriptionId(itemStack);
    }

    public Component getHoverName() {
        return isFluid() ? fluidStack.getHoverName() : itemStack.getHoverName();
    }

    public IngredientStack setHoverName(@Nullable Component name) {
        if (!isFluid() && !isEmpty() && name != null)
            itemStack.set(DataComponents.CUSTOM_NAME, name);
        else if (!isFluid() && !isEmpty())
            itemStack.remove(DataComponents.CUSTOM_NAME);
        return this;
    }

    public void resetHoverName() {
        if (!isFluid() && !isEmpty())
            itemStack.remove(DataComponents.CUSTOM_NAME);
    }

    public boolean hasCustomHoverName() {
        return !isFluid() && !isEmpty() && itemStack.has(DataComponents.CUSTOM_NAME);
    }

    public List<Component> getTooltipLines(@Nullable Player player, TooltipFlag flag) {
        return getTooltipLines(TooltipContext.of(player == null ? null : player.level()), player, flag);
    }

    public List<Component> getTooltipLines(TooltipContext context, @Nullable Player player, TooltipFlag flag) {
        return isFluid() ? getFluidHoverName() : itemStack.getTooltipLines(context, player, flag);
    }

    public List<Component> getFluidHoverName() {
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluidStack.getFluid());
        String namespace = id.getNamespace();
        String modName = ModList.get().getModContainerById(namespace)
            .map(container -> container.getModInfo().getDisplayName())
            .orElse(namespace);
        return List.of(
            fluidStack.getHoverName(),
            Component.literal(modName).withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC)
        );
    }

    public Optional<TooltipComponent> getTooltipImage() {
        return Optional.empty();
    }

    public Component getDisplayName() {
        return getHoverName();
    }

    public int getCount() {
        if (isEmpty())
            return 0;
        return isFluid() ? fluidStack.getAmount() : itemStack.getCount();
    }

    public void setCount(int count) {
        if (isFluid())
            fluidStack.setAmount(count);
        else
            itemStack.setCount(count);
    }

    public int getAmount() {
        return getCount();
    }

    public void setAmount(int amount) {
        setCount(amount);
    }

    public boolean isFluidContainer(Level level) {
        return GenericItemEmptying.canItemBeEmptied(level, itemStack);
    }

    public boolean isFluidEqual(@NotNull FluidStack other) {
        return isFluid() && fluidStack.getFluid().getFluidType() == other.getFluid().getFluidType();
    }

    private boolean isFluidStackTagEqual(FluidStack other) {
        return isFluid() && FluidStack.isSameFluidSameComponents(fluidStack, other);
    }

    public static boolean areFluidStackTagsEqual(@NotNull IngredientStack stack, @NotNull FluidStack other) {
        return stack.isFluidStackTagEqual(other);
    }

    public boolean containsFluid(@NotNull FluidStack other) {
        return isFluidEqual(other) && fluidStack.getAmount() >= other.getAmount();
    }

    public boolean isFluidStackIdentical(FluidStack other) {
        return isFluidStackTagEqual(other) && fluidStack.getAmount() >= other.getAmount();
    }

    public boolean isFluidEqual(@NotNull ItemStack other) {
        return FluidUtil.getFluidContained(other).map(this::isFluidEqual).orElse(false);
    }

    @Override
    public int hashCode() {
        int code = isFluid() ? 1 : 0;
        code = 31 * code + getFluid().hashCode();
        code = 31 * code + getComponentsPatch().hashCode();
        return code;
    }

    @Override
    public boolean equals(Object other) {
        if (other instanceof FluidStack stack)
            return isFluidStackTagEqual(stack) && fluidStack.getAmount() == stack.getAmount();
        if (other instanceof ItemStack stack)
            return !isFluid() && ItemStack.isSameItemSameComponents(itemStack, stack);
        if (other instanceof IngredientStack ingredient)
            return matches(this, ingredient);
        return false;
    }

    public static boolean matches(IngredientStack first, IngredientStack second) {
        if (first.isFluid() || second.isFluid())
            return first.isFluid() && second.isFluid()
                && first.isFluidStackIdentical(second.fluidStack);
        return ItemStack.isSameItemSameComponents(first.itemStack, second.itemStack);
    }

    public static void renderIngredient(GuiGraphics graphics, Minecraft minecraft,
        IngredientStack ingredient, int x, int y) {
        if (ingredient == null || ingredient.isEmpty())
            return;

        if (ingredient.isFluid()) {
            FluidStack fluid = ingredient.fluidStack;
            IClientFluidTypeExtensions fluidType = IClientFluidTypeExtensions.of(fluid.getFluid());
            ResourceLocation texture = fluidType.getStillTexture(fluid);
            TextureAtlasSprite sprite = minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
            int tint = fluidType.getTintColor(fluid);
            float alpha = ((tint >> 24) & 0xFF) / 255.0F;
            float red = ((tint >> 16) & 0xFF) / 255.0F;
            float green = ((tint >> 8) & 0xFF) / 255.0F;
            float blue = (tint & 0xFF) / 255.0F;
            RenderSystem.setShaderColor(red, green, blue, alpha);
            graphics.blit(x, y, 0, 16, 16, sprite);
            RenderSystem.setShaderColor(1, 1, 1, 1);
        } else {
            graphics.renderItem(ingredient.itemStack, x, y);
        }
    }

    public static void renderFluid(GuiGraphics graphics, FluidStack fluid, int x, int y, boolean error) {
        if (fluid.isEmpty())
            return;

        IClientFluidTypeExtensions fluidType = IClientFluidTypeExtensions.of(fluid.getFluid());
        ResourceLocation texture = fluidType.getStillTexture(fluid);
        if (texture == null)
            return;

        Minecraft minecraft = Minecraft.getInstance();
        TextureAtlasSprite sprite = minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        int tint = fluidType.getTintColor(fluid);
        float alpha = ((tint >> 24) & 0xFF) / 255.0F;
        float red = ((tint >> 16) & 0xFF) / 255.0F;
        float green = ((tint >> 8) & 0xFF) / 255.0F;
        float blue = (tint & 0xFF) / 255.0F;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(red, green, blue, alpha);
        graphics.blit(x, y, 0, 16, 16, sprite);
        if (error) {
            RenderSystem.setShaderColor(1.0F, 0.0F, 0.0F, 0.75F);
            MyIcons.I_NOPE.render(graphics, x, y);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }
}
