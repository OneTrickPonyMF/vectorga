# Vectorga, parte 1: loot de ciudades y cupones — Plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Un mod Forge nuevo, Vectorga, que agrega el cupón de racionamiento, reemplaza el loot de los cofres de Lost Cities por loot al estilo TLOU con cupones, agrega barriles con loot en los pisos de los edificios y hace que los saqueadores suelten cupones.

**Architecture:** Proyecto Forge 1.20.1 calcado de Saqueadores (mismo Gradle, mismo CI con JUnit + GameTests + arranque de servidor). El loot es datos: tablas `vectorga:chests/*` y un `chestloot.json` que pisa el de Lost Cities (Vectorga carga después). Los barriles se ponen en `LostCityEvent.PostGenCityChunkEvent` con una elección de lugares en lógica pura. Los cupones de saqueador salen de `LivingDropsEvent`, sin tocar Saqueadores.

**Tech Stack:** Java 17, Forge 47.4.0 (servidor 47.4.6), mappings oficiales, ForgeGradle 6, Lost Cities 1.20-7.5.13 (API `mcjty.lostcities.api`), Saqueadores 0.1.0, TACZ 1.1.7 (Modrinth maven), JUnit 4.

**Spec:** Claude Doc "Vectorga: ciudades, cupones y comerciantes" — https://claude.ai/artifact/YGLEGzGYN4dPwUjG8AFh1s (secciones "Cómo encaja", "Parte 1" y "Configuración y comandos").

## Global Constraints

- Mod id `vectorga`, paquete `com.vectorga`, versión `0.1.0`, licencia MIT, autor Mauro. Textos de juego en español.
- Minecraft 1.20.1, Forge `[47,)`, Java 17, mappings `official 1.20.1`.
- Dependencias obligatorias en `mods.toml`: `lostcities` (ordering AFTER), `saqueadores` (ordering AFTER), `tacz`. Lootr y First Aid: nunca obligatorias.
- Cupón: `vectorga:cupon`, "Cupón de racionamiento", se apila de a 64, textura original generada por script (nada de otros juegos).
- `ciudad_comun`: 3 a 6 objetos; comida, vendas, materiales (hilo, papel, pepitas de hierro, cuero), munición suelta; 25 % de chance de 1 a 3 cupones.
- `ciudad_raro`: 3 a 5 objetos; más munición, morfina, 10 % de chance de arma o accesorio de TACZ, 3 a 8 cupones. Sale en pisos altos y sótanos.
- Nada de diamantes, esmeraldas, oro ni tablas de tesoro vanilla en el loot de ciudad.
- Config `vectorga-common.toml`, sección `loot`: chance de barril por piso 0.35, máximo 2 por piso, cupones de saqueador 0 a 3.
- Comando `/vectorga cupones <jugador> <cantidad>` (nivel de permiso 2).
- Builds y GameTests solo en GitHub Actions; lógica pura con `tools/pruebas_logica.sh` en local.
- El jar de Saqueadores en `libs/` es el último `saqueadores-0.1.0.jar` de la rama `etapa-4`.

## Review Focus

1. Pisos en ruinas de `ancient` (sin piso o con huecos): un barril nunca queda flotando ni sobre el vacío → `BarrelSpotsTest.cellWithoutFloorIsNeverChosen` (Task 5).
2. Barriles tapando puertas, escaleras o escaleras de mano → `BarrelSpotsTest.cellNextToPassageIsNeverChosen` (Task 5).
3. Chunks de ciudad que no son edificio (calles, parques, puentes) o con 0 pisos → `ExtraBarrelsTest.nonBuildingChunkHasNoFloors` (Task 5).
4. El `chestloot.json` de Lost Cities gana sobre el nuestro por orden de carga → GameTest `chestlootOverrideWins` (Task 3).
5. Generación en hilos de worldgen: usar el `RandomSource` del nivel no es seguro → semilla propia por chunk; `ExtraBarrelsTest.sameChunkSameSeedSameResult` (Task 5).

