# Zonas de esporas, máscaras y HUD de encargos — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Sótanos y túneles de subte de Lost Cities con esporas (máscara + filtro o daño), mutantes y loot propio; y un HUD con los encargos aceptados y su avance.

**Architecture:** Las zonas se deciden en `CityEvents.processChunk` (mismo paso que amuebla) y se guardan como cajas verticales por chunk en un `SavedData`. Un tick de servidor por segundo resuelve exposición, filtro y daño por jugador y manda un paquete de estado al cliente, que dibuja velo, HUD y partículas. La lógica numérica (sorteo, exposición, filtro, pesos, avance) es pura y se prueba con JUnit local; lo de Minecraft con GameTests en CI.

**Tech Stack:** Forge 1.20.1 (47.x), official mappings, Lost Cities API 1.20-7.5.13, JUnit 4 local (`tools/pruebas_logica.sh`), GameTests en GitHub Actions (`dev-<rama>`).

**Spec:** `docs/superpowers/specs/2026-12-24-zonas-de-esporas-design.md`

## Global Constraints

- Rama `esporas` (desde `main`); cada push genera el release `dev-esporas`.
- Textos de juego en `es_es.json`, `es_ar.json` y `en_us.json`; voseo rioplatense en es_ar/es_es como el resto del mod.
- Texturas originales generadas por script (`tools/gen_texturas.py`); nada copiado de otros juegos.
- Sonido de tos: evento `vectorga:tos`, provisorio con un sonido de vanilla; el grupo lo reemplaza después.
- Mods ajenos solo como entradas opcionales en datos (`"required": false`) o por id en tiempo de ejecución; nada de dependencias de compilación nuevas.
- Solo chunks nuevos reciben zonas; nada recorre chunks ya generados.
- 50 jugadores a 20 TPS: una búsqueda por jugador por segundo (mapa por chunk) y una búsqueda de entidades por jugador en zona cada 5 s.
- Números por defecto (config `esporas`): chanceSotano 0.25, chanceTunel 0.30 (región 8×8 chunks), chanceEstacion 0.40, duracionFiltroSegundos 300, segundosAviso 5, danioInicial 2.0, danioMaximo 6.0 (sube 1.0 cada 10 s), mutantes true / tope 6, chanceRecuperarEnEsporas 0.30.
- HUD de encargos: solo los del propio jugador; tecla J para esconder.

## Review Focus

1. Jugador parado en la calle o en planta baja justo encima de un sótano infectado → sin daño (la caja termina en `groundY - 1`). → GameTest `streetAboveCellarIsSafe` (Task 5).
2. Jugador que entra y sale enseguida (menos de 3 s afuera) → la exposición no vuelve a cero; con 3 s afuera sí. → test puro `exposureKeepsBriefExit` / `exposureResetsAfterThreeSecondsOut` (Task 2).
3. Mod de mutantes ausente (entrada opcional que no existe) → se saltea, el resto aparece, sin errores en el log. → GameTest `creaturesSkipMissingMods` (Task 6).
4. Túnel bajo una calle sin edificio → igual se registra (hoy `processChunk` corta si no hay edificio). → GameTest `tunnelChunkWithoutBuildingGetsZone` (Task 3).
5. Máscara en la cabeza con filtro vacío y sin repuestos → cuenta como sin máscara (aviso y daño). → GameTest `emptyMaskWithoutSparesIsUnprotected` (Task 5).

---

### Task 1: HUD de encargos con avance

**Files:**
- Create: `src/main/java/com/vectorga/jobs/JobHudLine.java` (puro)
- Create: `src/main/java/com/vectorga/network/JobHudPacket.java` (reemplaza a `JobTargetsPacket`, mismo id 2)
- Delete: `src/main/java/com/vectorga/network/JobTargetsPacket.java`
- Modify: `jobs/JobGuide.java` (arma filas), `client/JobHud.java` (dibuja panel), `client/ClientSetup.java` (tecla), `network/ModNetwork.java`, `jobs/Job.java`, lang ×3
- Test: `src/test/java/com/vectorga/jobs/JobHudLineTest.java`, GameTest `hudRowsShowHuntAndGatherProgress`

