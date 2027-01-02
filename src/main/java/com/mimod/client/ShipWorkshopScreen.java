package com.mimod.client;

import com.mimod.KatanaMod;
import com.mimod.workshop.ShipPart;
import com.mimod.workshop.ShipRecipes;
import com.mimod.workshop.ShipWorkshopMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/** La mesa de piezas: catalogo a la izquierda, plano de la pieza en el centro y lo terminado a la derecha. */
public class ShipWorkshopScreen extends AbstractContainerScreen<ShipWorkshopMenu> {
    private static final ResourceLocation BACK = new ResourceLocation("mi_mod", "textures/gui/workshop.png");
    private static final int W = 420, H = 272, ROWS = 8, ROW = 25, LIST_Y = 64;
    private static final int INK = 0xFF3A2410, SOFT = 0xFF7A5A34, GOLD = 0xFFFFE6B0;

    private static final ShipPart[][] TABS = {
            {ShipPart.HULL, ShipPart.DARK, ShipPart.BOW, ShipPart.STERN, ShipPart.DECK, ShipPart.STRINGER,
                    ShipPart.STEP, ShipPart.POST, ShipPart.HANDRAIL, ShipPart.LATTICE, ShipPart.ROOF},
            {ShipPart.MAST, ShipPart.SAIL, ShipPart.FLAG},
            {ShipPart.WHEEL, ShipPart.ANCHOR}};
    private static final String[] TAB_NAMES = {"wood", "sails", "metal"};
    private static final ShipPart[] TAB_ICONS = {ShipPart.HULL, ShipPart.SAIL, ShipPart.WHEEL};

    private static int tab, scroll;
    private static ShipPart selected = ShipPart.HULL;
    private float zoom = 1;     // si la ventana es pequena, todo se encoge

    public ShipWorkshopScreen(ShipWorkshopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = W;
        imageHeight = H;
    }

    @Override
    protected void init() {
        super.init();
        zoom = Math.min(1.0F, Math.min(width / (float) W, height / (float) H));
        leftPos = Math.round((width / zoom - W) / 2);
        topPos = Math.round((height / zoom - H) / 2);
    }

    private static ItemStack stack(ShipPart part) {
        return new ItemStack(KatanaMod.partItem(part));
    }

    private static Component name(ShipPart part) {
        return stack(part).getHoverName();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.mi_mod.workshop." + key, args);
    }

