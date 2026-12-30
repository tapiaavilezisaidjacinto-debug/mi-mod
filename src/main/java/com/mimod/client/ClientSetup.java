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
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(com.mimod.KatanaMod.STAND_ENTITY.get(), KatanaStandRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.RIBBON.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.RIBBON));
        event.registerSpriteSet(ModParticles.VORTEX.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.VORTEX));
        event.registerSpriteSet(ModParticles.FLARE.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.FLARE));
        event.registerSpriteSet(ModParticles.FLAME.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.FLAME));
        event.registerSpriteSet(ModParticles.SPARK.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.SPARK));
        event.registerSpriteSet(ModParticles.EMBER.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.EMBER));
        event.registerSpriteSet(ModParticles.SMOKE.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.SMOKE));
        event.registerSpriteSet(ModParticles.SHOCK.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.SHOCK));
        event.registerSpriteSet(ModParticles.CRACK.get(), s -> VfxParticle.provider(s, VfxParticle.Kind.CRACK));
    }
}