**Interfaces:**
- Produces: `JobHudLine.progress(Job j, int held) -> String` ("7/12" para CAZAR, "min(held,amount)/amount" para CONSEGUIR, `null` para RECUPERAR/LIMPIAR aceptados, `JobHudLine.DONE` = "✔" si CUMPLIDO); `JobHudLine.labelKey(Job j) -> String`; `JobHudLine.inSpores(Job j) -> boolean` (target termina en `,esporas`).
- Produces: `record JobHudPacket.Row(Component label, String progress, boolean hasTarget, int x, int z)`; `JobGuide.rows(ServerPlayer p, JobData.PlayerJobs pj) -> List<JobHudPacket.Row>` (solo ACEPTADO y CUMPLIDO, en orden de slot).
- Produces: `Job.withReward(int rewardBase) -> Job` (lo usa Task 7).

- [ ] **Step 1: Test puro** — `JobHudLineTest`:
```java
@Test public void huntShowsCount() { assertEquals("7/12", JobHudLine.progress(job(CAZAR,"infectados",12,7,ACEPTADO), 0)); }
@Test public void gatherShowsHeldCapped() { assertEquals("10/10", JobHudLine.progress(job(CONSEGUIR,"pedido:0",10,0,ACEPTADO), 14)); }
@Test public void destinationHasNoCount() { assertNull(JobHudLine.progress(job(RECUPERAR,"10,64,20",1,0,ACEPTADO), 0)); }
@Test public void doneShowsCheck() { assertEquals(JobHudLine.DONE, JobHudLine.progress(job(CAZAR,"saqueadores",5,5,CUMPLIDO), 0)); }
@Test public void sporeTargetDetected() { assertTrue(JobHudLine.inSpores(job(RECUPERAR,"1,2,3,esporas",1,0,ACEPTADO))); }
@Test public void labelKeys() { assertEquals("vectorga.hud.cazar_infectados", JobHudLine.labelKey(job(CAZAR,"infectados",8,0,ACEPTADO)));
    assertEquals("vectorga.hud.recuperar_esporas", JobHudLine.labelKey(job(RECUPERAR,"1,2,3,esporas",1,0,ACEPTADO))); }
@Test public void withRewardKeepsRest() { Job j = job(CAZAR,"infectados",8,3,ACEPTADO).withReward(9); assertEquals(9, j.rewardBase()); assertEquals(3, j.progress()); }
```
(`job(...)` helper local; los demás campos fijos.)
- [ ] **Step 2:** `tools/pruebas_logica.sh` → FAIL (no compila: `JobHudLine` y `withReward` no existen).
- [ ] **Step 3:** Implementar `JobHudLine` y `Job.withReward`. Claves: `vectorga.hud.titulo` "ENCARGOS", `vectorga.hud.cazar_infectados` "Cazar infectados", `vectorga.hud.cazar_saqueadores` "Cazar saqueadores", `vectorga.hud.conseguir` "Conseguir %s" (nombre del objeto), `vectorga.hud.recuperar` "Recuperar paquete", `vectorga.hud.recuperar_esporas` "Recuperar paquete (esporas)", `vectorga.hud.limpiar` "Limpiar campamento", `vectorga.hud.cobrar` "✔ cobrar", `key.vectorga.encargos` "Mostrar/ocultar encargos", `key.categories.vectorga` "Vectorga".
- [ ] **Step 4:** `tools/pruebas_logica.sh` → OK.
- [ ] **Step 5:** `JobHudPacket` (codifica `Component` con `writeComponent`), `JobGuide.rows` (CONSEGUIR usa `TradeService.held(p, JobService.request(j))`; label CONSEGUIR = `translatable(key, OfferStacks.stack(req).getHoverName())`), `JobGuide.tick` manda `JobHudPacket` cada 40 ticks (las partículas quedan igual). `JobHud` dibuja título + una fila por `Row`: a la derecha `progress`, o "N m RUMBO" si `hasTarget` y `progress == null`, o `vectorga.hud.cobrar` si `progress == DONE`. `ClientSetup`: `KeyMapping` J en `RegisterKeyMappingsEvent`; `ClientTickEvent` alterna `JobHud.visible`.
- [ ] **Step 6: GameTest** `hudRowsShowHuntAndGatherProgress`: jugador falso con CAZAR infectados 12/progreso 7 ACEPTADO, CONSEGUIR pedido:0 ACEPTADO con 4 vendas (`firstaid:bandage` o lo que pida el pedido 0) en el inventario y un OFRECIDO → `JobGuide.rows` tiene 2 filas, `progress` "7/12" y "4/10".
- [ ] **Step 7:** Commit `HUD de encargos con avance (tecla J)`; push; CI verde.

