package com.mimod;

import com.mimod.furniture.Furniture;
import com.mimod.furniture.FurnitureBlock;
import com.mimod.furniture.FurnitureBlockEntity;
import com.mimod.furniture.LampBlock;
import com.mimod.ship.SamuraiShip;
import com.mimod.ship.ShipItem;
import com.mimod.workshop.ShipPart;
import com.mimod.workshop.ShipPartItem;
import com.mimod.workshop.ShipWorkshopMenu;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.registries.Registries;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
            () -> new KatanaItem(new Item.Properties()));

    public static final RegistryObject<Item> HELMET = armor("samurai_helmet", ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> CHESTPLATE = armor("samurai_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> LEGGINGS = armor("samurai_leggings", ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> BOOTS = armor("samurai_boots", ArmorItem.Type.BOOTS);

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);

    public static final RegistryObject<Block> STAND = BLOCKS.register("katana_stand",
            () -> new KatanaStandBlock(BlockBehaviour.Properties.of()
                    .strength(2.0F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> STAND_ITEM = ITEMS.register("katana_stand",
            () -> new BlockItem(STAND.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<KatanaStandBlockEntity>> STAND_ENTITY =
            BLOCK_ENTITIES.register("katana_stand",
                    () -> BlockEntityType.Builder.of(KatanaStandBlockEntity::new, STAND.get()).build(null));

    // muebles (se pueden poner en el mundo o en el barco)
    private static final Map<Furniture, RegistryObject<Block>> FURNITURE_BLOCKS = new EnumMap<>(Furniture.class);
    public static final RegistryObject<Block> CHEST = furniture(Furniture.CHEST, SoundType.WOOD, 0);
    public static final RegistryObject<Block> WORKBENCH = furniture(Furniture.WORKBENCH, SoundType.WOOD, 0);
    public static final RegistryObject<Block> OVEN = furniture(Furniture.OVEN, SoundType.STONE, 7);
    public static final RegistryObject<Block> FISHER = furniture(Furniture.FISHER, SoundType.WOOD, 0);
    public static final RegistryObject<Block> FLAG_TABLE = furniture(Furniture.FLAG_TABLE, SoundType.WOOD, 0);
    public static final RegistryObject<Item> CUSTOM_FLAG = ITEMS.register("custom_flag",
            () -> new com.mimod.flag.CustomFlagItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<BlockEntityType<FurnitureBlockEntity>> FURNITURE_ENTITY =
            BLOCK_ENTITIES.register("furniture", () -> BlockEntityType.Builder.of(FurnitureBlockEntity::new,
                    CHEST.get(), WORKBENCH.get(), OVEN.get(), FISHER.get(), FLAG_TABLE.get()).build(null));
    public static final RegistryObject<Item> BLUEPRINT = ITEMS.register("blueprint",
            () -> new com.mimod.ship.BlueprintItem(new Item.Properties().stacksTo(1)));

    private static RegistryObject<Block> furniture(Furniture type, SoundType sound, int light) {
        RegistryObject<Block> block = BLOCKS.register(type.id, () -> new FurnitureBlock(type,
                BlockBehaviour.Properties.of().strength(2.0F).sound(sound).noOcclusion().lightLevel(state -> light)));
        ITEMS.register(type.id, () -> new BlockItem(block.get(), new Item.Properties()));
        FURNITURE_BLOCKS.put(type, block);
        return block;
    }

    static {    // las lamparas
        for (Furniture type : Furniture.values()) {
            if (!type.lamp) continue;
            RegistryObject<Block> block = BLOCKS.register(type.id, () -> new LampBlock(type, BlockBehaviour.Properties.of()
                    .strength(0.8F).sound(SoundType.LANTERN).noOcclusion()
                    .lightLevel(state -> state.getValue(LampBlock.LIT) ? type.light : 0)));
            ITEMS.register(type.id, () -> new BlockItem(block.get(), new Item.Properties()));
            FURNITURE_BLOCKS.put(type, block);
        }
    }

    public static Item furnitureItem(Furniture type) {
        return FURNITURE_BLOCKS.get(type).get().asItem();
    }

    // piezas del barco y la ventana de la mesa japonesa
    private static final Map<ShipPart, RegistryObject<Item>> PARTS = new EnumMap<>(ShipPart.class);

    static {
        for (ShipPart part : ShipPart.values()) {
            PARTS.put(part, ITEMS.register(part.id, () -> new ShipPartItem(part)));
        }
    }

    public static Item partItem(ShipPart part) {
        return PARTS.get(part).get();
    }

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final RegistryObject<MenuType<ShipWorkshopMenu>> WORKSHOP_MENU = MENUS.register("workshop",
            () -> new MenuType<>(ShipWorkshopMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<MenuType<com.mimod.flag.FlagTableMenu>> FLAG_MENU = MENUS.register("flag_table",
            () -> new MenuType<>(com.mimod.flag.FlagTableMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final RegistryObject<EntityType<SamuraiShip>> SHIP = ENTITIES.register("samurai_ship",
            () -> EntityType.Builder.<SamuraiShip>of(SamuraiShip::new, MobCategory.MISC)
                    .sized(7.0F, 2.9F).clientTrackingRange(12).updateInterval(2).build("samurai_ship"));
    public static final RegistryObject<Item> SHIP_ITEM = ITEMS.register("samurai_ship",
            () -> new ShipItem(new Item.Properties().stacksTo(1)));

    // Pestana propia del creativo
    public static final RegistryObject<CreativeModeTab> SAMURAI_TAB = TABS.register("samurai", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.mi_mod.samurai"))
            .icon(() -> new ItemStack(KATANA.get()))
            .displayItems((parameters, output) -> {
                output.accept(KATANA.get());
                output.accept(STAND_ITEM.get());
                output.accept(SHIP_ITEM.get());
                output.accept(BLUEPRINT.get());
                for (ShipPart part : ShipPart.values()) output.accept(partItem(part));
                for (Furniture type : Furniture.values()) output.accept(furnitureItem(type));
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
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        com.mimod.ship.ShipNetwork.register();
        com.mimod.flag.FlagNetwork.register();
        TABS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
    }
}
