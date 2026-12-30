package com.kalapath.pioneercore.block;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** An item handler that hands incoming stacks to a sink and never gives anything back. */
public record InsertOnlyHandler(Sink sink) implements IItemHandler {
    @FunctionalInterface
    public interface Sink {
        /** Returns how many items of the stack were (or would be) accepted. Must not modify the stack. */
        int accept(ItemStack stack, boolean simulate);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        int accepted = stack.isEmpty() ? 0 : sink.accept(stack, simulate);
        return accepted == 0 ? stack : stack.copyWithCount(stack.getCount() - accepted);
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return sink.accept(stack, true) > 0;
    }
}
