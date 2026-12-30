package com.mimod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.EnumMap;
import java.util.Map;

/** Usa nuestro modelo 3D en vez del modelo plano de armadura vanilla. */
public enum SamuraiArmorClient implements IClientItemExtensions {
    INSTANCE;

    private final Map<EquipmentSlot, HumanoidModel<LivingEntity>> models = new EnumMap<>(EquipmentSlot.class);

    public static ModelLayerLocation layer(EquipmentSlot slot) {
        return new ModelLayerLocation(new ResourceLocation("mi_mod", "samurai"), slot.getName());
    }

    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                  EquipmentSlot slot, HumanoidModel<?> original) {
        return models.computeIfAbsent(slot,
                s -> new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer(s))));
    }
}
