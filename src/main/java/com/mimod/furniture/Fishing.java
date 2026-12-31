package com.mimod.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Pesca en varios pasos: lanzar, esperar la picada, clavar a tiempo y
 * recoger jalando con ritmo (ni muy rapido ni muy lento).
 */
public class Fishing {
    public static final int IDLE = 0, WAITING = 1, BITE = 2, REELING = 3;

    private int state = IDLE;
    private int timer, pulls, needed, sincePull;
    private UUID angler;

    public int state() {
        return state;
    }

    /** Cuanto se ha recogido, de 0 a 100. */
    public int progress() {
        return state == REELING && needed > 0 ? pulls * 100 / needed : 0;
    }

    public void reset() {
        state = IDLE;
        angler = null;
    }

    /** Superficie del agua bajo la punta de la cana, o null si el sedal no llega al agua. */
    public static Double waterUnder(Level level, Vec3 tip) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int down = 0; down <= 9; down++) {
            pos.set(tip.x, tip.y - down, tip.z);
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                return pos.getY() + (double) level.getFluidState(pos).getHeight(level, pos);
            }
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return null;
        }
        return null;
    }

    private static void say(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("fishing.mi_mod." + key, args), true);
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }

    /** Clic derecho sobre la cana. Devuelve true si cambio algo que haya que sincronizar. */
    public boolean click(ServerPlayer player, boolean water) {
        if (!water) {
            boolean changed = state != IDLE;
            reset();
            say(player, "no_water");
            return changed;
        }
        if (state != IDLE && !player.getUUID().equals(angler)) return false;
        switch (state) {
            case IDLE -> {
                state = WAITING;
                angler = player.getUUID();
                timer = 160 + player.getRandom().nextInt(340);
                sound(player, SoundEvents.FISHING_BOBBER_THROW, 0.8F);
                say(player, "cast");
            }
            case WAITING -> {
                reset();
                sound(player, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.0F);
                say(player, "too_soon");
            }
            case BITE -> {
                state = REELING;
                pulls = 0;
                sincePull = 0;
                needed = 4 + player.getRandom().nextInt(4);
                sound(player, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.3F);
                say(player, "hooked");
            }
            default -> {
                if (sincePull < 10) {
                    reset();
                    sound(player, SoundEvents.ITEM_BREAK, 1.4F);
                    say(player, "broke");
                } else if (++pulls >= needed) {
                    reward(player);
                    reset();
                } else {
                    sincePull = 0;
                    sound(player, SoundEvents.FISHING_BOBBER_RETRIEVE, 0.9F + pulls * 0.1F);
                    say(player, "pulling", "■".repeat(pulls) + "□".repeat(needed - pulls));
                }
            }
        }
        return true;
    }

    /** Se llama cada tick en el servidor. Devuelve true si cambio de fase. */
    public boolean tick(ServerLevel level, Vec3 at, boolean water) {
        if (state == IDLE) return false;
        ServerPlayer player = angler == null ? null : level.getServer().getPlayerList().getPlayer(angler);
        if (player == null || player.level() != level || player.distanceToSqr(at) > 144 || !water) {
            reset();
            return true;
        }
        if (state == WAITING) {
            if (--timer > 0) return false;
            state = BITE;
            timer = 30;
            sound(player, SoundEvents.FISHING_BOBBER_SPLASH, 1.0F);
            say(player, "bite");
            return true;
        }
        if (state == BITE) {
            if (--timer > 0) return false;
            state = WAITING;
            timer = 120 + player.getRandom().nextInt(240);
            say(player, "gone");
            return true;
        }
        sincePull++;
        if (sincePull == 10) say(player, "now", "■".repeat(pulls) + "□".repeat(needed - pulls));
        if (sincePull > 45) {
            reset();
            say(player, "escaped");
            return true;
        }
        return false;
    }

    private void reward(ServerPlayer player) {
        int roll = player.getRandom().nextInt(100);
        Item item = roll < 45 ? Items.COD : roll < 72 ? Items.SALMON : roll < 82 ? Items.TROPICAL_FISH
                : roll < 90 ? Items.PUFFERFISH : roll < 96 ? Items.NAUTILUS_SHELL : roll < 99 ? Items.NAME_TAG : Items.SADDLE;
        ItemStack catched = new ItemStack(item, roll < 72 ? 1 + player.getRandom().nextInt(3) : 1);
        Component name = catched.getHoverName();
        if (!player.getInventory().add(catched)) player.drop(catched, false);
        player.giveExperiencePoints(3 + player.getRandom().nextInt(5));
        sound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F);
        say(player, "caught", name);
    }
}