### Task 2: Lógica pura de esporas

**Files:**
- Create: `src/main/java/com/vectorga/spores/{SporeBox,SporeRoll,Exposure,FilterMath,WeightedPick}.java`
- Test: `src/test/java/com/vectorga/spores/SporesLogicTest.java`

**Interfaces:**
- Produces: `record SporeBox(int minY, int maxY)` con `contains(int y)` (inclusivo) y `static SporeBox cellar(int groundY, int cellars)` = `(groundY - 6*cellars, groundY - 1)`; `static SporeBox tunnel(int railY, int streetY)` = `(railY, min(railY + 7, streetY - 1))`.
- Produces: `SporeRoll.cellar(long seed, int keyX, int keyZ, double chance) -> boolean`, `SporeRoll.tunnel(long seed, int cx, int cz, double chance) -> boolean` (decide la región `cx>>3, cz>>3`), `SporeRoll.station(long seed, int cx, int cz, double chance) -> boolean`. Cada una con su propia sal para no correlacionarse.
- Produces: `final class Exposure { int secondsIn; int secondsOut; double step(boolean inZone, boolean protectedNow, int warn, double start, double max); }` — llamada una vez por segundo; devuelve el daño de ese segundo.
  - En zona sin protección: `secondsIn++`, `secondsOut = 0`; daño si `secondsIn > warn` y `(secondsIn - warn) % 2 == 1`: `min(max, start + floor((secondsIn - warn - 1) / 10.0))`.
  - En zona con protección: `secondsIn = 0`.
  - Afuera: `secondsOut++`; si `secondsOut >= 3` → `secondsIn = 0`.
  - `boolean warning()` = `secondsIn > 0`.
- Produces: `record FilterMath.Step(int filterSeconds, boolean loadedSpare, boolean protectedNow)`; `FilterMath.step(int filterSeconds, int spares, int fullSeconds) -> Step`: si `filterSeconds <= 0 && spares > 0` carga `fullSeconds`; protegido si queda filtro; descuenta 1.
- Produces: `record WeightedPick.Entry<T>(T value, int weight)`, `WeightedPick.pick(List<Entry<T>> entries, Random r) -> T` (null si vacío o pesos 0).

