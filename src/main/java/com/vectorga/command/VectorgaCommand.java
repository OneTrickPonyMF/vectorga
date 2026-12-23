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
                                        })))));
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
