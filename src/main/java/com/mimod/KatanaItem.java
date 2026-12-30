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

import javax.annotation.Nullable;
import java.util.List;

public class KatanaItem extends SwordItem {
    public KatanaItem(Properties properties) {
        super(Tiers.DIAMOND, 4, -2.0F, properties);
    }

    /** Efecto al golpear: el corte alterna de lado en cada golpe. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level() instanceof ServerLevel level) {
            double x = target.getX(), y = target.getY() + target.getBbHeight() * 0.6, z = target.getZ();
            int side = level.random.nextBoolean() ? 1 : -1;
            double yaw = -Math.toRadians(attacker.getYRot()) + side * 0.4;
            // centro de la cinta un poco antes del objetivo, del lado del atacante
            Vfx.ribbon(level, ModParticles.RIBBON.get(), (x + attacker.getX()) / 2, y, (z + attacker.getZ()) / 2,
                    yaw, -0.25, side * 0.5);
            Vfx.burst(level, ModParticles.FLARE.get(), x, y, z, 0.9);
            level.sendParticles(ModParticles.SPARK.get(), x, y, z, 14, 0.4, 0.4, 0.4, 0.1);
            level.sendParticles(ParticleTypes.CRIT, x, y, z, 12, 0.3, 0.3, 0.3, 0.4);
            level.playSound(null, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.3F);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    /** Clic derecho: Golondrina. Agachado + clic derecho: Ira del Cielo. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.swing(hand, true);
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                KatanaSkills.heavensWrath(serverPlayer);
                player.getCooldowns().addCooldown(this, 300); // 15 segundos
            } else {
                KatanaSkills.swallow(serverPlayer);
                player.getCooldowns().addCooldown(this, 160); // 8 segundos
            }
            stack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.mi_mod.katana.ability").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.mi_mod.katana.ability2").withStyle(ChatFormatting.GOLD));
    }
}
