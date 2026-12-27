package com.vectorga.notes;

import com.vectorga.network.ModNetwork;
import com.vectorga.network.OpenNotePacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Nota o papelito: con click derecho se lee (la pantalla la abre el servidor con el texto). */
public final class NoteItem extends Item {
    public NoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            read(sp, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Marca la nota como leída, abre la pantalla y devuelve cuántas de su tipo encontró (-1 si no existe). */
    public static int read(ServerPlayer player, ItemStack stack) {
        Note n = NoteData.find(NoteStacks.id(stack));
        if (n == null) {
            player.displayClientMessage(Component.translatable("vectorga.nota.ilegible"), true);
            return -1;
        }
        Reading.add(player, Reading.NOTES, n.id());
        int found = NoteBook.countRead(NoteData.all(), Reading.get(player, Reading.NOTES), n.kind());
        int total = NoteBook.total(NoteData.all(), n.kind());
        ModNetwork.send(player, new OpenNotePacket(n.kind() == Note.Kind.PAPELITO, n.title(), n.text(), n.story(),
                n.part(), n.parts(), found, total));
        return found;
    }
}
