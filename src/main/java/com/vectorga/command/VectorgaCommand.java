package com.vectorga.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.vectorga.registry.ModItems;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;

/** /vectorga cupones &lt;jugador&gt; &lt;cantidad&gt; (para probar o compensar). */
public final class VectorgaCommand {
    private VectorgaCommand() {}

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("vectorga")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("cupones")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .then(Commands.argument("cantidad", IntegerArgumentType.integer(1, 640))
                                        .executes(c -> {
                                            ServerPlayer p = EntityArgument.getPlayer(c, "jugador");
                                            int n = giveCoupons(p, IntegerArgumentType.getInteger(c, "cantidad"));
                                            c.getSource().sendSuccess(() -> Component.literal(
                                                    "Le diste " + n + " cupones a " + p.getGameProfile().getName()), true);
                                            return n;
                                        }))))
                .then(Commands.literal("puesto")
                        .then(Commands.literal("colocar")
                                .then(Commands.literal("fedra").executes(c -> place(c.getSource(),
                                        com.vectorga.outpost.Variant.FEDRA)))
                                .then(Commands.literal("luciernagas").executes(c -> place(c.getSource(),
                                        com.vectorga.outpost.Variant.LUCIERNAGAS))))
                        .then(Commands.literal("reponer").executes(c -> restock(c.getSource()))))
                .then(Commands.literal("puestos").executes(c -> list(c.getSource()))));
    }

    private static int place(CommandSourceStack src, com.vectorga.outpost.Variant v) {
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(src.getPosition());
        com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(src.getLevel(), at, v);
        src.sendSuccess(() -> Component.literal("Puesto " + o.id() + " (" + v.id() + ") colocado en "
                + o.center().toShortString()), true);
        return o.id();
    }

    private static int restock(CommandSourceStack src) {
        net.minecraft.server.level.ServerLevel level = src.getLevel();
        com.vectorga.outpost.OutpostData data = com.vectorga.outpost.OutpostData.get(level);
        var found = data.nearest(net.minecraft.core.BlockPos.containing(src.getPosition()));
        if (found.isEmpty()) {
            src.sendFailure(Component.literal("No hay puestos en este mundo"));
            return 0;
        }
        com.vectorga.outpost.Outpost o = found.get();
        data.stock(o.id()).restockNow(com.vectorga.outpost.OutpostSchedule.day(level.getDayTime()));
        data.setDirty();
        int back = com.vectorga.outpost.OutpostPlacer.respawnMissingTraders(level, o);
        src.sendSuccess(() -> Component.literal("Puesto " + o.id() + ": stock repuesto"
                + (back > 0 ? " y " + back + " comerciante(s) vueltos a poner" : "")), true);
        return 1;
    }

    private static int list(CommandSourceStack src) {
        net.minecraft.server.level.ServerLevel level = src.getLevel();
        var all = com.vectorga.outpost.OutpostData.get(level).all();
        boolean open = com.vectorga.outpost.OutpostSchedule.isOpen(level.getDayTime(),
                com.vectorga.VectorgaConfig.OPEN_HOUR.get(), com.vectorga.VectorgaConfig.CLOSE_HOUR.get());
        if (all.isEmpty()) {
            src.sendSuccess(() -> Component.literal("No hay puestos todavía"), false);
        }
        for (com.vectorga.outpost.Outpost o : all) {
            src.sendSuccess(() -> Component.literal("#" + o.id() + " " + o.variant().id() + " en "
                    + o.center().toShortString() + " — " + (open ? "abierto" : "cerrado")), false);
        }
        return all.size();
    }

    /** Entrega cupones al jugador; lo que no entra en el inventario queda en el piso. Devuelve lo entregado. */
    public static int giveCoupons(ServerPlayer p, int amount) {
        int left = amount;
        while (left > 0) {
            int n = Math.min(left, 64);
            ItemStack stack = new ItemStack(ModItems.CUPON.get(), n);
            if (!p.getInventory().add(stack) && !stack.isEmpty()) {
                p.drop(stack, false);
            }
            left -= n;
        }
        return amount;
    }
}
