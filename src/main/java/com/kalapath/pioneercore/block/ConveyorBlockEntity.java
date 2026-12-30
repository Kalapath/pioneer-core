package com.kalapath.pioneercore.block;

import com.kalapath.pioneercore.ModRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Moves single items along a belt. The server owns the items; the client runs the same movement between
 * syncs, which are only sent when an item enters or leaves, so belts look smooth without a packet per tick.
 */
public class ConveyorBlockEntity extends FactoryBlockEntity {
    /** Minimum distance between two items, in blocks. */
    private static final float SPACING = 0.4F;

    public static final class BeltItem {
        public final ItemStack stack;
        public float progress;
        public float lastProgress;

        BeltItem(ItemStack stack, float progress) {
            this.stack = stack;
            this.progress = progress;
            this.lastProgress = progress;
        }
    }

    /** Sorted from the front of the belt (highest progress) to the back. */
    private final List<BeltItem> items = new ArrayList<>();

    public ConveyorBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.CONVEYOR_BE.get(), pos, state);
    }

    public List<BeltItem> items() {
        return items;
    }

    private ConveyorBlock block() {
        return (ConveyorBlock) getBlockState().getBlock();
    }

    public Direction outputSide() {
        return block().outputSide(level, worldPosition, getBlockState());
    }

    @Override
    public void tick() {
        if (items.isEmpty()) {
            return;
        }
        float limit = 1.0F;
        for (BeltItem item : items) {
            item.lastProgress = item.progress;
            item.progress = Math.max(item.progress, Math.min(limit, item.progress + block().speed));
            limit = item.progress - SPACING;
        }
        if (level.isClientSide) {
            return;
        }
        BeltItem first = items.getFirst();
        if (first.progress >= 1.0F && push(outputSide(), first.stack.copy()).isEmpty()) {
            items.removeFirst();
            sync();
        }
    }

    /** Places a single item from the stack on the belt. The given stack is never modified. */
    public boolean insert(ItemStack stack, float at, boolean simulate) {
        if (stack.isEmpty()) {
            return false;
        }
        int index = 0;
        for (BeltItem item : items) {
            if (Math.abs(item.progress - at) < SPACING) {
                return false;
            }
            if (item.progress > at) {
                index++;
            }
        }
        if (!simulate) {
            items.add(index, new BeltItem(stack.copyWithCount(1), at));
            sync();
        }
        return true;
    }

    public List<ItemStack> takeAll() {
        List<ItemStack> taken = contents();
        if (!items.isEmpty()) {
            items.clear();
            sync();
        }
        return taken;
    }

    @Override
    public List<ItemStack> contents() {
        return items.stream().map(item -> item.stack.copy()).toList();
    }

    /** Insert-only view of the belt from one side, or null for the side it unloads through. */
    public IItemHandler handlerFor(Direction side) {
        if (side == null || side == outputSide()) {
            return null;
        }
        return new InsertOnlyHandler((stack, simulate) ->
                insert(stack, block().entryPoint(getBlockState(), side), simulate) ? 1 : 0);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (BeltItem item : items) {
            CompoundTag entry = new CompoundTag();
            entry.put("item", item.stack.save(registries));
            entry.putFloat("progress", item.progress);
            list.add(entry);
        }
        tag.put("items", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        for (Tag entry : tag.getList("items", Tag.TAG_COMPOUND)) {
            CompoundTag compound = (CompoundTag) entry;
            ItemStack stack = ItemStack.parseOptional(registries, compound.getCompound("item"));
            if (!stack.isEmpty()) {
                items.add(new BeltItem(stack, compound.getFloat("progress")));
            }
        }
    }
}
