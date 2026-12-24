package com.vectorga.network;

import com.vectorga.scrap.ScrapperBridge;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

/** Cliente → servidor: click derecho sobre la mesa de desguace con un objeto desguazable en la mano. */
public record ScrapperPlacePacket(BlockPos pos) {
    public static void encode(ScrapperPlacePacket p, FriendlyByteBuf buf) {
        buf.writeBlockPos(p.pos);
    }

    public static ScrapperPlacePacket decode(FriendlyByteBuf buf) {
        return new ScrapperPlacePacket(buf.readBlockPos());
    }

    public static void handle(ScrapperPlacePacket p, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        ctx.get().setPacketHandled(true);
        if (player == null || player.isSpectator() || player.distanceToSqr(p.pos.getCenter()) > 64) {
            return;
        }
        BlockPos main = ScrapperBridge.mainPos(player.level().getBlockState(p.pos), p.pos);
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (main != null && !ScrapperBridge.isHammer(held) && ScrapperBridge.scrappable(held)) {
            ScrapperBridge.insert(player.level(), main, player, held);
        }
    }
}
