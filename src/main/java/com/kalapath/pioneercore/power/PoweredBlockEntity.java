package com.kalapath.pioneercore.power;

import com.kalapath.pioneercore.block.FactoryBlockEntity;
import com.kalapath.pioneercore.machine.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A block entity that joins the power grid while it is loaded. */
public abstract class PoweredBlockEntity extends FactoryBlockEntity implements PowerNode {
    protected PoweredBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            PowerGrid.get(server).add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel server) {
            PowerGrid.get(server).remove(this);
        }
    }

    @Override
    public BlockPos nodePos() {
        return worldPosition;
    }

    /** Switches the block between its idle and running look. */
    protected void setActive(boolean active) {
        BlockState state = getBlockState();
        if (state.hasProperty(MachineBlock.ACTIVE) && state.getValue(MachineBlock.ACTIVE) != active) {
            level.setBlockAndUpdate(worldPosition, state.setValue(MachineBlock.ACTIVE, active));
        }
    }
}