---

### Task 1: Proyecto base y CI

**Files:**
- Create: `settings.gradle`, `build.gradle`, `gradle.properties`, `.gitignore`, `README.md`, `LICENSE`
- Create: `.github/workflows/build.yml`
- Create: `libs/saqueadores-0.1.0.jar`, `libs/lostcities-1.20-7.5.13.jar`, `libs/LEEME.txt` (de dónde sale cada jar; Lost Cities es MIT)
- Create: `src/main/java/com/vectorga/VectorgaMod.java`, `src/main/java/com/vectorga/VectorgaConfig.java`
- Create: `src/main/resources/META-INF/mods.toml`, `src/main/resources/pack.mcmeta`
- Create: `src/main/java/com/vectorga/gametest/VectorgaGameTests.java`, `tools/gen_gametest_structure.py` → `data/vectorga/structures/gametest/plataforma.nbt` (16×8×16, piso de piedra en y=0)
- Create: `tools/pruebas_logica.sh`, `src/test/java/com/vectorga/SmokeTest.java`

**Interfaces:**
- Produces: `VectorgaMod.MOD_ID = "vectorga"`; `VectorgaConfig.SPEC` (COMMON) con `BARREL_CHANCE` (double, 0.35, rango 0–1), `BARREL_MAX` (int, 2, rango 0–4), `COUPON_DROP_MIN` (int, 0), `COUPON_DROP_MAX` (int, 3); GameTest template `"gametest/plataforma"`.

- [ ] **Step 1:** Copiar el Gradle de Saqueadores sin mixin ni el source set de First Aid. Repos: `flatDir { dir 'libs' }` y Modrinth maven (TACZ). Dependencias: `compileOnly fg.deobf("libs:lostcities:1.20-7.5.13")` y `runtimeOnly` del mismo; `runtimeOnly fg.deobf("libs:saqueadores:0.1.0")`; TACZ `runtimeOnly fg.deobf("maven.modrinth:SzzJttH8:3NpuJ7TJ")`; `testImplementation 'junit:junit:4.13.2'`.
- [ ] **Step 2:** `mods.toml` con las tres dependencias obligatorias de Global Constraints. `VectorgaMod` registra la config y escribe en el log `Vectorga cargado` al iniciar el servidor.
- [ ] **Step 3:** Workflow igual al de Saqueadores (JUnit → build → GameTest → arranque de servidor), cambiando: el artefacto `vectorga-jar`; antes de arrancar el servidor, escribir `run/defaultconfigs/lostcities-server.toml` con `[profiles]` `selectedProfile = "ancient"`; verificar en el log `Vectorga cargado` y `lostcities`, y fallar ante `ERROR.*vectorga` o `vectorga.*(Exception|Failed to)` o `ERROR.*lostcities.*vectorga`. Publicar el jar en el release `dev-<rama>` como Saqueadores.
- [ ] **Step 4:** GameTest `modLoaded`: `ModList.get().isLoaded("lostcities") && isLoaded("saqueadores")`.
- [ ] **Step 5:** Commit y push (el repositorio `OneTrickPonyMF/vectorga` lo crea el usuario). Expected: CI verde; el log del servidor tiene `Vectorga cargado`.

### Task 2: Cupón de racionamiento y comando

**Files:**
- Create: `src/main/java/com/vectorga/registry/ModItems.java`, `src/main/java/com/vectorga/command/VectorgaCommand.java`
- Create: `assets/vectorga/models/item/cupon.json`, `assets/vectorga/lang/es_es.json`, `assets/vectorga/lang/en_us.json` (los dos en español)
- Create: `tools/gen_texturas.py` → `assets/vectorga/textures/item/cupon.png` (16×16: papel beige con borde, sello y líneas; original)
- Modify: `VectorgaGameTests.java`

**Interfaces:**
- Produces: `ModItems.CUPON: RegistryObject<Item>` (id `cupon`, stack 64); comando raíz `/vectorga` registrado en `RegisterCommandsEvent`, con `cupones <jugador> <cantidad 1..640>`; método `static int giveCoupons(ServerPlayer p, int amount)` que devuelve lo entregado y tira al piso lo que no entra.

