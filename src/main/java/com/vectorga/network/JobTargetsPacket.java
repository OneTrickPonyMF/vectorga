package com.vectorga.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Destinos de los encargos aceptados del jugador (para la guía en pantalla). */
public record JobTargetsPacket(List<Target> targets) {
    public record Target(String type, int x, int z) {
    }

    public static void encode(JobTargetsPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.targets.size());
        for (Target t : msg.targets) {
            buf.writeUtf(t.type);
            buf.writeVarInt(t.x);
            buf.writeVarInt(t.z);
        }
    }

    public static JobTargetsPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Target> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Target(buf.readUtf(), buf.readVarInt(), buf.readVarInt()));
        }
        return new JobTargetsPacket(list);
    }

    public static void handle(JobTargetsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.vectorga.client.JobHud.set(msg.targets()));
    }
}