- [ ] **Step 1: Tests** (`SporesLogicTest`):
```java
@Test public void cellarBoxEndsBelowGround() { SporeBox b = SporeBox.cellar(70, 2); assertEquals(58, b.minY()); assertEquals(69, b.maxY()); assertFalse(b.contains(70)); }
@Test public void tunnelBoxStopsUnderStreet() { assertEquals(55, SporeBox.tunnel(52, 56).maxY()); assertEquals(59, SporeBox.tunnel(52, 80).maxY()); }
@Test public void rollIsDeterministic() { assertEquals(SporeRoll.cellar(42,3,-5,0.25), SporeRoll.cellar(42,3,-5,0.25)); }
@Test public void tunnelSameRegionSameAnswer() { boolean a = SporeRoll.tunnel(7, 16, 16, 0.3); for (int x=16;x<24;x++) for (int z=16;z<24;z++) assertEquals(a, SporeRoll.tunnel(7,x,z,0.3)); }
@Test public void rollRatesRoughlyMatch() { int n=0; for (int i=0;i<10000;i++) if (SporeRoll.cellar(1,i,i*7,0.25)) n++; assertTrue(n>2200 && n<2800); }
@Test public void exposureWarnsThenHurts() { Exposure e=new Exposure(); for(int s=1;s<=5;s++) assertEquals(0, e.step(true,false,5,2,6),0); assertEquals(2.0, e.step(true,false,5,2,6),0); assertEquals(0, e.step(true,false,5,2,6),0); }
@Test public void exposureRampsAndCaps() { Exposure e=new Exposure(); double last=0; for(int s=1;s<=16;s++) last=e.step(true,false,5,2,6); assertEquals(3.0,last,0); Exposure f=new Exposure(); f.secondsIn=200; assertEquals(6.0, f.step(true,false,5,2,6),0); }
@Test public void exposureKeepsBriefExit() { Exposure e=new Exposure(); for(int s=0;s<4;s++) e.step(true,false,5,2,6); e.step(false,false,5,2,6); e.step(false,false,5,2,6); assertEquals(4, e.secondsIn); }
@Test public void exposureResetsAfterThreeSecondsOut() { Exposure e=new Exposure(); for(int s=0;s<4;s++) e.step(true,false,5,2,6); for(int s=0;s<3;s++) e.step(false,false,5,2,6); assertEquals(0, e.secondsIn); }
@Test public void protectedResets() { Exposure e=new Exposure(); e.step(true,false,5,2,6); assertEquals(0, e.step(true,true,5,2,6),0); assertEquals(0, e.secondsIn); }
@Test public void filterLoadsSpare() { FilterMath.Step s=FilterMath.step(0,2,300); assertTrue(s.loadedSpare()); assertTrue(s.protectedNow()); assertEquals(299, s.filterSeconds()); }
@Test public void filterEmptyNoSpareUnprotected() { FilterMath.Step s=FilterMath.step(0,0,300); assertFalse(s.protectedNow()); assertEquals(0, s.filterSeconds()); }
@Test public void filterCountsDown() { assertEquals(41, FilterMath.step(42,0,300).filterSeconds()); }
@Test public void weightedPickRespectsZero() { List<WeightedPick.Entry<String>> l=List.of(new WeightedPick.Entry<>("a",0), new WeightedPick.Entry<>("b",5)); for(int i=0;i<50;i++) assertEquals("b", WeightedPick.pick(l,new Random(i))); assertNull(WeightedPick.pick(List.of(), new Random())); }
```
Segundo 16 → 11.º segundo de daño posible (impar) → 2 + 1 = 3.0; `secondsIn = 200` → el paso lleva a 201 (196 impar) → tope 6.0.
- [ ] **Step 2:** `tools/pruebas_logica.sh` → FAIL (no compila).
- [ ] **Step 3:** Implementar las cinco clases (sin imports de Minecraft: el script las detecta como puras).
- [ ] **Step 4:** `tools/pruebas_logica.sh` → OK (todas, incluidas las viejas).
- [ ] **Step 5:** Commit `Esporas: lógica pura (cajas, sorteo, exposición, filtro, pesos)`.

### Task 3: Registro de zonas, generación y comandos

**Files:**
- Create: `spores/SporeData.java` (SavedData `vectorga_esporas`), `spores/SporeGen.java`
- Modify: `city/CityEvents.java` (`processChunk` mira túneles aunque no haya edificio; sótano infectado → barriles con `vectorga:chests/esporas`; estación infectada → 1–2 barriles), `city/CityEvents.fillFloor` (sobrecarga con tabla explícita), `VectorgaConfig.java` (sección `esporas`: activado, chanceSotano, chanceTunel, chanceEstacion), `command/VectorgaCommand.java`, `data/vectorga/loot_tables/chests/esporas.json`, lang ×3
- Test: GameTests

**Interfaces:**
- Consumes: `SporeBox`, `SporeRoll` (Task 2).
- Produces: `SporeData.get(ServerLevel) -> SporeData`; `add(int cx, int cz, SporeBox b)`; `List<SporeBox> at(int cx, int cz)`; `boolean contains(BlockPos p)`; `SporeBox boxAt(BlockPos p)` (null si no); `int removeChunk(int cx, int cz)`; `int count()`; `List<Zone> near(BlockPos p, int radius)` con `record Zone(int cx, int cz, SporeBox box)`. Guardado en NBT como lista `[cx, cz, minY, maxY]`.
- Produces: `SporeGen.zonesFor(ILostCityInformation info, ILostChunkInfo chunk, long seed, int cx, int cz) -> List<SporeBox>` (vacía si `esporas.activado` es false). Sótano: edificio con `getNumCellars() > 0`, no propio (`OwnBuildings.typeOf`), clave = chunk menos el offset de `getMultiBuildingInfo()` si hay; caja `SporeBox.cellar(groundY, cellars)`. Túnel: `getRailType()` distinto de NONE y `!isSurface()`; `railY = info.getRealHeight(chunk.getRailLevel())`; `streetY = info.getRealHeight(chunk.getCityLevel())`; estación (`isStation()`) usa `SporeRoll.station`, el resto `SporeRoll.tunnel`.
- Produces: tabla `vectorga:chests/esporas` (pools de `ciudad_raro` + pool filtros 50 % 1–2 `vectorga:filtro` + pool cupones 4–10). El ítem `vectorga:filtro` se registra en este task (stack 16, sin uso todavía) para que la tabla cargue.
- Produces: comandos admin `/vectorga esporas` (si estás en zona + cuántas a 128 bloques), `/vectorga esporas crear <desde> <hasta>` (una caja por chunk cubierto, y de `desde.y` a `hasta.y`), `/vectorga esporas borrar` (chunk actual).
- Produces: log `Vectorga: primera zona de esporas registrada (chunk X, Z)` la primera vez por arranque.

