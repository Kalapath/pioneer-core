package com.kalapath.pioneercore.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Carries items straight up through stacked lifts; the topmost one unloads forwards. */
public class LiftBlock extends ConveyorBlock {
    public LiftBlock(float speed, Properties properties) {
        super(speed, properties);
    }

    @Override
    public Direction outputSide(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockState(pos.above()).getBlock() instanceof LiftBlock ? Direction.UP : state.getValue(FACING);
    }

    @Override
    public float entryPoint(BlockState state, Direction side) {
        return 0.0F;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }
}
