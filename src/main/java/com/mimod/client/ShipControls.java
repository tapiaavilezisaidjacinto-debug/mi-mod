package com.mimod.client;

import com.mimod.KatanaMod;
import com.mimod.furniture.Furniture;
import com.mimod.furniture.FurnitureBlock;
import com.mimod.ship.SamuraiShip;
import com.mimod.ship.ShipLayout;
import com.mimod.ship.ShipModule;
import com.mimod.ship.ShipNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** Usar las cosas del barco, poner muebles y el modo editor (tecla C con el plano en la mano). */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class ShipControls {
    private ShipControls() {}

    static final KeyMapping EDITOR = new KeyMapping("key.mi_mod.editor", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C, "key.categories.mi_mod");

    static final KeyMapping ROTATE = new KeyMapping("key.mi_mod.rotate", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R, "key.categories.mi_mod");
    private static int placeTurn;       // giro extra al poner un mueble desde la mano

    /** Algo que se puede usar: una cosa fija (station) o un mueble (module). */
    record Target(SamuraiShip ship, ShipLayout.Station station, int module, int part, AABB box) {}

    /** Donde quedaria el mueble que se esta colocando. */
    record Ghost(SamuraiShip ship, Furniture type, float x, float z, int rot, int level, int moving, boolean valid) {
        int packed() {
            return rot | level << 2;
        }
    }

    /** Si los ojos del jugador estan dentro de la bodega. */
    private static boolean below(SamuraiShip ship, Vec3 eye) {
        return Math.abs(eye.x) < ShipLayout.halfWidth(eye.z) && eye.z > ShipLayout.HOLD_STERN && eye.z < ShipLayout.HOLD_BOW
                && eye.y - ship.sway(eye.x, eye.z) < ShipLayout.deck(eye.z) - 0.1;
    }

    static Target highlighted;
    static Ghost ghost;
    static boolean editing;
    private static int carried = -1, carriedShip, carriedRot;
    private static boolean jumpWasDown, sprintWasDown;

    private static void message(String key, Object... args) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.translatable(key, args), true);
    }

    private static Iterable<SamuraiShip> ships(LocalPlayer player) {
        return player.level().getEntitiesOfClass(SamuraiShip.class, player.getBoundingBox().inflate(24));
    }

    /**
     * Primero lo que toca el centro de la pantalla; si no toca nada, lo mas centrado
     * de lo que este cerca, para no tener que apuntar con exactitud.
     */
    private static Target aimed() {
        LocalPlayer player = Minecraft.getInstance().player;
        Target best = null;
        double bestScore = Double.MAX_VALUE;
        for (SamuraiShip ship : ships(player)) {
            Vec3 eye = ship.toLocal(player.getEyePosition());
            Vec3 look = ship.toLocal(player.getEyePosition().add(player.getLookAngle())).subtract(eye);
            java.util.List<Target> all = new java.util.ArrayList<>();
            boolean below = below(ship, eye);       // solo lo de tu mismo piso
            if (!editing && !ship.building()) {
                for (ShipLayout.Station s : ShipLayout.Station.values()) {
                    if (s.below == below) all.add(new Target(ship, s, -1, 0, s.box()));
                }
            }
            for (ShipModule m : ship.modules()) {
                if (ShipLayout.below(m.level) != below) continue;
                AABB box = m.box();
                if (m.type == Furniture.WORKBENCH && !editing) {   // arriba fabrica, al frente guarda
                    all.add(new Target(ship, null, m.id, 1, new AABB(box.minX, box.maxY - 0.14, box.minZ, box.maxX, box.maxY + 0.18, box.maxZ)));
                    all.add(new Target(ship, null, m.id, 0, new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY - 0.14, box.maxZ)));
                } else {
                    all.add(new Target(ship, null, m.id, 0, box));
                }
            }
            for (Target target : all) {
                AABB box = target.box().inflate(0.1);
                double score = Double.MAX_VALUE;
                var hit = box.clip(eye, eye.add(look.scale(5.0)));
                if (hit.isPresent()) {
                    score = hit.get().distanceTo(eye);
                } else if (target.module() < 0 || editing || !target.ship().module(target.module()).type.lamp) {
                    // a las lamparas hay que apuntarles, para que no roben el clic
                    Vec3 to = box.getCenter().subtract(eye);
                    double distance = to.length();
                    double centered = distance > 0.01 ? to.dot(look) / distance : 1;
                    if (distance < 4.0 && centered > 0.86) score = 100 + (1 - centered) * 100;
                }
                if (score < bestScore) {
                    bestScore = score;
                    best = target;
                }
            }
        }
        return best;
    }

    /** Punto de la cubierta que estas mirando, redondeado a cuartos de bloque. */
    private static Ghost ghostFor(Furniture type, Integer fixedRot, int moving, int onlyShip) {
        LocalPlayer player = Minecraft.getInstance().player;
        for (SamuraiShip ship : ships(player)) {
            if (onlyShip != 0 && ship.getId() != onlyShip) continue;
            Vec3 eye = ship.toLocal(player.getEyePosition());
            Vec3 look = ship.toLocal(player.getEyePosition().add(player.getLookAngle())).subtract(eye);
            boolean below = below(ship, eye);
            // el mueble te mira; la cana apunta hacia donde miras
            double sign = type == Furniture.FISHER ? 1 : -1;
            int rot = fixedRot != null ? fixedRot
                    : ((int) Math.round(Math.atan2(sign * look.x, sign * look.z) / (Math.PI / 2)) + placeTurn) & 3;
            if (below && type == Furniture.CHEST) {     // apuntando a un cofre: apilar encima
                for (ShipModule m : ship.modules()) {
                    if (m.level != 1 || m.type != Furniture.CHEST || m.id == moving
                            || m.box().clip(eye, eye.add(look.scale(5))).isEmpty()) continue;
                    if (ship.supports(m.x, m.z, 2) && ShipLayout.canPlace(ship.modules(), type, m.x, m.z, m.rot, 2, moving)) {
                        return new Ghost(ship, type, m.x, m.z, m.rot, 2, moving, true);
                    }
                }
            }
            // mirando hacia arriba, los faroles colgantes buscan techo
            if (type.hangs && look.y > 0.05) {
                int roof = below ? ShipLayout.HOLD_CEILING : ShipLayout.ROOF;
                for (double t = 0.3; t < 8; t += 0.05) {
                    Vec3 p = eye.add(look.scale(t));
                    if (p.y - ship.sway(p.x, p.z) < ShipLayout.ceiling(roof, p.x, p.z)) continue;
                    float x = Math.round(p.x * 4) / 4.0F, z = Math.round(p.z * 4) / 4.0F;
                    if (!ShipLayout.hasCeiling(roof, x, z, ShipModule.halfX(type, rot))) continue;
                    boolean valid = ship.supports(x, z, roof) && ShipLayout.canPlace(ship.modules(), type, x, z, rot, roof, moving);
                    return new Ghost(ship, type, x, z, rot, roof, moving, valid);
                }
            }
            if (look.y > -0.05) continue;
            int level = below ? 1 : 0;
            for (double t = 0.5; t < 8; t += 0.05) {
                Vec3 p = eye.add(look.scale(t));
                if (p.z < ShipLayout.STERN || p.z > ShipLayout.BOW
                        || p.y > ShipLayout.floor(level, p.z) + ship.sway(p.x, p.z)) continue;
                if (Math.abs(p.x) > ShipLayout.halfWidth(p.z)) break;
                float x = Math.round(p.x * 4) / 4.0F, z = Math.round(p.z * 4) / 4.0F;
                boolean valid = ship.supports(x, z, level) && ShipLayout.canPlace(ship.modules(), type, x, z, rot, level, moving);
                return new Ghost(ship, type, x, z, rot, level, moving, valid);
            }
        }
        return null;
    }

    private static Furniture heldFurniture(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        return held.getItem() instanceof BlockItem item && item.getBlock() instanceof FurnitureBlock block
                ? block.type : null;
    }

    private static void send(SamuraiShip ship, int kind, int id, float x, float z, int rot) {
        ShipNetwork.CHANNEL.sendToServer(new ShipNetwork.Action(ship.getId(), kind, id, x, z, rot));
    }

    private static void refresh(LocalPlayer player) {
        highlighted = null;
        ghost = null;
        if (player.isPassenger() || player.isSpectator()) return;
        Furniture held = heldFurniture(player);
        if (held != null) {
            ghost = ghostFor(held, null, -1, 0);
        } else if (editing && carried >= 0) {
            if (player.level().getEntity(carriedShip) instanceof SamuraiShip ship && ship.module(carried) != null) {
                ghost = ghostFor(ship.module(carried).type, carriedRot, carried, carriedShip);
            } else {
                carried = -1;
            }
        } else {
            highlighted = aimed();
        }
    }

    /** Tecla R: gira lo que colocas, lo que llevas o (en modo editor) lo que miras. */
    private static void rotate(LocalPlayer player) {
        if (player.isPassenger()) return;
        if (heldFurniture(player) != null) {
            placeTurn = (placeTurn + 1) & 3;
        } else if (editing && carried >= 0) {
            carriedRot = (carriedRot + 1) & 3;
        } else if (editing && highlighted != null) {
            ShipModule m = highlighted.ship().module(highlighted.module());
            if (m == null) return;
            int rot = (m.rot + 1) & 3;
            if (ShipLayout.canPlace(highlighted.ship().modules(), m.type, m.x, m.z, rot, m.level, m.id)) {
                send(highlighted.ship(), ShipNetwork.MOVE, m.id, m.x, m.z, rot | m.level << 2);
            } else {
                message("editor.mi_mod.no_turn");
            }
        }
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isPassenger()) return;
        refresh(player);

        if (event.isAttack() && editing) {          // en modo editor no se golpea: se gira
            event.setCanceled(true);
            event.setSwingHand(false);
            if (carried >= 0) carriedRot = (carriedRot + 1) & 3;
            return;
        }
        if (!event.isUseItem()) return;
        boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        boolean placing = heldFurniture(player) != null;
        if (placing ? ghost == null : highlighted == null && !editing) return;   // fuera del barco: normal

        event.setCanceled(true);
        event.setSwingHand(main);
        if (!main) return;
        if (placing) {
            if (ghost.valid()) send(ghost.ship(), ShipNetwork.PLACE, 0, ghost.x(), ghost.z(), ghost.packed());
            else message("editor.mi_mod.no_room");
        } else if (editing && carried >= 0) {
            if (ghost != null && ghost.valid()) {
                send(ghost.ship(), ShipNetwork.MOVE, carried, ghost.x(), ghost.z(), ghost.packed());
                carried = -1;
            } else {
                message("editor.mi_mod.no_room");
            }
        } else if (highlighted != null) {
            Target t = highlighted;
            if (!editing) {
                if (t.station() != null) send(t.ship(), ShipNetwork.STATION, t.station().ordinal(), 0, 0, 0);
                else send(t.ship(), ShipNetwork.MODULE, t.module(), 0, 0, t.part());
            } else if (player.isShiftKeyDown()) {
                send(t.ship(), ShipNetwork.TAKE, t.module(), 0, 0, 0);
            } else {
                carried = t.module();
                carriedShip = t.ship().getId();
                carriedRot = t.ship().module(t.module()).rot;
                message("editor.mi_mod.carrying");
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END) return;
        LocalPlayer player = mc.player;
        if (player == null) {
            highlighted = null;
            ghost = null;
            editing = false;
            carried = -1;
            return;
        }
        ShipCamera.tick(mc);

        boolean plan = player.getMainHandItem().is(KatanaMod.BLUEPRINT.get());
        while (EDITOR.consumeClick()) {
            if (plan) {
                editing = !editing;
                carried = -1;
                message(editing ? "editor.mi_mod.on" : "editor.mi_mod.off");
            } else {
                message("editor.mi_mod.need_plan");
            }
        }
        if (editing && !plan) {
            editing = false;
            carried = -1;
        }

        while (ROTATE.consumeClick()) rotate(player);

        // manejando: Espacio echa o sube el ancla, Ctrl abre o recoge las velas
        boolean jump = mc.screen == null && mc.options.keyJump.isDown();
        boolean sprint = mc.screen == null && mc.options.keySprint.isDown();
        if (player.getVehicle() instanceof SamuraiShip ship) {
            if (jump && !jumpWasDown) send(ship, ShipNetwork.STATION, ShipLayout.Station.ANCHOR.ordinal(), 0, 0, 0);
            if (sprint && !sprintWasDown) send(ship, ShipNetwork.STATION, ShipLayout.Station.SAILS.ordinal(), 0, 0, 0);
        }
        jumpWasDown = jump;
        sprintWasDown = sprint;

        refresh(player);
        if (mc.screen == null && highlighted != null && !editing && player.tickCount % 5 == 0) {
            Target t = highlighted;
            String name;
            if (t.station() != null) {
                name = t.station().below ? "bunk" : t.station().name().toLowerCase(Locale.ROOT);
            } else {
                ShipModule m = t.ship().module(t.module());
                if (m == null || m.shownState != 0) return;       // pescando: no tapar sus avisos
                name = switch (m.type) {
                    case CHEST -> "chest";
                    case WORKBENCH -> t.part() == 1 ? "craft" : "drawers";
                    case OVEN -> "cook";
                    case FISHER -> "fish";
                    case FLAG_TABLE -> "flags";
                    default -> "lamp";
                };
            }
            message("station.mi_mod." + name);
        }
    }
}