- [ ] **Step 1: GameTests** (fallan: no existe nada):
  - `sporeDataRoundTrips`: `add(1,2,new SporeBox(40,50))` → `contains(new BlockPos(20,45,40))` true, `(20,51,40)` false; guardar a NBT y leer da lo mismo.
  - `sporeLootTableLoads`: generar 20 veces `vectorga:chests/esporas` → al menos una vez sale `vectorga:filtro` o `vectorga:cupon`.
  - `sporeCommandsCreateAndDelete`: ejecutar `vectorga esporas crear` sobre una caja de 2 chunks → `count()` +2; `borrar` en uno → +1.
  - `tunnelChunkWithoutBuildingGetsZone`: si Lost Cities no está activo en el mundo de test, el test llama a `SporeGen` con un `ILostChunkInfo` de mentira (proxy de `java.lang.reflect.Proxy`) con `isCity()=true`, `getBuildingType()=null`, `getRailType()=HORIZONTAL`, `getRailLevel()=-3`, `getCityLevel()=0` y un `ILostCityInformation` proxy con `getRealHeight(l) = 64 + 6*l`, chance 1.0 → devuelve `SporeBox(46, 53)`; y `CityEvents` ya no corta antes de mirar túneles (verificar llamando al camino interno que recibe info y chunk).
- [ ] **Step 2:** Push → CI: fallan esos 4 (o no compila).
- [ ] **Step 3:** Implementar. En `processChunk`: primero `SporeGen.zonesFor` (cualquier chunk con info, ciudad o no) → `SporeData.add` → `SporeDecor.place` (Task 4; en este task dejar el llamado detrás de un método vacío `SporeDecor.place(level, cx, cz, box, seed)` que Task 4 llena); después lo de edificios como hoy, pasando `vectorga:chests/esporas` a `fillFloor` para los pisos de sótano (`floorIndex < 0`) cuando el chunk tiene caja de sótano. Estación infectada: `fillFloor(level, origin, railY, 0, 1.0, 2, seed, esporas)`.
- [ ] **Step 4:** Push → CI verde (todos los GameTests, incluidos los 57 previos).
- [ ] **Step 5:** Commit `Esporas: zonas en sótanos y túneles, tabla de loot y comandos`.

### Task 4: Bloques de esporas, partícula y texturas

**Files:**
- Create: `spores/SporeGrowthBlock.java`, `spores/SporeDecor.java`, `registry/ModParticles.java`, `client/SporeParticle.java`
- Modify: `registry/ModBlocks.java` (`ESPORAS_SUELO`, `ESPORAS_COLGANTES`), `registry/ModItems.java` (BlockItems para creativo), `client/ClientSetup.java` (proveedor de partícula), `VectorgaMod.java` (registrar `ModParticles`), `tools/gen_texturas.py`
- Create (recursos): blockstates y modelos de los dos bloques, `assets/vectorga/particles/espora.json`, texturas `block/esporas_suelo.png`, `block/esporas_colgantes.png`, `particle/espora_0..2.png`, `item/filtro.png`, modelo de ítem `filtro`, lang ×3

**Interfaces:**
- Consumes: `SporeBox` (Task 2), hueco `SporeDecor.place` (Task 3).
- Produces: `SporeDecor.place(WorldGenLevel level, int cx, int cz, SporeBox box, long seed) -> int` (cuántos puso): de 6 a 12 intentos válidos; suelo = aire con bloque sólido abajo; colgante = aire con sólido arriba; solo dentro de la caja; no pisa bloques que no sean aire.
- Produces: `ModParticles.ESPORA` (`SimpleParticleType`), usada por Task 5 en el cliente.
- Bloques: sin colisión, sin oclusión, se rompen al instante, sin loot (`noLootTable`), forma fina (suelo: 1 px abajo; colgante: cruz como raíces). `animateTick`: 1 de cada 3 ticks una `ESPORA` que flota lento hacia arriba (suelo) o abajo (colgante).
- Partícula: pálida amarillo-grisácea, vida 60–100 ticks, velocidad ~0.005, `TextureSheetParticle` con las 3 texturas.

