package com.vectorga.city;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.vectorga.city.BarrelSpots.Cell;
import com.vectorga.city.Furnishing.Placement;
import com.vectorga.city.Furnishing.Room;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class FurnishingTest {
    static Cell at(Cell[][] g, int x, int z) {
        return x < 0 || z < 0 || x >= 16 || z >= 16 ? Cell.NO_FLOOR : g[x][z];
    }

    static boolean neighbor(Cell[][] g, int x, int z, Cell kind) {
        return at(g, x + 1, z) == kind || at(g, x - 1, z) == kind || at(g, x, z + 1) == kind || at(g, x, z - 1) == kind;
    }

    @Test
    public void pickRoomFollowsWeights() {
        assertEquals(Room.COCINA, Furnishing.pickRoom(0.0));
        assertEquals(Room.COCINA, Furnishing.pickRoom(0.24));
        assertEquals(Room.LIVING, Furnishing.pickRoom(0.26));
        assertEquals(Room.OFICINA, Furnishing.pickRoom(0.6));
        assertEquals(Room.BANO, Furnishing.pickRoom(0.85));
        assertEquals(Room.SAQUEADO, Furnishing.pickRoom(0.99));
    }

    @Test
    public void planStaysOnFreeCellsAgainstWalls() {
        Cell[][] g = BarrelSpotsTest.room();
        for (Room r : Room.values()) {
            for (long seed = 1; seed <= 30; seed++) {
                List<Placement> plan = Furnishing.plan(g, r, 6, seed);
                Set<Long> used = new HashSet<>();
                if (r != Room.SAQUEADO) {
                    assertTrue(r + " piezas: " + plan.size(), plan.size() >= 3 && plan.size() <= 6);
                }
                for (Placement p : plan) {
                    assertEquals(Cell.FLOOR_AIR, g[p.x()][p.z()]);
                    assertTrue("celda repetida", used.add(((long) p.x() << 8) | p.z()));
                    if (p.piece().wall()) {
                        assertTrue(neighbor(g, p.x(), p.z(), Cell.WALL));
                        assertTrue(p.wallSide() != null);
                        assertEquals(Cell.WALL, at(g, p.x() + p.wallSide()[0], p.z() + p.wallSide()[1]));
                    } else {
                        assertFalse(neighbor(g, p.x(), p.z(), Cell.WALL));
                    }
                }
            }
        }
    }

    @Test
    public void planNeverUsesCellsNextToPassages() {
        Cell[][] g = BarrelSpotsTest.room();
        for (int i = 1; i < 15; i++) {
            g[i][1] = Cell.PASSAGE; // una fila entera de puertas pegada a la pared norte
        }
        for (long seed = 1; seed <= 30; seed++) {
            for (Placement p : Furnishing.plan(g, Room.COCINA, 6, seed)) {
                assertFalse(neighbor(g, p.x(), p.z(), Cell.PASSAGE));
            }
        }
    }

    @Test
    public void noWallCellsNoFurniture() {
        Cell[][] g = BarrelSpotsTest.fill(Cell.NO_FLOOR);
        g[7][7] = Cell.FLOOR_AIR;
        assertTrue(Furnishing.plan(g, Room.LIVING, 6, 3L).stream().noneMatch(p -> p.piece().wall()));
    }

    @Test
    public void saqueadoPlansNothing() {
        assertTrue(Furnishing.plan(BarrelSpotsTest.room(), Room.SAQUEADO, 6, 5L).isEmpty());
    }

    @Test
    public void planIsReproducible() {
        Cell[][] g = BarrelSpotsTest.room();
        List<Placement> a = Furnishing.plan(g, Room.OFICINA, 6, 99L);
        List<Placement> b = Furnishing.plan(g, Room.OFICINA, 6, 99L);
        assertEquals(a.size(), b.size());
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i).x(), b.get(i).x());
            assertEquals(a.get(i).z(), b.get(i).z());
            assertEquals(a.get(i).piece().id(), b.get(i).piece().id());
        }
    }

    @Test
    public void kitchenHasLootedStorage() {
        boolean found = false;
        for (long seed = 1; seed <= 20 && !found; seed++) {
            found = Furnishing.plan(BarrelSpotsTest.room(), Room.COCINA, 6, seed).stream()
                    .anyMatch(p -> "vectorga:chests/cocina".equals(p.piece().loot()));
        }
        assertTrue(found);
    }

    @Test
    public void decayNeverOnTakenCells() {
        Cell[][] g = BarrelSpotsTest.room();
        Set<Long> taken = new HashSet<>();
        for (int x = 1; x < 15; x++) {
            for (int z = 1; z < 8; z++) {
                taken.add(((long) x << 8) | z);
            }
        }
        for (long seed = 1; seed <= 30; seed++) {
            List<int[]> d = Furnishing.decay(g, taken, 3, seed);
            assertTrue(d.size() <= 3);
            for (int[] e : d) {
                assertFalse(taken.contains(((long) e[0] << 8) | e[1]));
                assertEquals(Cell.FLOOR_AIR, g[e[0]][e[1]]);
            }
        }
    }

    @Test
    public void decayIdsAreAllowed() {
        for (int i = 0; i < Furnishing.DECAY_KINDS; i++) {
            String id = Furnishing.decayId(i);
            assertTrue(id, id.startsWith("horror_element_mod:"));
            assertFalse(id, id.matches(".*(hanging|crucified|impaled|self_terminated|sliced|spiked|beheaded|eyes|herobrine|trig|sound|atmosphere|cursed).*"));
        }
    }

    @Test
    public void refurbishedFrontIsOppositeOfFacing() {
        assertTrue(Furnishing.frontOppositeToFacing("refurbished_furniture:light_fridge"));
        assertFalse(Furnishing.frontOppositeToFacing("horror_element_mod:broken_tv"));
        assertFalse(Furnishing.frontOppositeToFacing("minecraft:furnace"));
    }

    @Test
    public void freezerGoesBelowFridge() {
        for (int i = 0; i < 20; i++) {
            Furnishing.Piece first = Furnishing.pieces(Room.COCINA, new java.util.Random(i)).get(0);
            assertTrue(first.id(), first.id().endsWith("_freezer"));
            assertTrue(first.above(), first.above().endsWith("_fridge"));
        }
    }

    @Test
    public void ownRoomsNeverComeUpAtRandom() {
        Set<Room> own = Set.of(Room.FARMACIA, Room.HOSPITAL_GUARDIA, Room.HOSPITAL_SALA, Room.SUPERMERCADO,
                Room.ALMACEN, Room.COMISARIA, Room.ARMERIA, Room.ESTACIONAMIENTO);
        java.util.Random r = new java.util.Random(3);
        for (int i = 0; i < 10000; i++) {
            assertFalse(own.contains(Furnishing.pickRoom(r.nextDouble())));
        }
    }

    @Test
    public void supermarketUsesOnlyItsPieces() {
        Cell[][] g = BarrelSpotsTest.room();
        for (long seed = 0; seed < 20; seed++) {
            for (Placement pl : Furnishing.plan(g, Room.SUPERMERCADO, 6, seed)) {
                String id = pl.piece().id();
                assertTrue(id, id.startsWith("farmersdelight:") || id.startsWith("supplementaries:")
                        || id.endsWith("_fridge") || id.endsWith("_freezer"));
            }
        }
    }

    @Test
    public void ownRoomsUseTheBuildingLoot() {
        Cell[][] g = BarrelSpotsTest.room();
        boolean any = false;
        for (Placement pl : Furnishing.plan(g, Room.FARMACIA, 6, 7)) {
            if (pl.piece().loot() != null) {
                any = true;
                assertEquals("vectorga:chests/farmacia", pl.piece().loot());
            }
        }
        assertTrue("la farmacia no tiene muebles con loot", any);
    }
}
