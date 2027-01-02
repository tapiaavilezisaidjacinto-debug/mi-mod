package com.mimod.client;

import com.mimod.KatanaMod;
import com.mimod.ship.HullPlanks;
import com.mimod.ship.SamuraiShip;
import com.mimod.ship.ShipLayout;
import com.mimod.ship.ShipNetwork;
import com.mimod.workshop.ShipPart;
import com.mimod.workshop.ShipPartItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** La obra del barco: dibuja los tablones, la silueta verde y coloca el que estas mirando. */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class ShipBuilding {
    private ShipBuilding() {}

    private static final double REACH = 12, REACH_HIGH = 30;

    /** Vertices (8 numeros cada uno) y lineas de la silueta (6 numeros cada una), en medidas del modelo. */
    private record Plank(float[] quads, float[] lines, boolean teak, AABB box) {}

    private static List<Plank> planks;
    private static SamuraiShip aimedShip;
    private static int aimed = -1;

    private static List<Plank> planks() {
        if (planks != null) return planks;
        List<Plank> all = new ArrayList<>();
        List<Float> quads = new ArrayList<>(), lines = new ArrayList<>();
        ResourceLocation file = new ResourceLocation("mi_mod", "ship/planks.txt");
        try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            String line;
            boolean started = false, teak = false;
            while (true) {
                line = reader.readLine();
                if (line == null || line.startsWith("#")) {
                    if (started) {
                        AABB box = bounds(quads);
                        // al mastil se apunta por el palo, no por sus cuerdas
                        if (all.size() < HullPlanks.COUNT && HullPlanks.part(all.size()) == ShipPart.MAST && lines.size() >= 6) {
                            box = new AABB(lines.get(0), lines.get(1), lines.get(2), lines.get(3), lines.get(4), lines.get(5)).inflate(0.15);
                        }
                        all.add(new Plank(array(quads), array(lines), teak, box));
                    }
                    if (line == null) break;
                    started = true;
                    teak = line.startsWith("#p");
                    quads.clear();
                    lines.clear();
                    continue;
                }
                List<Float> into = quads;
                if (line.startsWith("L ")) {
                    into = lines;
                    line = line.substring(2);
                }
                for (String part : line.trim().split(" ")) into.add(Float.parseFloat(part));
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudieron leer los tablones", e);
        }
        planks = all;
        return planks;
    }

    private static AABB bounds(List<Float> v) {
        double x0 = 1.0E9, y0 = 1.0E9, z0 = 1.0E9, x1 = -1.0E9, y1 = -1.0E9, z1 = -1.0E9;
        for (int i = 0; i + 8 <= v.size(); i += 8) {
            x0 = Math.min(x0, v.get(i));
            y0 = Math.min(y0, v.get(i + 1));
            z0 = Math.min(z0, v.get(i + 2));
            x1 = Math.max(x1, v.get(i));
            y1 = Math.max(y1, v.get(i + 1));
            z1 = Math.max(z1, v.get(i + 2));
        }
        return new AABB(x0, y0, z0, x1, y1, z1);
    }

    /** Piezas finitas, a las que cuesta apuntar: valen con pasar cerca. */
    private static boolean thin(ShipPart part) {
        return part == ShipPart.MAST || part == ShipPart.FLAG || part == ShipPart.WHEEL || part == ShipPart.ANCHOR
                || part == ShipPart.POST || part == ShipPart.HANDRAIL || part == ShipPart.STEP || part == ShipPart.STRINGER;
    }

    private static float[] array(List<Float> list) {
        float[] out = new float[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i);
        return out;
    }

    private static boolean hasPlan(LocalPlayer player) {
        return player.getInventory().contains(new ItemStack(KatanaMod.BLUEPRINT.get()));
    }

    private static ShipPart heldPart(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof ShipPartItem item ? item.part : null;
    }

    // ---------- apuntar y colocar ----------

    /** Distancia a la que el rayo toca el triangulo a-b-c, o infinito. */
    private static double hit(Vec3 o, Vec3 d, Vec3 a, Vec3 b, Vec3 c) {
        Vec3 e1 = b.subtract(a), e2 = c.subtract(a), p = d.cross(e2);
        double det = e1.dot(p);
        if (Math.abs(det) < 1.0E-9) return Double.MAX_VALUE;
        Vec3 s = o.subtract(a);
        double u = s.dot(p) / det;
        if (u < 0 || u > 1) return Double.MAX_VALUE;
        Vec3 q = s.cross(e1);
        double v = d.dot(q) / det;
        if (v < 0 || u + v > 1) return Double.MAX_VALUE;
        double t = e2.dot(q) / det;
        return t > 0 ? t : Double.MAX_VALUE;
    }

    private static Vec3 point(float[] q, int at) {
        return new Vec3(q[at], q[at + 1], q[at + 2]);
    }

    private static void aim(LocalPlayer player) {
        aimed = -1;
        aimedShip = null;
        ShipPart part = heldPart(player);
        if (part == null || player.isPassenger() || player.isSpectator() || !hasPlan(player)) return;
        double best = (SamuraiShip.high(part) ? REACH_HIGH : REACH) / ShipLayout.SCALE;
        for (SamuraiShip ship : player.level().getEntitiesOfClass(SamuraiShip.class, player.getBoundingBox().inflate(28))) {
            if (!ship.building()) continue;
            Vec3 eye = ship.toLocal(player.getEyePosition());
            Vec3 look = ship.toLocal(player.getEyePosition().add(player.getViewVector(1.0F))).subtract(eye).normalize();
            Vec3 from = eye.scale(1.0 / ShipLayout.SCALE);
            long[] placed = ship.planks();
            int current = HullPlanks.current(placed);
            for (int i = 0; i < planks().size() && i < HullPlanks.COUNT; i++) {
                if (HullPlanks.part(i) != part || !HullPlanks.free(placed, i, current)) continue;
                float[] q = planks().get(i).quads;
                if (thin(part)) {
                    var near = planks().get(i).box.inflate(0.08).clip(from, from.add(look.scale(best)));
                    boolean within = planks().get(i).box.contains(from);
                    if (near.isPresent() || within) {
                        best = within ? 0 : near.get().distanceTo(from);
                        aimed = i;
                        aimedShip = ship;
                    }
                    continue;
                }
                for (int at = 0; at + 32 <= q.length; at += 32) {
                    Vec3 a = point(q, at), b = point(q, at + 8), c = point(q, at + 16), d = point(q, at + 24);
                    double t = Math.min(hit(from, look, a, b, c), hit(from, look, a, c, d));
                    if (t < best) {
                        best = t;
                        aimed = i;
                        aimedShip = ship;
                    }
                }
            }
        }
    }

    /** El timon y el ancla son uno solo: basta con estar cerca, aunque no apuntes justo. */
    private static boolean single(ShipPart part) {
        return part == ShipPart.WHEEL || part == ShipPart.ANCHOR;
    }

    private static void aimNear(LocalPlayer player) {
        ShipPart part = heldPart(player);
        if (aimed >= 0 || part == null || !single(part) || player.isPassenger() || player.isSpectator()
                || !hasPlan(player)) return;
        double best = 13 * 13;
        for (SamuraiShip ship : player.level().getEntitiesOfClass(SamuraiShip.class, player.getBoundingBox().inflate(28))) {
            if (!ship.building()) continue;
            long[] placed = ship.planks();
            int current = HullPlanks.current(placed);
            for (int i = 0; i < HullPlanks.COUNT; i++) {
                if (HullPlanks.part(i) != part || !HullPlanks.free(placed, i, current)) continue;
                float[] c = HullPlanks.center(i);
                double d = player.getEyePosition().distanceToSqr(ship.toWorld(new Vec3(c[0], c[1], c[2])));
                if (d < best) {
                    best = d;
                    aimed = i;
                    aimedShip = ship;
                }
            }
        }
    }

    /** Si no se pudo poner, decir por que en vez de no hacer nada. */
    private static void explain(LocalPlayer player) {
        ShipPart part = heldPart(player);
        for (SamuraiShip ship : player.level().getEntitiesOfClass(SamuraiShip.class, player.getBoundingBox().inflate(20))) {
            if (!ship.building()) continue;
            int current = HullPlanks.current(ship.planks());
            if (current >= HullPlanks.STAGES) continue;
            Component why = !hasPlan(player) ? Component.translatable("entity.mi_mod.samurai_ship.need_plan")
                    : HullPlanks.stagePart(current) != part
                    ? Component.translatable("gui.mi_mod.build.first", name(HullPlanks.stagePart(current)))
                    : Component.translatable("gui.mi_mod.build.look");
            player.displayClientMessage(why, true);
            return;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.phase != TickEvent.Phase.END) return;
        if (player == null) {
            aimed = -1;
            aimedShip = null;
            return;
        }
        aim(player);
        aimNear(player);
        guide(player);
    }

    // ---------- la guia: que toca poner ahora ----------

    private static final java.util.Map<Integer, Integer> stages = new java.util.HashMap<>();
    private static int hudStage = -1, hudDone, hudTotal;

    private static Component name(ShipPart part) {
        return new ItemStack(KatanaMod.partItem(part)).getHoverName();
    }

    private static void guide(LocalPlayer player) {
        if (player.tickCount % 5 != 0) return;
        hudStage = -1;
        SamuraiShip near = null;
        for (SamuraiShip ship : player.level().getEntitiesOfClass(SamuraiShip.class, player.getBoundingBox().inflate(20))) {
            if (ship.building() && (near == null || ship.distanceToSqr(player) < near.distanceToSqr(player))) near = ship;
        }
        if (near == null) return;
        long[] placed = near.planks();
        int current = HullPlanks.current(placed);
        Integer before = stages.put(near.getId(), current);
        if (before != null && current > before && hasPlan(player)) {    // se acabo una parte
            var gui = Minecraft.getInstance().gui;
            gui.setTimes(5, 60, 15);
            gui.setSubtitle(current < HullPlanks.STAGES
                    ? Component.translatable("gui.mi_mod.build.now", name(HullPlanks.stagePart(current)))
                    : Component.empty());
            gui.setTitle(Component.translatable("gui.mi_mod.build.done"));
        }
        if (current >= HullPlanks.STAGES) return;
        int done = 0, total = 0;
        for (int i = 0; i < HullPlanks.COUNT; i++) {
            if (HullPlanks.stage(i) != current) continue;
            total++;
            if (HullPlanks.has(placed, i)) done++;
        }
        hudStage = current;
        hudDone = done;
        hudTotal = total;
    }

    @SubscribeEvent
    public static void onHud(net.minecraftforge.client.event.RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || hudStage < 0 || mc.options.hideGui || mc.options.renderDebug) return;
        var graphics = event.getGuiGraphics();
        ShipPart part = HullPlanks.stagePart(hudStage);
        Component top = hasPlan(player)
                ? Component.translatable("gui.mi_mod.build.step", hudStage + 1, HullPlanks.STAGES)
                : Component.translatable("entity.mi_mod.samurai_ship.need_plan");
        Component bottom = Component.translatable("gui.mi_mod.build.put", name(part), hudDone, hudTotal);
        int width = Math.max(mc.font.width(top), mc.font.width(bottom)) + 34;
        int x = (graphics.guiWidth() - width) / 2, y = 6;
        graphics.fill(x, y, x + width, y + 28, 0xC0241A12);
        graphics.renderOutline(x, y, width, 28, 0xFFB8894A);
        graphics.renderFakeItem(new ItemStack(KatanaMod.partItem(part)), x + 6, y + 6);
        graphics.drawString(mc.font, top, x + 27, y + 4, 0xFFFFD678);
        graphics.drawString(mc.font, bottom, x + 27, y + 16, 0xFFFFFFFF);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !event.isUseItem() || heldPart(player) == null) return;
        aim(player);
        aimNear(player);
        if (aimed < 0) {
            if (event.getHand() == InteractionHand.MAIN_HAND) explain(player);
            return;
        }
        event.setCanceled(true);
        boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        event.setSwingHand(main);
        if (main) ShipNetwork.CHANNEL.sendToServer(new ShipNetwork.Action(aimedShip.getId(), ShipNetwork.PLANK, aimed, 0, 0, 0));
    }

    // ---------- dibujo ----------

    /** pose en bloques, ya girada como el barco. */
    static void render(SamuraiShip ship, PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, int light) {
        LocalPlayer player = Minecraft.getInstance().player;
        long[] placed = ship.planks();
        List<Plank> all = planks();
        int count = Math.min(all.size(), HullPlanks.COUNT);
        pose.pushPose();
        pose.scale(ShipLayout.SCALE, ShipLayout.SCALE, ShipLayout.SCALE);

        boolean hull = HullPlanks.hullDone(placed);
        int current = HullPlanks.current(placed);
        // dos texturas: la del casco y, para los escalones, la de los muebles
        for (boolean teak : new boolean[]{false, true}) {
            VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(teak ? Meshes.PROPS : texture));
            if (!teak) {
                Meshes.draw(solid, pose, "frame", light);
                if (hull) Meshes.draw(solid, pose, "floor", light);
            }
            for (int i = 0; i < count; i++) {
                if (all.get(i).teak == teak && HullPlanks.has(placed, i)) {
                    draw(solid, pose, all.get(i).quads, 255, 255, 255, 255, light);
                }
            }
        }

        ShipPart part = player == null ? null : heldPart(player);
        boolean plan = player != null && (player.getMainHandItem().is(KatanaMod.BLUEPRINT.get())
                || player.getOffhandItem().is(KatanaMod.BLUEPRINT.get()) || part != null && hasPlan(player));
        if (plan) {
            // silueta verde: donde puede ir la pieza que llevas; la que miras, mas fuerte
            if (part != null) {
                for (boolean teak : new boolean[]{false, true}) {
                    VertexConsumer ghost = buffers.getBuffer(RenderType.entityTranslucentEmissive(teak ? Meshes.PROPS : texture));
                    for (int i = 0; i < count; i++) {
                        if (all.get(i).teak != teak || HullPlanks.part(i) != part || !HullPlanks.free(placed, i, current)) continue;
                        boolean look = ship == aimedShip && i == aimed;
                        draw(ghost, pose, all.get(i).quads, look ? 150 : 60, 255, look ? 150 : 90,
                                look ? 215 : 95, LightTexture.FULL_BRIGHT);
                    }
                }
            }
            // el plano: todo lo que falta, en lineas
            VertexConsumer lines = buffers.getBuffer(RenderType.lines());
            for (int i = 0; i < count; i++) {
                if (HullPlanks.has(placed, i) || i >= HullPlanks.HULL && !hull) continue;
                boolean next = HullPlanks.free(placed, i, current);   // lo que toca ahora
                outline(lines, pose, all.get(i).lines, next ? 0.35F : 0.55F, next ? 1.0F : 0.8F,
                        next ? 0.4F : 1.0F, next ? 1.0F : 0.45F);
            }
            // el sitio del timon y del ancla, marcado en amarillo para encontrarlo
            if (part != null && single(part)) {
                for (int i = 0; i < count; i++) {
                    if (HullPlanks.part(i) != part || !HullPlanks.free(placed, i, current)) continue;
                    net.minecraft.client.renderer.LevelRenderer.renderLineBox(pose, lines,
                            all.get(i).box.inflate(0.05), 1.0F, 0.85F, 0.2F, 1.0F);
                }
            }
            // un marco alrededor de la pieza que vas a poner
            if (ship == aimedShip && aimed >= 0 && aimed < count) {
                net.minecraft.client.renderer.LevelRenderer.renderLineBox(pose, lines,
                        all.get(aimed).box.inflate(0.01), 0.4F, 1.0F, 0.4F, 1.0F);
            }
        }
        pose.popPose();
    }

    private static void draw(VertexConsumer out, PoseStack pose, float[] d, int r, int g, int b, int a, int light) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (int at = 0; at + 8 <= d.length; at += 8) {
            out.vertex(m, d[at], d[at + 1], d[at + 2]).color(r, g, b, a).uv(d[at + 3], d[at + 4])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(n, d[at + 5], d[at + 6], d[at + 7]).endVertex();
        }
    }

    private static void outline(VertexConsumer out, PoseStack pose, float[] d, float r, float g, float b, float a) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (int at = 0; at + 6 <= d.length; at += 6) {
            float x = d[at + 3] - d[at], y = d[at + 4] - d[at + 1], z = d[at + 5] - d[at + 2];
            float len = (float) Math.sqrt(x * x + y * y + z * z);
            if (len < 1.0E-5F) continue;
            out.vertex(m, d[at], d[at + 1], d[at + 2]).color(r, g, b, a).normal(n, x / len, y / len, z / len).endVertex();
            out.vertex(m, d[at + 3], d[at + 4], d[at + 5]).color(r, g, b, a).normal(n, x / len, y / len, z / len).endVertex();
        }
    }
}
