package com.rk_exxec.creatif.gui;

import java.util.List;

import com.rk_exxec.creatif.filter.IngredientFilterItem;
import com.rk_exxec.creatif.util.MyDataComponents;
import com.rk_exxec.creatif.util.MyItems;
import com.rk_exxec.creatif.util.MyMenuTypes;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.foundation.gui.menu.IClearableMenu;
import com.simibubi.create.foundation.gui.menu.MenuBase;
import com.simibubi.create.foundation.item.ItemHelper;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemStackHandler;

public class IngredientFilterMenu extends MenuBase<ItemStack> implements IClearableMenu {
    public boolean respectNBT;
    public boolean blacklist;
    public boolean matchAny;
    public boolean useRawFluids;
    public IngredientStackHandler ghostInventory;
    public IngredientStackHandler outputGhostInventory;

    public final int INPUT_INV_SIZE = 20;
    public final int OUTPUT_INV_SIZE = 1;
    public final int INV_OFFSET_X = 38;
    public final int INV_OFFSET_Y = 156;
    public final int INGR_SLOT_OFFSET_X = 23;
    public final int INGR_SLOT_OFFSET_Y = 25;
    public final int INGR_INV_N_COLS = 5;
    public final int INGR_INV_N_ROWS = 4;
    public final int OUTP_SLOT_OFFSET_X = 164;
    public final int OUTP_SLOT_OFFSET_Y = 52;
    public final int OUTP_INV_N_COLS = 1;
    public final int OUTP_INV_N_ROWS = 1;
    private static final int PLAYER_INV_SLOTS = 36;
    private static final int SLOT_SPACING = 18;

    public IngredientFilterMenu(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        super(type, id, inventory, buffer);
    }

    public IngredientFilterMenu(MenuType<?> type, int id, Inventory inventory, ItemStack filter) {
        super(type, id, inventory, filter);
    }

    public static IngredientFilterMenu create(int id, Inventory inventory, ItemStack filter) {
        return new IngredientFilterMenu(MyMenuTypes.INGREDIENT_FILTER.get(), id, inventory, filter);
    }

    @Override
    protected void initAndReadInventory(ItemStack filter) {
        ghostInventory = new IngredientStackHandler(INPUT_INV_SIZE);
        outputGhostInventory = new IngredientStackHandler(OUTPUT_INV_SIZE);
        ghostInventory.readFrom(MyItems.INGREDIENT_FILTER_ITEM.get().getFilterItemHandler(filter));
        outputGhostInventory.readFrom(MyItems.INGREDIENT_FILTER_ITEM.get().getFilterOutputHandler(filter));

        respectNBT = filter.getOrDefault(AllDataComponents.FILTER_ITEMS_RESPECT_NBT, false);
        blacklist = filter.getOrDefault(AllDataComponents.FILTER_ITEMS_BLACKLIST, false);
        matchAny = filter.getOrDefault(MyDataComponents.FILTER_MATCH_ANY, false);
        useRawFluids = filter.getOrDefault(MyDataComponents.FILTER_RAW_FLUID, true);
    }

    @Override
    protected void saveData(ItemStack filter) {
        filter.set(AllDataComponents.FILTER_ITEMS,
            ItemHelper.containerContentsFromHandler(ghostInventory.toItemStackHandler()));
        filter.set(MyDataComponents.FILTER_OUTPUT,
            ItemHelper.containerContentsFromHandler(outputGhostInventory.toItemStackHandler()));
        filter.set(AllDataComponents.FILTER_ITEMS_RESPECT_NBT, respectNBT);
        filter.set(AllDataComponents.FILTER_ITEMS_BLACKLIST, blacklist);
        filter.set(MyDataComponents.FILTER_MATCH_ANY, matchAny);
        filter.set(MyDataComponents.FILTER_RAW_FLUID, useRawFluids);
    }