- [ ] **Step 1: GameTest** `decorPlacesGrowthInsideBox`: plataforma de piedra 16×16 con techo a 5 bloques, caja `(piso+1, techo-1)` → `SporeDecor.place` devuelve ≥ 6 y todos los bloques de esporas del chunk están dentro de la caja.
- [ ] **Step 2:** Push → falla.
- [ ] **Step 3:** Implementar; texturas en `gen_texturas.py` (paleta pálida verdosa-amarillenta, 16×16, sin `optimize`). Correr el script y commitear los PNG.
- [ ] **Step 4:** Push → CI verde; el bake del cliente no se prueba en CI: revisar que cada blockstate apunta a un modelo y cada modelo a una textura existente (`python3` de 10 líneas en `tools/test_gen_edificios.py`-estilo, o a mano en el step).
- [ ] **Step 5:** Commit `Esporas: hongos, partícula y texturas`.

### Task 5: Máscaras, filtros, exposición y HUD de esporas

**Files:**
- Create: `spores/Masks.java`, `spores/SporeEvents.java`, `network/SporeStatusPacket.java` (id 3), `client/SporeHud.java`
- Modify: `registry/ModItems.java` (`FILTRO` ya existe: tooltip), `network/ModNetwork.java`, `VectorgaConfig.java` (duracionFiltroSegundos, segundosAviso, danioInicial, danioMaximo), lang ×3
- Create (datos): `data/vectorga/tags/items/mascaras.json` (opcionales: `survival_instinct:gas_mask_helmet`, `survival_instinct:hazmat_helmet`, `survival_instinct:fire_fighter_helmet`, `lrarmor:chemical_protective_helmet`, `lrarmor:armored_chemical_helmet`), `data/vectorga/damage_type/esporas.json` (`message_id` `vectorga.esporas`, exhaustion 0, scaling `never`), `data/minecraft/tags/damage_type/bypasses_armor.json` (agrega `vectorga:esporas`), `data/vectorga/recipes/filtro.json` (sin forma: `#minecraft:coals`, 2 `minecraft:paper`, `#minecraft:wool`, `minecraft:iron_nugget` → 1 filtro), `assets/vectorga/sounds.json` (`tos` → provisorio `minecraft:entity/player/hurt/drown_hurt1..3`, subtítulo `vectorga.subtitulo.tos`)
- Modify (datos): `ciudad_comun.json` (filtro, ~3 %), `ciudad_raro.json` (filtro, ~10 %), `comercio/general.json` (vende `vectorga:filtro` ×1 a 4 cupones, stock 6)

**Interfaces:**
- Consumes: `SporeData.contains/boxAt` (Task 3), `Exposure`, `FilterMath` (Task 2), `ModParticles.ESPORA` (Task 4).
- Produces: `Masks.isMask(ItemStack) -> boolean` (tag `vectorga:mascaras`); `Masks.filterSeconds(ItemStack) -> int` / `Masks.setFilterSeconds(ItemStack, int)` (NBT `vectorga_filtro`); `Masks.spares(Player) -> int`; `Masks.takeSpare(Player) -> boolean`.
- Produces: `SporeEvents.tickPlayer(ServerPlayer p)` (una vez por segundo; público para GameTests) y `SporeEvents.exposure(ServerPlayer) -> Exposure`.
- Produces: `record SporeStatusPacket(boolean inZone, int secondsIn, int warn, boolean hasMask, int filterSeconds, int spares)`; se manda cada segundo a quien está en zona y una vez con `inZone=false` al salir.
- Reglas: creativo/espectador → nada. En zona: casco en `HEAD` con `isMask` → `FilterMath.step(filterSeconds, spares, duracion)`; si `loadedSpare` → `takeSpare` + sonido `ARMOR_EQUIP_LEATHER`; guardar `filterSeconds`. Sin máscara → no protegido. `Exposure.step(...)` → daño con `damageSources().source(vectorga:esporas)`. Tos `vectorga:tos` al primer segundo de exposición y cada 3 s mientras siga sin protección (`level.playSound(null, ...)`, se oye cerca).
- Cliente (`SporeHud`): velo verdoso en los bordes con alfa `min(0.6, secondsIn / (warn*1.5))` mientras `secondsIn > 0`; texto `vectorga.esporas.aviso` "Esporas: ponete una máscara" en los segundos de aviso; con máscara `vectorga.esporas.filtro` "Filtro %s · %s de repuesto" (m:ss), rojo con < 30 s; partículas `ESPORA` alrededor del jugador (6 por tick en radio 6) mientras `inZone`. Tooltip de la máscara: "Filtro: m:ss" si tiene NBT. Mensaje de muerte: `death.attack.vectorga.esporas` "%1$s murió por las esporas" (y `.player`).

