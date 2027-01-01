package com.mimod.ship;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Mensajes del cliente al barco. */
public final class ShipNetwork {
    private ShipNetwork() {}

    public static final int STATION = 0, MODULE = 1, MOVE = 2, PLACE = 3, TAKE = 4, PLANK = 5;

    private static final String VERSION = "4";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("mi_mod", "ship"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Action(int ship, int kind, int id, float x, float z, int rot) {
        static void write(Action m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.ship);
            buf.writeVarInt(m.kind);
            buf.writeVarInt(m.id);
            buf.writeFloat(m.x);
            buf.writeFloat(m.z);
            buf.writeVarInt(m.rot);
        }

        static Action read(FriendlyByteBuf buf) {
            return new Action(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readFloat(), buf.readFloat(), buf.readVarInt());
        }

        static void handle(Action m, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null || !Float.isFinite(m.x) || !Float.isFinite(m.z)
                        || !(player.level().getEntity(m.ship) instanceof SamuraiShip ship)) return;
                switch (m.kind) {
                    case STATION -> {
                        ShipLayout.Station[] all = ShipLayout.Station.values();
                        if (m.id >= 0 && m.id < all.length) ship.use(player, all[m.id]);
                    }
                    case MODULE -> ship.useModule(player, m.id, m.rot);
                    case MOVE -> ship.move(player, m.id, m.x, m.z, m.rot & 3, Math.max(0, Math.min(ShipLayout.HOLD_CEILING, m.rot >> 2)));
                    case PLACE -> ship.place(player, m.x, m.z, m.rot & 3, Math.max(0, Math.min(ShipLayout.HOLD_CEILING, m.rot >> 2)));
                    case TAKE -> ship.take(player, m.id);
                    case PLANK -> ship.placePlank(player, m.id);
                    default -> { }
                }
            });
            context.get().setPacketHandled(true);
        }
    }

    public static void register() {
        CHANNEL.registerMessage(0, Action.class, Action::write, Action::read, Action::handle);
    }
}
