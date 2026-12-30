package com.kalapath.pioneercore.block;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** An endless source of one raw material. */
public class DepositBlock extends Block {
    public enum Richness implements StringRepresentable {
        POOR("poor", 60), NORMAL("normal", 40), RICH("rich", 20);

        private final String name;
        /** Ticks a drill needs per item. */
        public final int ticksPerItem;

        Richness(String name, int ticksPerItem) {
            this.name = name;
            this.ticksPerItem = ticksPerItem;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public Component label() {
            return Component.translatable("richness.pioneercore." + name);
        }
    }

    public static final EnumProperty<Richness> RICHNESS = EnumProperty.create("richness", Richness.class);

    private final Supplier<Item> product;

    public DepositBlock(Supplier<Item> product, Properties properties) {
        super(properties);
        this.product = product;
        registerDefaultState(defaultBlockState().setValue(RICHNESS, Richness.NORMAL));
    }

    public ItemStack product() {
        return new ItemStack(product.get());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RICHNESS);
    }

    /** A pickaxe chips off one item at a time: slow, but enough to build the first drill. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ItemTags.PICKAXES)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return ItemInteractionResult.FAIL;
        }
        player.getCooldowns().addCooldown(stack.getItem(), 15);
        level.playSound(player, pos, SoundEvents.DEEPSLATE_HIT, SoundSource.BLOCKS, 1.0F, 0.8F);
        if (!level.isClientSide) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            popResourceFromFace(level, pos, hit.getDirection(), product());
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.pioneercore.deposit", getName(), state.getValue(RICHNESS).label()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.pioneercore.deposit.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
