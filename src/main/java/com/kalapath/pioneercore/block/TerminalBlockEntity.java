package com.kalapath.pioneercore.block;

import com.kalapath.pioneercore.ModRegistry;
import com.kalapath.pioneercore.world.FactoryProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Stateless: milestone progress is shared by the whole world and lives in {@link FactoryProgress}. */
public class TerminalBlockEntity extends FactoryBlockEntity {
    public TerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.TERMINAL_BE.get(), pos, state);
    }

    public IItemHandler automation() {
        return new InsertOnlyHandler((stack, simulate) -> level instanceof ServerLevel server
                ? FactoryProgress.get(server.getServer()).deliver(server, worldPosition, stack, simulate)
                : 0);
    }
}
