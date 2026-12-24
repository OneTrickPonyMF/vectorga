package com.vectorga.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Estado de esporas del jugador (servidor → cliente, cada segundo dentro de una zona y una vez al salir). */
public record SporeStatusPacket(boolean inZone, int secondsIn, int warn, boolean hasMask, int filterSeconds,
                                int spares) {
    public static final SporeStatusPacket OUTSIDE = new SporeStatusPacket(false, 0, 0, false, 0, 0);

    public static void encode(SporeStatusPacket m, FriendlyByteBuf buf) {
        buf.writeBoolean(m.inZone);
        buf.writeVarInt(m.secondsIn);
        buf.writeVarInt(m.warn);
        buf.writeBoolean(m.hasMask);
        buf.writeVarInt(m.filterSeconds);
        buf.writeVarInt(m.spares);
    }

    public static SporeStatusPacket decode(FriendlyByteBuf buf) {
        return new SporeStatusPacket(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
                buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SporeStatusPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.vectorga.client.SporeHud.set(m));
    }
}