    public void saveCurrentData() {
        saveData((ItemStack) contentHolder);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected ItemStack createOnClient(RegistryFriendlyByteBuf extraData) {
        return ItemStack.STREAM_CODEC.decode(extraData);
    }

    public void applyRecipe(List<IngredientStack> ingredients, List<IngredientStack> outputs) {
        for (int i = 0; i < ghostInventory.getSlots(); i++)
            ghostInventory.setStackInSlot(i, i < ingredients.size() ? ingredients.get(i) : IngredientStack.EMPTY);
        for (int i = 0; i < outputGhostInventory.getSlots(); i++)
            outputGhostInventory.setStackInSlot(i, i < outputs.size() ? outputs.get(i) : IngredientStack.EMPTY);
        saveCurrentData();
    }

    public CompoundTag createRecipeData() {
        CompoundTag data = new CompoundTag();
        data.put("Items", ghostInventory.toItemStackHandler().serializeNBT(player.registryAccess()));
        data.put("Output", outputGhostInventory.toItemStackHandler().serializeNBT(player.registryAccess()));
        return data;
    }

    public void applyRecipeData(CompoundTag data) {
        ItemStackHandler inputs = new ItemStackHandler(INPUT_INV_SIZE);
        ItemStackHandler outputs = new ItemStackHandler(OUTPUT_INV_SIZE);
        inputs.deserializeNBT(player.registryAccess(), data.getCompound("Items"));
        outputs.deserializeNBT(player.registryAccess(), data.getCompound("Output"));
        ghostInventory.readFrom(inputs);
        outputGhostInventory.readFrom(outputs);
        saveCurrentData();
    }

    @Override
    protected void addSlots() {
        addPlayerSlots(INV_OFFSET_X, INV_OFFSET_Y);
        addFilterSlots();
    }

    protected void addFilterSlots() {
        for (int row = 0; row < INGR_INV_N_ROWS; row++)
            for (int col = 0; col < INGR_INV_N_COLS; col++)
                addSlot(new IngredientSlot(ghostInventory, col + row * INGR_INV_N_COLS,
                    INGR_SLOT_OFFSET_X + col * SLOT_SPACING, INGR_SLOT_OFFSET_Y + row * SLOT_SPACING));
        addSlot(new IngredientSlot(outputGhostInventory, 0, OUTP_SLOT_OFFSET_X, OUTP_SLOT_OFFSET_Y));
    }

    @Override
    public void clearContents() {
        ghostInventory.clear();
        outputGhostInventory.clear();
        saveCurrentData();
    }

    @Override
    public void clicked(int slotId, int dragType, ClickType clickType, Player player) {
        if (isInSlot(slotId) && (clickType == ClickType.THROW || clickType == ClickType.CLONE))
            return;
        if (slotId < PLAYER_INV_SLOTS) {
            super.clicked(slotId, dragType, clickType, player);
            return;
        }

        ItemStack held = getCarried();
        int filterSlot = slotId - PLAYER_INV_SLOTS;
        if (filterSlot < 0 || held.getItem() instanceof IngredientFilterItem)
            return;

        IngredientStackHandler target;
        if (filterSlot < INPUT_INV_SIZE) {
            target = ghostInventory;
        } else if (filterSlot < INPUT_INV_SIZE + OUTPUT_INV_SIZE) {
            target = outputGhostInventory;
            filterSlot -= INPUT_INV_SIZE;
        } else {
            return;
        }

        if (clickType == ClickType.CLONE) {
            if (player.isCreative() && held.isEmpty()) {
                IngredientStack clone = target.getIngredientStackInSlot(filterSlot).copy();
                if (!clone.isEmpty() && !clone.isFluid()) {
                    clone.setCount(clone.itemStack().getMaxStackSize());
                    setCarried(clone.itemStack());
                }
            }
            return;
        }

        IngredientStack insert = IngredientStack.EMPTY;
        if (!held.isEmpty()) {
            boolean rightClick = (clickType == ClickType.PICKUP && dragType == 1)
                || (clickType == ClickType.QUICK_CRAFT
                    && AbstractContainerMenu.getQuickcraftType(dragType) == 1
                    && AbstractContainerMenu.getQuickcraftHeader(dragType) == 1);
            if (rightClick
                && GenericItemEmptying.canItemBeEmptied(player.level(), held)) {
                FluidStack fluid = GenericItemEmptying.emptyItem(player.level(), held.copy(), true).getFirst();
                insert = IngredientStack.of(fluid);
            } else {
                insert = IngredientStack.of(held.copyWithCount(1));
            }
        }

        target.setStackInSlot(filterSlot, insert);
        getSlot(slotId).setChanged();
        saveCurrentData();
    }

    @Override
    public boolean stillValid(Player player) {
        return playerInventory.getSelected() == contentHolder;
    }

    protected boolean isInSlot(int index) {
        return index >= 27 && index - 27 == playerInventory.selected;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container == playerInventory && !isInSlot(slot.index);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.container == playerInventory || slot instanceof IngredientSlot;
    }

    @Override
    protected boolean moveItemStackTo(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection) {
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < PLAYER_INV_SLOTS) {
            ItemStack source = slots.get(index).getItem();
            if (source.isEmpty())
                return ItemStack.EMPTY;

            for (int i = 0; i < ghostInventory.getSlots(); i++) {
                IngredientStack existing = ghostInventory.getIngredientStackInSlot(i);
                if (!existing.isEmpty() && !existing.isFluid()
                    && ItemStack.isSameItemSameComponents(existing.itemStack(), source))
                    return ItemStack.EMPTY;
                if (existing.isEmpty()) {
                    ghostInventory.setStackInSlot(i, source.copyWithCount(1));
                    getSlot(PLAYER_INV_SLOTS + i).setChanged();
                    saveCurrentData();
                    return ItemStack.EMPTY;
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
