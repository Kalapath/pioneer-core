package com.kalapath.pioneercore.machine;

import com.kalapath.pioneercore.ModRegistry;
import com.kalapath.pioneercore.block.DepositBlock;
import com.kalapath.pioneercore.power.PowerNetwork;
import com.kalapath.pioneercore.power.PoweredBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public class DrillBlockEntity extends PoweredBlockEntity {
    public static final int POWER = 5;

    private final ItemStackHandler buffer = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private int progress;
    private boolean powered;
    private boolean canRun;

    public DrillBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.DRILL_BE.get(), pos, state);
    }

    public IItemHandler automation() {
        return buffer;
    }

    @Override
    public void tick() {
        BlockState below = level.getBlockState(worldPosition.below());
        if (level.isClientSide) {
            if (getBlockState().getValue(MachineBlock.ACTIVE) && level.random.nextInt(4) == 0) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, below),
                        worldPosition.getX() + level.random.nextDouble(), worldPosition.getY() + 0.1, worldPosition.getZ() + level.random.nextDouble(),
                        0, 0.1, 0);
            }
            return;
        }

        ItemStack stored = buffer.getStackInSlot(0);
        canRun = below.getBlock() instanceof DepositBlock deposit
                && (stored.isEmpty() || ItemStack.isSameItem(stored, deposit.product()) && stored.getCount() < stored.getMaxStackSize());
        if (canRun && powered && ++progress >= below.getValue(DepositBlock.RICHNESS).ticksPerItem) {
            progress = 0;
            buffer.setStackInSlot(0, ((DepositBlock) below.getBlock()).product().copyWithCount(stored.getCount() + 1));
        }
        setActive(canRun && powered);
        if (level.getGameTime() % 4 == 0 && !buffer.getStackInSlot(0).isEmpty()) {
            buffer.setStackInSlot(0, push(getBlockState().getValue(MachineBlock.FACING), buffer.getStackInSlot(0).copy()));
        }
    }

    public Component status() {
        BlockState below = level.getBlockState(worldPosition.below());
        if (!(below.getBlock() instanceof DepositBlock)) {
            return Component.translatable("message.pioneercore.drill.no_deposit").withStyle(ChatFormatting.RED);
        }
        if (canRun && !powered) {
            return Component.translatable("message.pioneercore.no_power").withStyle(ChatFormatting.RED);
        }
        int perMinute = 1200 / below.getValue(DepositBlock.RICHNESS).ticksPerItem;
        return Component.translatable("message.pioneercore.drill.running", below.getBlock().getName(), perMinute).withStyle(ChatFormatting.GREEN);
    }

    @Override
    public int demand() {
        return canRun ? POWER : 0;
    }

    @Override
    public void updatePower(PowerNetwork network) {
        powered = network.powered();
    }

    @Override
    public List<ItemStack> contents() {
        return List.of(buffer.getStackInSlot(0).copy());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("buffer", buffer.serializeNBT(registries));
        tag.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        buffer.deserializeNBT(registries, tag.getCompound("buffer"));
        progress = tag.getInt("progress");
    }
}
