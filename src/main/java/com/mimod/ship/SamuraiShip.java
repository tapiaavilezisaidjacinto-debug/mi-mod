package com.mimod.ship;

import com.mimod.KatanaMod;
import com.mimod.furniture.Cooking;
import com.mimod.furniture.Fishing;
import com.mimod.furniture.Furniture;
import com.mimod.furniture.FurnitureBlock;
import com.mimod.furniture.Menus;
import com.mimod.workshop.ShipPart;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Barco grande: flota, se navega desde el timon y se puede caminar por su cubierta. */
public class SamuraiShip extends Entity {
    private static final EntityDataAccessor<Boolean> SAILS =
            SynchedEntityData.defineId(SamuraiShip.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ANCHORED =
            SynchedEntityData.defineId(SamuraiShip.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Float> YAW =
            SynchedEntityData.defineId(SamuraiShip.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<CompoundTag> LAYOUT =
            SynchedEntityData.defineId(SamuraiShip.class, EntityDataSerializers.COMPOUND_TAG);

    private static final EntityDataAccessor<CompoundTag> BUILD =
            SynchedEntityData.defineId(SamuraiShip.class, EntityDataSerializers.COMPOUND_TAG);

    private static final EntityDataAccessor<CompoundTag> FLAG =
            SynchedEntityData.defineId(SamuraiShip.class, EntityDataSerializers.COMPOUND_TAG);

    private final List<ShipModule> modules = new ArrayList<>();
    private CompoundTag parsed;     // ultimo dibujo recibido (cliente)

    private double speed;
    private float turnSpeed;
    private float damage;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;

    /** Posicion del barco la ultima vez que movimos a cada cosa de la cubierta. */
    private final Map<Entity, double[]> cargo = new HashMap<>();

    public SamuraiShip(EntityType<? extends SamuraiShip> type, Level level) {
        super(type, level);
        blocksBuilding = true;
        if (!level.isClientSide) {
            defaults();
            holdDefaults();
            syncLayout();
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SAILS, true);
        entityData.define(ANCHORED, false);
        entityData.define(YAW, 0.0F);
        entityData.define(LAYOUT, new CompoundTag());
        entityData.define(BUILD, new CompoundTag());
        entityData.define(FLAG, new CompoundTag());
    }

    // ---------- tu bandera ----------

    /** Vacio si el barco lleva la bandera de siempre. */
    public CompoundTag flag() {
        return entityData.get(FLAG);
    }

    private ItemStack flagItem() {
        ItemStack stack = new ItemStack(KatanaMod.CUSTOM_FLAG.get());
        stack.setTag(flag().copy());
        return stack;
    }

    private void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    public void hoistFlag(Player player, ItemStack held) {
        CompoundTag data = held.getTag();
        if (data == null || !com.mimod.flag.FlagData.valid(data.getByteArray("img"))) return;
        ItemStack old = flag().isEmpty() ? ItemStack.EMPTY : flagItem();
        entityData.set(FLAG, data.copy());
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
            if (!old.isEmpty()) give(player, old);
        }
        sound(SoundEvents.WOOL_PLACE, position().add(0, 6, 0));
        say(player, "flag_up");
    }

    public void removeFlag(Player player) {
        if (flag().isEmpty()) return;
        if (!player.getAbilities().instabuild) give(player, flagItem());
        entityData.set(FLAG, new CompoundTag());
        say(player, "flag_down");
    }

    // ---------- obra: el barco a medio construir ----------

    /** Verdadero mientras se esta armando tablon por tablon. */
    public boolean building() {
        return !entityData.get(BUILD).isEmpty();
    }

    /** Un bit por cada tablon puesto. */
    public long[] planks() {
        return entityData.get(BUILD).getLongArray("placed");
    }

    private void setPlanks(long[] placed) {
        CompoundTag tag = new CompoundTag();
        tag.putLongArray("placed", placed);
        entityData.set(BUILD, tag);
    }

    /** Deja solo el armazon, listo para clavar tablones. */
    public void startBuilding() {
        modules.clear();
        syncLayout();
        setPlanks(new long[(HullPlanks.COUNT + 63) / 64]);
    }

    public int placed(ShipPart part) {
        long[] placed = planks();
        int n = 0;
        for (int i = 0; i < HullPlanks.COUNT; i++) {
            if (HullPlanks.part(i) == part && HullPlanks.has(placed, i)) n++;
        }
        return n;
    }

    public void placePlank(ServerPlayer player, int index) {
        if (!building() || index < 0 || index >= HullPlanks.COUNT) return;
        if (!player.getInventory().contains(new ItemStack(KatanaMod.BLUEPRINT.get()))) {
            say(player, "need_plan");
            return;
        }
        long[] placed = planks().clone();
        ShipPart part = HullPlanks.part(index);
        ItemStack held = player.getMainHandItem();
        float[] c = HullPlanks.center(index);
        Vec3 at = toWorld(new Vec3(c[0], c[1], c[2]));
        if (!held.is(KatanaMod.partItem(part)) || !HullPlanks.free(placed, index, HullPlanks.current(placed))) return;
        if (player.getEyePosition().distanceToSqr(at) > (high(part) ? 34 * 34 : 16 * 16)) {
            say(player, "too_far");
            return;
        }
        boolean hadHull = HullPlanks.hullDone(placed);
        placed[index >> 6] |= 1L << (index & 63);
        setPlanks(placed);
        if (!player.getAbilities().instabuild) held.shrink(1);
        sound(SoundEvents.WOOD_PLACE, at);
        int total = 0;
        for (int i = 0; i < HullPlanks.COUNT; i++) {
            if (HullPlanks.has(placed, i)) total++;
        }
        if (total == HullPlanks.COUNT) {
            sound(SoundEvents.PLAYER_LEVELUP, at);
            launch(player);
        } else if (!hadHull && HullPlanks.hullDone(placed)) {
            sound(SoundEvents.PLAYER_LEVELUP, at);
            say(player, "hull_done");
        } else {
            player.displayClientMessage(Component.translatable("entity.mi_mod.samurai_ship.plank",
                    placed(part), part.needed, total, HullPlanks.COUNT), true);
        }
    }

    /** Con la cubierta entera ya se ven las lamparas de abajo y los cabrestantes. */
    public static boolean deckDone(long[] placed) {
        for (int i = 0; i < HullPlanks.COUNT; i++) {
            if (HullPlanks.part(i) == ShipPart.DECK && !HullPlanks.has(placed, i)) return false;
        }
        return true;
    }

    /** Mastiles, velas y banderas estan muy arriba. */
    public static boolean high(ShipPart part) {
        return part == ShipPart.MAST || part == ShipPart.SAIL || part == ShipPart.FLAG;
    }

    /** Puesta la ultima pieza, la obra pasa a ser un barco que navega, con tus decoraciones. */
    private void launch(ServerPlayer player) {
        entityData.set(BUILD, new CompoundTag());
        cargo.clear();
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                Component.translatable("entity.mi_mod.samurai_ship.sail_away")));
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                Component.translatable("entity.mi_mod.samurai_ship.finished")));
    }

    /** Desarmar la obra devuelve todos los tablones puestos. */
    private void dismantle(Player player) {
        for (ShipModule m : modules) {      // los muebles y lo que guardan se devuelven
            Containers.dropContents(level(), blockPosition().above(3), m.storage);
            if (!player.getAbilities().instabuild) spawnAtLocation(new ItemStack(KatanaMod.furnitureItem(m.type)), 3);
        }
        if (!player.getAbilities().instabuild) {
            for (ShipPart part : ShipPart.values()) {
                for (int left = placed(part); left > 0; left -= 64) {
                    ItemStack stack = new ItemStack(KatanaMod.partItem(part), Math.min(64, left));
                    if (!player.getInventory().add(stack)) player.drop(stack, false);
                }
            }
        }
        discard();
    }

    // ---------- muebles ----------

    private void defaults() {
        modules.clear();
        add(new ShipModule(0, Furniture.CHEST, -2.55F, -1.5F, 1, 0));
        add(new ShipModule(1, Furniture.CHEST, 2.55F, -1.5F, 3, 0));
        add(new ShipModule(2, Furniture.WORKBENCH, -2.55F, 3.0F, 1, 0));
        add(new ShipModule(3, Furniture.OVEN, 2.55F, 3.0F, 3, 0));
        add(new ShipModule(4, Furniture.FISHER, -2.6F, 5.5F, 3, 0));
    }

    /** Los muebles con los que empieza la bodega. */
    private void holdDefaults() {
        float[][] list = {
                // tipo, x, z, giro, nivel
                {0, -3.1F, 0.3F, 1, 1}, {0, -3.1F, 2.65F, 1, 1}, {0, -2.5F, 4.95F, 1, 1},
                {0, -3.1F, 2.65F, 1, 2}, {0, -2.5F, 4.95F, 1, 2},
                {1, 2.9F, -0.6F, 3, 1}, {2, 2.7F, 2.8F, 3, 1}};
        for (float[] d : list) {
            int id = 0;
            while (module(id) != null) id++;
            add(new ShipModule(id, Furniture.values()[(int) d[0]], d[1], d[2], (int) d[3], (int) d[4]));
        }
    }

    private void add(ShipModule module) {
        module.storage.validWhen(player -> isAlive() && modules.contains(module)
                && player.distanceToSqr(toWorld(module.toShip(Vec3.ZERO))) < 100);
        modules.add(module);
    }

    /** Lista de muebles (en el cliente se reconstruye cuando llega un cambio). */
    public List<ShipModule> modules() {
        if (level().isClientSide && parsed != entityData.get(LAYOUT)) {
            parsed = entityData.get(LAYOUT);
            modules.clear();
            ListTag list = parsed.getList("modules", 10);
            for (int i = 0; i < list.size(); i++) {
                ShipModule module = ShipModule.read(list.getCompound(i));
                module.shownState = list.getCompound(i).getInt("fs");
                module.shownProgress = list.getCompound(i).getInt("fp");
                modules.add(module);
            }
        }
        return modules;
    }

    public ShipModule module(int id) {
        for (ShipModule m : modules()) {
            if (m.id == id) return m;
        }
        return null;
    }

    private void syncLayout() {
        ListTag list = new ListTag();
        for (ShipModule m : modules) {
            CompoundTag tag = m.write();
            tag.putInt("fs", m.fishing.state());
            tag.putInt("fp", m.fishing.progress());
            list.add(tag);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("modules", list);
        entityData.set(LAYOUT, tag);
    }

    /** Solo la distribucion (sin objetos), para que viaje con el barco guardado como item. */
    public ListTag layout() {
        ListTag list = new ListTag();
        for (ShipModule m : modules) list.add(m.write());
        return list;
    }

    public void applyLayout(ListTag list) {
        modules.clear();
        for (int i = 0; i < list.size(); i++) add(ShipModule.read(list.getCompound(i)));
        syncLayout();
    }

    public boolean sailsOpen() {
        return entityData.get(SAILS);
    }

    public boolean anchored() {
        return entityData.get(ANCHORED);
    }

    /** Animaciones del cliente: viven con esta copia del barco, no se heredan de otra. */
    public Object clientRig;

    /** En el cliente el barco nunca se "duerme" aunque te alejes y vuelvas. */
    @Override
    public boolean isAlwaysTicking() {
        return level().isClientSide;
    }

    // ---------- balanceo ----------

    private static final float[] STILL = {0, 0, 0};
    private boolean afloat = true;

    /** Como se mece ahora: {subida en bloques, cabeceo, alabeo} (angulos en radianes). */
    public float[] motion(float partial) {
        if (!afloat || building()) return STILL;
        double t = level().getGameTime() + partial;
        double phase = getX() * 0.05 + getZ() * 0.03;
        // con buen tiempo apenas se mece; en tormenta, mucho
        float storm = level().getThunderLevel(1.0F);
        float k = 0.35F + 0.35F * level().getRainLevel(1.0F) + 1.6F * storm;
        float gust = storm * (float) Math.sin(t * 0.13 + phase);     // golpes de mar
        float heave = (float) (0.14 * Math.sin(t * 0.055 + phase + 0.7)) * k + 0.08F * gust;
        float pitch = (float) (0.026 * Math.sin(t * 0.045 + phase) + 0.009 * Math.sin(t * 0.081)) * k + 0.012F * gust;
        float roll = (float) (0.042 * Math.sin(t * 0.062 + phase + 1.3) + 0.012 * Math.sin(t * 0.11)) * k + 0.022F * gust;
        return new float[]{heave, pitch, roll};
    }

    /** Cuanto sube o baja un punto de la cubierta por el balanceo. */
    public double sway(double x, double z) {
        float[] m = motion(0);
        return m[0] - z * Math.sin(m[1]) + x * Math.sin(m[2]);
    }

    // ---------- coordenadas ----------

    public Vec3 toWorld(Vec3 local) {
        return local.yRot((float) -Math.toRadians(getYRot())).add(position());
    }

    public Vec3 toLocal(Vec3 world) {
        return world.subtract(position()).yRot((float) Math.toRadians(getYRot()));
    }

    // ---------- movimiento ----------

    @Override
    public void tick() {
        super.tick();
        if (damage > 0) damage -= 0.5F;

        if (level() instanceof ServerLevel server) {
            if (!building()) sail();                 // solo el servidor mueve el barco
            entityData.set(YAW, getYRot());
            fishing(server);
            if (tickCount % 4 == 0) lights(server);
        } else if (lerpSteps > 0) {
            float f = 1.0F / lerpSteps;
            setYRot(getYRot() + net.minecraft.util.Mth.wrapDegrees(entityData.get(YAW) - getYRot()) * f);
            setPos(getX() + (lerpX - getX()) * f, getY() + (lerpY - getY()) * f, getZ() + (lerpZ - getZ()) * f);
            lerpSteps--;
        } else {
            setYRot(entityData.get(YAW));
        }
        if (!afloat || tickCount % 10 == 1) afloat = waterSurface(getX(), getZ()) != null;
        carry();
        if (level().isClientSide && tickCount % 7 == 0) {   // humo del horno
            for (ShipModule m : modules()) {
                if (m.type != Furniture.OVEN) continue;
                Vec3 top = toWorld(m.toShip(new Vec3(0, 1.95, 0)));
                level().addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, top.x, top.y, top.z, 0, 0.03, 0);
            }
        }
    }

    private void sail() {
        LivingEntity captain = captain();
        double top = !sailsOpen() ? 0.22 : 0.45;
        Double surface = waterSurface(getX(), getZ());
        if (captain == null || anchored() || surface == null) {
            // sin capitan o con el ancla echada: frena enseguida
            speed *= 0.8;
            turnSpeed *= 0.6F;
            if (Math.abs(speed) < 0.01) speed = 0;
            if (Math.abs(turnSpeed) < 0.05F) turnSpeed = 0;
        } else {
            if (captain.zza > 0.01F) speed = Math.min(top, speed + 0.006);
            else if (captain.zza < -0.01F) speed = Math.max(-0.12, speed - 0.008);
            else speed *= 0.97;
            float side = captain.xxa > 0.01F ? 1 : captain.xxa < -0.01F ? -1 : 0;
            turnSpeed = turnSpeed * 0.9F - side * 0.18F;
        }

        float yaw = getYRot() + turnSpeed;
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        double x = getX() + ahead.x * speed, z = getZ() + ahead.z * speed;
        if (blocked(x, z, yaw)) {
            speed = 0;
            turnSpeed = 0;
            x = getX();
            z = getZ();
        } else {
            setYRot(yaw);
        }
        double y = getY();
        if (surface == null) y -= 0.3;                        // fuera del agua: cae
        else y += Math.max(-0.2, Math.min(0.12, (surface - ShipLayout.DRAFT - y) * 0.15));
        if (surface == null && !level().noCollision(this, getBoundingBox().move(0, -0.3, 0))) y = getY();
        setPos(x, y, z);
    }

    private void fishing(ServerLevel server) {
        for (ShipModule m : modules) {
            if (m.type != Furniture.FISHER || m.fishing.state() == Fishing.IDLE) continue;
            if (m.fishing.tick(server, toWorld(m.toShip(Vec3.ZERO)), lineInWater(m))) syncLayout();
        }
    }

    /** La cana solo sirve si su punta sale por la borda y debajo hay agua. */
    public boolean lineInWater(ShipModule m) {
        Vec3 tip = m.toShip(ShipModule.ROD_TIP);
        boolean outside = Math.abs(tip.x) > ShipLayout.halfWidth(tip.z) + 0.1
                || tip.z < ShipLayout.STERN || tip.z > ShipLayout.BOW;
        return outside && Fishing.waterUnder(level(), toWorld(tip)) != null;
    }

    /** El casco entero choca con la tierra, no solo el centro. */
    private boolean blocked(double x, double z, float yaw) {
        if (Math.abs(speed) < 0.001 && Math.abs(turnSpeed) < 0.01) return false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (double lz = ShipLayout.STERN; lz <= ShipLayout.BOW; lz += 2.9) {
            for (int s = -1; s <= 1; s += 2) {
                Vec3 p = new Vec3(s * ShipLayout.halfWidth(lz) * 0.85, 0, lz).yRot((float) -Math.toRadians(yaw));
                pos.set(x + p.x, getY() + 0.5, z + p.z);
                if (!level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()) return true;
            }
        }
        return false;
    }

    private Double waterSurface(double x, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = (int) Math.floor(getY()) + 6; y >= (int) Math.floor(getY()) - 2; y--) {
            pos.set(x, y, z);
            if (level().getFluidState(pos).is(FluidTags.WATER)) {
                return y + (double) level().getFluidState(pos).getHeight(level(), pos);
            }
        }
        return null;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpSteps = 3;
    }

    // ---------- cubierta solida ----------

    private void carry() {
        AABB area = new AABB(position(), position()).inflate(15, 0, 15).expandTowards(0, 12, 0);
        List<Entity> near = level().getEntities(this, area, e ->
                !e.isPassenger() && !e.isSpectator() && (e instanceof LivingEntity || e instanceof ItemEntity || e instanceof ExperienceOrb));
        cargo.keySet().removeIf(e -> !near.contains(e));
        for (Entity entity : near) {
            if (!level().isClientSide && evict(entity)) continue;
            if (entity instanceof Player) {
                // el jugador local se corrige al final del tick (ver ShipLocalPhysics)
                if (entity instanceof ServerPlayer player) allowStanding(player);
            } else if (entity instanceof LivingEntity && !level().isClientSide) {
                support(entity);
            }
        }
    }

    /** Objetos sueltos: se acomodan cuando ya todo se movio, para que no resbalen ni tiemblen. */
    public void settleLoose() {
        AABB area = new AABB(position(), position()).inflate(15, 0, 15).expandTowards(0, 12, 0);
        for (Entity entity : level().getEntities(this, area,
                e -> e instanceof ItemEntity || e instanceof ExperienceOrb)) {
            support(entity);
            if (!level().isClientSide && entity instanceof ItemEntity item && cargo.containsKey(item)) pickUp(item);
        }
    }

    /** Sobre el barco, basta con estar al lado del objeto para recogerlo. */
    private void pickUp(ItemEntity item) {
        for (Player player : level().players()) {
            if (item.isAlive() && player.isAlive() && !player.isSpectator()
                    && player.getBoundingBox().inflate(1.1, 1.0, 1.1).intersects(item.getBoundingBox())) {
                item.playerTouch(player);   // respeta la espera al soltarlo
            }
        }
    }

    public void support(Entity entity) {
        if (building()) {
            standOnWork(entity);
            return;
        }
        double[] before = cargo.remove(entity);
        // los objetos no se arrastran en el cliente: su sitio lo manda el servidor,
        // si no, se verian donde no estan y no se podrian recoger
        boolean loose = entity instanceof ItemEntity || entity instanceof ExperienceOrb;
        if (before != null && !(loose && level().isClientSide)) {
            // mover con el barco lo que habia avanzado y girado
            float turn = net.minecraft.util.Mth.wrapDegrees(getYRot() - (float) before[3]);
            Vec3 offset = entity.position().subtract(before[0], before[1], before[2])
                    .yRot((float) -Math.toRadians(turn));
            entity.setPos(position().add(offset));
            entity.setYRot(entity.getYRot() + turn);
            entity.setYHeadRot(entity.getYHeadRot() + turn);
        }

        Vec3 p = toLocal(entity.position());
        if (p.z < ShipLayout.STERN - 1.6 || p.z > ShipLayout.BOW + 1.6) return;
        if (before == null && blockOutside(entity, p)) return;
        if (p.z < ShipLayout.STERN - 0.3 || p.z > ShipLayout.BOW) return;
        boolean aboard = before != null;
        double x = p.x, z = p.z, sway = sway(x, z), y = p.y - sway;   // y sin contar el balanceo
        double deck = ShipLayout.deck(z), half = ShipLayout.halfWidth(z) - 0.25;
        if (y > deck + 8) return;

        boolean stairs = ShipLayout.onStairs(x, z), hatch = ShipLayout.overHatch(x, z);
        boolean inHold = z > ShipLayout.HOLD_STERN - 0.2 && z < ShipLayout.HOLD_BOW + 0.2;
        // caer desde arriba nunca atraviesa la cubierta
        boolean fromAbove = !aboard && !hatch && entity.yOld - getY() - sway >= deck - 0.05;
        boolean below = inHold && !fromAbove && y < deck - 0.6
                && Math.abs(x) < ShipLayout.holdHalf(z) + (aboard ? 0.6 : -0.3)
                // lo que cae rapido dentro de la bodega tampoco atraviesa el suelo
                && (y >= ShipLayout.HOLD_FLOOR - (aboard ? 0.8 : 0.1)
                        || entity.yOld - getY() - sway >= ShipLayout.HOLD_FLOOR - 0.05);

        // quien estaba abajo sigue abajo aunque salte: solo se sale por la escotilla
        boolean wasUnder = before != null && before.length > 4 && before[4] > 0;
        if (wasUnder && inHold && !hatch && !stairs && y < deck - 0.05 && Math.abs(x) < ShipLayout.holdHalf(z) + 0.6) {
            if (z > -4.5 && z < -1.5 && Math.abs(x) < 1.4 && y > ShipLayout.HOLD_FLOOR + 0.3) {
                x = Math.signum(x) * 0.75;      // el pasamanos de la escalera
                stairs = true;
            } else {
                below = true;
            }
        }

        if (below) {
            double wall = ShipLayout.holdHalf(z) - 0.3;
            x = Math.max(-wall, Math.min(wall, x));
            z = Math.max(ShipLayout.HOLD_STERN + 0.3, Math.min(ShipLayout.HOLD_BOW - 0.3, z));
        } else {
            if (Math.abs(x) > half) {
                if (aboard && y < deck + 1.0 && y > deck - 0.7) x = Math.signum(x) * half;   // barandal
                else return;
            }
        }

        // muebles y cosas fijas: no se atraviesan
        for (double mast : ShipLayout.MASTS) {
            double dz = z - mast, d = Math.sqrt(x * x + dz * dz);
            if (d < 0.75 && d > 0.001) {
                x = x / d * 0.75;
                z = mast + dz / d * 0.75;
            }
        }
        for (ShipModule m : modules()) {
            if (ShipLayout.hanging(m.level)) continue;      // cuelgan, no estorban el paso
            double[] out = pushOut(x, y, z, m.box());
            x = out[0];
            z = out[1];
        }
        for (ShipLayout.Station s : ShipLayout.Station.values()) {
            if (s == ShipLayout.Station.HELM || s == ShipLayout.Station.REST) continue;
            double[] out = pushOut(x, y, z, s.box());
            x = out[0];
            z = out[1];
        }
        for (double[] s : ShipLayout.HOLD_SOLIDS) {
            double[] out = pushOut(x, y, z, new AABB(s[0], ShipLayout.HOLD_FLOOR, s[1], s[2], ShipLayout.HOLD_FLOOR + 1.0, s[3]));
            x = out[0];
            z = out[1];
        }

        // el piso mas alto que quede a un paso
        double floor = below ? ShipLayout.HOLD_FLOOR : Double.NaN;
        if (ShipLayout.onStairs(x, z)) {
            double step = ShipLayout.stairY(z);
            if (step <= y + 0.6) floor = Double.isNaN(floor) ? step : Math.max(floor, step);
        }
        double top = ShipLayout.deck(z);
        if (!ShipLayout.overHatch(x, z) && (top <= y + 0.6 || fromAbove)) floor = Double.isNaN(floor) ? top : Math.max(floor, top);
        if (Double.isNaN(floor)) {
            if (below || ShipLayout.onStairs(x, z) && y >= ShipLayout.HOLD_FLOOR - 0.3) floor = ShipLayout.HOLD_FLOOR;
            else if (ShipLayout.overHatch(x, z) && y >= top - 0.6) floor = top;
            else return;        // buceando bajo el casco: no hay piso que lo suba
        }

        Vec3 motion = entity.getDeltaMovement();
        if (below && !ShipLayout.overHatch(x, z) && (motion.y > 0 && y + 1.8 > top - 0.1 || y + 1.5 > top)) {   // techo
            y = Math.max(floor, top - 1.9);
            motion = new Vec3(motion.x, 0, motion.z);
            entity.setDeltaMovement(motion);
        }
        // si ya estaba a bordo, sigue pegado al piso cuando este baja
        boolean item = entity instanceof ItemEntity, grounded = false;
        if (motion.y <= (item ? 0.1 : 0) && (y <= floor + 0.02 || (aboard && y - floor < 0.3))) {
            y = floor;
            grounded = true;
            // un objeto en el piso se queda quieto donde cayo
            double grip = item ? 0 : entity instanceof ExperienceOrb ? 0.6 : 1;
            entity.setDeltaMovement(motion.x * grip, 0, motion.z * grip);
            entity.setOnGround(true);
            entity.fallDistance = 0;
        }
        entity.setPos(toWorld(new Vec3(x, y + sway(x, z), z)));
        if (loose && !level().isClientSide) entity.hasImpulse = true;    // enviar la posicion ya
        boolean under = inHold && y < ShipLayout.deck(z) - 0.6 || wasUnder && !grounded && y < ShipLayout.deck(z) - 0.05;
        cargo.put(entity, new double[]{getX(), getY(), getZ(), getYRot(), under ? 1 : 0});
    }

    /** En la obra es solido todo lo que ya se clavo (y los muebles); por los huecos si se pasa. */
    private void standOnWork(Entity entity) {
        cargo.remove(entity);
        Vec3 start = toLocal(entity.position());
        long[] placed = planks();
        if (start.z < ShipLayout.STERN - 2 || start.z > ShipLayout.BOW + 2 || Math.abs(start.x) > 7) return;
        double r = entity.getBbWidth() / 2.0, h = entity.getBbHeight();
        Vec3 p = start;

        // cascos, popa, barandas y celosias: sacar al cuerpo por el camino mas corto
        for (int i = 0; i < HullPlanks.COUNT; i++) {
            if (!HullPlanks.has(placed, i) || Math.abs(HullPlanks.center(i)[2] - p.z) > 4) continue;
            for (AABB box : HullWalls.of(i)) p = pushBody(p, r, h, box);
        }
        for (ShipModule m : modules()) {
            if (ShipLayout.hanging(m.level)) continue;
            double[] out = pushOut(p.x, p.y, p.z, m.box());
            p = new Vec3(out[0], p.y, out[1]);
        }
        // literas, mesa, cajas y barriles de la bodega: aparecen al cerrar el casco
        if (HullPlanks.hullDone(placed) && p.y < ShipLayout.deck(p.z) - 0.6) {
            for (double[] s : ShipLayout.HOLD_SOLIDS) {
                double[] out = pushOut(p.x, p.y, p.z, new AABB(s[0], ShipLayout.HOLD_FLOOR, s[1], s[2], ShipLayout.HOLD_FLOOR + 1.0, s[3]));
                p = new Vec3(out[0], p.y, out[1]);
            }
        }

        double y = p.y, before = Math.max(y, entity.yOld - getY()), floor = Double.NaN;
        for (float[] f : HullPlanks.FLOORS) {
            if (!HullPlanks.has(placed, (int) f[0]) || p.x < f[1] || p.x > f[2] || p.z < f[3] || p.z > f[4]) continue;
            double top = f[5] < 0 ? ShipLayout.deck(p.z) : f[5];
            // se sube un escalon o se cae encima; desde abajo no se salta al piso de arriba
            if ((top <= y + 0.6 || before >= top - 0.05) && (Double.isNaN(floor) || top > floor)) floor = top;
        }
        if (Double.isNaN(floor) && HullPlanks.hullDone(placed) && p.z > ShipLayout.HOLD_STERN && p.z < ShipLayout.HOLD_BOW
                && Math.abs(p.x) < ShipLayout.holdHalf(p.z) && y < ShipLayout.deck(p.z) - 0.6
                && before >= ShipLayout.HOLD_FLOOR - 0.1) {
            floor = ShipLayout.HOLD_FLOOR;
        }

        Vec3 motion = entity.getDeltaMovement();
        boolean item = entity instanceof ItemEntity;
        boolean stand = !Double.isNaN(floor) && motion.y <= (item ? 0.1 : 0) && y <= floor + 0.02;
        if (stand) p = new Vec3(p.x, floor, p.z);
        if (p.distanceToSqr(start) < 1.0E-8 && !stand) return;

        Vec3 pushed = toWorld(new Vec3(p.x, start.y, p.z)).subtract(toWorld(start));
        double rise = p.y - start.y;
        if (pushed.lengthSqr() > 1.0E-8) {      // quitar la velocidad que iba contra la madera
            Vec3 normal = pushed.normalize();
            double into = motion.dot(normal);
            if (into < 0) motion = motion.subtract(normal.scale(into));
        }
        if (stand) {
            double grip = item ? 0 : 1;
            motion = new Vec3(motion.x * grip, 0, motion.z * grip);
            entity.setOnGround(true);
            entity.fallDistance = 0;
        } else if (rise > 1.0E-4 && motion.y < 0) {
            motion = new Vec3(motion.x, 0, motion.z);
            entity.setOnGround(true);
            entity.fallDistance = 0;
        } else if (rise < -1.0E-4 && motion.y > 0) {
            motion = new Vec3(motion.x, 0, motion.z);
        }
        entity.setDeltaMovement(motion);
        entity.setPos(toWorld(p));
        if ((item || entity instanceof ExperienceOrb) && !level().isClientSide) entity.hasImpulse = true;
        cargo.put(entity, new double[]{getX(), getY(), getZ(), getYRot()});
    }

    /** Si el cuerpo (radio r, alto h, pies en p) se mete en la caja, lo saca por donde menos se hundio. */
    private static Vec3 pushBody(Vec3 p, double r, double h, AABB box) {
        double left = p.x + r - box.minX, right = box.maxX - (p.x - r);
        double down = p.y + h - box.minY, up = box.maxY - p.y;
        double back = p.z + r - box.minZ, front = box.maxZ - (p.z - r);
        if (left <= 0 || right <= 0 || down <= 0 || up <= 0 || back <= 0 || front <= 0) return p;
        double dx = left < right ? -left : right;
        double dy = down < up ? -down : up;
        double dz = back < front ? -back : front;
        if (dy > 0.6) dy = 99;      // no se trepa por la pared
        if (Math.abs(dy) <= Math.abs(dx) && Math.abs(dy) <= Math.abs(dz)) return p.add(0, dy, 0);
        return Math.abs(dx) <= Math.abs(dz) ? p.add(dx, 0, 0) : p.add(0, 0, dz);
    }

    /** Los peces y calamares que aparecen dentro del casco salen por debajo de la quilla. */
    private boolean evict(Entity entity) {
        if (!(entity instanceof net.minecraft.world.entity.animal.WaterAnimal)) return false;
        Vec3 p = toLocal(entity.position());
        double h = entity.getBbHeight();
        if (p.z <= ShipLayout.STERN || p.z >= ShipLayout.BOW || p.y < 0.1 || p.y > ShipLayout.deck(p.z)
                || Math.abs(p.x) >= HullShape.half(p.z, p.y, p.y + h)) return false;
        Vec3 under = toWorld(new Vec3(p.x, -h - 0.4, p.z));
        if (!level().getFluidState(BlockPos.containing(under)).is(FluidTags.WATER)) return false;
        entity.teleportTo(under.x, under.y, under.z);
        return true;
    }

    /** Si en la obra ya esta lo que sostiene un mueble en ese sitio. */
    public boolean supports(float x, float z, int level) {
        if (!building()) return true;
        long[] placed = planks();
        if (level == 1 || level == 2) return HullPlanks.hullDone(placed);
        if (level == ShipLayout.ROOF) {
            for (int i = HullPlanks.HULL; i < HullPlanks.COUNT; i++) {
                float[] c = HullPlanks.center(i);
                if (HullPlanks.part(i) == ShipPart.ROOF && HullPlanks.has(placed, i)
                        && Math.abs(c[2] - z) < 1.2 && c[0] * x >= 0) return true;
            }
            return false;
        }
        for (float[] f : HullPlanks.FLOORS) {   // cubierta (o debajo de ella, si cuelga)
            if (f[5] < 0 && HullPlanks.has(placed, (int) f[0]) && x >= f[1] && x <= f[2] && z >= f[3] && z <= f[4]) return true;
        }
        return false;
    }

    /** Clic derecho en la obra con la mano libre: subir a lo que ya esta construido. */
    private InteractionResult climb(Player player) {
        long[] placed = planks();
        Vec3 here = toLocal(player.position()), to = null;
        for (float[] f : HullPlanks.FLOORS) {
            if (f[5] >= 0 || !HullPlanks.has(placed, (int) f[0])) continue;
            double x = (f[1] + f[2]) / 2, z = (f[3] + f[4]) / 2;
            Vec3 at = new Vec3(x, ShipLayout.deck(z) + 0.1, z);
            if (to == null || at.distanceToSqr(here) < to.distanceToSqr(here)) to = at;
        }
        if (to == null && HullPlanks.hullDone(placed)) to = new Vec3(1.0, ShipLayout.HOLD_FLOOR + 0.1, -3);
        if (to == null) return InteractionResult.PASS;
        if (!level().isClientSide) {
            Vec3 at = toWorld(to);
            player.teleportTo(at.x, at.y, at.z);
            player.fallDistance = 0;
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Quien viene de fuera (nadando) choca con el casco antes de entrar en el. */
    private boolean blockOutside(Entity entity, Vec3 p) {
        double sway = sway(p.x, p.z), y = p.y - sway, height = entity.getBbHeight();
        double deck = ShipLayout.deck(p.z);
        if (y >= deck - 1.1 || y + height < 0.1) return false;
        // dentro de la bodega o en la escalera no es "fuera"
        if (y >= ShipLayout.HOLD_FLOOR - 0.1 && Math.abs(p.x) <= ShipLayout.holdHalf(p.z) - 0.1
                && p.z > ShipLayout.HOLD_STERN && p.z < ShipLayout.HOLD_BOW) return false;
        if (ShipLayout.onStairs(p.x, p.z) && y > ShipLayout.HOLD_FLOOR - 0.1) return false;
        // nadando, el cuerpo se ve mas largo que su caja de choque
        double margin = entity.getBbWidth() / 2
                + (entity instanceof LivingEntity living && living.isVisuallySwimming() ? 0.55 : 0.15);
        double top = Math.min(y + height, deck - 0.2);
        if (free(p.x, p.z, y, top, margin)) return true;    // no lo toca
        // salir por el camino mas corto: de lado, hacia proa o popa, o por debajo
        double x = p.x, z = p.z, ny = p.y;
        double best = ShipLayout.deck(p.z) + 8;
        double side = ShipLayout.halfWidth(p.z) + margin + 0.6;
        for (double d = 0.02; d <= side; d += 0.02) {
            double nx = p.x + (p.x >= 0 ? d : -d);
            if (free(nx, p.z, y, top, margin)) {
                x = nx;
                best = d;
                break;
            }
        }
        for (double d = 0.05; d < best; d += 0.05) {
            if (free(p.x, p.z - d, y, top, margin)) {
                x = p.x;
                z = p.z - d;
                best = d;
            } else if (free(p.x, p.z + d, y, top, margin)) {
                x = p.x;
                z = p.z + d;
                best = d;
            }
        }
        double under = y + height - 0.05;      // buceando contra la quilla
        if (under < best) {
            x = p.x;
            z = p.z;
            ny = p.y - under;
        }
        entity.setPos(toWorld(new Vec3(x, ny, z)));
        // y quitar la velocidad que iba contra la madera
        Vec3 out = toWorld(new Vec3(x, ny, z)).subtract(toWorld(p));
        Vec3 motion = entity.getDeltaMovement();
        double length = out.length();
        if (length > 1.0E-4) {
            Vec3 normal = out.scale(1 / length);
            double into = motion.dot(normal);
            if (into < 0) entity.setDeltaMovement(motion.subtract(normal.scale(into)));
        }
        return true;
    }

    private static boolean free(double x, double z, double y0, double y1, double margin) {
        double half = HullShape.half(z, y0, y1);
        // la proa y la popa tambien guardan distancia
        half = Math.max(half, Math.max(HullShape.half(z - margin, y0, y1), HullShape.half(z + margin, y0, y1)));
        return half <= 0.01 || Math.abs(x) >= half + margin - 1.0E-6;
    }

    private static double[] pushOut(double x, double y, double z, AABB box) {
        if (y >= box.maxY + 0.35 || y + 1.8 <= box.minY) return new double[]{x, z};
        double cx = (box.minX + box.maxX) / 2, cz = (box.minZ + box.maxZ) / 2;
        double inX = (box.maxX - box.minX) / 2 + 0.3 - Math.abs(x - cx);
        double inZ = (box.maxZ - box.minZ) / 2 + 0.3 - Math.abs(z - cz);
        if (inX <= 0 || inZ <= 0) return new double[]{x, z};
        if (inX < inZ) return new double[]{x + (x >= cx ? inX : -inX), z};
        return new double[]{x, z + (z >= cz ? inZ : -inZ)};
    }

    /** Evita que el servidor expulse por "volar" a quien esta de pie en cubierta. */
    private void allowStanding(ServerPlayer player) {
        Vec3 p = toLocal(player.position());
        boolean on = p.z > ShipLayout.STERN - 1 && p.z < ShipLayout.BOW
                && Math.abs(p.x) < ShipLayout.halfWidth(p.z) + 0.3
                && p.y > 0.5 && p.y < ShipLayout.deck(p.z) + 4.5;
        if (on && !player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.getPersistentData().putBoolean(ShipEvents.ON_DECK, true);
        }
        if (on) player.getPersistentData().putLong(ShipEvents.ON_DECK_TIME, level().getGameTime());
    }

    // ---------- timon ----------

    /** No se declara "conductor": asi el cliente no mueve el barco por su cuenta. */
    public LivingEntity captain() {
        return getFirstPassenger() instanceof LivingEntity living ? living : null;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        speed = 0;              // al soltar el timon el barco se detiene
        turnSpeed = 0;
    }

    @Override
    protected boolean canAddPassenger(Entity entity) {
        return entity instanceof Player && getPassengers().isEmpty();
    }

    @Override
    public boolean shouldRiderSit() {
        return false;   // el capitan va de pie
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        Vec3 p = toWorld(new Vec3(0, ShipLayout.deck(-9.5) + 0.35 + sway(0, -9.5), -9.5));
        move.accept(passenger, p.x, p.y, p.z);
        float turn = net.minecraft.util.Mth.wrapDegrees(getYRot() - yRotO);
        passenger.setYRot(passenger.getYRot() + turn);
        passenger.setYHeadRot(passenger.getYHeadRot() + turn);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return toWorld(new Vec3(0, ShipLayout.deck(-9.5) + 0.1, -9.5));
    }

    // ---------- interaccion ----------

    /** Clic derecho en el casco (desde el agua o un muelle): subir a bordo. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        // con tu bandera en la mano el clic es para izarla, no para subir
        if (player.getItemInHand(hand).is(KatanaMod.CUSTOM_FLAG.get())) return InteractionResult.PASS;
        if (building()) {
            return player.getItemInHand(hand).isEmpty() && player.isInWater() ? climb(player) : InteractionResult.PASS;
        }
        Vec3 p = toLocal(player.position());
        if (p.z > ShipLayout.STERN && p.z < ShipLayout.BOW && Math.abs(p.x) < ShipLayout.halfWidth(p.z)
                && p.y - sway(p.x, p.z) > 0.4) return InteractionResult.PASS;   // ya esta a bordo
        if (!level().isClientSide) {
            Vec3 deck = toWorld(new Vec3(1.0, ShipLayout.deck(-3) + 0.1, -3));
            player.teleportTo(deck.x, deck.y, deck.z);
            player.fallDistance = 0;
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void say(Player player, String key) {
        player.displayClientMessage(Component.translatable("entity.mi_mod.samurai_ship." + key), true);
    }

    private void sound(net.minecraft.sounds.SoundEvent sound, Vec3 at) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    private void chain(SoundEvent sound, Vec3 at) {
        sound(sound, at);
    }

    /** El jugador uso una cosa fija de la cubierta (lado servidor). */
    public void use(ServerPlayer player, ShipLayout.Station station) {
        if (building()) return;
        Vec3 at = toWorld(station.local()).add(0, 0.6, 0);
        boolean captain = player.getVehicle() == this
                && (station == ShipLayout.Station.ANCHOR || station == ShipLayout.Station.SAILS);
        if (!captain && (player.distanceToSqr(at) > 64 || player.isPassenger())) return;
        switch (station) {
            case HELM -> {
                if (player.startRiding(this)) say(player, "helm");
            }
            case REST, BUNK_LEFT, BUNK_RIGHT -> rest(player);
            case ANCHOR -> {
                entityData.set(ANCHORED, !anchored());
                chain(SoundEvents.CHAIN_PLACE, at);
                say(player, anchored() ? "anchor_down" : "anchor_up");
            }
            case SAILS -> {
                entityData.set(SAILS, !sailsOpen());
                sound(SoundEvents.ARMOR_EQUIP_LEATHER, at);
                say(player, sailsOpen() ? "open" : "closed");
            }
        }
    }

    /** El jugador uso un mueble; part 1 = encima de la mesa. */
    public void useModule(ServerPlayer player, int id, int part) {
        ShipModule m = module(id);
        if (m == null || player.isPassenger()) return;
        Vec3 at = toWorld(m.toShip(new Vec3(0, 0.6, 0)));
        if (player.distanceToSqr(at) > 64) return;
        switch (m.type) {
            case CHEST -> Menus.chest(player, m.storage);
            case WORKBENCH -> {
                if (part == 1) {
                    Menus.crafting(player, BlockPos.containing(at),
                            who -> isAlive() && who.distanceToSqr(toWorld(m.toShip(Vec3.ZERO))) < 100);
                } else {
                    Menus.drawers(player, m.storage);
                }
            }
            case OVEN -> Cooking.cook(player);
            case FLAG_TABLE -> Menus.flags(player,
                    who -> isAlive() && who.distanceToSqr(toWorld(m.toShip(Vec3.ZERO))) < 100);
            case FISHER -> {
                if (m.fishing.click(player, lineInWater(m))) syncLayout();
            }
            default -> {    // lamparas
                m.lit = !m.lit;
                sound(m.lit ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.CANDLE_EXTINGUISH, at);
                syncLayout();
            }
        }
    }

    private void rest(ServerPlayer player) {
        player.heal(player.getMaxHealth());
        ServerLevel server = player.serverLevel();
        if (server.isNight()) {
            server.setDayTime((server.getDayTime() / 24000L + 1) * 24000L);
            say(player, "slept");
        } else {
            say(player, "rested");
        }
    }

    // ---------- modo editor ----------

    private static boolean editing(ServerPlayer player) {
        return player.getMainHandItem().is(KatanaMod.BLUEPRINT.get());
    }

    private boolean carriesChest(ShipModule m) {
        if (m.level != 1) return false;
        for (ShipModule o : modules) {
            if (o.level == 2 && Math.abs(o.x - m.x) < 0.05 && Math.abs(o.z - m.z) < 0.05) return true;
        }
        return false;
    }

    public void move(ServerPlayer player, int id, float x, float z, int rot, int level) {
        ShipModule m = module(id);
        if (m == null || !editing(player) || player.distanceToSqr(toWorld(new Vec3(x, ShipLayout.base(level, x, z), z))) > 144
                || !supports(x, z, level) || !ShipLayout.canPlace(modules, m.type, x, z, rot, level, id)) return;
        if (carriesChest(m)) {
            say(player, "top_first");
            return;
        }
        m.level = level;
        m.x = x;
        m.z = z;
        m.rot = rot & 3;
        m.fishing.reset();          // al moverla se recoge el sedal
        sound(SoundEvents.WOOD_PLACE, toWorld(m.toShip(Vec3.ZERO)));
        syncLayout();
    }

    public void place(ServerPlayer player, float x, float z, int rot, int level) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof FurnitureBlock block)) return;
        if (!supports(x, z, level) || modules.size() >= ShipLayout.MAX_MODULES || player.distanceToSqr(toWorld(new Vec3(x, ShipLayout.base(level, x, z), z))) > 144
                || !ShipLayout.canPlace(modules, block.type, x, z, rot, level, -1)) return;
        int id = 0;
        while (module(id) != null) id++;
        ShipModule m = new ShipModule(id, block.type, x, z, rot, level);
        add(m);
        if (!player.getAbilities().instabuild) held.shrink(1);
        sound(SoundEvents.WOOD_PLACE, toWorld(m.toShip(Vec3.ZERO)));
        syncLayout();
    }

    public void take(ServerPlayer player, int id) {
        ShipModule m = module(id);
        if (m == null || !editing(player) || player.distanceToSqr(toWorld(m.toShip(Vec3.ZERO))) > 144) return;
        if (!m.storage.isEmpty()) {
            say(player, "not_empty");
            return;
        }
        if (carriesChest(m)) {
            say(player, "top_first");
            return;
        }
        modules.remove(m);
        if (!player.getAbilities().instabuild) {
            ItemStack stack = new ItemStack(KatanaMod.furnitureItem(m.type));
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
        sound(SoundEvents.WOOD_BREAK, toWorld(m.toShip(Vec3.ZERO)));
        syncLayout();
    }

    // ---------- luz de las lamparas ----------

    /** Bloques de luz invisibles que acompanan a las lamparas del barco. */
    private final Map<BlockPos, Integer> lights = new HashMap<>();

    private void lights(ServerLevel server) {
        Map<BlockPos, Integer> wanted = new HashMap<>();
        for (ShipModule m : modules) {
            if (!m.type.lamp || !m.lit || wanted.size() >= 12) continue;
            BlockPos pos = BlockPos.containing(toWorld(m.toShip(new Vec3(0, 1.0, 0))));
            wanted.merge(pos, m.type.light, Math::max);
        }
        for (var it = lights.keySet().iterator(); it.hasNext(); ) {
            BlockPos pos = it.next();
            if (wanted.containsKey(pos) || !server.isLoaded(pos)) continue;
            if (server.getBlockState(pos).is(Blocks.LIGHT)) server.removeBlock(pos, false);
            it.remove();
        }
        wanted.forEach((pos, level) -> {
            if (!server.isLoaded(pos)) return;
            boolean ours = lights.containsKey(pos) && server.getBlockState(pos).is(Blocks.LIGHT);
            if (!ours && !server.getBlockState(pos).isAir()) return;
            if (ours && lights.get(pos).equals(level)) return;
            server.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level), 2);
            lights.put(pos, level);
        });
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel server && reason.shouldDestroy()) {
            for (BlockPos pos : lights.keySet()) {
                if (server.getBlockState(pos).is(Blocks.LIGHT)) server.removeBlock(pos, false);
            }
            lights.clear();
        }
        super.remove(reason);
    }

    // ---------- vida y guardado ----------

    private boolean insideHold(Player player) {
        Vec3 p = toLocal(player.position());
        return p.z > ShipLayout.HOLD_STERN - 0.5 && p.z < ShipLayout.HOLD_BOW + 0.5
                && Math.abs(p.x) < ShipLayout.holdHalf(p.z) + 0.3 && p.y > 0.6 && p.y < ShipLayout.deck(p.z) - 0.4;
    }

    /** Solo se rompe golpeandolo agachado, para no perderlo sin querer. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return true;
        if (!(source.getEntity() instanceof Player player) || !player.isShiftKeyDown()) return false;
        if (building()) {   // la obra solo se desarma con el plano en la mano
            if (!player.getMainHandItem().is(KatanaMod.BLUEPRINT.get())) return false;
            damage += amount * 10;
            if (player.getAbilities().instabuild || damage > 60) dismantle(player);
            return true;
        }
        if (insideHold(player)) return false;      // desde la bodega no se rompe sin querer
        damage += amount * 10;
        if (player.getAbilities().instabuild || damage > 60) {
            for (ShipModule m : modules) Containers.dropContents(level(), blockPosition().above(3), m.storage);
            if (!player.getAbilities().instabuild) {
                ItemStack stack = new ItemStack(KatanaMod.SHIP_ITEM.get());
                stack.getOrCreateTag().put("Layout", layout());
                spawnAtLocation(stack, 3);
                if (!flag().isEmpty()) spawnAtLocation(flagItem(), 3);
            }
            discard();
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(building() ? KatanaMod.BLUEPRINT.get() : KatanaMod.SHIP_ITEM.get());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(16.0, 28.0, 16.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("sails", sailsOpen());
        tag.putBoolean("anchored", anchored());
        ListTag list = new ListTag();
        for (ShipModule m : modules) {
            CompoundTag entry = m.write();
            entry.put("items", m.storage.save());
            list.add(entry);
        }
        tag.put("modules", list);
        tag.putLongArray("lights", lights.keySet().stream().mapToLong(BlockPos::asLong).toArray());
        tag.putBoolean("hold", true);
        if (!flag().isEmpty()) tag.put("flag", flag().copy());
        if (building()) tag.putLongArray("planks", planks());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(SAILS, !tag.contains("sails") || tag.getBoolean("sails"));
        entityData.set(ANCHORED, tag.getBoolean("anchored"));
        entityData.set(YAW, getYRot());
        if (tag.contains("flag")) entityData.set(FLAG, tag.getCompound("flag"));
        if (tag.contains("planks")) setPlanks(java.util.Arrays.copyOf(tag.getLongArray("planks"), (HullPlanks.COUNT + 63) / 64));
        lights.clear();
        for (long packed : tag.getLongArray("lights")) lights.put(BlockPos.of(packed), 0);
        if (tag.contains("modules")) {
            modules.clear();
            ListTag list = tag.getList("modules", 10);
            for (int i = 0; i < list.size(); i++) {
                ShipModule m = ShipModule.read(list.getCompound(i));
                m.storage.load(list.getCompound(i).getList("items", 10));
                add(m);
            }
        } else {                    // barcos de la version anterior
            defaults();
            modules.get(0).storage.load(tag.getList("left", 10));
            modules.get(1).storage.load(tag.getList("right", 10));
            modules.get(2).storage.load(tag.getList("drawers", 10));
        }
        if (!tag.getBoolean("hold")) holdDefaults();     // barcos sin bodega todavia
        syncLayout();
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
