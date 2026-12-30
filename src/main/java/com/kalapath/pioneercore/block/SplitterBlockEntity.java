package com.kalapath.pioneercore.block;

import com.kalapath.pioneercore.ModRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Deals items out evenly to every horizontal side except the one they came from. */
public class SplitterBlockEntity extends FactoryBlockEntity {
    private ItemStack held = ItemStack.EMPTY;
    private Direction source = Direction.UP;
    private int next;

    public SplitterBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.SPLITTER_BE.get(), pos, state);
    }

    @Override
    public void tick() {
        if (level.isClientSide || held.isEmpty()) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            Direction side = Direction.from2DDataValue(next + i);
            if (side != source && push(side, held.copy()).isEmpty()) {
                held = ItemStack.EMPTY;
                next = (next + i + 1) % 4;
                setChanged();
                return;
            }
        }
    }

    public IItemHandler handlerFor(Direction side) {
        return new InsertOnlyHandler((stack, simulate) -> {
            if (!held.isEmpty()) {
                return 0;
            }
            if (!simulate) {
                held = stack.copyWithCount(1);
                source = side == null ? Direction.UP : side;
                setChanged();
            }
            return 1;
        });
    }

    @Override
    public List<ItemStack> contents() {
        return List.of(held.copy());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("held", held.saveOptional(registries));
        tag.putInt("source", source.get3DDataValue());
        tag.putInt("next", next);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        held = ItemStack.parseOptional(registries, tag.getCompound("held"));
        source = Direction.from3DDataValue(tag.getInt("source"));
        next = tag.getInt("next");
    }
}
