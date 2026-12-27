package com.vectorga.notes;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Casete: con click derecho suena su audio pegado al jugador; lo oyen los que están cerca. */
public final class TapeItem extends Item {
    /** Hasta dónde se escucha, en bloques. */
    public static final float RANGE = 24F;

    public TapeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server && !play(server, player, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private boolean play(ServerLevel level, Player player, ItemStack stack) {
        Tape t = TapeData.find(NoteStacks.id(stack));
        ResourceLocation sound = t != null ? ResourceLocation.tryParse(t.sound()) : null;
        if (sound == null) {
            player.displayClientMessage(Component.translatable("vectorga.casete.rota"), true);
            return false;
        }
        level.playSeededSound(null, player, Holder.direct(SoundEvent.createFixedRangeEvent(sound, RANGE)),
                SoundSource.RECORDS, 1F, 1F, level.getRandom().nextLong());
        player.getCooldowns().addCooldown(this, TapeList.cooldownTicks(t.seconds()));
        Reading.add(player, Reading.TAPES, t.id());
        player.displayClientMessage(Component.translatable("vectorga.casete.suena", t.name()), true);
        return true;
    }
}
