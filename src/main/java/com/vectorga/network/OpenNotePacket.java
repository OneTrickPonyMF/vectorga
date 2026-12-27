package com.vectorga.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Abre la pantalla de una nota (servidor → cliente). */
public record OpenNotePacket(boolean papelito, String title, String text, String story, int part, int parts,
                             int found, int total) {
    public static void encode(OpenNotePacket m, FriendlyByteBuf buf) {
        buf.writeBoolean(m.papelito);
        buf.writeUtf(m.title);
        buf.writeUtf(m.text);
        buf.writeUtf(m.story);
        buf.writeVarInt(m.part);
        buf.writeVarInt(m.parts);
        buf.writeVarInt(m.found);
        buf.writeVarInt(m.total);
    }

    public static OpenNotePacket decode(FriendlyByteBuf buf) {
        return new OpenNotePacket(buf.readBoolean(), buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(OpenNotePacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.vectorga.client.NoteScreen.open(m));
    }
}
