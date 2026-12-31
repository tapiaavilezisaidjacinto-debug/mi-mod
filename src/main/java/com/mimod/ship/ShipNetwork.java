package com.mimod.ship;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Mensaje del cliente: "use esta estacion del barco". */
public final class ShipNetwork {
    private ShipNetwork() {}

    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("mi_mod", "ship"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record UseStation(int ship, int station) {
        static void write(UseStation m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.ship);
            buf.writeVarInt(m.station);
        }

        static UseStation read(FriendlyByteBuf buf) {
            return new UseStation(buf.readVarInt(), buf.readVarInt());
        }

        static void handle(UseStation m, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                ShipLayout.Station[] all = ShipLayout.Station.values();
                if (player != null && m.station >= 0 && m.station < all.length
                        && player.level().getEntity(m.ship) instanceof SamuraiShip ship) {
                    ship.use(player, all[m.station]);
                }
            });
            context.get().setPacketHandled(true);
        }
    }

    public static void register() {
        CHANNEL.registerMessage(0, UseStation.class, UseStation::write, UseStation::read, UseStation::handle);
    }
}
