package com.kalapath.pioneercore.power;

import com.kalapath.pioneercore.ModRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Burns furnace fuel, but only while something on the network needs power. */
public class GeneratorBlockEntity extends PoweredBlockEntity {
    public static final int CAPACITY = 30;

    private final ItemStackHandler fuel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isFuel(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private int burnTime;

    public GeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.GENERATOR_BE.get(), pos, state);
    }

    /** Fuels that leave something behind, such as lava buckets, are rejected: there is no slot for the rest. */
    public static boolean isFuel(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING) > 0 && !stack.hasCraftingRemainingItem();
    }

    public IItemHandler automation() {
        return fuel;
    }

    @Override
    public int capacity() {
        return burnTime > 0 || !fuel.getStackInSlot(0).isEmpty() ? CAPACITY : 0;
    }

    @Override
    public void updatePower(PowerNetwork network) {
        boolean running = network.powered() && network.demand() > 0 && capacity() > 0;
        if (running) {
            if (burnTime == 0) {
                burnTime = fuel.extractItem(0, 1, false).getBurnTime(RecipeType.SMELTING);
            }
            burnTime--;
            setChanged();
        }
        setActive(running);
    }

    public Component status() {
        return Component.translatable("message.pioneercore.generator", capacity(), fuel.getStackInSlot(0).getCount());
    }

    @Override
    public List<ItemStack> contents() {
        return List.of(fuel.getStackInSlot(0).copy());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("fuel", fuel.serializeNBT(registries));
        tag.putInt("burnTime", burnTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuel.deserializeNBT(registries, tag.getCompound("fuel"));
        burnTime = tag.getInt("burnTime");
    }
}
