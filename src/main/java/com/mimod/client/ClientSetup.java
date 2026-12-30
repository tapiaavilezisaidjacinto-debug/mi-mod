package com.mimod.client;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import com.mimod.ModParticles;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "mi_mod", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SamuraiArmorClient.layer(EquipmentSlot.HEAD), SamuraiModel::helmet);
        event.registerLayerDefinition(SamuraiArmorClient.layer(EquipmentSlot.CHEST), SamuraiModel::chestplate);
        event.registerLayerDefinition(SamuraiArmorClient.layer(EquipmentSlot.LEGS), SamuraiModel::leggings);
        event.registerLayerDefinition(SamuraiArmorClient.layer(EquipmentSlot.FEET), SamuraiModel::boots);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SLASH.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.SLASH));
        event.registerSpriteSet(ModParticles.WAVE.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.WAVE));
        event.registerSpriteSet(ModParticles.RING.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.RING));
        event.registerSpriteSet(ModParticles.SPARK.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.SPARK));
    }
}