- [ ] **Step 1: GameTests que fallan** — `couponStacksTo64`: `new ItemStack(ModItems.CUPON.get()).getMaxStackSize() == 64`. `couponCommandGivesAmount`: jugador falso, `VectorgaCommand.giveCoupons(p, 100) == 100` y el inventario suma 100 cupones.
- [ ] **Step 2:** Implementar ítem, modelo, textura, nombres y comando (permiso 2).
- [ ] **Step 3:** Push. Expected: CI verde con las 3 GameTests.

### Task 3: Tablas de loot de ciudad y reglas de Lost Cities

**Files:**
- Create: `data/vectorga/loot_tables/chests/ciudad_comun.json`, `data/vectorga/loot_tables/chests/ciudad_raro.json`
- Create: `data/lostcities/lostcities/conditions/chestloot.json` (pisa el de Lost Cities)
- Modify: `VectorgaGameTests.java`

**Interfaces:**
- Consumes: `vectorga:cupon` (Task 2); funciones de Saqueadores `saqueadores:arma_al_azar`, `saqueadores:municion_al_azar`, `saqueadores:item_opcional` (campos `item`, `sino`).
- Produces: tablas `vectorga:chests/ciudad_comun` y `vectorga:chests/ciudad_raro` (las usa Task 5).

- [ ] **Step 1: GameTests que fallan**
  - `cityLootHasNoTreasure`: tirar `ciudad_comun` y `ciudad_raro` 200 veces cada una; ningún ítem en `{diamond, diamond_sword, emerald, gold_ingot, enchanted_golden_apple}`.
  - `commonLootGivesCouponsSometimes`: en 200 tiradas de `ciudad_comun`, entre 20 % y 30 % traen cupones y nunca más de 3; cada tirada da entre 3 y 6 stacks.
  - `rareLootAlwaysGivesCoupons`: 200 tiradas de `ciudad_raro`, todas con 3 a 8 cupones; al menos una trae un ítem de TACZ (`namespace == "tacz"`).
  - `chestlootOverrideWins`: `server.getResourceManager().getResource(new ResourceLocation("lostcities", "lostcities/conditions/chestloot.json"))` existe, su texto contiene `vectorga:chests/ciudad_comun` y no contiene `minecraft:chests/end_city_treasure`.
- [ ] **Step 2: Tablas.** Vendas, morfina y botiquín con `saqueadores:item_opcional` (`firstaid:bandage`/`firstaid:morphine`/`firstaid:plaster` con `sino` vanilla `minecraft:paper`/`minecraft:honey_bottle`). Comida vanilla y de Farmer's Delight con `item_opcional`. Munición con `minecraft:stick` + `saqueadores:municion_al_azar`. Arma con `minecraft:stick` + `saqueadores:arma_al_azar`; accesorio con `item_opcional` sobre un accesorio de TACZ y `sino` munición.
- [ ] **Step 3: `chestloot.json`.** Entradas: `ciudad_comun` factor 10 sin condición; `ciudad_raro` factor 6 con `"range": "3,100"`; `ciudad_raro` factor 6 con `"range": "-100,-1"`; `ciudad_raro` factor 20 con `"inpart": "rail_dungeon1"` y otra igual con `rail_dungeon2`. Ninguna tabla vanilla.
- [ ] **Step 4:** Push. Expected: CI verde; el log del servidor sin errores de Lost Cities sobre `chestloot`.

### Task 4: Cupones de saqueador

**Files:**
- Create: `src/main/java/com/vectorga/loot/CouponDrops.java` (lógica pura), `src/main/java/com/vectorga/loot/SaqueadorDropsEvents.java`
- Test: `src/test/java/com/vectorga/loot/CouponDropsTest.java`
- Modify: `VectorgaGameTests.java`, `tools/pruebas_logica.sh`

