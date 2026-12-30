package com.mimod.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;

/** Particula brillante animada; el tipo decide tamano, duracion y giro. */
public class VfxParticle extends TextureSheetParticle {
    public enum Kind { SLASH, WAVE, RING, SPARK }

    private final SpriteSet sprites;
    private final Kind kind;
    private final float startSize;

    protected VfxParticle(ClientLevel level, double x, double y, double z,
                          double dx, double dy, double dz, SpriteSet sprites, Kind kind) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.kind = kind;
        this.hasPhysics = false;
        this.gravity = 0;
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        switch (kind) {
            case SLASH -> {
                lifetime = 7;
                quadSize = 1.5F;
                roll = random.nextFloat() * 6.283F;
            }
            case WAVE -> {
                lifetime = 6;
                quadSize = 2.4F;
            }
            case RING -> {
                lifetime = 7;
                quadSize = 1.2F;
            }
            case SPARK -> {
                lifetime = 8 + random.nextInt(8);
                quadSize = 0.10F + random.nextFloat() * 0.14F;
                xd = dx;
                yd = dy;
                zd = dz;
                gravity = 0.2F;
            }
        }
        oRoll = roll;
        startSize = quadSize;
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!removed) {
            setSpriteFromAge(sprites);
            if (kind == Kind.RING) quadSize = startSize * (1.0F + age * 0.12F);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0; // siempre iluminada
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites, Kind kind) {
        return (type, level, x, y, z, dx, dy, dz) -> new VfxParticle(level, x, y, z, dx, dy, dz, sprites, kind);
    }
}
