package com.mimod.client;

import com.mimod.flag.FlagData;
import com.mimod.flag.FlagNetwork;
import com.mimod.flag.FlagTableMenu;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** La estacion de banderas: pegas un enlace, ves la bandera ondear y la confeccionas. */
public class FlagTableScreen extends AbstractContainerScreen<FlagTableMenu> {
    private static final ResourceLocation BACK = new ResourceLocation("mi_mod", "textures/gui/flag_table.png");
    private static final int W = 420, H = 272;
    private static final int INK = 0xFF3A2410, SOFT = 0xFF7A5A34, GOLD = 0xFFFFE6B0;

    // lo elegido se recuerda al volver a abrir la mesa
    private static String link = "";
    private static BufferedImage source;
    private static boolean hd = true, transparent = true, vivid, trim = true, big;
    private static int shape = 1, fit, material, pole, wave = 50;

    private String status = "hint";
    private boolean loading;
    private byte[] baked;
    private ResourceLocation preview;
    private int previewW, previewH;
    private EditBox url;
    private boolean sliding;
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
        url = new EditBox(font, leftPos + 12, topPos + 46, 102, 14, text("url"));
        url.setMaxLength(2048);
        url.setValue(link.startsWith("data:") ? "" : link);
        url.setResponder(value -> link = value);
        addRenderableWidget(url);
        if (source != null) bake();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.mi_mod.flag." + key, args);
    }

    // ---------- imagen ----------

    private void load(String from) {
        if (loading) return;
        loading = true;
        status = "loading";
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
                status = (String) result;
            }
        }));
    }

    private void bake() {
        try {
            baked = FlagImages.bake(source, hd, shape, fit, transparent, vivid, trim);
            preview = FlagImages.previewTexture(baked);
            previewW = int32(baked, 16);
            previewH = int32(baked, 20);
            status = preview == null ? "format" : "ready";
        } catch (Exception e) {
            baked = null;
            preview = null;
            status = "format";
        }
    }

    private static int int32(byte[] b, int at) {
        return (b[at] & 255) << 24 | (b[at + 1] & 255) << 16 | (b[at + 2] & 255) << 8 | b[at + 3] & 255;
    }

    /** Arrastrar un archivo de la computadora sobre la ventana. */
    @Override
    public void onFilesDrop(List<Path> files) {
        if (!files.isEmpty()) {
            url.setValue(files.get(0).toString());
            load(files.get(0).toString());
        }
    }

    private boolean canMake() {
        return baked != null && preview != null && menu.slots.get(0).getItem().isEmpty()
                && (minecraft.player.getAbilities().instabuild
                || FlagTableMenu.enough(minecraft.player.getInventory(), trim));
    }

    // ---------- dibujo ----------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = (int) (mouseX / zoom), y = (int) (mouseY / zoom);
        graphics.pose().pushPose();
        graphics.pose().scale(zoom, zoom, 1);
        super.render(graphics, x, y, partialTick);
        renderTooltip(graphics, x, y);
        graphics.pose().popPose();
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

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, int h, Component label, boolean enabled) {
        boolean over = enabled && in(mx, my, x, y, w, h);
        g.fill(leftPos + x, topPos + y, leftPos + x + w, topPos + y + h, 0xFF2A180A);
        g.fill(leftPos + x + 1, topPos + y + 1, leftPos + x + w - 1, topPos + y + h - 1,
                !enabled ? 0xFF6E645A : over ? 0xFFB07A3C : 0xFF8A5A2C);
        g.fill(leftPos + x + 1, topPos + y + 1, leftPos + x + w - 1, topPos + y + 2, 0x50FFE0A0);
        fit(g, label, x + w / 2, y + (h - 7) / 2, w - 6, enabled ? GOLD : 0xFFC8C0B4, 0.9F, true);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int mx = mouseX - leftPos, my = mouseY - topPos;
        g.blit(BACK, leftPos, topPos, W, H, 0, 0, W * 2, H * 2, 1024, 1024);
        fit(g, text("title"), 210, 8, 220, GOLD, 1.5F, true);

        // imagen y ajustes
        fit(g, text("image"), 62, 33, 104, INK, 1, true);
        button(g, mx, my, 10, 64, 51, 14, text("paste"), !loading);
        button(g, mx, my, 65, 64, 51, 14, text("fetch"), !loading);
        int color = status.equals("ready") ? 0xFF1F7A1F : status.equals("hint") || status.equals("loading") ? SOFT : 0xFFA82A1C;
        var lines = font.split(text("status." + status), 150);
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            g.pose().pushPose();
            g.pose().translate(leftPos + 11, topPos + 81 + i * 7, 0);
            g.pose().scale(0.7F, 0.7F, 1);
            g.drawString(font, lines.get(i), 0, 0, color, false);
            g.pose().popPose();
        }
        Component[] options = {
                text("quality", text(hd ? "quality.hd" : "quality.pixel")),
                text("shape", text("shape." + shape)),
                text("fit", text("fit." + fit)),
                text("alpha", text(transparent ? "yes" : "no")),
                text("color", text(vivid ? "color.vivid" : "color.real")),
                text("cloth", text("cloth." + material))};
        for (int i = 0; i < options.length; i++) button(g, mx, my, 10, 101 + i * 12, 106, 11, options[i], true);

        // materiales
        fit(g, text("materials"), 161, 33, 74, INK, 1, true);
        Inventory mine = minecraft.player.getInventory();
        for (int i = 0; i < (trim ? 5 : 4); i++) {
            ItemStack[] choices = FlagTableMenu.ingredient(i).getItems();
            if (choices.length == 0) continue;
            int y = 45 + i * 18;
            g.renderFakeItem(choices[(int) (System.currentTimeMillis() / 1200 % choices.length)], leftPos + 130, topPos + y);
            int have = FlagTableMenu.count(mine, i), need = FlagTableMenu.NEEDED[i];
            fit(g, Component.literal(Math.min(have, 999) + "/" + need), 152, y + 5, 40,
                    have >= need || minecraft.player.getAbilities().instabuild ? 0xFF1F7A1F : 0xFFA82A1C, 1, false);
        }
        button(g, mx, my, 124, 140, 74, 14, text("trim", text(trim ? "yes" : "no")), true);
        var drop = font.split(text("drop"), 100);
        for (int i = 0; i < Math.min(3, drop.size()); i++) {
            g.pose().pushPose();
            g.pose().translate(leftPos + 126, topPos + 158 + i * 7, 0);
            g.pose().scale(0.7F, 0.7F, 1);
            g.drawString(font, drop.get(i), 0, 0, SOFT, false);
            g.pose().popPose();
        }

        // vista previa
        fit(g, text("preview"), 275, 33, 130, INK, 1, true);
        preview(g, partialTick);
        fit(g, text("wind", wave), 275, 127, 130, INK, 0.9F, true);
        g.fill(leftPos + 212, topPos + 139, leftPos + 338, topPos + 143, 0xFF2A180A);
        g.fill(leftPos + 212, topPos + 140, leftPos + 212 + wave * 126 / 100, topPos + 142, 0xFFF0B840);
        g.fill(leftPos + 209 + wave * 126 / 100, topPos + 136, leftPos + 215 + wave * 126 / 100, topPos + 146, 0xFFFFE6B0);
        button(g, mx, my, 208, 148, 66, 12, text("size", text(big ? "size.big" : "size.normal")), true);
        button(g, mx, my, 276, 148, 66, 12, text("pole", text("pole." + pole)), true);
        button(g, mx, my, 225, 163, 100, 13, text("make"), canMake());

        // terminada
        fit(g, text("done"), 382, 33, 58, INK, 1, true);
        var how = font.split(text("how"), 82);
        for (int i = 0; i < how.size() && i < 8; i++) {
            g.pose().pushPose();
            g.pose().translate(leftPos + 353, topPos + 114 + i * 8, 0);
            g.pose().scale(0.7F, 0.7F, 1);
            g.drawString(font, how.get(i), 0, 0, SOFT, false);
            g.pose().popPose();
        }
    }

    /** La bandera ondeando, dibujada a tiras verticales. */
    private void preview(GuiGraphics g, float partialTick) {
        int[] poles = {0xFF8A5A2B, 0xFF6A6E72, 0xFFD8A830};
        g.fill(leftPos + 216, topPos + 50, leftPos + 219, topPos + 122, poles[pole]);
        g.fill(leftPos + 215, topPos + 47, leftPos + 220, topPos + 51, 0xFFE8BC48);
        if (preview == null) {
            fit(g, text("no_image"), 278, 80, 110, 0xFF27506E, 1, true);
            return;
        }
        float scale = Math.min((big ? 112.0F : 90.0F) / previewW, (big ? 64.0F : 50.0F) / previewH);
        float time = (minecraft.level.getGameTime() % 24000) + partialTick;
        float strength = FlagData.strength(wave, material);
        RenderSystem.enableBlend();
        for (int i = 0; i < previewW; i++) {
            float u = i / (float) previewW;
            float phase = u * 9.0F - time * 0.28F;
            float offset = (float) Math.sin(phase) * u * strength * 4.0F;
            float shade = 1.0F - 0.22F * strength * u * Math.max(0, (float) Math.cos(phase));
            g.pose().pushPose();
            g.pose().translate(leftPos + 219 + i * scale, topPos + 55 + offset, 0);
            g.pose().scale(scale, scale, 1);
            g.setColor(shade, shade, shade, 1);
            g.blit(preview, 0, 0, 1, previewH, i, 0, 1, previewH, previewW, previewH);
            g.pose().popPose();
        }
        g.setColor(1, 1, 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // los titulos ya van pintados en renderBg
    }

    // ---------- raton y teclado ----------

    @Override
    protected void containerTick() {
        url.tick();
    }

    private void click() {
        minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 1.0F);
    }

    private void slide(int mx) {
        wave = Math.max(0, Math.min(100, Math.round((mx - 212) * 100 / 126.0F)));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX / zoom, y = mouseY / zoom;
        int mx = (int) x - leftPos, my = (int) y - topPos;
        url.setFocused(url.isMouseOver(x, y));
        if (button == 0) {
            if (in(mx, my, 10, 64, 51, 14)) {          // pegar y cargar de una vez
                click();
                String clip = minecraft.keyboardHandler.getClipboard().trim();
                url.setValue(clip.startsWith("data:") ? "" : clip);
                load(clip);
                return true;
            }
            if (in(mx, my, 65, 64, 51, 14)) {
                click();
                load(url.getValue().isEmpty() ? link : url.getValue());
                return true;
            }
            if (in(mx, my, 10, 101, 106, 72) && (my - 101) % 12 < 11) {
                switch ((my - 101) / 12) {
                    case 0 -> hd = !hd;
                    case 1 -> shape = (shape + 1) % 4;
                    case 2 -> fit = (fit + 1) % 3;
                    case 3 -> transparent = !transparent;
                    case 4 -> vivid = !vivid;
                    default -> material = (material + 1) % 3;
                }
                changed();
                return true;
            }
            if (in(mx, my, 124, 140, 74, 14)) {
                trim = !trim;
                changed();
                return true;
            }
            if (in(mx, my, 208, 134, 134, 13)) {
                sliding = true;
                slide(mx);
                return true;
            }
            if (in(mx, my, 208, 148, 66, 12)) {
                big = !big;
                click();
                return true;
            }
            if (in(mx, my, 276, 148, 66, 12)) {
                pole = (pole + 1) % 3;
                click();
                return true;
            }
            if (in(mx, my, 225, 163, 100, 13)) {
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

    private void changed() {
        click();
        if (source != null) bake();
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        sliding = false;
        return super.mouseReleased(mouseX / zoom, mouseY / zoom, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (sliding) {
            slide((int) (mouseX / zoom) - leftPos);
            return true;
        }
        return super.mouseDragged(mouseX / zoom, mouseY / zoom, button, dx / zoom, dy / zoom);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // escribiendo el enlace, la E no debe cerrar la ventana
        if (url.isFocused() && key != 256) {
            if (key == 257 || key == 335) load(url.getValue());
            else url.keyPressed(key, scan, modifiers);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