**Interfaces:**
- Consumes: `VectorgaConfig.COUPON_DROP_MIN/MAX`, `ModItems.CUPON`.
- Produces: `CouponDrops.count(int min, int max, double randomUnit) -> int` (uniforme entero entre min y max inclusive; min > max se trata como min = max).

- [ ] **Step 1: Tests puros que fallan** — `countStaysInRange` (randomUnit 0, 0.5, 0.999 → 0, 1 o 2, 3 con min 0 y max 3); `minAboveMaxUsesMin` (count(5, 2, 0.7) == 5).
- [ ] **Step 2:** `tools/pruebas_logica.sh` → Expected: FAIL (`CouponDrops` no existe).
- [ ] **Step 3:** Implementar `CouponDrops` y el handler de `LivingDropsEvent`: solo si `ForgeRegistries.ENTITY_TYPES.getKey(entity.getType())` es `saqueadores:saqueador`; agrega un `ItemEntity` con la cantidad, si es mayor a 0.
- [ ] **Step 4:** `tools/pruebas_logica.sh` → Expected: PASS.
- [ ] **Step 5: GameTest** `saqueadorDropsCoupons`: crear 20 saqueadores en la plataforma, matarlos con `kill()`, juntar los `ItemEntity` cercanos: algún cupón, y ningún montón de cupones mayor a 3 por saqueador (máximo 60 en total).
- [ ] **Step 6:** Push. Expected: CI verde.

### Task 5: Barriles extra en los edificios de Lost Cities

**Files:**
- Create: `src/main/java/com/vectorga/city/BarrelSpots.java`, `src/main/java/com/vectorga/city/ExtraBarrels.java` (lógica pura de pisos y semillas), `src/main/java/com/vectorga/city/CityEvents.java` (handler de Lost Cities)
- Test: `src/test/java/com/vectorga/city/BarrelSpotsTest.java`, `src/test/java/com/vectorga/city/ExtraBarrelsTest.java`
- Modify: `VectorgaGameTests.java`, `tools/pruebas_logica.sh`

**Interfaces:**
- Produces:
  - `enum BarrelSpots.Cell { FLOOR_AIR, WALL, PASSAGE, NO_FLOOR }` — `FLOOR_AIR`: aire con piso sólido abajo y aire arriba; `WALL`: bloque sólido; `PASSAGE`: puerta, escalera, escalera de mano, trampilla o vidrio de ventana; `NO_FLOOR`: aire sin piso.
  - `BarrelSpots.pick(Cell[][] grid16, int max, double chance, long seed) -> List<int[]>` — posiciones `{x, z}`: primero tira `chance` una vez por piso (si falla, lista vacía); después elige hasta `max` celdas `FLOOR_AIR` con al menos un vecino `WALL` en las 4 direcciones y ningún vecino `PASSAGE`, en orden reproducible con `seed`, sin dos barriles juntos.
  - `ExtraBarrels.floorYs(int groundY, int floors, int cellars) -> List<Integer>` — y del piso de cada nivel: `groundY + 6*k` para k de `-cellars` a `floors-1`; vacía si `floors < 1`.
  - `ExtraBarrels.seed(long worldSeed, int chunkX, int chunkZ, int floorIndex) -> long`.
  - `ExtraBarrels.tableFor(int floorIndex) -> String` — `"vectorga:chests/ciudad_raro"` si `floorIndex >= 3` o `floorIndex < 0`, si no `"vectorga:chests/ciudad_comun"` (mismo criterio que `chestloot.json`; `String` para que la lógica pura no necesite Minecraft).
  - `CityEvents.fillFloor(WorldGenLevel level, BlockPos chunkOrigin, int floorY, int floorIndex, double chance, int max, long seed)` — clasifica la grilla, pone barriles mirando hacia afuera de la pared y les asigna la tabla de `tableFor`.

