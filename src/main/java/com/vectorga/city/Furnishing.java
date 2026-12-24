package com.vectorga.city;

import com.vectorga.city.BarrelSpots.Cell;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Decide cómo se amuebla un piso de 16x16 de un edificio de Lost Cities (lógica pura). */
public final class Furnishing {
    public static final String RF = "refurbished_furniture:";
    public static final String HE = "horror_element_mod:";
    public static final String SUP = "supplementaries:";
    public static final String FD = "farmersdelight:";
    public static final String IW = "immersive_weathering:";
    /**
     * Los muebles de Refurbished tienen el frente del lado contrario a su propiedad "facing" (en el juego quedaban de
     * espaldas a la habitación); el resto de los bloques miran hacia su "facing".
     */
    public static boolean frontOppositeToFacing(String id) {
        return id.startsWith(RF);
    }

    public static final String LOOT_COCINA = "vectorga:chests/cocina";
    public static final String LOOT_OFICINA = "vectorga:chests/oficina";
    public static final String LOOT_BOTIQUIN = "vectorga:chests/botiquin";

    public enum Room {
        COCINA(25), LIVING(30), OFICINA(25), BANO(10), SAQUEADO(10),
        // Ambientes de los edificios propios: peso 0, nunca salen al azar (los elige OwnBuildings.room).
        FARMACIA(0), HOSPITAL_GUARDIA(0), HOSPITAL_SALA(0), SUPERMERCADO(0), ALMACEN(0), COMISARIA(0), ARMERIA(0),
        ESTACIONAMIENTO(0);

        final int weight;

        Room(int weight) {
            this.weight = weight;
        }
    }

    /** Un mueble: id ya con su variante, si va contra pared, tabla de loot (o null) y bloque de arriba (o null). */
    public record Piece(String id, boolean wall, String loot, String above) {}

    /** Dónde va un mueble; {@code wallSide} es la dirección {dx, dz} de la pared (null en las del centro). */
    public record Placement(int x, int z, Piece piece, int[] wallSide) {}

    private static final String[] WOODS = {"oak", "spruce", "dark_oak", "birch"};
    private static final String[] COLORS = {"white", "light_gray", "gray", "brown", "black"};
    private static final String[] TONES = {"light", "dark"};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private Furnishing() {}

    public static Room pickRoom(double unit) {
        int total = 0;
        for (Room r : Room.values()) {
            total += r.weight;
        }
        double acc = 0;
        for (Room r : Room.values()) {
            acc += (double) r.weight / total;
            if (unit < acc) {
                return r;
            }
        }
        return Room.SAQUEADO;
    }

