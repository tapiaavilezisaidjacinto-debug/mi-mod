package com.mimod.client;

import com.mimod.flag.FlagData;
import com.mimod.flag.FlagNetwork;
import com.mimod.flag.FlagTableMenu;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * La estacion de banderas. El fondo es el dibujo de la pantalla tal cual; aqui solo se pinta encima
 * lo que cambia. Todas las coordenadas son pixeles de ese dibujo.
 */
public class FlagTableScreen extends AbstractContainerScreen<FlagTableMenu> {
    private static final ResourceLocation BACK = new ResourceLocation("mi_mod", "textures/gui/flag_table.png");
    // tamano en la ventana, esquina del recorte dentro del dibujo y pixeles del dibujo por punto
    private static final int W = 498, H = 332, CX = 145, CY = 33, TW = 1052, TH = 702;
    private static final float K = TW / (float) W;
    private static final int TEXT = 0xFFF0E6CC, GREEN = 0xFF8BE06A, RED = 0xFFFF7A66, DIM = 0xFF9A8A70;
    // donde va cada material dentro de las cajas del dibujo (centro x, y)
    private static final int[][] BOXES = {{483, 218}, {553, 264}, {612, 264}, {483, 309}, {553, 309}};

    // lo elegido se recuerda al volver a abrir la mesa
    private static String link = "";
    private static BufferedImage source;
    private static boolean hd = true, transparent = true, vivid = true, trim = true, big;
    private static int shape = 1, material, pole, wave = 50;

    private String status = "hint";
    private long statusSince;
    private boolean loading, typing, sliding;
    private byte[] baked;
    private ResourceLocation preview;
    private int previewW, previewH;
    private float zoom = 1;

    public FlagTableScreen(FlagTableMenu menu, Inventory inventory, Component title) {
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
        if (source != null) bake();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.mi_mod.flag." + key, args);
    }

    // ---------- imagen ----------

    private void status(String value) {
        status = value;
        statusSince = System.currentTimeMillis();
    }

    private void load(String from) {
        if (loading) return;
        loading = true;
        status("loading");
        link = from;
        CompletableFuture.supplyAsync(() -> {
            try {
                return (Object) FlagImages.load(from);
            } catch (FlagImages.Problem e) {
                return e.getMessage();
            } catch (Exception e) {
                return "blocked";
            } catch (OutOfMemoryError e) {
                return "big";
            }
        }).thenAccept(result -> minecraft.execute(() -> {
            loading = false;
            if (result instanceof BufferedImage image) {
                source = image;
                bake();
            } else {
                status((String) result);
            }
        }));
    }

    private void bake() {
        try {
            baked = FlagImages.bake(source, hd, shape, 0, transparent, vivid, trim);
            preview = FlagImages.previewTexture(baked);
            previewW = int32(baked, 16);
            previewH = int32(baked, 20);
            status(preview == null ? "format" : "ready");
        } catch (Exception e) {
            baked = null;
            preview = null;
            status("format");
        }
    }

    private static int int32(byte[] b, int at) {
        return (b[at] & 255) << 24 | (b[at + 1] & 255) << 16 | (b[at + 2] & 255) << 8 | b[at + 3] & 255;
    }

    /** Arrastrar un archivo de la computadora sobre la ventana. */
    @Override
    public void onFilesDrop(List<Path> files) {
        if (!files.isEmpty()) load(files.get(0).toString());
    }

    private boolean canMake() {
        return baked != null && preview != null && menu.slots.get(0).getItem().isEmpty()
                && (minecraft.player.getAbilities().instabuild
                || FlagTableMenu.enough(minecraft.player.getInventory(), trim));
    }

