package com.mimod.client;

import com.mimod.KatanaMod;
import com.mimod.workshop.ShipPart;
import com.mimod.workshop.ShipRecipes;
import com.mimod.workshop.ShipWorkshopMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** La mesa de crafteo con la lista de piezas al lado; al elegir una se ve como ponerla. */
public class ShipWorkshopScreen extends AbstractContainerScreen<ShipWorkshopMenu> {
    private static final ResourceLocation BACK = new ResourceLocation("textures/gui/container/crafting_table.png");
    private static final int PANEL = 80, CELL = 18;
    private static ShipPart selected = ShipPart.HULL;

    public ShipWorkshopScreen(ShipWorkshopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        leftPos = (width - imageWidth + PANEL) / 2;     // sitio para la lista
        titleLabelX = 29;
    }

    private int cellX(int i) {
        return leftPos - PANEL + 5 + i % 4 * CELL;
    }

    private int cellY(int i) {
        return topPos + 19 + i / 4 * CELL;
    }

    private ShipPart partAt(double x, double y) {
        for (ShipPart part : ShipPart.values()) {
            int cx = cellX(part.ordinal()), cy = cellY(part.ordinal());
            if (x >= cx && x < cx + CELL && y >= cy && y < cy + CELL) return part;
        }
        return null;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACK, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int x = leftPos - PANEL - 2;
        graphics.fill(x, topPos, x + PANEL, topPos + imageHeight, 0xFF2A2630);
        graphics.renderOutline(x, topPos, PANEL, imageHeight, 0xFFB8894A);
        graphics.drawCenteredString(font, "Piezas", x + PANEL / 2, topPos + 6, 0xFFFFD678);
        for (ShipPart part : ShipPart.values()) {
            int cx = cellX(part.ordinal()), cy = cellY(part.ordinal());
            graphics.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, part == selected ? 0xFFB8894A : 0xFF45404C);
            graphics.renderFakeItem(new ItemStack(KatanaMod.partItem(part)), cx, cy);
        }
        graphics.drawCenteredString(font, "x" + selected.output, leftPos + 132, topPos + 60, 0xFF7CF08C);
    }

    /** Dibuja en las casillas vacias, medio borrado, lo que hay que poner. */
    private void ghosts(GuiGraphics graphics) {
        long turn = System.currentTimeMillis() / 1200;
        for (int row = 0; row < selected.pattern.length; row++) {
            for (int col = 0; col < selected.pattern[row].length(); col++) {
                ItemStack[] options = ShipRecipes.ingredient(selected.pattern[row].charAt(col)).getItems();
                if (options.length == 0 || menu.getSlot(1 + row * 3 + col).hasItem()) continue;
                int x = leftPos + 30 + col * 18, y = topPos + 17 + row * 18;
                graphics.renderFakeItem(options[(int) (turn % options.length)], x, y);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(x, y, x + 16, y + 16, 0x90C6C6C6);
                graphics.pose().popPose();
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        ghosts(graphics);
        ShipPart over = partAt(mouseX, mouseY);
        if (over != null) {
            List<Component> text = new ArrayList<>();
            ItemStack item = new ItemStack(KatanaMod.partItem(over));
            text.add(item.getHoverName());
            text.add(Component.translatable("tooltip.mi_mod.part_needed", over.needed).withStyle(ChatFormatting.GOLD));
            graphics.renderComponentTooltip(font, text, mouseX, mouseY);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        ShipPart part = partAt(mouseX, mouseY);
        if (part != null) {
            selected = part;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        boolean panel = mouseX >= left - PANEL - 2 && mouseX < left && mouseY >= top && mouseY < top + imageHeight;
        return !panel && super.hasClickedOutside(mouseX, mouseY, left, top, button);
    }
}
