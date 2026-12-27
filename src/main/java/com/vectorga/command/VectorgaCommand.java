package com.vectorga.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.vectorga.registry.ModItems;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import com.vectorga.spores.SporeBox;
import com.vectorga.spores.SporeData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;

/** /vectorga cupones &lt;jugador&gt; &lt;cantidad&gt; (para probar o compensar). */
public final class VectorgaCommand {
    private VectorgaCommand() {}

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        registerPublic(event.getDispatcher());
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        // La raíz la registra primero registerPublic (sin permiso): cada subcomando de administrador pide permiso 2.
        d.register(Commands.literal("vectorga")
                .then(Commands.literal("cupones").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .then(Commands.argument("cantidad", IntegerArgumentType.integer(1, 640))
                                        .executes(c -> {
                                            ServerPlayer p = EntityArgument.getPlayer(c, "jugador");
                                            int n = giveCoupons(p, IntegerArgumentType.getInteger(c, "cantidad"));
                                            c.getSource().sendSuccess(() -> Component.literal(
                                                    "Le diste " + n + " cupones a " + p.getGameProfile().getName()), true);
                                            return n;
                                        }))))
                .then(Commands.literal("puesto").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("colocar")
                                .then(Commands.literal("fedra").executes(c -> place(c.getSource(),
                                        com.vectorga.outpost.Variant.FEDRA)))
                                .then(Commands.literal("luciernagas").executes(c -> place(c.getSource(),
                                        com.vectorga.outpost.Variant.LUCIERNAGAS))))
                        .then(Commands.literal("reponer").executes(c -> restock(c.getSource()))))
                .then(Commands.literal("puestos").requires(s -> s.hasPermission(2)).executes(c -> list(c.getSource())))
                .then(Commands.literal("encargos")
                        .then(Commands.literal("renovar").requires(s -> s.hasPermission(2))
                                .executes(c -> reroll(c.getSource(), c.getSource().getPlayerOrException()))
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .executes(c -> reroll(c.getSource(), EntityArgument.getPlayer(c, "jugador"))))))
                .then(Commands.literal("edificios").requires(s -> s.hasPermission(2))
                        .executes(c -> ownBuildings(c.getSource(), 32))
                        .then(Commands.argument("radio", IntegerArgumentType.integer(1, 64))
                                .executes(c -> ownBuildings(c.getSource(), IntegerArgumentType.getInteger(c, "radio")))))
                .then(Commands.literal("radio").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(c -> radio(c.getSource(), EntityArgument.getPlayer(c, "jugador")))))
                .then(Commands.literal("esporas").requires(s -> s.hasPermission(2))
                        .executes(c -> sporesInfo(c.getSource()))
                        .then(Commands.literal("crear")
                                .then(Commands.argument("desde", BlockPosArgument.blockPos())
                                        .then(Commands.argument("hasta", BlockPosArgument.blockPos())
                                                .executes(c -> sporesCreate(c.getSource(),
                                                        BlockPosArgument.getLoadedBlockPos(c, "desde"),
                                                        BlockPosArgument.getLoadedBlockPos(c, "hasta"))))))
                        .then(Commands.literal("borrar").executes(c -> sporesDelete(c.getSource()))))
                .then(Commands.literal("nota").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((c, sb) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        com.vectorga.notes.NoteData.all().stream().map(com.vectorga.notes.Note::id), sb))
                                .executes(c -> giveLore(c.getSource(),
                                        com.mojang.brigadier.arguments.StringArgumentType.getString(c, "id"), false))))
                .then(Commands.literal("casete").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((c, sb) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        com.vectorga.notes.TapeData.all().stream().map(com.vectorga.notes.Tape::id), sb))
                                .executes(c -> giveLore(c.getSource(),
                                        com.mojang.brigadier.arguments.StringArgumentType.getString(c, "id"), true))))
                .then(Commands.literal("asedio").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("empezar").executes(c -> siegeStart(c.getSource())))
                        .then(Commands.literal("terminar").executes(c -> siegeStop(c.getSource())))));
    }

    /** /vectorga encargos (para todos): tus encargos del día y la racha. */
    public static void registerPublic(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("vectorga").then(Commands.literal("encargos").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            com.vectorga.jobs.JobData.PlayerJobs pj = com.vectorga.jobs.JobData.get(p.serverLevel()).jobsFor(p);
            c.getSource().sendSuccess(() -> Component.translatable("vectorga.encargos.racha", pj.streak), false);
            for (com.vectorga.jobs.Job j : pj.jobs) {
                Component line = Component.empty()
                        .append(Component.translatable("vectorga.encargos.estado_" + j.state().name().toLowerCase()))
                        .append(": ").append(com.vectorga.jobs.JobText.describe(j, p));
                c.getSource().sendSuccess(() -> line, false);
            }
            return pj.jobs.size();
        })));
    }

    /** /vectorga nota|casete &lt;id&gt;: te da esa nota o casete para probarlo. */
    private static int giveLore(CommandSourceStack src, String id, boolean tape)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ItemStack stack;
        if (tape) {
            com.vectorga.notes.Tape t = com.vectorga.notes.TapeData.find(id);
            stack = t != null ? com.vectorga.notes.NoteStacks.tape(t) : ItemStack.EMPTY;
        } else {
            com.vectorga.notes.Note n = com.vectorga.notes.NoteData.find(id);
            stack = n != null ? com.vectorga.notes.NoteStacks.note(n) : ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            src.sendFailure(Component.literal("No existe '" + id + "'"));
            return 0;
        }
        if (!p.getInventory().add(stack)) {
            p.drop(stack, false);
        }
        return 1;
    }

    private static int reroll(CommandSourceStack src, ServerPlayer p) {
        com.vectorga.jobs.JobData.get(p.serverLevel()).reroll(p);
        src.sendSuccess(() -> Component.literal("Encargos nuevos para " + p.getGameProfile().getName()), true);
        return 1;
    }

    /** Lista los edificios propios cercanos (radio en chunks), el más cercano primero. */
    private static int ownBuildings(CommandSourceStack src, int radius) {
        net.minecraft.server.level.ServerLevel level = src.getLevel();
        mcjty.lostcities.api.ILostCities api = mcjty.lostcities.LostCities.lostCitiesImp;
        mcjty.lostcities.api.ILostCityInformation info = api == null ? null : api.getLostInfo(level);
        if (info == null) {
            src.sendSuccess(() -> Component.literal("Este mundo no tiene ciudades de Lost Cities"), false);
            return 0;
        }
        net.minecraft.core.BlockPos here = net.minecraft.core.BlockPos.containing(src.getPosition());
        int pcx = here.getX() >> 4;
        int pcz = here.getZ() >> 4;
        java.util.List<String[]> found = new java.util.ArrayList<>();
        java.util.List<Double> dist = new java.util.ArrayList<>();
        java.util.Set<String> seenMulti = new java.util.HashSet<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                mcjty.lostcities.api.ILostChunkInfo ch = info.getChunkInfo(pcx + dx, pcz + dz);
                if (ch == null || !ch.isCity() || ch.getBuildingId() == null) {
                    continue;
                }
                var type = com.vectorga.city.OwnBuildings.typeOf(ch.getBuildingId().toString());
                if (type.isEmpty()) {
                    continue;
                }
                int x = ((pcx + dx) << 4) + 8;
                int z = ((pcz + dz) << 4) + 8;
                if (com.vectorga.city.OwnBuildings.MULTI.contains(type.get())) {
                    String id = ch.getBuildingId().getPath();
                    int ox = id.charAt(id.length() - 2) - '0';
                    int oz = id.charAt(id.length() - 1) - '0';
                    String key = type.get() + "@" + (pcx + dx - ox) + "," + (pcz + dz - oz);
                    if (!seenMulti.add(key)) {
                        continue;
                    }
                }
                found.add(new String[]{type.get(), x + " " + z});
                dist.add(Math.sqrt((double) (x - here.getX()) * (x - here.getX()) + (double) (z - here.getZ()) * (z - here.getZ())));
            }
        }
        java.util.List<Integer> order = new java.util.ArrayList<>();
        for (int i = 0; i < found.size(); i++) {
            order.add(i);
        }
        order.sort(java.util.Comparator.comparingDouble(dist::get));
        if (order.isEmpty()) {
            src.sendSuccess(() -> Component.literal("No hay edificios propios en " + radius + " chunks a la redonda"), false);
        }
        for (int i : order) {
            String[] f = found.get(i);
            long d = Math.round(dist.get(i));
            src.sendSuccess(() -> Component.literal(f[0] + " en " + f[1] + " (a " + d + " bloques)"), false);
        }
        return order.size();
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

    /** /vectorga esporas: si estás en una zona y cuántas hay a 128 bloques. */
    static int sporesInfo(CommandSourceStack src) {
        BlockPos at = BlockPos.containing(src.getPosition());
        SporeData data = SporeData.get(src.getLevel());
        SporeBox here = data.boxAt(at);
        int near = data.near(at, 128).size();
        src.sendSuccess(() -> Component.literal((here == null ? "No estás en una zona de esporas"
                : "Estás en una zona de esporas (y " + here.minY() + " a " + here.maxY() + ")")
                + ". Zonas a 128 bloques: " + near + ". Total en el mundo: " + data.count()), false);
        return near;
    }

    /** /vectorga esporas crear desde hasta: una caja por chunk cubierto. */
    static int sporesCreate(CommandSourceStack src, BlockPos a, BlockPos b) {
        SporeData data = SporeData.get(src.getLevel());
        SporeBox box = new SporeBox(Math.min(a.getY(), b.getY()), Math.max(a.getY(), b.getY()));
        int n = 0;
        for (int cx = Math.min(a.getX(), b.getX()) >> 4; cx <= Math.max(a.getX(), b.getX()) >> 4; cx++) {
            for (int cz = Math.min(a.getZ(), b.getZ()) >> 4; cz <= Math.max(a.getZ(), b.getZ()) >> 4; cz++) {
                data.add(cx, cz, box);
                n++;
            }
        }
        int made = n;
        src.sendSuccess(() -> Component.literal("Zona de esporas marcada en " + made + " chunk(s), y "
                + box.minY() + " a " + box.maxY()), true);
        return made;
    }

    /** /vectorga esporas borrar: las zonas del chunk donde estás. */
    static int sporesDelete(CommandSourceStack src) {
        BlockPos at = BlockPos.containing(src.getPosition());
        int n = SporeData.get(src.getLevel()).removeChunk(at.getX() >> 4, at.getZ() >> 4);
        src.sendSuccess(() -> Component.literal("Zonas de esporas borradas en este chunk: " + n), true);
        return n;
    }

    /** /vectorga radio jugador: le revela ya el puesto más cercano. */
    static int radio(CommandSourceStack src, net.minecraft.server.level.ServerPlayer p) {
        java.util.Optional<com.vectorga.outpost.Outpost> o = com.vectorga.outpost.OutpostRadio.reveal(p);
        src.sendSuccess(() -> Component.literal(o.isPresent() ? "Radio enviada a " + p.getName().getString()
                + ": puesto " + o.get().id() : "No hay ningún puesto posible cerca de " + p.getName().getString()), true);
        return o.isPresent() ? 1 : 0;
    }

    private static int siegeStart(CommandSourceStack src) {
        net.minecraft.server.level.ServerLevel level = src.getLevel();
        var o = com.vectorga.outpost.OutpostData.get(level).nearest(BlockPos.containing(src.getPosition()));
        if (o.isEmpty()) {
            src.sendFailure(Component.translatable("vectorga.asedio.sin_puesto"));
            return 0;
        }
        if (com.vectorga.siege.SiegeData.get(level).active() != null) {
            siegeStop(src);
        }
        com.vectorga.siege.SiegeService.start(level, o.get());
        return 1;
    }

    private static int siegeStop(CommandSourceStack src) {
        net.minecraft.server.level.ServerLevel level = src.getLevel();
        var data = com.vectorga.siege.SiegeData.get(level);
        if (data.active() == null) {
            src.sendFailure(Component.translatable("vectorga.asedio.no_hay"));
            return 0;
        }
        com.vectorga.siege.SiegeService.end(level, data, null, false);
        src.sendSuccess(() -> Component.translatable("vectorga.asedio.terminado"), true);
        return 1;
    }
}