    // ---------- dibujo ----------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = (int) (mouseX / zoom), y = (int) (mouseY / zoom);
        g.pose().pushPose();
        g.pose().scale(zoom, zoom, 1);
        super.render(g, x, y, partialTick);
        hints(g, x, y);
        renderTooltip(g, x, y);
        g.pose().popPose();
    }

    /** De puntos de la ventana a pixeles del dibujo. */
    private int imageX(double x) {
        return (int) ((x - leftPos) * K) + CX;
    }

    private int imageY(double y) {
        return (int) ((y - topPos) * K) + CY;
    }

    private static boolean in(int x, int y, int x0, int y0, int x1, int y1) {
        return x >= x0 && x < x1 && y >= y0 && y < y1;
    }

    private void label(GuiGraphics g, Component text, float x, float y, float size, int color, boolean center) {
        g.pose().pushPose();
        g.pose().translate(x - (center ? font.width(text) * size / 2 : 0), y - 4 * size, 0);
        g.pose().scale(size, size, 1);
        g.drawString(font, text, 0, 0, color, true);
        g.pose().popPose();
    }

    private static void frame(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y0 + 2, color);
        g.fill(x0, y1 - 2, x1, y1, color);
        g.fill(x0, y0, x0 + 2, y1, color);
        g.fill(x1 - 2, y0, x1, y1, color);
    }

    /** Resalta la opcion elegida. */
    private void chosen(GuiGraphics g, boolean on, int x0, int y0, int x1, int y1) {
        if (!on) return;
        g.fill(x0, y0, x1, y1, 0x40FFC850);
        frame(g, x0, y0, x1, y1, 0xFFF2C25A);
    }

    private void item(GuiGraphics g, ItemStack stack, int cx, int cy, float size) {
        g.pose().pushPose();
        g.pose().translate(cx - size / 2, cy - size / 2, 0);
        g.pose().scale(size / 16, size / 16, 1);
        g.renderFakeItem(stack, 0, 0);
        g.pose().popPose();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int mx = imageX(mouseX), my = imageY(mouseY);
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        g.pose().scale(1 / K, 1 / K, 1);
        g.pose().translate(-CX, -CY, 0);        // desde aqui, pixeles del dibujo
        RenderSystem.enableBlend();
        g.blit(BACK, CX, CY, TW, TH, 0, 0, TW, TH, TW, TH);

        // enlace
        String shown = link.isEmpty() && !typing ? "https://..." : link;
        int from = 0;
        while (from < shown.length() && font.width(shown.substring(from)) * 1.45F > 182) from++;
        String tail = shown.substring(from) + (typing && System.currentTimeMillis() / 400 % 2 == 0 ? "_" : "");
        label(g, Component.literal(tail), 197, 230, 1.45F, link.isEmpty() ? DIM : TEXT, false);

        // estado de la imagen
        boolean ready = status.equals("ready"), neutral = status.equals("hint") || loading;
        label(g, text(loading ? "state.loading" : ready ? "state.ready" : neutral ? "state.waiting" : "state.error"),
                350, 293, 1.3F, ready ? GREEN : neutral ? DIM : RED, true);
        if (in(mx, my, 188, 252, 268, 281)) g.fill(190, 254, 266, 279, 0x30FFE0A0);
        if (in(mx, my, 306, 251, 394, 282)) g.fill(308, 253, 392, 280, 0x30FFFFFF);

        // ajustes
        chosen(g, shape != 3 && !hd, 258, 362, 387, 376);
        chosen(g, shape != 3 && hd, 258, 376, 387, 390);
        chosen(g, shape == 3, 258, 390, 387, 405);
        chosen(g, shape == 0, 193, 415, 278, 443);
        chosen(g, shape == 1, 284, 415, 336, 443);
        chosen(g, shape == 2, 342, 415, 388, 443);
        label(g, text(transparent ? "alpha.on" : "alpha.off"), 333, 460, 1.1F, TEXT, true);
        chosen(g, vivid, 277, 475, 323, 494);
        chosen(g, !vivid, 329, 475, 388, 494);
        chosen(g, material == 0, 247, 501, 280, 519);
        chosen(g, material == 1, 284, 501, 309, 519);
        chosen(g, material == 2, 314, 501, 387, 519);

        // materiales
        Inventory mine = minecraft.player.getInventory();
        for (int i = 0; i < 5; i++) {
            ItemStack[] choices = FlagTableMenu.ingredient(i).getItems();
            if (choices.length == 0) continue;
            int cx = BOXES[i][0], cy = BOXES[i][1];
            item(g, choices[(int) (System.currentTimeMillis() / 1200 % choices.length)], cx, cy - 2, 30);
            int have = FlagTableMenu.count(mine, i), need = i == 4 && !trim ? 0 : FlagTableMenu.NEEDED[i];
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);      // la cuenta va por encima del objeto
            label(g, Component.literal(Math.min(have, 99) + "/" + need), cx + 2, cy + 13, 1.1F,
                    have >= need || minecraft.player.getAbilities().instabuild ? GREEN : RED, true);
            if (i == 4 && !trim) g.fill(cx - 15, cy - 15, cx + 15, cy + 15, 0x90201008);
            g.pose().popPose();
        }

        // capas
        int[] rows = {388, 419, 449, 480};
        for (int row : rows) {
            label(g, text(preview != null ? "layer.ready" : loading ? "layer.working" : "layer.waiting"),
                    622, row, 1.3F, preview != null ? GREEN : DIM, true);
        }
        label(g, text(trim ? "layer.ready" : "layer.optional"), 618, 511, 1.2F, trim ? GREEN : DIM, true);
        if (in(mx, my, 441, 497, 645, 524)) g.fill(443, 499, 643, 522, 0x28FFE0A0);

        preview(g, partialTick);

        // ondeo
        int knob = 704 + wave * 125 / 100;
        g.fill(697, 416, 836, 425, 0xFF1E1006);
        g.fill(699, 418, knob, 423, 0xFFC09048);
        g.fill(knob - 6, 412, knob + 6, 429, 0xFF2A170A);
        g.fill(knob - 4, 414, knob + 4, 427, 0xFFE2B25C);
        // asta: tres posiciones
        int stop = 873 + pole * 39;
        g.fill(866, 416, 958, 425, 0xFF1E1006);
        g.fill(stop, 418, 956, 423, 0xFFE2AE48);
        g.fill(stop - 6, 412, stop + 6, 429, 0xFF2A170A);
        g.fill(stop - 4, 414, stop + 4, 427, 0xFFB8BCC0);
        chosen(g, pole == 0, 861, 436, 926, 451);
        chosen(g, pole == 1, 861, 451, 926, 466);
        chosen(g, pole == 2, 861, 466, 926, 481);
        chosen(g, !big, 692, 451, 832, 466);
        chosen(g, big, 692, 466, 832, 481);

        // confeccionar
        if (!canMake()) g.fill(758, 493, 895, 528, 0x90181008);
        else if (in(mx, my, 756, 491, 897, 530)) g.fill(758, 493, 895, 528, 0x30FFE0A0);

        finished(g, partialTick);
        g.pose().popPose();
    }

    /** Una bandera ondeando dibujada a tiras verticales. */
    private void waving(GuiGraphics g, ResourceLocation texture, int tw, int th, float x, float y, float scale,
                        float strength, float partialTick) {
        float time = (minecraft.level.getGameTime() % 24000) + partialTick;
        for (int i = 0; i < tw; i++) {
            float u = i / (float) tw;
            float phase = u * 9.0F - time * 0.28F;
            float offset = (float) Math.sin(phase) * u * strength * 6.0F * Math.min(1, scale);
            float shade = 1.0F - 0.25F * Math.min(1.4F, strength) * u * Math.max(0, (float) Math.cos(phase));
            g.pose().pushPose();
            g.pose().translate(x + i * scale, y + offset, 0);
            g.pose().scale(scale, scale, 1);
            g.setColor(shade, shade, shade, 1);
            g.blit(texture, 0, 0, 1, th, i, 0, 1, th, tw, th);
            g.pose().popPose();
        }
        g.setColor(1, 1, 1, 1);
    }

    private static void pole(GuiGraphics g, int x, int y0, int y1, int thick, int kind) {
        int[] dark = {0xFF5A3616, 0xFF40444A, 0xFF9A6C14}, light = {0xFF9A6630, 0xFF8A9096, 0xFFF2C850};
        g.fill(x, y0, x + thick, y1, dark[kind]);
        g.fill(x + 1, y0, x + thick / 2 + 1, y1, light[kind]);
        g.fill(x - 2, y0 - thick, x + thick + 2, y0 + 2, 0xFFE8BC48);
    }

    private void preview(GuiGraphics g, float partialTick) {
        pole(g, 721, 218, 378, 8, pole);
        if (preview == null) {
            label(g, text("no_image"), 836, 285, 1.6F, 0xFF27506E, true);
            return;
        }
        float scale = Math.min((big ? 212.0F : 176.0F) / previewW, (big ? 128.0F : 104.0F) / previewH);
        waving(g, preview, previewW, previewH, 729, 226, scale, FlagData.strength(wave, material), partialTick);
    }

    /** El marco dorado: la bandera ya confeccionada. */
    private void finished(GuiGraphics g, float partialTick) {
        ItemStack out = menu.slots.get(0).getItem();
        if (out.isEmpty() || out.getTag() == null) return;
        byte[] png = out.getTag().getByteArray("img");
        ResourceLocation texture = FlagData.valid(png) ? FlagImages.shipTexture(png) : null;
        if (texture == null) return;
        int tw = int32(png, 16), th = int32(png, 20);
        pole(g, 1051, 264, 320, 4, Math.max(0, Math.min(2, out.getTag().getInt("pole"))));
        waving(g, texture, tw, th, 1055, 268, Math.min(58.0F / tw, 40.0F / th), 0.6F, partialTick);
    }

    /** Carteles al pasar el raton. */
    private void hints(GuiGraphics g, int x, int y) {
        int mx = imageX(x), my = imageY(y);
        if (!menu.getCarried().isEmpty()) return;
        boolean error = !loading && !status.equals("ready") && !status.equals("hint");
        if (in(mx, my, 188, 218, 398, 300) || error && System.currentTimeMillis() - statusSince < 6000) {
            List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
            if (error) lines.addAll(font.split(text("status." + status), 190));
            lines.addAll(font.split(text("status.hint"), 190));
            lines.addAll(font.split(text("drop"), 190));
            g.renderTooltip(font, lines, x, y);
            return;
        }
        for (int i = 0; i < 5; i++) {
            if (!in(mx, my, BOXES[i][0] - 20, BOXES[i][1] - 20, BOXES[i][0] + 20, BOXES[i][1] + 20)) continue;
            ItemStack[] choices = FlagTableMenu.ingredient(i).getItems();
            if (choices.length == 0) return;
            g.renderTooltip(font, text("material." + i, FlagTableMenu.NEEDED[i]), x, y);
            return;
        }
        ItemStack out = menu.slots.get(0).getItem();
        if (!out.isEmpty() && in(mx, my, 1034, 240, 1130, 336)) g.renderTooltip(font, out, x, y);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // los titulos ya van en el dibujo
    }

    // ---------- raton y teclado ----------

    private void click() {
        minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 1.0F);
    }

    private void slide(int x) {
        wave = Math.max(0, Math.min(100, Math.round((x - 704) * 100 / 125.0F)));
    }

    private void changed() {
        click();
        if (source != null) bake();
    }

    private void pickPole(int value) {
        pole = Math.max(0, Math.min(2, value));
        click();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX / zoom, y = mouseY / zoom;
        int mx = imageX(x), my = imageY(y);
        typing = in(mx, my, 190, 218, 392, 242);
        if (typing) return true;
        if (in(mx, my, 1034, 240, 1130, 336)) {      // sacar la bandera del marco
            slotClicked(menu.slots.get(0), 0, button, hasShiftDown() ? ClickType.QUICK_MOVE : ClickType.PICKUP);
            return true;
        }
        if (button == 0) {
            if (in(mx, my, 188, 252, 268, 281)) {          // pegar y cargar de una vez
                click();
                load(minecraft.keyboardHandler.getClipboard().trim());
                return true;
            }
            if (in(mx, my, 306, 251, 394, 282)) {
                click();
                load(link);
                return true;
            }
            if (in(mx, my, 258, 362, 387, 405)) {
                if (my >= 390) shape = 3;
                else {
                    hd = my >= 376;
                    if (shape == 3) shape = 1;
                }
                changed();
                return true;
            }
            if (in(mx, my, 193, 415, 388, 443)) {
                shape = mx < 281 ? 0 : mx < 339 ? 1 : 2;
                changed();
                return true;
            }
            if (in(mx, my, 278, 451, 388, 469)) {
                transparent = !transparent;
                changed();
                return true;
            }
            if (in(mx, my, 277, 475, 388, 494)) {
                vivid = mx < 326;
                changed();
                return true;
            }
            if (in(mx, my, 247, 501, 387, 519)) {
                material = mx < 282 ? 0 : mx < 312 ? 1 : 2;
                changed();
                return true;
            }
            if (in(mx, my, 441, 497, 645, 524)) {
                trim = !trim;
                changed();
                return true;
            }
            if (in(mx, my, 694, 408, 840, 432)) {
                sliding = true;
                slide(mx);
                return true;
            }
            if (in(mx, my, 862, 408, 962, 432)) {
                pickPole((mx - 854) / 39);
                return true;
            }
            if (in(mx, my, 861, 436, 926, 481)) {
                pickPole((my - 436) / 15);
                return true;
            }
            if (in(mx, my, 692, 451, 832, 481)) {
                big = my >= 466;
                click();
                return true;
            }
            if (in(mx, my, 756, 491, 897, 530)) {
                if (canMake()) {
                    click();
                    FlagNetwork.CHANNEL.sendToServer(new FlagNetwork.Make(baked, previewW / (float) previewH,
                            wave, material, pole, big, trim));
                }
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        sliding = false;
        return super.mouseReleased(mouseX / zoom, mouseY / zoom, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (sliding) {
            slide(imageX(mouseX / zoom));
            return true;
        }
        return super.mouseDragged(mouseX / zoom, mouseY / zoom, button, dx / zoom, dy / zoom);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (!typing) return super.charTyped(c, modifiers);
        if (c >= ' ' && link.length() < 2048) link += c;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (isPaste(key)) {                     // Ctrl+V en cualquier momento
            load(minecraft.keyboardHandler.getClipboard().trim());
            return true;
        }
        // escribiendo el enlace, la E no debe cerrar la ventana
        if (typing && key != 256) {
            if (key == 257 || key == 335) load(link);
            else if (key == 259 && !link.isEmpty()) link = hasControlDown() ? "" : link.substring(0, link.length() - 1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
