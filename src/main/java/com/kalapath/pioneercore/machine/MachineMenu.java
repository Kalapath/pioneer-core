package com.kalapath.pioneercore.machine;

import com.kalapath.pioneercore.ModRegistry;
import com.kalapath.pioneercore.world.FactoryProgress;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Recipes are picked through the vanilla menu-button packet: button N selects entry N of {@link #recipes}. */
public class MachineMenu extends AbstractContainerMenu {
    public static final int INVENTORY_X = 104;
    public static final int INVENTORY_Y = 104;
    private static final int MACHINE_SLOTS = 3;

    private static final int DATA_PROGRESS = 0;
    private static final int DATA_POWERED = 1;
    private static final int DATA_TIER = 2;
    private static final int DATA_RECIPE = 3;

    public final List<RecipeHolder<MachineRecipe>> recipes;
    private final MachineBlockEntity machine;
    private final ContainerData data;

    public MachineMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(4));
    }

    MachineMenu(int containerId, Inventory inventory, MachineBlockEntity machine) {
        this(containerId, inventory, machine, new ServerData(machine));
    }

    private MachineMenu(int containerId, Inventory inventory, MachineBlockEntity machine, ContainerData data) {
        super(ModRegistry.MACHINE_MENU.get(), containerId);
        this.machine = machine;
        this.data = data;
        this.recipes = MachineRecipe.listFor(inventory.player.level(), machine.machineType());

        addSlot(new SlotItemHandler(machine.items(), 0, 118, 34));
        addSlot(new SlotItemHandler(machine.items(), 1, 138, 34));
        addSlot(new SlotItemHandler(machine.items(), MachineBlockEntity.OUTPUT_SLOT, 224, 34));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    /** Live view of the machine for the server; the client receives the values through its own data slots. */
    private record ServerData(MachineBlockEntity machine) implements ContainerData {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> machine.progress();
                case DATA_POWERED -> machine.isPowered() ? 1 : 0;
                case DATA_TIER -> FactoryProgress.get(machine.getLevel().getServer()).tier();
                default -> {
                    var list = MachineRecipe.listFor(machine.getLevel(), machine.machineType());
                    for (int i = 0; i < list.size(); i++) {
                        if (list.get(i).id().equals(machine.recipeId())) {
                            yield i;
                        }
                    }
                    yield -1;
                }
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 4;
        }
    }

    public int progress() {
        return data.get(DATA_PROGRESS);
    }

    public boolean powered() {
        return data.get(DATA_POWERED) != 0;
    }

    public int tier() {
        return data.get(DATA_TIER);
    }

    public int selectedIndex() {
        return data.get(DATA_RECIPE);
    }

    public MachineRecipe selectedRecipe() {
        int index = selectedIndex();
        return index >= 0 && index < recipes.size() ? recipes.get(index).value() : null;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= recipes.size() || recipes.get(id).value().tier() > tier()) {
            return false;
        }
        if (player instanceof ServerPlayer) {
            machine.selectRecipe(recipes.get(id).id(), player);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < MACHINE_SLOTS
                ? moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, MACHINE_SLOTS, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(machine.getLevel(), machine.getBlockPos()), player, machine.getBlockState().getBlock());
    }
}