- [ ] **Step 1: Tests puros que fallan**
  - `BarrelSpotsTest.cellWithoutFloorIsNeverChosen`: grilla toda `NO_FLOOR` salvo paredes → `pick(…, 2, 1.0, 1)` vacía.
  - `BarrelSpotsTest.cellNextToPassageIsNeverChosen`: una sola celda `FLOOR_AIR` junto a pared y a `PASSAGE` → vacía.
  - `BarrelSpotsTest.picksOnlyAgainstWalls`: habitación cerrada 14×14 → hasta 2 posiciones, todas con vecino `WALL`, nunca adyacentes entre sí.
  - `BarrelSpotsTest.chanceZeroPicksNothing` y `maxZeroPicksNothing`.
  - `ExtraBarrelsTest.floorYsIncludeCellars`: `floorYs(70, 3, 1) == [64, 70, 76, 82]`.
  - `ExtraBarrelsTest.nonBuildingChunkHasNoFloors`: `floorYs(70, 0, 2)` vacía.
  - `ExtraBarrelsTest.sameChunkSameSeedSameResult`: misma semilla → misma lista de `pick`; semillas de chunks vecinos distintas.
  - `ExtraBarrelsTest.rareOnHighFloorsAndCellars`: `tableFor(3)` y `tableFor(-1)` → `"vectorga:chests/ciudad_raro"`; `tableFor(1)` → `"vectorga:chests/ciudad_comun"`.
- [ ] **Step 2:** `tools/pruebas_logica.sh` → Expected: FAIL (clases inexistentes).
- [ ] **Step 3:** Implementar `BarrelSpots` y `ExtraBarrels` → `tools/pruebas_logica.sh` Expected: PASS.
- [ ] **Step 4:** `CityEvents`: suscrito a `LostCityEvent.PostGenCityChunkEvent` en el bus de Forge. Obtener `ILostChunkInfo` con `event.getLostCities().getLostInfo(level.getLevel()).getChunkInfo(cx, cz)`; seguir solo si `getBuildingType() != null`; `groundY = info.getRealHeight(chunkInfo.getCityLevel())`; para cada `floorYs(groundY, getNumFloors(), getNumCellars())` llamar `fillFloor` con la chance y el máximo de la config y `seed(level.getSeed(), cx, cz, k)`. Nada de `level.getRandom()`.
- [ ] **Step 5: GameTest** `fillFloorPutsBarrelsAgainstWalls`: en la plataforma, armar una habitación de 10×10 con paredes de piedra de 3 de alto y una puerta de roble en una pared; `fillFloor(level, origen, y, 0, 1.0, 2, 42L)`; hay entre 1 y 2 barriles, cada uno con un bloque sólido al lado, ninguno al lado de la puerta, y su `RandomizableContainerBlockEntity` tiene tabla `vectorga:chests/ciudad_comun`.
- [ ] **Step 6:** Push. Expected: CI verde; el servidor de prueba con `ancient` arranca sin errores de `vectorga`.

### Task 6: Prueba en la copia del server

**Files:**
- Modify (en la PC del usuario): `Server Ultimo Vectorga - copia\mods\` y `Backup 4\mods\` (agregar `vectorga-0.1.0.jar`); borrar el mundo `prueba ciudades` para generarlo de nuevo.

- [ ] **Step 1:** Instalar el jar del release `dev-main` en la copia y en Backup 4.
- [ ] **Step 2:** El usuario arranca la copia y recorre una ciudad. Revisar: cofres con loot nuevo y sin diamantes; barriles extra contra paredes; cupones en cofres y en saqueadores muertos; `/vectorga cupones` funciona.
- [ ] **Step 3: Lootr.** Abrir un cofre y un barril de ciudad: si son de Lootr (borde dorado, loot por jugador), listo. Si no, agregar a `CityEvents` la conversión a `lootr:lootr_chest` / `lootr:lootr_barrel` copiando propiedades y tabla (como `CampManager.lootrVersion` de Saqueadores), con su GameTest, y repetir.
- [ ] **Step 4:** spark de 5 minutos recorriendo ciudades nuevas: Vectorga por debajo del 1 % del tick.
