package com.mimod;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(KatanaMod.MODID)
public class KatanaMod {
    public static final String MODID = "mi_mod";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Item> KATANA = ITEMS.register("katana",
            () -> new SwordItem(Tiers.DIAMOND, 4, -2.0F, new Item.Properties()));

    public static final RegistryObject<Item> HELMET = armor("samurai_helmet", ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> CHESTPLATE = armor("samurai_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> LEGGINGS = armor("samurai_leggings", ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> BOOTS = armor("samurai_boots", ArmorItem.Type.BOOTS);

    // Pestana propia del creativo
    public static final RegistryObject<CreativeModeTab> SAMURAI_TAB = TABS.register("samurai", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.mi_mod.samurai"))
            .icon(() -> new ItemStack(KATANA.get()))
            .displayItems((parameters, output) -> {
                output.accept(KATANA.get());
                output.accept(HELMET.get());
                output.accept(CHESTPLATE.get());
                output.accept(LEGGINGS.get());
                output.accept(BOOTS.get());
            })
            .build());

    private static RegistryObject<Item> armor(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new SamuraiArmorItem(type, new Item.Properties()));
    }

    public KatanaMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
