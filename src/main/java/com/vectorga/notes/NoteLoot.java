package com.vectorga.notes;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/** Suma notas, papelitos y casetes a los cofres de la ciudad ({@code vectorga:chests/<lugar>}). */
public final class NoteLoot extends LootModifier {
    public static final Supplier<Codec<NoteLoot>> CODEC = Suppliers.memoize(
            () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, NoteLoot::new)));

    public NoteLoot(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        ResourceLocation table = context.getQueriedLootTableId();
        if (table == null || !VectorgaMod.MOD_ID.equals(table.getNamespace()) || !table.getPath().startsWith("chests/")) {
            return loot;
        }
        Entity who = context.getParamOrNull(LootContextParams.THIS_ENTITY);
        loot.addAll(extras(table.getPath().substring("chests/".length()), who instanceof Player p ? p : null,
                context.getRandom(), VectorgaConfig.NOTE_CHANCE.get(), VectorgaConfig.PAPELITO_CHANCE.get(),
                VectorgaConfig.TAPE_CHANCE.get()));
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }

    /** Lo que se suma a un cofre de ese lugar; con jugador, se prefiere lo que todavía no leyó o escuchó. */
    public static List<ItemStack> extras(String place, Player player, RandomSource random, double noteChance,
                                         double paperChance, double tapeChance) {
        List<ItemStack> out = new ArrayList<>();
        Set<String> read = player != null ? Reading.get(player, Reading.NOTES) : Set.of();
        if (random.nextDouble() < noteChance) {
            Note n = NoteBook.pick(NoteBook.candidates(NoteData.all(), place, Note.Kind.NOTA), read, random.nextDouble());
            if (n != null) {
                out.add(NoteStacks.note(n));
            }
        }
        if (random.nextDouble() < paperChance) {
            Note n = NoteBook.pick(NoteBook.candidates(NoteData.all(), place, Note.Kind.PAPELITO), read,
                    random.nextDouble());
            if (n != null) {
                out.add(NoteStacks.note(n));
            }
        }
        if (random.nextDouble() < tapeChance) {
            Tape t = TapeList.pick(TapeData.all(), player != null ? Reading.get(player, Reading.TAPES) : Set.of(),
                    random.nextDouble());
            if (t != null) {
                out.add(NoteStacks.tape(t));
            }
        }
        return out;
    }
}
