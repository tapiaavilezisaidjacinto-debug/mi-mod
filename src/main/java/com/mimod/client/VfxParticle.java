package com.mimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Efecto brillante animado. Las cintas quedan fijas en el mundo; el resto mira a la camara. */
public class VfxParticle extends TextureSheetParticle {
    public enum Kind { RIBBON, VORTEX, FLARE, FLAME, SPARK }

    private final SpriteSet sprites;
    private final Kind kind;
    private float yaw;
    private float tilt;
    private float bank;

    protected VfxParticle(ClientLevel level, double x, double y, double z,
                          double a, double b, double c, SpriteSet sprites, Kind kind) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.kind = kind;
        this.hasPhysics = false;
        this.gravity = 0;
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        switch (kind) {
            case RIBBON, VORTEX -> {
                lifetime = 9;
                yaw = (float) a;
                tilt = (float) b;
                bank = (float) c;
                quadSize = Math.abs(b) > 1.0 ? 1.6F : (b == 0 && c == 0 ? 4.0F : 3.0F);
            }
            case FLARE -> {
                lifetime = 6;
                quadSize = (float) a;
            }
            case FLAME -> {
                lifetime = 10;
                quadSize = (float) a;
            }
            case SPARK -> {
                lifetime = 8 + random.nextInt(8);
                quadSize = 0.10F + random.nextFloat() * 0.14F;
                xd = a;
                yd = b;
                zd = c;
                gravity = 0.2F;
            }
        }
        // que el juego no lo oculte cuando el centro sale de la pantalla
        setSize(quadSize * 2, quadSize * 2);
        setPos(x, y, z);
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!removed) setSpriteFromAge(sprites);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        if (kind != Kind.RIBBON && kind != Kind.VORTEX) {
            super.render(buffer, camera, partialTick);
            return;
        }
        Vec3 view = camera.getPosition();
        float px = (float) (Mth.lerp(partialTick, xo, x) - view.x());
        float py = (float) (Mth.lerp(partialTick, yo, y) - view.y());
        float pz = (float) (Mth.lerp(partialTick, zo, z) - view.z());

        float spin = (age + partialTick) * 0.3F;
        float size = quadSize * (0.85F + (age + partialTick) * 0.035F);
        Quaternionf rotation = new Quaternionf().rotationY(yaw + spin).rotateZ(bank).rotateX(tilt);
        Vector3f[] corners = {
                new Vector3f(-1, 0, 1), new Vector3f(-1, 0, -1), new Vector3f(1, 0, -1), new Vector3f(1, 0, 1)};
        float[][] uv = {{getU0(), getV0()}, {getU0(), getV1()}, {getU1(), getV1()}, {getU1(), getV0()}};
        for (Vector3f corner : corners) {
            corner.rotate(rotation).mul(size).add(px, py, pz);
        }
        // dos caras, para que se vea desde arriba y desde abajo
        for (int i = 0; i < 4; i++) vertex(buffer, corners[i], uv[i]);
        for (int i = 3; i >= 0; i--) vertex(buffer, corners[i], uv[i]);
    }

    private void vertex(VertexConsumer buffer, Vector3f p, float[] uv) {
        buffer.vertex(p.x(), p.y(), p.z()).uv(uv[0], uv[1]).color(rCol, gCol, bCol, alpha).uv2(0xF000F0).endVertex();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0; // siempre iluminado
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites, Kind kind) {
        return (type, level, x, y, z, a, b, c) -> new VfxParticle(level, x, y, z, a, b, c, sprites, kind);
    }
}
