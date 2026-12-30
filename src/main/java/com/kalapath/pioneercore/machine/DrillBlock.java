package com.kalapath.pioneercore.machine;

import com.kalapath.pioneercore.block.FactoryBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Placed on top of a deposit; unloads through its front. */
public class DrillBlock extends FactoryBlock {
    public DrillBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MachineBlock.ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MachineBlock.ACTIVE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DrillBlockEntity(pos, state);
    }

    /** Shows what the drill is doing and hands over anything it has stored. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof DrillBlockEntity drill) {
            player.displayClientMessage(drill.status(), true);
            player.getInventory().placeItemBackInInventory(drill.automation().extractItem(0, 64, false));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