- [ ] **Step 1: GameTests** (todos con `SporeData.add` sobre el chunk de la estructura y llamando `SporeEvents.tickPlayer` N veces en vez de esperar):
  - `unmaskedTakesDamageAfterWarning`: 5 ticks → vida intacta; 6.º → vida baja 2.0.
  - `maskedWithFilterIsSafe`: máscara del tag con 120 s → 10 ticks sin daño; filtro = 110.
  - `spareFilterLoadsItself`: máscara vacía + 1 filtro en inventario → 1 tick: inventario sin filtros, máscara con `duracion - 1`, sin daño.
  - `emptyMaskWithoutSparesIsUnprotected`: máscara vacía, sin filtros → al 6.º tick hay daño.
  - `streetAboveCellarIsSafe`: caja `(y0, y0+5)`, jugador parado en `y0+6` → 10 ticks sin daño y `secondsIn == 0`.
  - `creativeIsImmune`: modo creativo dentro → 10 ticks, sin daño.
  - `filterRecipeLoads`: el `RecipeManager` tiene `vectorga:filtro`.
  - Ningún mod de máscaras está en el entorno de test: `Masks.isMask` acepta además `minecraft:leather_helmet` con NBT `vectorga_mascara_prueba:1b` (solo para pruebas, dicho en el javadoc); los tests usan ese casco.
- [ ] **Step 2:** Push → fallan.
- [ ] **Step 3:** Implementar.
- [ ] **Step 4:** Push → CI verde.
- [ ] **Step 5:** Commit `Esporas: máscaras, filtros, daño y HUD`.

### Task 6: Mutantes en las zonas

**Files:**
- Create: `spores/SporeCreatures.java` (reload listener de `data/vectorga/esporas/criaturas.json`), `spores/SporeSpawner.java`, `data/vectorga/esporas/criaturas.json`
- Modify: `VectorgaConfig.java` (mutantes activado, tope), `spores/SporeEvents.java` (llama al spawner cada 100 ticks)

**Interfaces:**
- Consumes: `WeightedPick` (Task 2), `SporeData.boxAt/near` (Task 3).
- Produces: `SporeCreatures.get() -> List<WeightedPick.Entry<EntityType<?>>>` (ids desconocidos se saltean con un solo `debug` en el log, nunca `warn`/`error`).
- Produces: `SporeSpawner.trySpawn(ServerLevel level, ServerPlayer p, Random r) -> Entity` (null si no corresponde): jugador dentro de una caja; cuenta entidades con tag `vectorga:infectados` en 32 bloques cuyo `blockPosition` esté en alguna caja; si `< tope`, prueba 12 posiciones al azar en las cajas del chunk del jugador y los 8 vecinos (misma lógica de caja) con: distancia ≥ 12 a todo jugador, bloque sólido abajo, 2 de aire, luz de bloque ≤ 7. Spawnea con `MobSpawnType.EVENT` y `finalizeSpawn`.
- Datos (`criaturas.json`): `{"criaturas":[{"id":"gore_edition:cordyceps_zombie","peso":30},{"id":"mutantszombies:crawler","peso":20},{"id":"gore_edition:disarmed_cordyceps_zombie","peso":10},{"id":"mutantszombies:spitter","peso":12},{"id":"mutantszombies:blister_zombie","peso":10},{"id":"deaceased:stunner","peso":8},{"id":"mutantszombies:zombie_brute","peso":7},{"id":"mutantszombies:mutant_brute","peso":3},{"id":"minecraft:zombie","peso":5}]}` (zombi vanilla con peso bajo para que en el entorno de test y sin mods igual haya algo).