    /** Las piezas del ambiente, en orden de importancia, con las variantes del piso. */
    static List<Piece> pieces(Room room, Random rnd) {
        String wood = WOODS[rnd.nextInt(WOODS.length)];
        String color = COLORS[rnd.nextInt(COLORS.length)];
        String tone = TONES[rnd.nextInt(TONES.length)];
        List<Piece> p = new ArrayList<>();
        switch (room) {
            case COCINA -> {
                // En Refurbished el freezer va abajo y la heladera arriba.
                p.add(new Piece(RF + tone + "_freezer", true, LOOT_COCINA, RF + tone + "_fridge"));
                p.add(new Piece(RF + tone + "_stove", true, null, null));
                p.add(new Piece(RF + wood + "_kitchen_sink", true, null, null));
                p.add(new Piece(RF + wood + "_kitchen_storage_cabinet", true, LOOT_COCINA, null));
                p.add(new Piece(RF + wood + "_kitchen_cabinetry", true, null, null));
                p.add(new Piece(RF + wood + "_kitchen_drawer", true, LOOT_COCINA, null));
            }
            case LIVING -> {
                p.add(new Piece(RF + color + "_sofa", true, null, null));
                p.add(new Piece(RF + "television", true, null, null));
                p.add(new Piece(RF + wood + "_table", false, null, null));
                p.add(new Piece(RF + color + "_sofa", true, null, null));
                p.add(new Piece(RF + color + "_lamp", true, null, null));
                p.add(new Piece(RF + wood + "_chair", false, null, null));
            }
            case OFICINA -> {
                p.add(new Piece(RF + wood + "_desk", true, null, null));
                p.add(new Piece(RF + "computer", true, null, null));
                p.add(new Piece(RF + wood + "_storage_cabinet", true, LOOT_OFICINA, null));
                p.add(new Piece(RF + wood + "_desk", true, null, null));
                p.add(new Piece(RF + wood + "_drawer", true, LOOT_OFICINA, null));
                p.add(new Piece(RF + wood + "_chair", false, null, null));
            }
            case BANO -> {
                p.add(new Piece(RF + color + "_toilet", true, null, null));
                p.add(new Piece(RF + color + "_basin", true, null, null));
                p.add(new Piece(RF + wood + "_drawer", true, LOOT_BOTIQUIN, null));
            }
            case SAQUEADO -> {
            }
            case FARMACIA -> {
                String loot = "vectorga:chests/farmacia";
                p.add(new Piece(RF + wood + "_storage_cabinet", true, loot, null));
                p.add(new Piece(SUP + "jar", true, null, null));
                p.add(new Piece(RF + wood + "_drawer", true, loot, null));
                p.add(new Piece(SUP + "item_shelf", true, null, null));
                p.add(new Piece(SUP + "jar", true, null, null));
                p.add(new Piece(RF + color + "_basin", true, null, null));
            }
            case HOSPITAL_GUARDIA, HOSPITAL_SALA -> {
                String loot = "vectorga:chests/hospital";
                p.add(new Piece(HE + "hospital_bed", true, null, null));
                p.add(new Piece(RF + wood + "_drawer", true, loot, null));
                if (room == Room.HOSPITAL_GUARDIA) {
                    p.add(new Piece(RF + wood + "_desk", true, null, null));
                    p.add(new Piece(RF + "computer", true, null, null));
                } else {
                    p.add(new Piece(HE + "hospital_bed", true, null, null));
                    p.add(new Piece(HE + "hospital_bed", true, null, null));
                }
                p.add(new Piece(RF + wood + "_storage_cabinet", true, loot, null));
                p.add(new Piece(RF + color + "_basin", true, null, null));
            }
            case SUPERMERCADO -> {
                String loot = "vectorga:chests/supermercado";
                p.add(new Piece(RF + tone + "_freezer", true, loot, RF + tone + "_fridge"));
                p.add(new Piece(FD + "potato_crate", true, null, null));
                p.add(new Piece(FD + "carrot_crate", true, null, null));
                p.add(new Piece(SUP + "sack", true, loot, null));
                p.add(new Piece(FD + "cabbage_crate", true, null, null));
                p.add(new Piece(FD + "onion_crate", true, null, null));
            }
            case ALMACEN -> {
                String loot = "vectorga:chests/almacen";
                p.add(new Piece(FD + wood + "_cabinet", true, loot, null));
                p.add(new Piece(SUP + "sack", true, loot, null));
                p.add(new Piece(FD + "rice_bag", true, null, null));
                p.add(new Piece(RF + wood + "_crate", true, loot, null));
                p.add(new Piece(RF + color + "_cooler", true, null, null));
                p.add(new Piece(FD + "potato_crate", true, null, null));
            }
            case COMISARIA -> {
                String loot = "vectorga:chests/comisaria";
                p.add(new Piece(RF + wood + "_desk", true, null, null));
                p.add(new Piece(RF + "computer", true, null, null));
                p.add(new Piece(RF + wood + "_storage_cabinet", true, loot, null));
                p.add(new Piece(SUP + "notice_board", true, null, null));
                p.add(new Piece(RF + wood + "_chair", false, null, null));
                p.add(new Piece(HE + "barbed_wire", true, null, null));
            }
            case ARMERIA -> {
                String loot = "vectorga:chests/armeria";
                p.add(new Piece(SUP + "item_shelf", true, null, null));
                p.add(new Piece(RF + wood + "_storage_cabinet", true, loot, null));
                p.add(new Piece(RF + "workbench", true, null, null));
                p.add(new Piece(SUP + "item_shelf", true, null, null));
                p.add(new Piece(RF + wood + "_crate", true, loot, null));
            }
            case ESTACIONAMIENTO -> {
                p.add(new Piece(RF + "recycle_bin", true, null, null));
                p.add(new Piece(IW + "oak_leaf_pile", false, null, null));
                p.add(new Piece(IW + "moss", true, null, null));
                p.add(new Piece(IW + "oak_leaf_pile", true, null, null));
                p.add(new Piece(IW + "moss", false, null, null));
            }
        }
        return p;
    }

