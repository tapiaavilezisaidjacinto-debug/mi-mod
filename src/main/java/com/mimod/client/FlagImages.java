package com.mimod.client;

import com.mimod.flag.FlagData;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/** Trae la imagen que pegas, la deja con forma de bandera y la convierte en textura. */
final class FlagImages {
    private FlagImages() {}

    private static final int MAX_DOWNLOAD = 10 * 1024 * 1024;

    /** Fallo con una clave de texto que se le puede ensenar al jugador. */
    static final class Problem extends IOException {
        Problem(String key) {
            super(key);
        }
    }

    // ---------- traer la imagen (va en otro hilo) ----------

    static BufferedImage load(String text) throws IOException {
        String from = text.trim();
        if (from.isEmpty()) throw new Problem("empty");
        if (from.startsWith("data:image/")) {
            int comma = from.indexOf(',');
            if (comma < 0 || !from.substring(0, comma).endsWith(";base64")) throw new Problem("format");
            try {
                return decode(Base64.getMimeDecoder().decode(from.substring(comma + 1)));
            } catch (IllegalArgumentException e) {
                throw new Problem("format");
            }
        }
        // los enlaces de Google Imagenes llevan dentro el enlace de verdad
        int inner = from.indexOf("imgurl=");
        if (inner >= 0 && from.contains("google.")) {
            int end = from.indexOf('&', inner);
            from = URLDecoder.decode(from.substring(inner + 7, end < 0 ? from.length() : end), StandardCharsets.UTF_8);
        }
        if (from.startsWith("http://") || from.startsWith("https://")) {
            HttpURLConnection connection = (HttpURLConnection) new URL(from).openConnection();
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Minecraft mi_mod)");
            connection.setRequestProperty("Accept", "image/png,image/jpeg,image/gif,image/bmp");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            try {
                if (connection.getResponseCode() != 200) throw new Problem("blocked");
                try (InputStream in = connection.getInputStream()) {
                    return decode(read(in));
                }
            } finally {
                connection.disconnect();
            }
        }
        // una imagen guardada en la computadora
        File file = new File(from.replace("\"", ""));
        if (!file.isFile()) throw new Problem("link");
        try (InputStream in = new FileInputStream(file)) {
            return decode(read(in));
        }
    }

    private static byte[] read(InputStream in) throws IOException {
        byte[] data = in.readNBytes(MAX_DOWNLOAD + 1);
        if (data.length > MAX_DOWNLOAD) throw new Problem("big");
        return data;
    }

    private static BufferedImage decode(byte[] data) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            var readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new Problem("format");
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if ((long) w * h > 40_000_000L) throw new Problem("big");
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    // ---------- darle forma de bandera ----------

    /** Forma: 0 estandarte, 1 ancha, 2 gallardete, 3 la de la imagen. */
    static float aspect(BufferedImage source, int shape) {
        return switch (shape) {
            case 0 -> 0.5F;
            case 1 -> 1.5F;
            case 2 -> 1.0F;
            default -> Math.max(0.4F, Math.min(2.5F, source.getWidth() / (float) source.getHeight()));
        };
    }

    /** Devuelve el PNG que se guardara: lo bastante pequeno para viajar al servidor. */
    static byte[] bake(BufferedImage source, boolean hd, int shape, int fit, boolean transparent, boolean vivid,
                       boolean trim) throws IOException {
        float aspect = aspect(source, shape);
        int longest = hd ? 128 : 64, bits = vivid ? 5 : 8;
        while (true) {
            int w = aspect >= 1 ? longest : Math.max(8, Math.round(longest * aspect));
            int h = aspect >= 1 ? Math.max(8, Math.round(longest / aspect)) : longest;
            BufferedImage out = shrink(source, w, h, fit);
            finish(out, shape, transparent, vivid, trim, bits);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(out, "png", bytes);
            if (bytes.size() <= FlagData.MAX_BYTES) return bytes.toByteArray();
            if (bits > 4) bits = 4;                     // menos tonos ocupan menos
            else if (longest > 24) longest = longest * 85 / 100;
            else throw new Problem("big");
        }
    }

    private static BufferedImage shrink(BufferedImage source, int w, int h, int fit) {
        int sw = source.getWidth(), sh = source.getHeight();
        double sx = w / (double) sw, sy = h / (double) sh;
        if (fit == 0) sx = sy = Math.max(sx, sy);           // recortar
        else if (fit == 1) sx = sy = Math.min(sx, sy);      // entera
        int dw = Math.max(1, (int) Math.round(sw * sx)), dh = Math.max(1, (int) Math.round(sh * sy));
        // reducir por mitades se ve mucho mejor que de golpe
        BufferedImage step = source;
        while (step.getWidth() > dw * 2 && step.getHeight() > dh * 2) {
            step = scaled(step, step.getWidth() / 2, step.getHeight() / 2, 0, 0, step.getWidth() / 2, step.getHeight() / 2);
        }
        return scaled(step, w, h, (w - dw) / 2, (h - dh) / 2, dw, dh);
    }

    private static BufferedImage scaled(BufferedImage source, int w, int h, int x, int y, int dw, int dh) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(source, x, y, dw, dh, null);
        g.dispose();
        return out;
    }

    private static void finish(BufferedImage image, int shape, boolean transparent, boolean vivid, boolean trim, int bits) {
        int w = image.getWidth(), h = image.getHeight();
        double border = Math.max(1.5, Math.max(w, h) / 28.0);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = image.getRGB(x, y);
                int a = p >>> 24, r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
                if (!transparent && a < 255) {          // sin transparencia: tela blanca debajo
                    r = (r * a + 235 * (255 - a)) / 255;
                    g = (g * a + 231 * (255 - a)) / 255;
                    b = (b * a + 220 * (255 - a)) / 255;
                    a = 255;
                }
                a = a < 128 ? 0 : 255;
                if (vivid) {
                    float[] hsb = Color.RGBtoHSB(r, g, b, null);
                    int rgb = Color.HSBtoRGB(hsb[0], Math.min(1, hsb[1] * 1.25F), Math.min(1, hsb[2] * 1.04F));
                    r = rgb >> 16 & 255;
                    g = rgb >> 8 & 255;
                    b = rgb & 255;
                }
                // distancia al borde de la bandera
                double edge = Math.min(Math.min(x, w - 1 - x), Math.min(y, h - 1 - y));
                if (shape == 2) {       // gallardete: un triangulo que sale del asta
                    double slope = (h / 2.0) / w, length = Math.hypot(1, slope);
                    double top = (y + 0.5 - slope * (x + 0.5)) / length;
                    double bottom = (h - y - 0.5 - slope * (x + 0.5)) / length;
                    if (top < 0 || bottom < 0) a = 0;
                    edge = Math.min(Math.min(top, bottom), x);
                }
                if (trim && a > 0 && edge < border) {
                    boolean thread = edge >= border - 1;
                    boolean light = (x + y) % 3 == 0;
                    r = thread ? 128 : light ? 250 : 216;
                    g = thread ? 22 : light ? 216 : 166;
                    b = thread ? 34 : light ? 110 : 48;
                }
                if (a == 0) r = g = b = 0;
                else if (bits < 8) {
                    int mask = 255 << (8 - bits) & 255, half = 1 << (7 - bits);
                    r = Math.min(255, (r & mask) + half);
                    g = Math.min(255, (g & mask) + half);
                    b = Math.min(255, (b & mask) + half);
                }
                image.setRGB(x, y, a << 24 | r << 16 | g << 8 | b);
            }
        }
    }

    // ---------- texturas ----------

    private static final Map<String, ResourceLocation> SHIPS = new HashMap<>();

    private static ResourceLocation register(ResourceLocation at, byte[] png) {
        if (!FlagData.valid(png)) return null;
        try {
            NativeImage image = NativeImage.read(new ByteArrayInputStream(png));
            Minecraft.getInstance().getTextureManager().register(at, new DynamicTexture(image));
            return at;
        } catch (IOException e) {
            return null;
        }
    }

    /** La textura de una bandera puesta en un barco (la misma imagen se reutiliza). */
    static ResourceLocation shipTexture(byte[] png) {
        String name;
        try {
            name = String.format("%040x", new java.math.BigInteger(1, MessageDigest.getInstance("SHA-1").digest(png)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        return SHIPS.computeIfAbsent(name, n -> register(new ResourceLocation("mi_mod", "flags/" + n), png));
    }

    /** La de la mesa: siempre el mismo sitio, la anterior se libera sola. */
    static ResourceLocation previewTexture(byte[] png) {
        return register(new ResourceLocation("mi_mod", "flag_preview"), png);
    }
}
