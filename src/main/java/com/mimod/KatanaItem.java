package com.mimod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

public class KatanaItem extends SwordItem {
    private static final int COOLDOWN_TICKS = 160; // 8 segundos

    public KatanaItem(Properties properties) {
        super(Tiers.DIAMOND, 4, -2.0F, properties);
    }

    /** Efecto al golpear. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level() instanceof ServerLevel level) {
            double x = target.getX(), y = target.getY() + target.getBbHeight() * 0.6, z = target.getZ();
            level.sendParticles(ModParticles.SLASH.get(), x, y, z, 1, 0, 0, 0, 0);
            level.sendParticles(ModParticles.RING.get(), x, y, z, 1, 0, 0, 0, 0);
            level.sendParticles(ModParticles.SPARK.get(), x, y, z, 14, 0.4, 0.4, 0.4, 0.1);
            level.sendParticles(ParticleTypes.CRIT, x, y, z, 16, 0.3, 0.3, 0.3, 0.4);
            level.playSound(null, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.3F);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    /** Habilidad especial: Tajo Luna Carmesi (clic derecho). */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.swing(hand, true);
        if (player instanceof ServerPlayer serverPlayer) {
            ServerLevel server = serverPlayer.serverLevel();
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z).normalize();

            player.push(flat.x * 1.3, 0.15, flat.z * 1.3);
            player.hurtMarked = true;

            CrimsonWave.start(serverPlayer, player.getEyePosition().add(0, -0.4, 0), look);

            server.sendParticles(ModParticles.RING.get(), player.getX(), player.getY() + 1, player.getZ(), 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1, player.getZ(), 1, 0, 0, 0, 0);
            server.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.0F, 1.2F);
            server.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.6F);

            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            stack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.mi_mod.katana.ability").withStyle(ChatFormatting.RED));
    }
}
