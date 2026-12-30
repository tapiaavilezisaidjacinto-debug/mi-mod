package com.mimod;

import com.mimod.client.SamuraiArmorClient;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

public class SamuraiArmorItem extends ArmorItem {
    public SamuraiArmorItem(Type type, Properties properties) {
        super(SamuraiArmorMaterial.INSTANCE, type, properties);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "mi_mod:textures/models/armor/samurai.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SamuraiArmorClient.INSTANCE);
    }
}
