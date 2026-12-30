package com.kalapath.pioneercore.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ConveyorBlock extends FactoryBlock {
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 4, 16);

    /** Distance an item travels per tick, in blocks. */
    public final float speed;

    public ConveyorBlock(float speed, Properties properties) {
        super(properties);
        this.speed = speed;
    }

    /** The side items leave through. */
    public Direction outputSide(BlockGetter level, BlockPos pos, BlockState state) {
        return state.getValue(FACING);
    }

    /** Where on the belt (0 = start, 1 = end) an item lands when it enters through the given side. */
    public float entryPoint(BlockState state, Direction side) {
        return side == state.getValue(FACING).getOpposite() ? 0.0F : 0.5F;
    }

    /** Belts run away from the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConveyorBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Puts one held item on the belt. Block items are skipped so belts can be chained while building. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || stack.getItem() instanceof BlockItem || !(level.getBlockEntity(pos) instanceof ConveyorBlockEntity belt)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && belt.insert(stack, 0.5F, false)) {
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Picks everything up from the belt with an empty hand. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ConveyorBlockEntity belt) {
            belt.takeAll().forEach(player.getInventory()::placeItemBackInInventory);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Carries entities along and loads dropped items. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof ItemEntity item) {
            if (!level.isClientSide && item.isAlive() && level.getBlockEntity(pos) instanceof ConveyorBlockEntity belt
                    && belt.insert(item.getItem(), 0.5F, false)) {
                ItemStack rest = item.getItem().copy();
                rest.shrink(1);
                item.setItem(rest);
                if (rest.isEmpty()) {
                    item.discard();
                }
            }
            return;
        }
        if (entity.onGround() && !entity.isShiftKeyDown()) {
            Direction direction = outputSide(level, pos, state);
            Vec3 motion = entity.getDeltaMovement();
            Vec3 push = Vec3.atLowerCornerOf(direction.getNormal()).scale(speed);
            // Only top up to belt speed, so walking along the belt does not keep accelerating.
            if (motion.dot(push) < push.lengthSqr()) {
                entity.setDeltaMovement(motion.add(push.scale(0.5)));
            }
        }
    }
}
