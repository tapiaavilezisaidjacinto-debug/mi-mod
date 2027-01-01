package com.mimod;

import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** El cartografo puede venderte el plano del barco. */
@Mod.EventBusSubscriber(modid = KatanaMod.MODID)
public final class ShipTrades {
    private ShipTrades() {}

    @SubscribeEvent
    public static void onTrades(VillagerTradesEvent event) {
        if (event.getType() != VillagerProfession.CARTOGRAPHER) return;
        event.getTrades().get(2).add((trader, random) -> new MerchantOffer(
                new ItemStack(Items.EMERALD, 14), new ItemStack(Items.COMPASS),
                new ItemStack(KatanaMod.BLUEPRINT.get()), 3, 10, 0.05F));
    }
}
