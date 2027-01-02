package com.mimod.client;

import net.minecraft.nbt.CompoundTag;
import com.mimod.ship.SamuraiShip;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Dibuja el casco (malla propia) y las velas y banderas simuladas. */
public class ShipRenderer extends EntityRenderer<SamuraiShip> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("mi_mod", "textures/entity/samurai_ship.png");

    // zonas de la textura (pixeles de 1024): x, y, ancho, alto
    private static final float[] SAIL = {0, 512, 384, 512};
    private static final float[] FLAG = {384, 512, 256, 256};
    private static final float[] PENNANT = {640, 512, 256, 128};

    private static final class Rig {
        final Cloth[] cloths = {
                new Cloth(false, 0, 7.58F, -2.05F, 3.0F, 3.5F, 11, 13),
                new Cloth(false, 0, 8.78F, 0.65F, 4.2F, 5.0F, 13, 17),
                new Cloth(false, 0, 6.58F, 3.35F, 2.8F, 3.1F, 10, 11),
                new Cloth(true, 0, 8.25F, -2.3F, 1.5F, 0.42F, 9, 4),
                new Cloth(true, 0, 9.55F, 0.4F, 2.0F, 0.5F, 11, 4),
                new Cloth(true, 0, 7.15F, 3.1F, 1.3F, 0.38F, 8, 4),
                new Cloth(true, 1.2F, 5.55F, -4.9F, 1.5F, 1.45F, 9, 8)};
        int time = Integer.MIN_VALUE;
        float furl;
        float drop, lastDrop;   // cuanto ha bajado el ancla (0 a 1)
        float winch, lastWinch, sailWinch, lastSailWinch;   // giro de los cabrestantes
        float depth = -6;       // altura a la que llega el ancla abajo
        float wheel, lastWheel;
        CompoundTag flagSeen;           // tu bandera: datos, textura, tela y tamano
        ResourceLocation flagTexture;
        Cloth flag;
        float flagTop;
        final Map<Integer, FishingLine> lines = new java.util.HashMap<>();
    }


    public ShipRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    /** Lo fijo del barco terminado que no se clava: aparece en la obra cuando ya tiene donde apoyarse. */
    private void fixtures(SamuraiShip ship, MultiBufferSource buffers, PoseStack pose, int light, int lamps) {
        long[] placed = ship.planks();
        if (!com.mimod.ship.HullPlanks.hullDone(placed)) return;
        boolean deck = SamuraiShip.deckDone(placed);
        pose.pushPose();
        pose.scale(com.mimod.ship.ShipLayout.SCALE, com.mimod.ship.ShipLayout.SCALE, com.mimod.ship.ShipLayout.SCALE);
        VertexConsumer wood = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Meshes.draw(wood, pose, "deco", deck ? lamps : light);
        if (deck) Meshes.draw(wood, pose, "lamps_wood", lamps);     // cuelgan de la cubierta
        VertexConsumer props = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.PROPS));
        Meshes.draw(props, pose, "deco_props", deck ? lamps : light);
        if (deck) Meshes.draw(props, pose, "hold_glow", net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
        pose.popPose();
        if (deck) {     // cabrestantes de cubierta
            props = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.PROPS));
            Meshes.draw(props, pose, "props", light);
            winch(props, pose, 0, 10.0, 0, light);
            winch(props, pose, 1.7, 1.0, 0, light);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SamuraiShip ship) {
        return TEXTURE;
    }

    @Override
    public void render(SamuraiShip ship, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        ShipKeepVisible.drawn(ship);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        // balanceo: gira alrededor de la linea de flotacion
        float[] sway = ship.motion(partialTick);
        pose.translate(0, sway[0] + com.mimod.ship.ShipLayout.DRAFT, 0);
        pose.mulPose(Axis.XP.rotation(sway[1]));
        pose.mulPose(Axis.ZP.rotation(sway[2]));
        pose.translate(0, -com.mimod.ship.ShipLayout.DRAFT, 0);
        if (ship.building()) {      // a medio construir: armazon y tablones
            ShipBuilding.render(ship, pose, buffers, TEXTURE, light);
            // las decoraciones que ya pusiste
            if (!(ship.clientRig instanceof Rig)) ship.clientRig = new Rig();
            int lamps = net.minecraft.client.renderer.LightTexture.pack(
                    Math.max(net.minecraft.client.renderer.LightTexture.block(light), 11),
                    net.minecraft.client.renderer.LightTexture.sky(light));
            VertexConsumer props = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.PROPS));
            furniture(ship, (Rig) ship.clientRig, props, pose, partialTick, light, lamps, true, false);
            lanterns(ship, buffers, pose, light, lamps, true, false);
            flagTables(ship, buffers, pose, light, lamps, true, false);
            fixtures(ship, buffers, pose, light, lamps);
            outlines(ship, buffers, pose);
            pose.popPose();
            super.render(ship, yaw, partialTick, pose, buffers, light);
            return;
        }
        pose.pushPose();
        pose.scale(com.mimod.ship.ShipLayout.SCALE, com.mimod.ship.ShipLayout.SCALE, com.mimod.ship.ShipLayout.SCALE);
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Meshes.draw(out, pose, "hull", light);

        // con faroles en cubierta, la cubierta se ve iluminada
        for (com.mimod.ship.ShipModule m : ship.modules()) {
            if (m.type.lamp && m.lit && !com.mimod.ship.ShipLayout.below(m.level)) {
                light = net.minecraft.client.renderer.LightTexture.pack(
                        Math.max(net.minecraft.client.renderer.LightTexture.block(light), 11),
                        net.minecraft.client.renderer.LightTexture.sky(light));
                break;
            }
        }
        Rig rig = update(ship);
        for (int n = 0; n < rig.cloths.length; n++) {
            if (n == 6 && rig.flag != null) continue;     // en su sitio va la tuya
            float[] area = n < 3 ? SAIL : n < 6 ? PENNANT : FLAG;
            draw(out, matrix, normal, rig.cloths[n], area, partialTick, light);
        }
        if (rig.flag != null) ownFlag(ship, rig, buffers, matrix, normal, partialTick, light);
        pose.popPose();     // lo que sigue va en tamano real (bloques)

        VertexConsumer props = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.PROPS));
        if (ship.anchored()) rig.depth = seabed(ship);
        net.minecraft.world.phys.Vec3 eye = ship.toLocal(entityRenderDispatcher.camera.getPosition());
        // desde dentro de la bodega no se ve nada de lo que hay en cubierta
        boolean inside = Math.abs(eye.x) < com.mimod.ship.ShipLayout.holdHalf(eye.z) && eye.z > com.mimod.ship.ShipLayout.HOLD_STERN
                && eye.z < com.mimod.ship.ShipLayout.HOLD_BOW && eye.y < com.mimod.ship.ShipLayout.deck(eye.z) - 0.5;
        if (!inside) {
            anchor(props, pose, Mth.lerp(partialTick, rig.lastDrop, rig.drop), rig.depth, light);
            winch(props, pose, 0, 10.0, Mth.lerp(partialTick, rig.lastWinch, rig.winch), light);
            winch(props, pose, 1.7, 1.0, Mth.lerp(partialTick, rig.lastSailWinch, rig.sailWinch), light);
            wheel(props, pose, Mth.lerp(partialTick, rig.lastWheel, rig.wheel), light);
        }
        boolean aboard = Math.abs(eye.x) < 6 && Math.abs(eye.z) < 13 && eye.y > -1 && eye.y < 10;
        // abajo los faroles dan luz aunque sea de noche
        int lamps = net.minecraft.client.renderer.LightTexture.pack(
                Math.max(net.minecraft.client.renderer.LightTexture.block(light), 11),
                net.minecraft.client.renderer.LightTexture.sky(light));
        boolean near = entityRenderDispatcher.distanceToSqr(ship) < 48 * 48;
        // el casco por dentro se dibuja siempre; si no, por la escotilla se veria el mar
        Meshes.draw(buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), pose, "hold", aboard ? lamps : light);
        props = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.PROPS));
        Meshes.draw(props, pose, "hold_props", aboard ? lamps : light);     // aqui va la escalera
        if (aboard) {
            Meshes.draw(props, pose, "hold_glow", net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
        }
        // los muebles solo se dibujan de cerca, para no gastar rendimiento
        if (near) {
            Meshes.draw(props, pose, "props", light);
            furniture(ship, rig, props, pose, partialTick, light, lamps, aboard, inside);
            lanterns(ship, buffers, pose, light, lamps, aboard, inside);
            flagTables(ship, buffers, pose, light, lamps, aboard, inside);
        }
        outlines(ship, buffers, pose);
        pose.popPose();
        super.render(ship, yaw, partialTick, pose, buffers, light);
    }

    /** Cuerda recta entre dos alturas. */
    private void line(VertexConsumer out, PoseStack pose, double x, double z, double bottom, double top, int light) {
        pose.pushPose();
        pose.translate(x, bottom, z);
        pose.scale(1.0F, (float) (top - bottom), 1.0F);
        Meshes.draw(out, pose, "line", light);
        pose.popPose();
    }

    /** Ancla colgada a un costado de la proa; al echarla se hunde hasta el fondo. */
    private void anchor(VertexConsumer out, PoseStack pose, float drop, float depth, int light) {
        double y = 2.0 - (2.0 - depth) * drop;
        double top = com.mimod.ship.ShipLayout.deck(8.8) + 1.05;
        line(out, pose, 3.3, 8.8, y + 2.85, top, light);

        pose.pushPose();
        pose.translate(3.3, y, 8.8);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        Meshes.draw(out, pose, "anchor", light);
        pose.popPose();
    }

    private void wheel(VertexConsumer out, PoseStack pose, float angle, int light) {
        pose.pushPose();
        pose.translate(0, com.mimod.ship.ShipLayout.deck(-8.6), -8.6);
        Meshes.draw(out, pose, "pedestal", light);
        pose.translate(0, 1.35, -0.2);
        pose.mulPose(Axis.ZP.rotation(angle));
        Meshes.draw(out, pose, "wheel", light);
        pose.popPose();
    }

    private void module(VertexConsumer out, PoseStack pose, com.mimod.furniture.Furniture type,
                        float x, float z, int rot, int level, int light) {
        pose.pushPose();
        pose.translate(x, com.mimod.ship.ShipLayout.floor(level, z), z);
        pose.mulPose(Axis.YP.rotationDegrees(rot * 90));
        Meshes.draw(out, pose, type.mesh, light);
        if (type == com.mimod.furniture.Furniture.OVEN) {
            Meshes.draw(out, pose, "oven_glow", net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
        } else if (type == com.mimod.furniture.Furniture.FISHER) {
            Meshes.draw(out, pose, "holder", light);
        }
        pose.popPose();
    }

    private void furniture(SamuraiShip ship, Rig rig, VertexConsumer out, PoseStack pose, float partialTick, int light,
                           int lamps, boolean aboard, boolean inside) {
        ShipControls.Ghost ghost = ShipControls.ghost;
        boolean mine = ghost != null && ghost.ship() == ship;
        for (com.mimod.ship.ShipModule m : ship.modules()) {
            if (mine && ghost.moving() == m.id) continue;     // se esta moviendo
            if (m.type.lamp || m.type == com.mimod.furniture.Furniture.FLAG_TABLE || (com.mimod.ship.ShipLayout.below(m.level) ? !aboard : inside)
                    || (m.type != com.mimod.furniture.Furniture.FISHER && behind(ship, m))) continue;
            module(out, pose, m.type, m.x, m.z, m.rot, m.level, com.mimod.ship.ShipLayout.below(m.level) ? lamps : light);
            if (m.type != com.mimod.furniture.Furniture.FISHER) continue;

            net.minecraft.world.phys.Vec3 tip = m.toShip(com.mimod.ship.ShipModule.ROD_TIP);
            double water = Double.NaN;
            if (ship.lineInWater(m)) {
                Double surface = com.mimod.furniture.Fishing.waterUnder(ship.level(), ship.toWorld(tip));
                if (surface != null) water = surface - ship.getY() - ship.sway(tip.x, tip.z);
            }
            FishingLine line = rig.lines.computeIfAbsent(m.id, id -> new FishingLine());
            double drift = Math.hypot(ship.getX() - ship.xOld, ship.getZ() - ship.zOld);
            line.update(tip, water, m.shownState, m.shownProgress, ship.tickCount, drift);
            line.draw(out, pose, partialTick, light);
        }
        if (mine && !ghost.type().lamp && ghost.type() != com.mimod.furniture.Furniture.FLAG_TABLE) module(out, pose, ghost.type(), ghost.x(), ghost.z(), ghost.rot(), ghost.level(), ghost.level() > 0 ? lamps : light);
    }

    private static final ResourceLocation TABLE_TEXTURE = new ResourceLocation("mi_mod", "textures/entity/flag_table.png");

    /** La mesa de banderas tiene su propia textura, asi que va aparte (como las lamparas). */
    private void flagTables(SamuraiShip ship, MultiBufferSource buffers, PoseStack pose, int light, int below,
                            boolean aboard, boolean inside) {
        ShipControls.Ghost ghost = ShipControls.ghost;
        boolean mine = ghost != null && ghost.ship() == ship;
        for (com.mimod.ship.ShipModule m : ship.modules()) {
            if (m.type != com.mimod.furniture.Furniture.FLAG_TABLE || (mine && ghost.moving() == m.id)
                    || (com.mimod.ship.ShipLayout.below(m.level) ? !aboard : inside) || behind(ship, m)) continue;
            module(buffers.getBuffer(RenderType.entityCutoutNoCull(TABLE_TEXTURE)), pose, m.type, m.x, m.z, m.rot,
                    m.level, com.mimod.ship.ShipLayout.below(m.level) ? below : light);
        }
        if (mine && ghost.type() == com.mimod.furniture.Furniture.FLAG_TABLE) {
            module(buffers.getBuffer(RenderType.entityCutoutNoCull(TABLE_TEXTURE)), pose, ghost.type(), ghost.x(),
                    ghost.z(), ghost.rot(), ghost.level(), ghost.level() > 0 ? below : light);
        }
    }

    /** Tu bandera y su asta, en la popa. pose en medidas del modelo. */
    private void ownFlag(SamuraiShip ship, Rig rig, MultiBufferSource buffers, Matrix4f matrix, Matrix3f normal,
                         float partialTick, int light) {
        draw(buffers.getBuffer(RenderType.entityCutoutNoCull(rig.flagTexture)), matrix, normal, rig.flag,
                new float[]{0, 0, 1024, 1024}, partialTick, light);
        // el asta: roble, hierro o dorada (trozos de la textura de la mesa)
        float[][] wood = {{0, 544, 256, 96}, {512, 448, 128, 128}, {896, 128, 128, 128}};
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TABLE_TEXTURE));
        float[] area = wood[Math.max(0, Math.min(2, rig.flagSeen.getInt("pole")))];
        post(out, matrix, normal, 0.075F, 1.9F, rig.flagTop + 0.08F, area, light);
        post(out, matrix, normal, 0.11F, rig.flagTop + 0.08F, rig.flagTop + 0.28F, wood[2], light);
    }

    private static void post(VertexConsumer out, Matrix4f matrix, Matrix3f normal, float r, float y0, float y1,
                             float[] area, int light) {
        float cx = 1.2F, cz = -4.9F;
        float[][] corner = {{-r, -r}, {r, -r}, {r, r}, {-r, r}};
        float u0 = (area[0] + 2) / 1024.0F, u1 = (area[0] + area[2] - 2) / 1024.0F;
        float v0 = (area[1] + 2) / 1024.0F, v1 = (area[1] + area[3] - 2) / 1024.0F;
        for (int i = 0; i < 4; i++) {
            float[] a = corner[i], b = corner[(i + 1) % 4];
            float nx = (a[0] + b[0]) / (2 * r), nz = (a[1] + b[1]) / (2 * r);
            vertex(out, matrix, normal, cx + a[0], y0, cz + a[1], u0, v1, nx, 0, nz, light);
            vertex(out, matrix, normal, cx + b[0], y0, cz + b[1], u1, v1, nx, 0, nz, light);
            vertex(out, matrix, normal, cx + b[0], y1, cz + b[1], u1, v0, nx, 0, nz, light);
            vertex(out, matrix, normal, cx + a[0], y1, cz + a[1], u0, v0, nx, 0, nz, light);
        }
        vertex(out, matrix, normal, cx - r, y1, cz - r, u0, v0, 0, 1, 0, light);
        vertex(out, matrix, normal, cx - r, y1, cz + r, u0, v1, 0, 1, 0, light);
        vertex(out, matrix, normal, cx + r, y1, cz + r, u1, v1, 0, 1, 0, light);
        vertex(out, matrix, normal, cx + r, y1, cz - r, u1, v0, 0, 1, 0, light);
    }

    /** Cambio de bandera: nueva textura y una tela de su tamano. */
    private static void refreshFlag(SamuraiShip ship, Rig rig) {
        CompoundTag data = ship.flag();
        if (data == rig.flagSeen) return;
        rig.flagSeen = data;
        rig.flag = null;
        if (data.isEmpty()) return;
        rig.flagTexture = FlagImages.shipTexture(data.getByteArray("img"));
        if (rig.flagTexture == null) return;
        boolean big = data.getBoolean("big");
        float aspect = Math.max(0.4F, data.getFloat("aspect"));
        float height = (big ? 2.2F : 1.5F) * (aspect < 0.8F ? 1.25F : 1.0F);
        float width = height * aspect;
        if (width > 2.5F) {             // mas ancha chocaria con la vela
            width = 2.5F;
            height = width / aspect;
        }
        rig.flagTop = Math.max(5.55F, 3.7F + height);
        rig.flag = new Cloth(true, 1.2F, rig.flagTop, -4.9F, width, height, 12, 10);
        rig.flag.strength = com.mimod.flag.FlagData.strength(data.getInt("wave"), data.getInt("mat"));
    }

    /** Lo que queda detras de la camara no hace falta enviarlo a dibujar. */
    private boolean behind(SamuraiShip ship, com.mimod.ship.ShipModule m) {
        net.minecraft.world.phys.Vec3 to = ship.toWorld(m.toShip(net.minecraft.world.phys.Vec3.ZERO))
                .subtract(entityRenderDispatcher.camera.getPosition());
        org.joml.Vector3f look = entityRenderDispatcher.camera.getLookVector();
        return to.x * look.x() + to.y * look.y() + to.z * look.z() < -3.0;
    }

    /** Las lamparas usan su propia textura (prendida o apagada), por eso se dibujan aparte. */
    private void lanterns(SamuraiShip ship, MultiBufferSource buffers, PoseStack pose, int light, int below,
                          boolean aboard, boolean inside) {
        ShipControls.Ghost ghost = ShipControls.ghost;
        boolean mine = ghost != null && ghost.ship() == ship;
        for (boolean lit : new boolean[]{true, false}) {
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(lit ? Meshes.LAMPS : Meshes.LAMPS_OFF));
            for (com.mimod.ship.ShipModule m : ship.modules()) {
                if (!m.type.lamp || m.lit != lit || (mine && ghost.moving() == m.id)
                        || (com.mimod.ship.ShipLayout.below(m.level) ? !aboard : inside) || behind(ship, m)) continue;
                lantern(out, pose, m.type, m.x, m.z, m.rot, m.level, com.mimod.ship.ShipLayout.below(m.level) ? below : light, lit);
            }
            if (!lit && mine && ghost.type().lamp) {
                lantern(out, pose, ghost.type(), ghost.x(), ghost.z(), ghost.rot(), ghost.level(), light, false);
            }
        }
    }

    private void lantern(VertexConsumer out, PoseStack pose, com.mimod.furniture.Furniture type,
                         float x, float z, int rot, int level, int light, boolean lit) {
        pose.pushPose();
        pose.translate(x, com.mimod.ship.ShipLayout.base(level, x, z), z);
        String mesh = com.mimod.ship.ShipLayout.hanging(level) ? type.mesh + "_hang" : type.mesh;
        pose.mulPose(Axis.YP.rotationDegrees(rot * 90));
        Meshes.draw(out, pose, mesh, light);
        Meshes.draw(out, pose, mesh + "_glow", lit ? net.minecraft.client.renderer.LightTexture.FULL_BRIGHT : light);
        pose.popPose();
    }

    private void box(MultiBufferSource buffers, PoseStack pose, net.minecraft.world.phys.AABB box,
                     float r, float g, float b) {
        net.minecraft.client.renderer.LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()),
                box, r, g, b, 1.0F);
    }

    /** Contornos: lo que vas a usar, los muebles en modo editor y donde caera el que colocas. */
    private void outlines(SamuraiShip ship, MultiBufferSource buffers, PoseStack pose) {
        if (ShipControls.editing) {
            for (com.mimod.ship.ShipModule m : ship.modules()) box(buffers, pose, m.box(), 0.3F, 0.8F, 1.0F);
        }
        ShipControls.Target target = ShipControls.highlighted;
        if (target != null && target.ship() == ship) box(buffers, pose, target.box().inflate(0.02), 1.0F, 0.85F, 0.3F);
        ShipControls.Ghost ghost = ShipControls.ghost;
        if (ghost != null && ghost.ship() == ship) {
            box(buffers, pose, com.mimod.ship.ShipModule.box(ghost.type(), ghost.x(), ghost.z(), ghost.rot(), ghost.level()),
                    ghost.valid() ? 0.3F : 1.0F, ghost.valid() ? 1.0F : 0.2F, 0.3F);
        }
    }

    private void winch(VertexConsumer out, PoseStack pose, double x, double z, float angle, int light) {
        pose.pushPose();
        pose.translate(x, com.mimod.ship.ShipLayout.deck(z), z);
        pose.mulPose(Axis.YP.rotation(angle));
        Meshes.draw(out, pose, "winch", light);
        pose.popPose();
    }

    /** Busca el fondo bajo el ancla (como mucho 14 bloques). */
    private float seabed(SamuraiShip ship) {
        net.minecraft.world.phys.Vec3 at = ship.toWorld(new net.minecraft.world.phys.Vec3(3.3, 1.5, 8.8));
        net.minecraft.core.BlockPos.MutableBlockPos pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int down = 0; down < 14; down++) {
            pos.set(at.x, at.y - down, at.z);
            if (!ship.level().getBlockState(pos).getCollisionShape(ship.level(), pos).isEmpty()) {
                return (float) Math.min(0.5, pos.getY() + 1 - ship.getY());
            }
        }
        return -12.0F;
    }

    private void sound(SamuraiShip ship, net.minecraft.sounds.SoundEvent sound) {
        ship.level().playLocalSound(ship.getX(), ship.getY() + 4, ship.getZ(), sound,
                net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.8F, false);
    }

    private void splash(SamuraiShip ship, net.minecraft.world.phys.Vec3 local, int count) {
        net.minecraft.world.phys.Vec3 at = ship.toWorld(local);
        for (int i = 0; i < count; i++) {
            ship.level().addParticle(net.minecraft.core.particles.ParticleTypes.SPLASH,
                    at.x + (Math.random() - 0.5), at.y + 0.1, at.z + (Math.random() - 0.5), 0, 0.1, 0);
        }
    }

    private Rig update(SamuraiShip ship) {
        if (!(ship.clientRig instanceof Rig)) ship.clientRig = new Rig();
        Rig rig = (Rig) ship.clientRig;
        if (rig.time == Integer.MIN_VALUE) {
            rig.time = ship.tickCount - 40;          // empieza ya inflada
            rig.furl = ship.sailsOpen() ? 0 : 1;
            rig.drop = rig.lastDrop = ship.anchored() ? 1 : 0;
        }
        rig.time = Math.max(rig.time, ship.tickCount - 40);
        refreshFlag(ship, rig);

        // movimiento del barco respecto a su proa, y cuanto esta girando
        float radians = ship.getYRot() * Mth.DEG_TO_RAD;
        double dx = ship.getX() - ship.xOld, dz = ship.getZ() - ship.zOld;
        float speed = (float) (-Mth.sin(radians) * dx + Mth.cos(radians) * dz) / 2.0F;
        float turning = Mth.wrapDegrees(ship.getYRot() - ship.yRotO);

        while (rig.time < ship.tickCount) {
            rig.time++;
            rig.lastDrop = rig.drop;
            rig.drop = Mth.approach(rig.drop, ship.anchored() ? 1 : 0, 0.012F);
            rig.lastWinch = rig.winch;
            rig.lastWheel = rig.wheel;
            rig.wheel += (Mth.clamp(turning * 1.4F, -2.8F, 2.8F) - rig.wheel) * 0.15F;
            rig.lastSailWinch = rig.sailWinch;
            if (rig.drop != rig.lastDrop) {
                rig.winch += rig.drop > rig.lastDrop ? 0.22F : -0.14F;
                if (rig.time % 6 == 0) sound(ship, net.minecraft.sounds.SoundEvents.CHAIN_STEP);
                float a = 2.0F - (2.0F - rig.depth) * rig.lastDrop, b = 2.0F - (2.0F - rig.depth) * rig.drop;
                float water = (float) com.mimod.ship.ShipLayout.DRAFT;
                if ((a - water) * (b - water) <= 0) splash(ship, new net.minecraft.world.phys.Vec3(3.3, water, 8.8), 40);
            }
            float furlBefore = rig.furl;
            rig.furl = Mth.approach(rig.furl, ship.sailsOpen() ? 0 : 1, 0.015F);
            if (rig.furl != furlBefore) {
                rig.sailWinch += rig.furl > furlBefore ? 0.18F : -0.18F;
                if (rig.time % 8 == 0) sound(ship, net.minecraft.sounds.SoundEvents.WOOD_STEP);
            }
            float breeze = 0.0075F + 0.002F * Mth.sin(rig.time * 0.013F);
            for (int n = 0; n < rig.cloths.length; n++) {
                Cloth cloth = rig.cloths[n];
                float side = turning * 0.0012F;
                float ahead = n < 3 ? breeze + speed * 0.006F : -Math.max(0, speed) * 0.004F;
                cloth.step(rig.time, side, ahead, n < 3 ? rig.furl : 0);
            }
            if (rig.flag != null) {
                rig.flag.step(rig.time, turning * 0.0012F, -Math.max(0, speed) * 0.004F + 0.004F * (rig.flag.strength - 1), 0);
            }
        }
        return rig;
    }

    private void draw(VertexConsumer out, Matrix4f matrix, Matrix3f normal, Cloth c,
                      float[] area, float partialTick, int light) {
        float[][] p = new float[c.pos.length][3];
        for (int k = 0; k < p.length; k++) {
            for (int a = 0; a < 3; a++) p[k][a] = Mth.lerp(partialTick, c.last[k][a], c.pos[k][a]);
        }
        for (int j = 0; j < c.rows - 1; j++) {
            for (int i = 0; i < c.cols - 1; i++) {
                int[] quad = {j * c.cols + i, j * c.cols + i + 1, (j + 1) * c.cols + i + 1, (j + 1) * c.cols + i};
                float[] a = p[quad[0]], b = p[quad[2]], d = p[quad[1]], e = p[quad[3]];
                float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
                float vx = e[0] - d[0], vy = e[1] - d[1], vz = e[2] - d[2];
                float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
                float len = Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1.0E-6F;
                for (int q = 0; q < 4; q++) {
                    int k = quad[q];
                    float u = (k % c.cols) / (float) (c.cols - 1), v = (k / c.cols) / (float) (c.rows - 1);
                    vertex(out, matrix, normal, p[k][0], p[k][1], p[k][2],
                            (area[0] + 1 + u * (area[2] - 2)) / 1024.0F, (area[1] + 1 + v * (area[3] - 2)) / 1024.0F,
                            nx / len, ny / len, nz / len, light);
                }
            }
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Matrix3f normal, float x, float y, float z,
                               float u, float v, float nx, float ny, float nz, int light) {
        out.vertex(matrix, x, y, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, nx, ny, nz).endVertex();
    }
}
