package com.mimod.ship;

import com.mimod.KatanaMod;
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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Barco grande: flota, se navega desde el timon y se puede caminar por su cubierta. */
public class SamuraiShip extends Entity {
    private static final EntityDataAccessor<Boolean> SAILS =
            SynchedEntityData.defineId(SamuraiShip.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ANCHORED =
            SynchedEntityData.defineId(SamuraiShip.class, EntityDataSerializers.BOOLEAN);

    public final SimpleContainer leftChest = new SimpleContainer(54);
    public final SimpleContainer rightChest = new SimpleContainer(54);
    public final SimpleContainer drawers = new SimpleContainer(18);

    private double speed;
    private float turnSpeed;
    private float damage;
    private int fishCooldown;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw;

    /** Posicion del barco la ultima vez que movimos a cada cosa de la cubierta. */
    private final Map<Entity, double[]> cargo = new HashMap<>();

    public SamuraiShip(EntityType<? extends SamuraiShip> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SAILS, true);
        entityData.define(ANCHORED, false);
    }

    public boolean sailsOpen() {
        return entityData.get(SAILS);
    }

    public boolean anchored() {
        return entityData.get(ANCHORED);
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
        if (fishCooldown > 0) fishCooldown--;

        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            sail();
        } else if (lerpSteps > 0) {
            double f = 1.0 / lerpSteps;
            setYRot(getYRot() + net.minecraft.util.Mth.wrapDegrees(lerpYaw - getYRot()) * (float) f);
            setPos(getX() + (lerpX - getX()) * f, getY() + (lerpY - getY()) * f, getZ() + (lerpZ - getZ()) * f);
            lerpSteps--;
        }
        carry();
        if (level().isClientSide && tickCount % 7 == 0) {   // humo del horno
            Vec3 top = toWorld(ShipLayout.Station.COOK.local().add(0, 1.95, 0));
            level().addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, top.x, top.y, top.z, 0, 0.03, 0);
        }
    }

    private void sail() {
        float forward = 0;
        float side = 0;
        if (getControllingPassenger() instanceof Player captain) {
            forward = captain.zza;
            side = captain.xxa;
        }
        Double surface = waterSurface(getX(), getZ());
        double top = !sailsOpen() ? 0.22 : 0.45;
        if (anchored() || surface == null) {
            speed *= 0.8;
            turnSpeed *= 0.7F;
        } else {
            if (forward > 0) speed = Math.min(top, speed + 0.006);
            else if (forward < 0) speed = Math.max(-0.12, speed - 0.008);
            else speed *= 0.98;
            turnSpeed = turnSpeed * 0.9F - side * 0.18F;
        }

        float yaw = getYRot() + turnSpeed;
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        double x = getX() + ahead.x * speed, z = getZ() + ahead.z * speed;
        if (blocked(x, z, yaw)) {
            speed = 0;
            turnSpeed = 0;
        } else {
            setYRot(yaw);
        }
        double y = getY();
        if (surface == null) y -= 0.3;                        // fuera del agua: cae
        else y += Math.max(-0.2, Math.min(0.12, (surface - ShipLayout.DRAFT - y) * 0.15));

        if (surface == null && !level().noCollision(this, getBoundingBox().move(0, -0.3, 0))) y = getY();
        boolean stop = speed == 0;
        setDeltaMovement(stop ? 0 : x - getX(), y - getY(), stop ? 0 : z - getZ());
        setPos(stop ? getX() : x, y, stop ? getZ() : z);
    }

    /** El casco entero choca con la tierra, no solo el centro. */
    private boolean blocked(double x, double z, float yaw) {
        if (Math.abs(speed) < 0.001 && Math.abs(turnSpeed) < 0.01) return false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (double lz = ShipLayout.STERN; lz <= ShipLayout.BOW; lz += 2.9) {
            for (int s = -1; s <= 1; s += 2) {
                Vec3 p = new Vec3(s * ShipLayout.halfWidth(lz) * 0.85, 0, lz).yRot((float) -Math.toRadians(yaw));
                pos.set(x + p.x, getY() + 1.4, z + p.z);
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
        lerpYaw = yaw;
        lerpSteps = 6;
    }

    // ---------- cubierta solida ----------

    private void carry() {
        AABB area = new AABB(position(), position()).inflate(15, 0, 15).expandTowards(0, 12, 0);
        List<Entity> near = level().getEntities(this, area, e ->
                !e.isPassenger() && !e.isSpectator() && (e instanceof LivingEntity || e instanceof ItemEntity));
        cargo.keySet().removeIf(e -> !near.contains(e));
        for (Entity entity : near) {
            // cada jugador se mueve en su propio cliente; lo demas, en el servidor
            boolean mine = entity instanceof Player player ? level().isClientSide && player.isLocalPlayer()
                    : !level().isClientSide;
            if (mine) support(entity);
            if (!level().isClientSide && entity instanceof ServerPlayer player) allowStanding(player);
        }
    }

    private void support(Entity entity) {
        double[] before = cargo.remove(entity);
        if (before != null) {
            // mover con el barco lo que habia avanzado y girado
            float turn = net.minecraft.util.Mth.wrapDegrees(getYRot() - (float) before[3]);
            Vec3 offset = entity.position().subtract(before[0], before[1], before[2])
                    .yRot((float) -Math.toRadians(turn));
            entity.setPos(position().add(offset));
            entity.setYRot(entity.getYRot() + turn);
            entity.setYHeadRot(entity.getYHeadRot() + turn);
        }

        Vec3 p = toLocal(entity.position());
        if (p.z < ShipLayout.STERN - 0.3 || p.z > ShipLayout.BOW) return;
        double deck = ShipLayout.deck(p.z), half = ShipLayout.halfWidth(p.z) - 0.25;
        boolean aboard = before != null;
        double x = p.x, y = p.y, z = p.z;

        if (Math.abs(x) > half) {
            if (aboard && y < deck + 1.0 && y > deck - 0.7) x = Math.signum(x) * half;   // barandal
            else return;
        }
        if (y < deck - 1.1) {
            // contra el casco desde el agua: empujar hacia fuera
            if (y > 0.3) {
                x = (x >= 0 ? 1 : -1) * (ShipLayout.halfWidth(p.z) + 0.3);
                entity.setPos(toWorld(new Vec3(x, y, z)));
            }
            return;
        }
        if (y > deck + 8) return;

        for (double mast : ShipLayout.MASTS) {
            double dz = z - mast, d = Math.sqrt(x * x + dz * dz);
            if (d < 0.75 && d > 0.001) {
                x = x / d * 0.75;
                z = mast + dz / d * 0.75;
            }
        }
        // muebles: no se atraviesan
        for (ShipLayout.Station s : ShipLayout.Station.values()) {
            if (!s.solid || y >= ShipLayout.deck(s.z) + s.to - 0.1) continue;
            double inX = s.halfX + 0.3 - Math.abs(x - s.x), inZ = s.halfZ + 0.3 - Math.abs(z - s.z);
            if (inX <= 0 || inZ <= 0) continue;
            if (inX < inZ) x += x >= s.x ? inX : -inX;
            else z += z >= s.z ? inZ : -inZ;
        }
        Vec3 motion = entity.getDeltaMovement();
        double floor = ShipLayout.deck(z);
        if (y <= floor + 0.02 && motion.y <= 0) {
            y = floor;
            entity.setDeltaMovement(motion.x, 0, motion.z);
            entity.setOnGround(true);
            entity.fallDistance = 0;
        }
        entity.setPos(toWorld(new Vec3(x, y, z)));
        cargo.put(entity, new double[]{getX(), getY(), getZ(), getYRot()});
    }

    /** Evita que el servidor expulse por "volar" a quien esta de pie en cubierta. */
    private void allowStanding(ServerPlayer player) {
        Vec3 p = toLocal(player.position());
        boolean on = p.z > ShipLayout.STERN - 1 && p.z < ShipLayout.BOW
                && Math.abs(p.x) < ShipLayout.halfWidth(p.z) + 0.3
                && p.y > ShipLayout.deck(p.z) - 1 && p.y < ShipLayout.deck(p.z) + 4;
        if (on && !player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.getPersistentData().putBoolean(ShipEvents.ON_DECK, true);
        }
        if (on) player.getPersistentData().putLong(ShipEvents.ON_DECK_TIME, level().getGameTime());
    }

    // ---------- timon ----------

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity living ? living : null;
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
        Vec3 p = toWorld(new Vec3(0, ShipLayout.deck(-9.5) + 0.35, -9.5));
        move.accept(passenger, p.x, p.y, p.z);
        float turn = net.minecraft.util.Mth.wrapDegrees(getYRot() - yRotO);
        passenger.setYRot(passenger.getYRot() + turn);
        passenger.setYHeadRot(passenger.getYHeadRot() + turn);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return toWorld(new Vec3(1.0, ShipLayout.deck(-8.5) + 0.05, -8.5));
    }

    // ---------- interaccion ----------

    /** Clic derecho en el casco (desde el agua o un muelle): subir a bordo. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        Vec3 p = toLocal(player.position());
        if (p.y > ShipLayout.deck(p.z) - 1 && Math.abs(p.x) < ShipLayout.halfWidth(p.z)) return InteractionResult.PASS;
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

    /** El jugador uso una estacion de la cubierta (lado servidor). */
    public void use(ServerPlayer player, ShipLayout.Station station) {
        Vec3 at = toWorld(station.local()).add(0, 0.6, 0);
        boolean captain = player.getVehicle() == this
                && (station == ShipLayout.Station.ANCHOR || station == ShipLayout.Station.SAILS);
        if (!captain && (player.distanceToSqr(at) > 64 || player.isPassenger())) return;
        switch (station) {
            case HELM -> {
                if (player.startRiding(this)) say(player, "helm");
            }
            case CHEST_LEFT -> openChest(player, leftChest, at);
            case CHEST_RIGHT -> openChest(player, rightChest, at);
            case DRAWERS -> {
                sound(SoundEvents.BARREL_OPEN, at);
                player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                        new ChestMenu(MenuType.GENERIC_9x2, id, inventory, drawers, 2),
                        Component.translatable("entity.mi_mod.samurai_ship.drawers")));
            }
            case CRAFT -> NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, p) ->
                    new CraftingMenu(id, inventory, ContainerLevelAccess.create(level(), BlockPos.containing(at))) {
                        @Override
                        public boolean stillValid(Player who) {
                            return isAlive() && who.distanceToSqr(at) < 64;
                        }
                    }, Component.translatable("container.crafting")));
            case COOK -> cook(player, at);
            case REST -> rest(player);
            case ANCHOR -> {
                entityData.set(ANCHORED, !anchored());
                sound(SoundEvents.CHAIN_PLACE, at);
                say(player, anchored() ? "anchor_down" : "anchor_up");
            }
            case SAILS -> {
                entityData.set(SAILS, !sailsOpen());
                sound(SoundEvents.ARMOR_EQUIP_LEATHER, at);
                say(player, sailsOpen() ? "open" : "closed");
            }
            case FISH -> fish(player, at);
        }
    }

    private void openChest(ServerPlayer player, SimpleContainer chest, Vec3 at) {
        sound(SoundEvents.CHEST_OPEN, at);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.sixRows(id, inventory, chest),
                Component.translatable("entity.mi_mod.samurai_ship.cargo")));
    }

    /** Cocina de una vez toda la comida cruda que llevas en la mano. */
    private void cook(ServerPlayer player, Vec3 at) {
        ItemStack held = player.getMainHandItem();
        Optional<SmeltingRecipe> recipe = level().getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(held.copy()), level());
        ItemStack result = recipe.map(r -> r.getResultItem(level().registryAccess())).orElse(ItemStack.EMPTY);
        if (held.isEmpty() || result.isEmpty() || !result.isEdible()) {
            say(player, "no_food");
            return;
        }
        int count = held.getCount();
        held.shrink(count);
        ItemStack cooked = result.copy();
        cooked.setCount(count);
        if (!player.getInventory().add(cooked)) player.drop(cooked, false);
        sound(SoundEvents.FURNACE_FIRE_CRACKLE, at);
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

    private void fish(ServerPlayer player, Vec3 at) {
        if (fishCooldown > 0 || waterSurface(getX(), getZ()) == null) {
            say(player, "no_fish");
            return;
        }
        fishCooldown = 400;
        int roll = random.nextInt(100);
        ItemStack catched = new ItemStack(roll < 55 ? Items.COD : roll < 85 ? Items.SALMON
                : roll < 95 ? Items.TROPICAL_FISH : Items.NAUTILUS_SHELL, roll < 85 ? 2 + random.nextInt(4) : 1);
        if (!player.getInventory().add(catched)) player.drop(catched, false);
        sound(SoundEvents.FISHING_BOBBER_SPLASH, at);
    }

    // ---------- vida y guardado ----------

    /** Solo se rompe golpeandolo agachado, para no perderlo sin querer. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return true;
        if (!(source.getEntity() instanceof Player player) || !player.isShiftKeyDown()) return false;
        damage += amount * 10;
        if (player.getAbilities().instabuild || damage > 60) {
            Containers.dropContents(level(), blockPosition().above(3), leftChest);
            Containers.dropContents(level(), blockPosition().above(3), rightChest);
            Containers.dropContents(level(), blockPosition().above(3), drawers);
            if (!player.getAbilities().instabuild) spawnAtLocation(new ItemStack(KatanaMod.SHIP_ITEM.get()), 3);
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
        return new ItemStack(KatanaMod.SHIP_ITEM.get());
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
        tag.put("left", save(leftChest));
        tag.put("right", save(rightChest));
        tag.put("drawers", save(drawers));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(SAILS, !tag.contains("sails") || tag.getBoolean("sails"));
        entityData.set(ANCHORED, tag.getBoolean("anchored"));
        load(leftChest, tag.getList("left", 10));
        load(rightChest, tag.getList("right", 10));
        load(drawers, tag.getList("drawers", 10));
    }

    /** Guarda cada objeto con su casilla, para que no se desordene al volver a entrar. */
    private static ListTag save(SimpleContainer chest) {
        ListTag list = new ListTag();
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (chest.getItem(i).isEmpty()) continue;
            CompoundTag entry = chest.getItem(i).save(new CompoundTag());
            entry.putByte("Slot", (byte) i);
            list.add(entry);
        }
        return list;
    }

    private static void load(SimpleContainer chest, ListTag list) {
        chest.clearContent();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.contains("Slot") ? entry.getByte("Slot") : i;
            if (slot >= 0 && slot < chest.getContainerSize()) chest.setItem(slot, ItemStack.of(entry));
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
