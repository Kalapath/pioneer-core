package com.kalapath.pioneercore.power;

import com.kalapath.pioneercore.ModRegistry;
import com.kalapath.pioneercore.block.FactoryBlockEntity;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public class PylonBlockEntity extends FactoryBlockEntity {
    /** Blocks this pylon draws a wire to. Derived by the grid, so it is synced but never saved. */
    private List<BlockPos> wires = List.of();
    private boolean tripped;
    private PowerNetwork network = PowerNetwork.NONE;

    public PylonBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.PYLON_BE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            PowerGrid.get(server).addPylon(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel server) {
            PowerGrid.get(server).removePylon(this);
        }
    }

    public PowerNetwork network() {
        return network;
    }

    void setNetwork(PowerNetwork network) {
        this.network = network;
    }

    public List<BlockPos> wires() {
        return wires;
    }

    void setWires(List<BlockPos> wires) {
        if (!wires.equals(this.wires)) {
            this.wires = List.copyOf(wires);
            sync();
        }
    }

    public boolean isTripped() {
        return tripped;
    }

    void setTripped(boolean tripped) {
        if (this.tripped != tripped) {
            this.tripped = tripped;
            sync();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("tripped", tripped);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putLongArray("wires", wires.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tripped = tag.getBoolean("tripped");
        wires = Arrays.stream(tag.getLongArray("wires")).mapToObj(BlockPos::of).toList();
    }
}
