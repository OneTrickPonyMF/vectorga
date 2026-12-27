package com.vectorga.network;

import com.vectorga.VectorgaMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Canal de red de Vectorga: estado del comercio (servidor → cliente) y acciones de comprar/vender (al revés). */
public final class ModNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(VectorgaMod.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(TradeStatePacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TradeStatePacket::encode).decoder(TradeStatePacket::decode)
                .consumerMainThread(TradeStatePacket::handle).add();
        CHANNEL.messageBuilder(TradeActionPacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TradeActionPacket::encode).decoder(TradeActionPacket::decode)
                .consumerMainThread(TradeActionPacket::handle).add();
        CHANNEL.messageBuilder(JobHudPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(JobHudPacket::encode).decoder(JobHudPacket::decode)
                .consumerMainThread(JobHudPacket::handle).add();
        CHANNEL.messageBuilder(SporeStatusPacket.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SporeStatusPacket::encode).decoder(SporeStatusPacket::decode)
                .consumerMainThread(SporeStatusPacket::handle).add();
        CHANNEL.messageBuilder(ScrapperPlacePacket.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ScrapperPlacePacket::encode).decoder(ScrapperPlacePacket::decode)
                .consumerMainThread(ScrapperPlacePacket::handle).add();
        CHANNEL.messageBuilder(OpenNotePacket.class, 5, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenNotePacket::encode).decoder(OpenNotePacket::decode)
                .consumerMainThread(OpenNotePacket::handle).add();
    }

    public static void send(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
