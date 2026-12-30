package com.kalapath.pioneercore.client;

import com.kalapath.pioneercore.machine.MachineMenu;
import com.kalapath.pioneercore.machine.MachineRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Recipe list on the left, the running machine on the right. Drawn from plain rectangles. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int LIST_X = 8;
    private static final int LIST_Y = 20;
    private static final int LIST_WIDTH = 88;
    private static final int ROW_HEIGHT = 20;
    private static final int VISIBLE_ROWS = 8;

    private static final int PANEL = 0xFF23272E;
    private static final int PANEL_EDGE = 0xFF3D4552;
    private static final int WELL = 0xFF15181D;
    private static final int ROW = 0xFF2F3540;
    private static final int ROW_HOVER = 0xFF3F4857;
    private static final int ACCENT = 0xFF2FB5A5;
    private static final int TEXT = 0xFFE6E9EE;
    private static final int TEXT_DIM = 0xFF8A93A3;
    private static final int WARNING = 0xFFE5604D;

    private int scroll;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 274;
        imageHeight = 188;
        titleLabelX = LIST_X;
        titleLabelY = 7;
        inventoryLabelX = MachineMenu.INVENTORY_X;
        inventoryLabelY = MachineMenu.INVENTORY_Y - 11;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int row = rowAt(mouseX, mouseY);
        if (row >= 0) {
            graphics.renderComponentTooltip(font, recipeTooltip(menu.recipes.get(row).value()), mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, PANEL_EDGE);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, PANEL);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + 3, ACCENT);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, PANEL_EDGE);
            graphics.fill(x, y, x + 16, y + 16, WELL);
        }
        renderRecipeList(graphics, mouseX, mouseY);
        renderMachine(graphics);
    }

    private void renderRecipeList(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = leftPos + LIST_X;
        int hovered = rowAt(mouseX, mouseY);
        graphics.fill(x - 1, topPos + LIST_Y - 1, x + LIST_WIDTH + 1, topPos + LIST_Y + VISIBLE_ROWS * ROW_HEIGHT + 1, WELL);
        for (int i = scroll; i < Math.min(menu.recipes.size(), scroll + VISIBLE_ROWS); i++) {
            MachineRecipe recipe = menu.recipes.get(i).value();
            boolean locked = recipe.tier() > menu.tier();
            int y = topPos + LIST_Y + (i - scroll) * ROW_HEIGHT;
            graphics.fill(x, y, x + LIST_WIDTH, y + ROW_HEIGHT - 1, i == hovered && !locked ? ROW_HOVER : ROW);
            if (i == menu.selectedIndex()) {
                graphics.fill(x, y, x + 2, y + ROW_HEIGHT - 1, ACCENT);
            }
            graphics.renderItem(recipe.result(), x + 4, y + 1);
            Component label = locked ? Component.translatable("gui.pioneercore.locked", recipe.tier()) : recipe.result().getHoverName();
            graphics.drawString(font, font.plainSubstrByWidth(label.getString(), LIST_WIDTH - 26), x + 24, y + 6, locked ? TEXT_DIM : TEXT, false);
        }
    }

    private void renderMachine(GuiGraphics graphics) {
        int barX = leftPos + 162;
        int barY = topPos + 39;
        int barWidth = 54;
        graphics.fill(barX, barY, barX + barWidth, barY + 6, WELL);

        MachineRecipe recipe = menu.selectedRecipe();
        if (recipe == null) {
            graphics.drawString(font, Component.translatable("gui.pioneercore.pick_recipe"), leftPos + MachineMenu.INVENTORY_X, topPos + 20, TEXT_DIM, false);
            return;
        }
        graphics.fill(barX, barY, barX + barWidth * menu.progress() / recipe.time(), barY + 6, ACCENT);

        // Faded previews show which part belongs in which slot.
        for (int i = 0; i < recipe.inputs().size(); i++) {
            Slot slot = menu.slots.get(i);
            ItemStack[] options = recipe.inputs().get(i).getItems();
            if (!slot.hasItem() && options.length > 0) {
                graphics.renderItem(options[0], leftPos + slot.x, topPos + slot.y);
                graphics.fill(RenderType.guiGhostRecipeOverlay(),
                        leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xB015181D);
            }
        }

        graphics.drawString(font, recipe.result().getHoverName(), leftPos + MachineMenu.INVENTORY_X, topPos + 20, TEXT, false);
        Component rate = Component.translatable("gui.pioneercore.rate", recipe.result().getCount() * 1200 / recipe.time(), recipe.power());
        graphics.drawString(font, rate, leftPos + MachineMenu.INVENTORY_X, topPos + 60, TEXT_DIM, false);
        Component power = Component.translatable(menu.powered() ? "gui.pioneercore.powered" : "gui.pioneercore.unpowered");
        graphics.drawString(font, power, leftPos + MachineMenu.INVENTORY_X, topPos + 72, menu.powered() ? ACCENT : WARNING, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_DIM, false);
    }

    private List<Component> recipeTooltip(MachineRecipe recipe) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(recipe.result().getCount() + "x ").append(recipe.result().getHoverName()));
        for (SizedIngredient input : recipe.inputs()) {
            ItemStack[] options = input.getItems();
            if (options.length > 0) {
                lines.add(Component.literal("- " + input.count() + "x ").append(options[0].getHoverName()).withStyle(ChatFormatting.GRAY));
            }
        }
        if (recipe.tier() > menu.tier()) {
            lines.add(Component.translatable("gui.pioneercore.locked.tooltip", recipe.tier()).withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    /** Index of the recipe under the mouse, or -1. */
    private int rowAt(double mouseX, double mouseY) {
        double x = mouseX - leftPos - LIST_X;
        double y = mouseY - topPos - LIST_Y;
        if (x < 0 || x >= LIST_WIDTH || y < 0 || y >= VISIBLE_ROWS * ROW_HEIGHT) {
            return -1;
        }
        int index = scroll + (int) (y / ROW_HEIGHT);
        return index < menu.recipes.size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = rowAt(mouseX, mouseY);
        if (row >= 0 && menu.clickMenuButton(minecraft.player, row)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, menu.recipes.size() - VISIBLE_ROWS));
        return true;
    }
}
