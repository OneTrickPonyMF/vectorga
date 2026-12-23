# Vectorga: amueblado de los edificios de Lost Cities — Plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que cada piso de los edificios nuevos de Lost Cities quede amueblado con Refurbished Furniture según un ambiente sorteado, con muebles que guardan loot coherente y una capa de abandono de Horror Element.

**Architecture:** Lógica pura (`city/Furnishing`) decide ambiente, piezas, variantes y posiciones sobre la grilla de celdas que ya usa `BarrelSpots`. `city/FurnishingPlacer` la aplica en el mundo dentro de `CityEvents.processChunk`, antes de los barriles. Los ids de bloques se resuelven por registro: si un mod falta, la pieza se saltea.

**Tech Stack:** igual que la parte 1 (Forge 1.20.1, Lost Cities 1.20-7.5.13, JUnit 4, GameTests en CI). Refurbished Furniture y Horror Element no están en CI: las GameTests usan un resolvedor con bloques vanilla.

**Spec:** Claude Doc https://claude.ai/artifact/YGLEGzGYN4dPwUjG8AFh1s — sección "Amueblado de los edificios de Lost Cities".

## Global Constraints

- Ambientes y pesos: cocina 25, living 30, oficina 25, baño 10, saqueado 10.
- De 3 a 6 muebles por piso amueblado; contra paredes, mirando al centro; nunca al lado de puertas, escaleras ni ventanas. Barriles después, en lo que queda.
- Loot: `vectorga:chests/cocina` (comida), `vectorga:chests/oficina` (papel, materiales, 10 % cupones), `vectorga:chests/botiquin` (vendas, curitas, a veces morfina). Chico: es compartido (sin Lootr).
- Abandono: 0 a 3 por piso entre `blood_1..10`, `human_remains`, `rotten_body`, `marine_body`, `scientist_body`, `hazzmat_body`, muy raro `cordycepsfarmer`; televisor → `broken_tv` el 30 %; barricadas en 15 % de las ventanas de los pisos 0 y 1. Nada sobrenatural ni cuerpos colgados, crucificados, empalados o mutilados.
- Config `amueblado`: `activado` true, `chancePiso` 0.8, `maxMuebles` 6, `maxAbandono` 3, `chanceBarricada` 0.15.

## Review Focus

1. La dirección "facing" de Refurbished podría ser la opuesta a la supuesta (frente hacia `facing`): una constante `FRONT_FACES_FACING` lo invierte; se verifica a ojo en el mundo (Task 4).
2. Mods ausentes (Refurbished u Horror sin instalar): la pieza se saltea sin error → GameTest `missingBlocksAreSkipped` (Task 3).
3. Pisos en ruinas o muy chicos (sin celdas contra pared): no se pone nada → `FurnishingTest.noWallCellsNoFurniture` (Task 1).
4. La heladera con freezer necesita dos de alto: solo donde hay aire arriba → cubierto porque `FLOOR_AIR` exige aire en pies y cabeza.
5. Muebles y barriles compitiendo por las mismas celdas: los barriles clasifican el piso después de amueblar → GameTest `barrelsNeverReplaceFurniture` (Task 3).

---

### Task 1: Lógica pura del amueblado

**Files:** Create `src/main/java/com/vectorga/city/Furnishing.java`; Test `src/test/java/com/vectorga/city/FurnishingTest.java`.

**Interfaces — Produces:**
- `enum Furnishing.Room { COCINA(25), LIVING(30), OFICINA(25), BANO(10), SAQUEADO(10) }` y `static Room pickRoom(double unit)`.
- `record Piece(String id, boolean wall, String loot, String above)` — `id` ya con variante (p. ej. `refurbished_furniture:spruce_kitchen_cabinetry`), `wall` = va contra pared (si no, al centro), `loot` = tabla o null, `above` = bloque encima o null (freezer).
- `record Placement(int x, int z, Piece piece, int[] wallSide)`.
- `static List<Placement> plan(BarrelSpots.Cell[][] grid, Room room, int max, long seed)` — elige `3..max` piezas del ambiente (si `max < 3`, hasta `max`), variantes de madera/color/tono fijas por piso, celdas contra pared sin pasos al lado para las de pared, celdas con las 4 vecinas `FLOOR_AIR` para las del centro; nunca dos piezas en la misma celda; reproducible con `seed`.
- `static List<int[]> decay(BarrelSpots.Cell[][] grid, Set<Long> taken, int max, long seed)` → `{x, z, kindIndex}` y `static String decayId(int kindIndex)`.
- `static boolean brokenTv(long seed)` (30 %).

