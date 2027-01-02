package com.mimod.flag;

import net.minecraft.nbt.CompoundTag;

/** Lo que guarda una bandera propia: la imagen ya preparada (PNG) y como ondea. */
public final class FlagData {
    private FlagData() {}

    public static final int MAX_BYTES = 24000, MAX_SIDE = 192;

    private static int int32(byte[] b, int at) {
        return (b[at] & 255) << 24 | (b[at + 1] & 255) << 16 | (b[at + 2] & 255) << 8 | b[at + 3] & 255;
    }

    /** Solo se admiten PNG pequenos: nadie puede meter en el mundo una imagen enorme. */
    public static boolean valid(byte[] png) {
        if (png == null || png.length < 33 || png.length > MAX_BYTES) return false;
        if (int32(png, 0) != 0x89504E47 || int32(png, 4) != 0x0D0A1A0A) return false;
        int w = int32(png, 16), h = int32(png, 20);
        return w >= 4 && h >= 4 && w <= MAX_SIDE && h <= MAX_SIDE;
    }

    public static CompoundTag create(byte[] png, float aspect, int wave, int material, int pole, boolean big, boolean trim) {
        CompoundTag tag = new CompoundTag();
        tag.putByteArray("img", png);
        tag.putFloat("aspect", Math.max(0.4F, Math.min(2.5F, Float.isFinite(aspect) ? aspect : 1.5F)));
        tag.putInt("wave", Math.max(0, Math.min(100, wave)));
        tag.putInt("mat", Math.max(0, Math.min(2, material)));
        tag.putInt("pole", Math.max(0, Math.min(2, pole)));
        tag.putBoolean("big", big);
        tag.putBoolean("trim", trim);
        return tag;
    }

    /** Cuanto la mueve el viento: la seda vuela mas, la lona pesa. */
    public static float strength(int wave, int material) {
        float cloth = material == 1 ? 1.3F : material == 2 ? 0.65F : 1.0F;
        return (0.25F + wave / 100.0F * 1.6F) * cloth;
    }
}
