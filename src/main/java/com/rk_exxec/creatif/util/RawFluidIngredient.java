package com.rk_exxec.creatif.util;

import java.util.Objects;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

public record RawFluidIngredient(Holder<Fluid> fluid, int amount, DataComponentPatch components) {
    public static final Codec<RawFluidIngredient> CODEC =
        FluidStack.CODEC.xmap(RawFluidIngredient::of, RawFluidIngredient::toFluidStack);
    public static final StreamCodec<RegistryFriendlyByteBuf, RawFluidIngredient> STREAM_CODEC =
        FluidStack.STREAM_CODEC.map(RawFluidIngredient::of, RawFluidIngredient::toFluidStack);

    public RawFluidIngredient {
        Objects.requireNonNull(fluid, "fluid");
        Objects.requireNonNull(components, "components");
        if (amount <= 0)
            throw new IllegalArgumentException("Fluid ingredient amount must be positive");
    }

    public static RawFluidIngredient of(FluidStack stack) {
        if (stack.isEmpty())
            throw new IllegalArgumentException("Cannot create a raw fluid ingredient from an empty stack");
        return new RawFluidIngredient(stack.getFluidHolder(), stack.getAmount(), stack.getComponentsPatch());
    }

    public FluidStack toFluidStack() {
        return new FluidStack(fluid, amount, components);
    }
}
