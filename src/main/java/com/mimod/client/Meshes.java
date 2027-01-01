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
    private static final Map<String, List<float[]>> CACHE = new HashMap<>();

    private static List<float[]> get(String name) {
        return CACHE.computeIfAbsent(name, n -> {
            List<float[]> list = new ArrayList<>();
            ResourceLocation file = new ResourceLocation("mi_mod", "ship/" + n + ".txt");
            try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.trim().split(" ");
                    float[] v = new float[parts.length];
                    for (int i = 0; i < parts.length; i++) v[i] = Float.parseFloat(parts[i]);
                    list.add(v);
                }
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer el modelo: " + n, e);
            }
            return list;
        });
    }

    static void draw(VertexConsumer out, PoseStack pose, String name, int light) {
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        for (float[] v : get(name)) {
            vertex(out, matrix, normal, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], light);
        }
    }

    static void vertex(VertexConsumer out, Matrix4f matrix, Matrix3f normal, float x, float y, float z,
                       float u, float v, float nx, float ny, float nz, int light) {
        out.vertex(matrix, x, y, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, nx, ny, nz).endVertex();
    }
}
