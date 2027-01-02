package com.mimod.client;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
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
        event.registerEntityRenderer(com.mimod.KatanaMod.SHIP.get(), ShipRenderer::new);
        event.registerBlockEntityRenderer(com.mimod.KatanaMod.FURNITURE_ENTITY.get(), FurnitureRenderer::new);
    }

    @SubscribeEvent
    public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(
                com.mimod.KatanaMod.WORKSHOP_MENU.get(), ShipWorkshopScreen::new));
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(
                com.mimod.KatanaMod.FLAG_MENU.get(), FlagTableScreen::new));
    }

    @SubscribeEvent
    public static void registerKeys(net.minecraftforge.client.event.RegisterKeyMappingsEvent event) {
        event.register(ShipControls.EDITOR);
        event.register(ShipControls.ROTATE);
    }
}