    /** Plan de muebles para un piso: de 3 a {@code max} (o hasta {@code max} si es menor a 3), reproducible. */
    public static List<Placement> plan(Cell[][] grid, Room room, int max, long seed) {
        List<Placement> out = new ArrayList<>();
        Random rnd = new Random(seed);
        List<Piece> pieces = pieces(room, rnd);
        if (pieces.isEmpty() || max <= 0) {
            return out;
        }
        int lo = Math.min(3, max);
        int hi = Math.min(max, pieces.size());
        int count = lo >= hi ? hi : lo + rnd.nextInt(hi - lo + 1);

        List<int[]> wallCells = new ArrayList<>();
        List<int[]> centerCells = new ArrayList<>();
        for (int x = 0; x < grid.length; x++) {
            for (int z = 0; z < grid[x].length; z++) {
                if (grid[x][z] != Cell.FLOOR_AIR || hasNeighbor(grid, x, z, Cell.PASSAGE)) {
                    continue;
                }
                if (hasNeighbor(grid, x, z, Cell.WALL)) {
                    wallCells.add(new int[] {x, z});
                } else if (allNeighbors(grid, x, z, Cell.FLOOR_AIR)) {
                    centerCells.add(new int[] {x, z});
                }
            }
        }
        Collections.shuffle(wallCells, rnd);
        Collections.shuffle(centerCells, rnd);
        Set<Long> used = new HashSet<>();
        for (int i = 0; i < count; i++) {
            Piece piece = pieces.get(i);
            int[] cell = take(piece.wall() ? wallCells : centerCells, used);
            if (cell == null) {
                continue;
            }
            out.add(new Placement(cell[0], cell[1], piece, piece.wall() ? BarrelSpots.wallSide(grid, cell[0], cell[1]) : null));
        }
        return out;
    }

    // ---------- capa de abandono (Horror Element) ----------

    private static final String[] DECAY = {
        "blood_1", "blood_2", "blood_3", "blood_4", "blood_5", "blood_6", "blood_7", "blood_8", "blood_9", "blood_10",
        "human_remains", "rotten_body", "marine_body", "scientist_body", "hazzmat_body", "cordycepsfarmer"};
    private static final int[] DECAY_WEIGHTS = {6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 4, 2, 2, 2, 1};
    public static final int DECAY_KINDS = DECAY.length;

    public static String decayId(int kind) {
        return HE + DECAY[kind];
    }

    /** Hasta {@code max} decoraciones de abandono {x, z, tipo} en celdas libres que no estén en {@code taken}. */
    public static List<int[]> decay(Cell[][] grid, Set<Long> taken, int max, long seed) {
        List<int[]> out = new ArrayList<>();
        Random rnd = new Random(seed ^ 0x5DEECE66DL);
        if (max <= 0) {
            return out;
        }
        int count = rnd.nextInt(max + 1);
        List<int[]> cells = new ArrayList<>();
        for (int x = 0; x < grid.length; x++) {
            for (int z = 0; z < grid[x].length; z++) {
                if (grid[x][z] == Cell.FLOOR_AIR && !taken.contains(key(x, z)) && !hasNeighbor(grid, x, z, Cell.PASSAGE)) {
                    cells.add(new int[] {x, z});
                }
            }
        }
        Collections.shuffle(cells, rnd);
        int total = 0;
        for (int w : DECAY_WEIGHTS) {
            total += w;
        }
        for (int i = 0; i < count && i < cells.size(); i++) {
            int roll = rnd.nextInt(total);
            int kind = 0;
            while (roll >= DECAY_WEIGHTS[kind]) {
                roll -= DECAY_WEIGHTS[kind];
                kind++;
            }
            out.add(new int[] {cells.get(i)[0], cells.get(i)[1], kind});
        }
        return out;
    }

    /** El televisor del living sale roto el 30 % de las veces. */
    public static boolean brokenTv(long seed) {
        return new Random(seed ^ 0x2545F4914F6CDD1DL).nextDouble() < 0.3;
    }

    public static long key(int x, int z) {
        return ((long) x << 8) | z;
    }

    private static int[] take(List<int[]> cells, Set<Long> used) {
        for (int[] c : cells) {
            if (used.add(key(c[0], c[1]))) {
                return c;
            }
        }
        return null;
    }

    private static Cell at(Cell[][] g, int x, int z) {
        return x < 0 || z < 0 || x >= g.length || z >= g[x].length ? Cell.NO_FLOOR : g[x][z];
    }

    private static boolean hasNeighbor(Cell[][] g, int x, int z, Cell kind) {
        for (int[] d : SIDES) {
            if (at(g, x + d[0], z + d[1]) == kind) {
                return true;
            }
        }
        return false;
    }

    private static boolean allNeighbors(Cell[][] g, int x, int z, Cell kind) {
        for (int[] d : SIDES) {
            if (at(g, x + d[0], z + d[1]) != kind) {
                return false;
            }
        }
        return true;
    }
}
