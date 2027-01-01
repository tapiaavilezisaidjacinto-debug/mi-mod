package com.mimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lee las mallas propias (x y z u v nx ny nz por vertice) y las dibuja. */
final class Meshes {
    private Meshes() {}

    static final ResourceLocation PROPS = new ResourceLocation("mi_mod", "textures/entity/ship_props.png");
    static final ResourceLocation LAMPS = new ResourceLocation("mi_mod", "textures/entity/lamps.png");
    static final ResourceLocation LAMPS_OFF = new ResourceLocation("mi_mod", "textures/entity/lamps_off.png");
    private static final Map<String, float[]> CACHE = new HashMap<>();

    /** Todos los vertices seguidos, 8 numeros cada uno. */
    private static float[] get(String name) {
        float[] data = CACHE.get(name);
        if (data != null) return data;
        List<String> lines = new ArrayList<>();
        ResourceLocation file = new ResourceLocation("mi_mod", "ship/" + name + ".txt");
        try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            String line;
            while ((line = reader.readLine()) != null) lines.add(line.trim());
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el modelo: " + name, e);
        }
        data = new float[lines.size() * 8];
        int i = 0;
        for (String line : lines) {
            for (String part : line.split(" ")) data[i++] = Float.parseFloat(part);
        }
        CACHE.put(name, data);
        return data;
    }

    static void draw(VertexConsumer out, PoseStack pose, String name, int light) {
        draw(out, pose, get(name), light);
    }

    /** La via rapida de Minecraft: un solo envio por vertice y sin crear objetos. */
    private static void draw(VertexConsumer out, PoseStack pose, float[] d, int light) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float a = m.m00(), b = m.m10(), c = m.m20(), tx = m.m30();
        float e = m.m01(), f = m.m11(), g = m.m21(), ty = m.m31();
        float h = m.m02(), i = m.m12(), j = m.m22(), tz = m.m32();
        float k = n.m00(), l = n.m10(), o = n.m20();
        float p = n.m01(), q = n.m11(), r = n.m21();
        float s = n.m02(), t = n.m12(), u = n.m22();
        for (int at = 0; at + 8 <= d.length; at += 8) {
            float x = d[at], y = d[at + 1], z = d[at + 2], nx = d[at + 5], ny = d[at + 6], nz = d[at + 7];
            out.vertex(a * x + b * y + c * z + tx, e * x + f * y + g * z + ty, h * x + i * y + j * z + tz,
                    1.0F, 1.0F, 1.0F, 1.0F, d[at + 3], d[at + 4], OverlayTexture.NO_OVERLAY, light,
                    k * nx + l * ny + o * nz, p * nx + q * ny + r * nz, s * nx + t * ny + u * nz);
        }
    }

    static void vertex(VertexConsumer out, Matrix4f matrix, Matrix3f normal, float x, float y, float z,
                       float u, float v, float nx, float ny, float nz, int light) {
        out.vertex(matrix, x, y, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, nx, ny, nz).endVertex();
    }
}
