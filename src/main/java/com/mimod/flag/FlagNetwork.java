package com.mimod.flag;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** El cliente manda la imagen ya reducida; el enlace nunca llega al servidor ni a otros jugadores. */
public final class FlagNetwork {
    private FlagNetwork() {}

    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("mi_mod", "flag"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Make(byte[] png, float aspect, int wave, int material, int pole, boolean big, boolean trim) {
        static void write(Make m, FriendlyByteBuf buf) {
            buf.writeByteArray(m.png);
            buf.writeFloat(m.aspect);
            buf.writeVarInt(m.wave);
            buf.writeVarInt(m.material);
            buf.writeVarInt(m.pole);
            buf.writeBoolean(m.big);
            buf.writeBoolean(m.trim);
        }

        static Make read(FriendlyByteBuf buf) {
            return new Make(buf.readByteArray(FlagData.MAX_BYTES), buf.readFloat(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
        }

        static void handle(Make m, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null || !(player.containerMenu instanceof FlagTableMenu menu)
                        || !menu.stillValid(player) || !FlagData.valid(m.png)) return;
                menu.make(player, FlagData.create(m.png, m.aspect, m.wave, m.material, m.pole, m.big, m.trim), m.trim);
            });
            context.get().setPacketHandled(true);
        }
    }

    public static void register() {
        CHANNEL.registerMessage(0, Make.class, Make::write, Make::read, Make::handle);
    }
}
