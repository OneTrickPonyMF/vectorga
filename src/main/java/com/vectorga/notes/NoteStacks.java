package com.vectorga.notes;

import com.vectorga.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Arma los ítems de nota, papelito y casete con su id adentro. */
public final class NoteStacks {
    public static final String TAG = "vectorga_id";

    private NoteStacks() {}

    public static ItemStack note(Note n) {
        boolean paper = n.kind() == Note.Kind.PAPELITO;
        ItemStack s = new ItemStack(paper ? ModItems.PAPELITO.get() : ModItems.NOTA.get());
        s.getOrCreateTag().putString(TAG, n.id());
        if (!paper && !n.title().isEmpty()) {
            s.setHoverName(Component.literal(n.title()).withStyle(st -> st.withItalic(false)));
        }
        return s;
    }

    public static ItemStack tape(Tape t) {
        ItemStack s = new ItemStack(ModItems.CASETE.get());
        s.getOrCreateTag().putString(TAG, t.id());
        s.setHoverName(Component.translatable("item.vectorga.casete").append(": " + t.name())
                .withStyle(st -> st.withItalic(false)));
        return s;
    }

    public static String id(ItemStack s) {
        return s.hasTag() ? s.getTag().getString(TAG) : "";
    }

    public static boolean isLore(ItemStack s) {
        return s.is(ModItems.NOTA.get()) || s.is(ModItems.PAPELITO.get()) || s.is(ModItems.CASETE.get());
    }
}