- [ ] **Step 1: GameTests:**
  - `creaturesSkipMissingMods`: `SporeCreatures.get()` no tiene nulos y contiene `minecraft:zombie`; los ids de mods ausentes no están.
  - `spawnerSpawnsInsideBox`: sala oscura cerrada 16×16×4 con caja, jugador en una punta → con `Random` fijo, `trySpawn` devuelve una entidad cuya posición está en la caja y a ≥ 12 del jugador.
  - `spawnerRespectsCap`: con 6 zombis ya dentro → `trySpawn` devuelve null.
- [ ] **Step 2:** Push → fallan.
- [ ] **Step 3:** Implementar.
- [ ] **Step 4:** Push → CI verde.
- [ ] **Step 5:** Commit `Esporas: infectados mutantes en las zonas`.

### Task 7: Recuperar en esporas

**Files:**
- Modify: `jobs/Destinations.java` (`placePackageInSpores`), `jobs/JobService.java` (accept), `jobs/JobText.java` (texto con esporas), `VectorgaConfig.java` (chanceRecuperarEnEsporas), lang ×3

**Interfaces:**
- Consumes: `SporeData.near` (Task 3), `Job.withReward`, `JobHudLine.inSpores` (Task 1).
- Produces: `Destinations.placePackageInSpores(ServerLevel level, BlockPos from, String team, long day, long seed) -> BlockPos` (null si no hay): zonas de `SporeData` con centro de chunk a 150–600 del puesto; dentro de la caja, una celda `CityEvents.classify(...) == FLOOR_AIR`.
- En `accept` de RECUPERAR: `new Random(seed ^ 0x5B0E).nextDouble() < chance` → probar `placePackageInSpores` primero; si devuelve posición: target `"x,y,z,esporas"` y `withReward((int) Math.ceil(rewardBase * 1.5))`; si no, lo de hoy.
- Lang: `vectorga.encargos.recuperar_esporas` "Recuperar: un paquete en una zona de esporas, a %s m al %s".

- [ ] **Step 1: GameTest** `recoverInSporesPaysMore`: puesto colocado, una zona de esporas armada a ~200 bloques con piso libre, chance 1.0 (config en el test) → tras `accept`, el encargo tiene target con `,esporas`, `rewardBase` = ceil(base × 1.5) y el bloque paquete está dentro de la caja.
- [ ] **Step 2:** Push → falla.
- [ ] **Step 3:** Implementar.
- [ ] **Step 4:** Push → CI verde.
- [ ] **Step 5:** Commit `Encargos: Recuperar en zonas de esporas`.

### Task 8: CI, instalación y prueba en la copia

**Files:**
- Modify: `.github/workflows/build.yml` (después de "edificios propios": `grep -a "zona de esporas" run/logs/latest.log || echo "(sin zonas de esporas en el área de prueba)"` — informativo, no corta)

- [ ] **Step 1:** Push → CI verde; anotar si el log del server muestra una zona y su caja (verifica la altura de túneles del Task 3; si la caja del túnel no coincide con el túnel real, corregir `SporeBox.tunnel` con test).
- [ ] **Step 2:** Bajar el jar de `dev-esporas`; instalar en la copia del server y en Backup 4 (`mods/vectorga-0.1.0.jar`, `device_commit_files` con `expectedMtimeMs`).
- [ ] **Step 3:** Agregar `vectorga:chests/esporas` a `config/zombie_siege_tacz_tables.json` (`tables`) en la copia, Backup 4 y el server real (leer antes de escribir).
- [ ] **Step 4:** Commit del workflow.

---

## Rulings tomados al planear

- Prueba del server en CI: la spec pide que haya al menos una zona; el área inicial del server de prueba puede no caer en ciudad, así que la línea es informativa y lo exigible queda en GameTests y en la copia del server. Costo si está mal: una generación rota de túneles pasaría CI y se vería recién en la copia.
- Altura del túnel: `getRealHeight(getRailLevel())` como piso y 7 de alto, recortado bajo la calle; se verifica en Task 8.
- Máscara de prueba en GameTests: casco de cuero con NBT de prueba, porque los mods de máscaras no están en el entorno de test.
- `minecraft:zombie` con peso 5 en la lista de mutantes, para que siempre haya algo que aparezca aunque falten mods.
