package com.vectorga.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Filas de la ventanita de encargos del jugador (servidor → cliente, cada 2 s). */
public record JobHudPacket(List<Row> rows) {
    /**
     * Una fila. {@code progress}: "7/12", el tilde de cumplido, o null si se muestra el rumbo a ({@code x}, {@code z}).
     */
    public record Row(Component label, String progress, boolean hasTarget, int x, int z) {
    }

    public static void encode(JobHudPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.rows.size());
        for (Row r : msg.rows) {
            buf.writeComponent(r.label);
            buf.writeBoolean(r.progress != null);
            if (r.progress != null) {
                buf.writeUtf(r.progress);
            }
            buf.writeBoolean(r.hasTarget);
            buf.writeVarInt(r.x);
            buf.writeVarInt(r.z);
        }
    }

    public static JobHudPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Row> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Component label = buf.readComponent();
            String progress = buf.readBoolean() ? buf.readUtf() : null;
            list.add(new Row(label, progress, buf.readBoolean(), buf.readVarInt(), buf.readVarInt()));
        }
        return new JobHudPacket(list);
    }

    public static void handle(JobHudPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.vectorga.client.JobHud.set(msg.rows()));
    }
}
