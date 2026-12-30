package com.kalapath.pioneercore.machine;

import com.kalapath.pioneercore.ModRegistry;
import com.kalapath.pioneercore.power.PowerNetwork;
import com.kalapath.pioneercore.power.PoweredBlockEntity;
import com.kalapath.pioneercore.world.FactoryProgress;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.ForwardingItemHandler;

public class MachineBlockEntity extends PoweredBlockEntity implements MenuProvider {
    public static final int OUTPUT_SLOT = 2;

    private final ItemStackHandler items = new ItemStackHandler(3) {
        /** Input slots only take what the selected recipe needs there, so belts can never clog a machine. */
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            MachineRecipe recipe = recipe();
            return recipe != null && slot < recipe.inputs().size() && recipe.inputs().get(slot).ingredient().test(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new ForwardingItemHandler(() -> items) {
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT_SLOT ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }
    };

    private ResourceLocation recipeId;
    private int progress;
    private boolean powered;
    private boolean canRun;

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.MACHINE_BE.get(), pos, state);
    }

    public ItemStackHandler items() {
        return items;
    }

    /** What belts and hoppers see: parts go in, only finished goods come out. */
    public IItemHandler automation() {
        return automation;
    }

    public MachineType machineType() {
        return ((MachineBlock) getBlockState().getBlock()).type;
    }

    public ResourceLocation recipeId() {
        return recipeId;
    }

    /** The selected recipe, or null if there is none or a data pack removed it. */
    public MachineRecipe recipe() {
        if (level == null || recipeId == null) {
            return null;
        }
        return level.getRecipeManager().byKey(recipeId)
                .map(holder -> holder.value() instanceof MachineRecipe recipe ? recipe : null)
                .orElse(null);
    }

    public int progress() {
        return progress;
    }

    public boolean isPowered() {
        return powered;
    }

    /** Switches recipes and hands everything inside back to the player. */
    public void selectRecipe(ResourceLocation id, Player player) {
        if (id.equals(recipeId)) {
            return;
        }
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            items.setStackInSlot(slot, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(stack);
        }
        setRecipe(id);
    }

    public void setRecipe(ResourceLocation id) {
        recipeId = id;
        progress = 0;
        sync();
    }

    @Override
    public void tick() {
        if (level.isClientSide) {
            return;
        }
        MachineRecipe recipe = recipe();
        canRun = recipe != null && canCraft(recipe);
        if (!canRun) {
            progress = 0;
        } else if (powered && ++progress >= recipe.time()) {
            progress = 0;
            craft(recipe);
        }
        setActive(canRun && powered);
        if (level.getGameTime() % 4 == 0) {
            ItemStack output = items.getStackInSlot(OUTPUT_SLOT);
            if (!output.isEmpty()) {
                items.setStackInSlot(OUTPUT_SLOT, push(getBlockState().getValue(MachineBlock.FACING), output.copy()));
            }
        }
    }

    private boolean canCraft(MachineRecipe recipe) {
        if (recipe.tier() > FactoryProgress.get(level.getServer()).tier()) {
            return false;
        }
        for (int slot = 0; slot < recipe.inputs().size(); slot++) {
            if (!recipe.inputs().get(slot).test(items.getStackInSlot(slot))) {
                return false;
            }
        }
        ItemStack output = items.getStackInSlot(OUTPUT_SLOT);
        ItemStack result = recipe.result();
        return output.isEmpty() || ItemStack.isSameItemSameComponents(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void craft(MachineRecipe recipe) {
        for (int slot = 0; slot < recipe.inputs().size(); slot++) {
            items.extractItem(slot, recipe.inputs().get(slot).count(), false);
        }
        ItemStack output = items.getStackInSlot(OUTPUT_SLOT);
        items.setStackInSlot(OUTPUT_SLOT, recipe.result().copyWithCount(output.getCount() + recipe.result().getCount()));
    }

    @Override
    public int demand() {
        MachineRecipe recipe = canRun ? recipe() : null;
        return recipe == null ? 0 : recipe.power();
    }

    @Override
    public void updatePower(PowerNetwork network) {
        powered = network.powered();
    }

    @Override
    public List<ItemStack> contents() {
        return IntStream.range(0, items.getSlots()).mapToObj(slot -> items.getStackInSlot(slot).copy()).toList();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new MachineMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", items.serializeNBT(registries));
        tag.putInt("progress", progress);
        if (recipeId != null) {
            tag.putString("recipe", recipeId.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("inventory"));
        progress = tag.getInt("progress");
        recipeId = tag.contains("recipe") ? ResourceLocation.tryParse(tag.getString("recipe")) : null;
    }
}