    // ---------- dibujo ----------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = (int) (mouseX / zoom), y = (int) (mouseY / zoom);
        graphics.pose().pushPose();
        graphics.pose().scale(zoom, zoom, 1);
        super.render(graphics, x, y, partialTick);
        tooltips(graphics, x, y);
        renderTooltip(graphics, x, y);
        graphics.pose().popPose();
    }

    private void part(GuiGraphics g, int u, int v, int x, int y, int w, int h) {
        // la textura esta al doble de resolucion
        g.blit(BACK, leftPos + x, topPos + y, w, h, u * 2, v * 2, w * 2, h * 2, 1024, 1024);
    }

    /** Texto que se estrecha si no cabe. */
    private void fit(GuiGraphics g, Component text, int x, int y, int max, int color, float size, boolean center) {
        int w = font.width(text);
        float s = Math.min(size, max / (float) Math.max(1, w));
        g.pose().pushPose();
        g.pose().translate(leftPos + x - (center ? w * s / 2 : 0), topPos + y, 0);
        g.pose().scale(s, s, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void big(GuiGraphics g, ItemStack stack, int x, int y, float size) {
        g.pose().pushPose();
        g.pose().translate(leftPos + x, topPos + y, 0);
        g.pose().scale(size, size, 1);
        g.renderFakeItem(stack, 0, 0);
        g.pose().popPose();
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean canCraft() {
        return menu.crafting() == null && menu.fits(selected)
                && ShipRecipes.enough(minecraft.player.getInventory(), selected);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int mx = mouseX - leftPos, my = mouseY - topPos;
        part(g, 0, 0, 0, 0, W, H);

        // catalogo
        fit(g, text("catalog"), 68, 7, 100, GOLD, 1, true);
        fit(g, text("parts"), 68, 26, 112, GOLD, 1, true);
        for (int i = 0; i < 3; i++) {
            int x = 10 + i * 39;
            part(g, i == tab ? 40 : 0, 308, x, 37, 37, 23);
            big(g, stack(TAB_ICONS[i]), x + 12, 38, 0.8F);
            fit(g, text(TAB_NAMES[i]), x + 18, 52, 35, INK, 0.65F, true);
        }
        ShipPart[] list = TABS[tab];
        for (int row = 0; row < ROWS && row + scroll < list.length; row++) {
            ShipPart p = list[row + scroll];
            int y = LIST_Y + row * ROW;
            part(g, p == selected ? 116 : 0, 280, 12, y, 111, 23);
            big(g, stack(p), 15, y + 3, 1.1F);
            fit(g, name(p), 36, y + 4, 84, INK, 0.9F, false);
            fit(g, text("needed", p.needed), 36, y + 14, 84, SOFT, 0.65F, false);
        }
        if (list.length > ROWS) {
            int track = ROWS * ROW - 2, bar = track * ROWS / list.length;
            int y = LIST_Y + (track - bar) * scroll / (list.length - ROWS);
            g.fill(leftPos + 124, topPos + y, leftPos + 126, topPos + y + bar, 0xFFD8AA5A);
        }

        // plano de la pieza
        fit(g, text("title"), 220, 7, 116, GOLD, 1, true);
        fit(g, text("make"), 218, 32, 140, INK, 1.1F, true);
        big(g, stack(selected), 151, 47, 1);
        fit(g, text("selected"), 174, 45, 112, SOFT, 0.7F, false);
        fit(g, name(selected), 174, 53, 112, INK, 1, false);
        big(g, stack(selected), 150, 70, 3);

        fit(g, text("materials"), 218, 123, 140, INK, 0.9F, true);
        Inventory mine = minecraft.player.getInventory();
        int i = 0;
        Map<Character, Integer> needs = ShipRecipes.materials(selected);
        for (var need : needs.entrySet()) {
            int x = 218 - needs.size() * 25 + i++ * 50;
            ItemStack[] options = ShipRecipes.ingredient(need.getKey()).getItems();
            if (options.length == 0) continue;
            ItemStack shown = options[(int) (System.currentTimeMillis() / 1200 % options.length)];
            big(g, shown, x + 3, 132, 1);
            int have = ShipRecipes.count(mine, need.getKey());
            boolean ok = have >= need.getValue();
            fit(g, Component.literal(Math.min(have, 999) + "/" + need.getValue()), x + 22, 137, 28,
                    ok ? 0xFF1F7A1F : 0xFFA82A1C, 0.9F, false);
        }

        if (menu.crafting() != null) {
            int fill = 119 * (menu.progress() + 1) / ShipWorkshopMenu.TIME;
            g.fill(leftPos + 164, topPos + 154, leftPos + 164 + fill, topPos + 158, 0xFFF0B840);
        }
        boolean ready = canCraft();
        part(g, !ready ? 168 : in(mx, my, 178, 163, 80, 16) ? 84 : 0, 336, 178, 163, 80, 16);
        fit(g, text(menu.crafting() != null ? "working" : "craft"), 218, 167, 74, ready ? INK : 0xFF3A342C, 1, true);
        fit(g, Component.literal("x" + selected.output), 265, 167, 24, INK, 1, false);

        // pieza terminada
        big(g, stack(selected), 336, 36, 3);
        fit(g, text("done"), 360, 93, 94, SOFT, 0.8F, true);
        fit(g, name(selected), 360, 127, 94, INK, 0.9F, true);
        fit(g, text("gives", selected.output), 360, 138, 94, INK, 0.75F, true);
        fit(g, text("needed", selected.needed), 360, 147, 94, SOFT, 0.75F, true);
        for (int b = 0; b < 2; b++) {
            int x = 310 + b * 53;
            part(g, in(mx, my, x, 163, 48, 14) ? 52 : 0, 356, x, 163, 48, 14);
            fit(g, text(b == 0 ? "take" : "store"), x + 24, 166, 44, GOLD, 0.9F, true);
        }
        fit(g, text("inventory"), 146, 186, 100, INK, 0.9F, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // los titulos ya van pintados en renderBg
    }

    private ShipPart partAt(int mx, int my) {
        if (!in(mx, my, 12, LIST_Y, 111, ROWS * ROW)) return null;
        int i = (my - LIST_Y) / ROW + scroll;
        return i < TABS[tab].length ? TABS[tab][i] : null;
    }

    private void tooltips(GuiGraphics g, int mouseX, int mouseY) {
        int mx = mouseX - leftPos, my = mouseY - topPos;
        if (in(mx, my, 178, 163, 80, 16)) {
            g.renderComponentTooltip(font, List.of(text("hint_all").copy().withStyle(ChatFormatting.GOLD)), mouseX, mouseY);
            return;
        }
        int i = 0;
        Map<Character, Integer> needs = ShipRecipes.materials(selected);
        for (var need : needs.entrySet()) {
            int x = 218 - needs.size() * 25 + i++ * 50;
            ItemStack[] options = ShipRecipes.ingredient(need.getKey()).getItems();
            if (options.length > 0 && in(mx, my, x, 131, 46, 18)) {
                g.renderTooltip(font, options[(int) (System.currentTimeMillis() / 1200 % options.length)], mouseX, mouseY);
            }
        }
    }

    // ---------- raton ----------

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void press(int button) {
        click();
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX / zoom, y = mouseY / zoom;
        int mx = (int) x - leftPos, my = (int) y - topPos;
        for (int i = 0; i < 3; i++) {
            if (in(mx, my, 10 + i * 39, 37, 37, 23)) {
                tab = i;
                scroll = 0;
                selected = TABS[i][0];
                click();
                return true;
            }
        }
        ShipPart over = partAt(mx, my);
        if (over != null) {
            selected = over;
            click();
            return true;
        }
        if (in(mx, my, 178, 163, 80, 16)) {
            if (canCraft()) press(selected.ordinal() + (hasShiftDown() ? ShipWorkshopMenu.ALL : 0));
            return true;
        }
        if (in(mx, my, 310, 163, 48, 14)) {
            press(ShipWorkshopMenu.TAKE);
            return true;
        }
        if (in(mx, my, 363, 163, 48, 14)) {
            press(ShipWorkshopMenu.STORE);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return super.mouseReleased(mouseX / zoom, mouseY / zoom, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return super.mouseDragged(mouseX / zoom, mouseY / zoom, button, dragX / zoom, dragY / zoom);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int max = Math.max(0, TABS[tab].length - ROWS);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(delta)));
        return true;
    }
}