- [ ] Tests (fallan primero): `pickRoomFollowsWeights` (unit 0.0 → COCINA, 0.24 → COCINA, 0.26 → LIVING, 0.99 → SAQUEADO); `planStaysOnFreeCellsAgainstWalls`; `planNeverUsesCellsNextToPassages`; `noWallCellsNoFurniture`; `saqueadoPlansNothing`; `planIsReproducible`; `kitchenHasLootedStorage` (alguna pieza con `loot == "vectorga:chests/cocina"`); `decayNeverOnTakenCells`; `decayIdsAreAllowed` (ningún id con `hanging|crucified|impaled|self_terminated|sliced|spiked|beheaded|eyes|herobrine|trig|sound|atmosphere|cursed`).
- [ ] Implementar → `tools/pruebas_logica.sh` OK.

### Task 2: Tablas de loot de los muebles

**Files:** Create `data/vectorga/loot_tables/chests/{cocina,oficina,botiquin}.json`; Modify `VectorgaGameTests.java`.

- [ ] GameTests: `furnitureLootIsSmall` (200 tiradas de cada una: entre 1 y 4 stacks, nada de TACZ salvo munición en oficina no); `officeCouponsAreRare` (entre 5 % y 18 % de tiradas con cupones); `medicineCabinetHasHealing` (todas dan algo de First Aid o su reemplazo vanilla `minecraft:paper`/`minecraft:honey_bottle`).
- [ ] Tablas con `saqueadores:item_opcional` como en la parte 1.

### Task 3: Colocación en el mundo

**Files:** Create `src/main/java/com/vectorga/city/FurnishingPlacer.java`; Modify `CityEvents.java`, `VectorgaConfig.java`, `VectorgaGameTests.java`.

**Interfaces — Produces:** `FurnishingPlacer.furnish(WorldGenLevel level, BlockPos chunkOrigin, int floorY, int floorIndex, long seed, Function<String, BlockState> resolver) -> int` (piezas puestas); `FurnishingPlacer.REGISTRY` = resolvedor por `ForgeRegistries.BLOCKS` (null si falta).

- [ ] Facing: frente mirando hacia el centro (`facing` = lado opuesto a la pared) salvo que `FRONT_FACES_FACING` sea false. Propiedad `facing` por nombre, solo si existe y acepta el valor.
- [ ] Contenedores con `loot` reciben su tabla con `RandomizableContainerBlockEntity.setLootTable`.
- [ ] Capa de abandono en celdas libres; televisor roto 30 %; barricadas: en pisos 0 y 1, cada bloque de vidrio o panel a la altura de pies o cabeza en el borde del chunk se cambia por una barricada con `chanceBarricada`.
- [ ] `CityEvents.processChunk`: por piso, si `activado` y tirada `< chancePiso`, `furnish` y después `fillFloor`.
- [ ] GameTests con un resolvedor vanilla (paredes → `minecraft:furnace`, centro → `minecraft:crafting_table`, contenedores → `minecraft:barrel`, decoración → `minecraft:cobweb`): `furnishPlacesAgainstWalls` (habitación 10×10 con puerta: 3 a 6 piezas, ninguna al lado de la puerta, los hornos miran al lado opuesto de su pared, los barriles de muebles con tabla de su ambiente); `missingBlocksAreSkipped` (resolvedor que devuelve null: 0 piezas, sin excepción); `barrelsNeverReplaceFurniture` (después de `furnish`, `fillFloor` no pisa ninguna pieza).

### Task 4: Prueba en el mundo

- [ ] Jar en la copia y en Backup 4; mundo nuevo con el perfil del usuario; `/escanear` y recorrida: muebles presentes, orientación correcta (si están de espaldas, invertir `FRONT_FACES_FACING`), loot en heladeras y botiquines.
