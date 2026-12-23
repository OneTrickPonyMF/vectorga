# Vectorga parte 3a: puestos de comercio y comerciantes — Plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Puestos de comercio seguros (FEDRA y Luciérnagas) que se generan con el mundo o se colocan con un comando, con zona segura, horario de 6 a 22 y comerciantes (general, médico, armero) que compran y venden por cupones con stock y topes definidos por datos.

**Architecture:** La lógica que no depende de Minecraft va en clases puras con JUnit (horario, zona, grilla de ubicación, stock, cuentas, lectura de datos). El mundo se toca desde pocas clases: `OutpostPlacer` (plantilla + comerciantes + registro), `OutpostEvents` (zona segura y horario), `OutpostWorldgen` (cola de chunks nuevos, igual que `CityEvents`) y `TradeService` (cobrar y entregar). La pantalla de comercio es un menú sin ranuras con paquetes propios; la pestaña Encargos queda vacía para la parte 3b. Saqueadores gana una API genérica de "zonas protegidas" que Vectorga llena; Saqueadores sigue sin conocer a Vectorga.

**Tech Stack:** Forge 1.20.1 (47.4.0), ForgeGradle 6, mapeos oficiales, JUnit 4 local (`tools/pruebas_logica.sh`), GameTests en GitHub Actions, TACZ (Modrinth maven), Lost Cities y Saqueadores desde `libs/`.

**Spec:** Claude Doc https://claude.ai/artifact/YGLEGzGYN4dPwUjG8AFh1s — sección "Parte 3: puestos de comercio y comerciantes" y la fila `puestos` de "Configuración y comandos". Los encargos diarios (pestaña Encargos, racha, destinos) son la parte 3b, en otro plan.

**Ramas:** Vectorga `puestos` desde `modo-disparo`. Saqueadores `zonas-protegidas` desde `voz-contacto`.

## Global Constraints

- Dos variantes de unos 33×33 bloques: puesto de FEDRA (rejas, sacos de arena, contenedores) y campamento de Luciérnagas (edificio fortificado). Plantillas originales, sin contenido de otros juegos.
- Se generan con el mundo a unos 1000 bloques uno de otro y fuera de las ciudades; un comando de administrador coloca uno a mano.
- Zona segura: radio 24 desde el centro (configurable). Nadie hace ni recibe daño; no se rompen ni ponen bloques (los administradores sí); no aparecen monstruos; los que entran caminando se sacan; los saqueadores no eligen como objetivo a un jugador adentro y sus patrullas no entran.
- Horario 6:00 a 22:00 del juego. Aviso en pantalla una hora de juego antes de cerrar. Al cerrar, los jugadores de adentro aparecen en la puerta, afuera, y no se puede entrar hasta que abra.
- Comerciantes: NPC propios, invulnerables, quietos, con apariencias originales. General en todos los puestos; médico y armero en puestos grandes.
- Todo se paga en cupones (`vectorga:cupon`). Stock limitado por puesto, compartido entre jugadores, se repone cada 3 días de juego. Lo que el comerciante compra tiene tope por reposición.
- Precios, stock y topes son datos por rol: `data/vectorga/comercio/<rol>.json`.
- Comandos: `/vectorga puesto colocar <fedra|luciernagas>`, `/vectorga puestos`, `/vectorga puesto reponer` (permiso 2).
- Config `puestos` en `vectorga-common.toml`: radio de zona segura 24, horario 6 a 22, aviso 1 hora antes, reposición cada 3 días.
- Debe aguantar 50 jugadores a 20 TPS: los chequeos de zona corren cada 20 ticks y solo sobre puestos con jugadores o mobs cerca.

## Review Focus

1. Comprar con el inventario lleno: lo comprado cae a los pies, no se pierde → GameTest `buyWithFullInventoryDrops` (Task 8).
2. Dos compras del último lote: solo una se cobra → GameTest `lastLotSellsOnce` (Task 8).
3. Vender munición de otro calibre o un ítem con NBT distinto: solo cuenta lo que coincide → GameTest `sellAmmoMatchesCaliber` (Task 8).
4. Un comerciante que desaparece (`/kill`, error): `/vectorga puesto reponer` lo vuelve a poner → GameTest `restockRespawnsMissingTraders` (Task 5).
5. Jugador que se desconecta adentro y vuelve de noche: el chequeo periódico lo saca igual → GameTest `closedOutpostMovesPlayersOut` lo cubre con un jugador que ya está adentro al cerrar (Task 7).

---

### Task 1: Saqueadores — zonas protegidas

Repo `saqueadores`, rama `zonas-protegidas`.

**Files:** Create `src/main/java/com/saqueadores/api/ProtectedAreas.java`; Modify `awareness/Perception.java`, `entity/ai/PatrolRouteGoal.java`, `patrol/PatrolSpawner.java`, `gametest/SaqueadorGameTests.java`, `tools/pruebas_logica.sh` (si lista las clases puras a mano); Test `src/test/java/com/saqueadores/api/ProtectedAreasTest.java`.

**Interfaces — Produces (clase pura, sin imports de Minecraft):**
- `@FunctionalInterface interface ProtectedAreas.Area { boolean contains(Object level, double x, double y, double z); }`
- `static void register(String id, Area area)` (reemplaza si el id ya existe), `static void unregister(String id)`, `static boolean isProtected(Object level, double x, double y, double z)`.

- [ ] **Step 1: Test puro**

```java
@Test public void registeredAreaProtects() {
    ProtectedAreas.register("prueba", (lvl, x, y, z) -> x * x + z * z <= 100);
    assertTrue(ProtectedAreas.isProtected(null, 3, 64, 4));
    assertFalse(ProtectedAreas.isProtected(null, 30, 64, 0));
    ProtectedAreas.unregister("prueba");
    assertFalse(ProtectedAreas.isProtected(null, 3, 64, 4));
}
@Test public void noAreasProtectNothing() { assertFalse(ProtectedAreas.isProtected(null, 0, 0, 0)); }
```

- [ ] **Step 2:** `tools/pruebas_logica.sh` → falla de compilación (no existe `ProtectedAreas`).
- [ ] **Step 3:** Implementar `ProtectedAreas` con un `ConcurrentHashMap<String, Area>`.
- [ ] **Step 4:** `tools/pruebas_logica.sh` → OK.
- [ ] **Step 5: Ganchos.**
  - `Perception.isValidTarget(Player p)` agrega `&& !ProtectedAreas.isProtected(p.level(), p.getX(), p.getY(), p.getZ())`.
  - `PatrolRouteGoal.pickDestination()`: hasta 8 intentos hasta un destino no protegido; si los 8 caen adentro, devuelve la posición actual del mob.
  - `PatrolSpawner.spawnGroupAt(...)`: descarta las posiciones protegidas; si no queda ninguna, no aparece el grupo.
- [ ] **Step 6: GameTest** `protectedPlayerIsNotATarget` (batch propio): saqueador congelado y jugador de supervivencia a 6 bloques a la vista; registrar un área que contiene al jugador; esperar 60 ticks; `assertTrue(e.awareness().state() == AwarenessState.TRANQUILO)`; desregistrar al final siempre. GameTest `patrolDestinationAvoidsProtected`: área que cubre todo menos un anillo; 20 llamadas a `pickDestination` no devuelven un punto protegido (exponer `pickDestination` como package-private o con un método de prueba).
- [ ] **Step 7:** Commit, push, CI verde. Bajar el jar de `dev-zonas-protegidas` y copiarlo a `vectorga/libs/saqueadores-0.1.0.jar` (commit en Vectorga en la Task 7).

### Task 2: Lógica pura de horario, zona y ubicación

**Files:** Create `src/main/java/com/vectorga/outpost/OutpostSchedule.java`, `outpost/SafeZone.java`, `outpost/OutpostGrid.java`, `outpost/Variant.java`; Tests `src/test/java/com/vectorga/outpost/{OutpostScheduleTest,SafeZoneTest,OutpostGridTest}.java`.

**Interfaces — Produces:**
- `OutpostSchedule.hour(long dayTime) -> double` (tick 0 = 6:00; `((dayTime + 6000) % 24000) / 1000.0`), `isOpen(long dayTime, int open, int close) -> boolean`, `inWarning(long dayTime, int close, int warnHours) -> boolean`, `day(long dayTime) -> long` (`dayTime / 24000`).
- `SafeZone.inside(double cx, double cz, double x, double z, double radius) -> boolean` (círculo horizontal, la altura no cuenta) y `pushOut(double cx, double cz, double x, double z, double radius, double margin) -> double[]{x, z}` (sobre el radio que pasa por el punto, a `radius + margin`; si está justo en el centro, hacia +x).
- `enum Variant { FEDRA("fedra", true), LUCIERNAGAS("luciernagas", false) }` con `id()` y `large()`; `static Variant byId(String)`.
- `OutpostGrid(long seed, int cellChunks)`: `int[] candidate(int cellX, int cellZ)` → `{chunkX, chunkZ}` al azar con la semilla y la celda, a 8 chunks o más de los bordes; `boolean isCandidate(int chunkX, int chunkZ)`; `Variant variant(int cellX, int cellZ)` (50 % cada una). `cellChunks = Math.round(distanciaPuestos / 16f)`.

- [ ] **Step 1: Tests**

```java
// OutpostScheduleTest
assertTrue(OutpostSchedule.isOpen(0, 6, 22));        // 6:00
assertTrue(OutpostSchedule.isOpen(15999, 6, 22));    // 21:59
assertFalse(OutpostSchedule.isOpen(16000, 6, 22));   // 22:00
assertFalse(OutpostSchedule.isOpen(23999, 6, 22));   // 5:59
assertTrue(OutpostSchedule.isOpen(24000 * 5 + 100, 6, 22));
assertTrue(OutpostSchedule.inWarning(15000, 22, 1)); // 21:00
assertFalse(OutpostSchedule.inWarning(14999, 22, 1));
assertFalse(OutpostSchedule.inWarning(16000, 22, 1));
// SafeZoneTest
assertTrue(SafeZone.inside(0, 0, 24, 0, 24));
assertFalse(SafeZone.inside(0, 0, 17, 17.1, 24));
assertArrayEquals(new double[]{28, 0}, SafeZone.pushOut(0, 0, 10, 0, 24, 4), 1e-9);
assertArrayEquals(new double[]{28, 0}, SafeZone.pushOut(0, 0, 0, 0, 24, 4), 1e-9);
// OutpostGridTest
OutpostGrid g = new OutpostGrid(1234L, 62);
int[] c = g.candidate(3, -2);
assertArrayEquals(c, new OutpostGrid(1234L, 62).candidate(3, -2));  // reproducible
assertTrue(g.isCandidate(c[0], c[1]));
assertFalse(g.isCandidate(c[0] + 1, c[1]));
// distancia mínima entre candidatos de celdas vecinas: al menos 2 * 8 chunks
// recorrer celdas -3..3 en x y z y verificar que cada candidato está a ≥ 8 chunks de los bordes de su celda
```

- [ ] **Step 2:** `tools/pruebas_logica.sh` → falla de compilación.
- [ ] **Step 3:** Implementar. `candidate` usa `new Random(seed ^ (cellX * 341873128712L) ^ (cellZ * 132897987541L))`. Las celdas negativas usan `Math.floorDiv`.
- [ ] **Step 4:** `tools/pruebas_logica.sh` → OK.
- [ ] **Step 5:** Commit "Puestos: horario, zona segura y grilla de ubicación".

### Task 3: Stock, topes y cuentas

**Files:** Create `src/main/java/com/vectorga/trade/StockLedger.java`, `trade/TradeMath.java`; Tests `src/test/java/com/vectorga/trade/{StockLedgerTest,TradeMathTest}.java`.

**Interfaces — Produces:**
- `StockLedger(int restockDays)`: `int left(String key, int base, long day)`, `void take(String key, int lots, long day)`, `void restockNow(long day)`, y para guardar: `Map<String, Integer> used()` y `long period()`; `static StockLedger restore(int restockDays, long period, Map<String, Integer> used)`. Una clave por oferta: `"<rol>/vende/<índice>"` o `"<rol>/compra/<índice>"`. El período es `day / restockDays`; al cambiar de período, lo usado vuelve a cero.
- `enum TradeMath.Result { OK, SIN_CUPONES, SIN_STOCK, SIN_OBJETOS, TOPE, CERRADO }`.
- `TradeMath.buy(int coupons, int price, int stockLeft) -> Result` (un lote por vez).
- `TradeMath.sell(int itemsHeld, int perLot, int capLeft) -> Result` (un lote por vez).

- [ ] **Step 1: Tests**

```java
StockLedger s = new StockLedger(3);
assertEquals(16, s.left("general/vende/0", 16, 0));
s.take("general/vende/0", 5, 0);
assertEquals(11, s.left("general/vende/0", 16, 2));   // mismo período (días 0-2)
assertEquals(16, s.left("general/vende/0", 16, 3));   // día 3: repuso
s.take("general/vende/0", 16, 3);
assertEquals(0, s.left("general/vende/0", 16, 4));
s.restockNow(4);
assertEquals(16, s.left("general/vende/0", 16, 4));
StockLedger r = StockLedger.restore(3, 1, Map.of("a", 4));
assertEquals(6, r.left("a", 10, 5));
assertEquals(TradeMath.Result.OK, TradeMath.buy(10, 4, 1));
assertEquals(TradeMath.Result.SIN_CUPONES, TradeMath.buy(3, 4, 1));
assertEquals(TradeMath.Result.SIN_STOCK, TradeMath.buy(10, 4, 0));
assertEquals(TradeMath.Result.OK, TradeMath.sell(8, 8, 2));
assertEquals(TradeMath.Result.SIN_OBJETOS, TradeMath.sell(7, 8, 2));
assertEquals(TradeMath.Result.TOPE, TradeMath.sell(16, 8, 0));
```

- [ ] **Step 2:** Correr → falla. **Step 3:** Implementar. **Step 4:** Correr → OK. **Step 5:** Commit "Comercio: stock con reposición y cuentas".

### Task 4: Datos de comercio

**Files:** Create `src/main/java/com/vectorga/trade/TradeData.java` (puro, Gson), `trade/TradeDataLoader.java` (recarga de datos), `trade/OfferStacks.java` (arma el `ItemStack` de cada oferta); `src/main/resources/data/vectorga/comercio/{general,medico,armero}.json`; Test `src/test/java/com/vectorga/trade/TradeDataTest.java`.

**Formato** (`vende` = lo que el jugador compra; `compra` = lo que el comerciante le compra al jugador):

```json
{
  "vende":  [ { "item": "minecraft:bread", "cantidad": 2, "precio": 2, "stock": 16 },
              { "municion_de": "tacz:glock_17", "cantidad": 15, "precio": 3, "stock": 10 },
              { "arma": "tacz:glock_17", "precio": 40, "stock": 1 },
              { "item": "tacz:attachment", "nbt": "{AttachmentId:\"tacz:scope_1x\"}", "cantidad": 1, "precio": 25, "stock": 2 } ],
  "compra": [ { "item": "minecraft:rotten_flesh", "cantidad": 16, "precio": 1, "tope": 8 } ]
}
```

**Interfaces — Produces:**
- `record TradeData.Offer(String kind, String id, String nbt, int count, int price, int limit)` — `kind` ∈ `item | municion_de | arma`; `limit` es `stock` en `vende` y `tope` en `compra`; `count` por defecto 1.
- `record TradeData(List<Offer> sells, List<Offer> buys)`; `static TradeData parse(JsonObject json)` — ignora entradas sin precio > 0 o sin límite > 0.
- `TradeDataLoader extends SimpleJsonResourceReloadListener` sobre la carpeta `comercio`; `static TradeData get(TraderRole role)` (vacío si no hay archivo). Registrado en `AddReloadListenerEvent`.
- `OfferStacks.stack(Offer o) -> ItemStack` (vacío si el ítem, el arma o la munición no existen: la oferta no se muestra). `arma` usa `GunItemBuilder` con el primer modo de disparo y el cargador lleno; `municion_de` usa `AmmoItemBuilder` con el `ammoId` del arma. `OfferStacks.matches(Offer o, ItemStack held) -> boolean`: mismo ítem y, si la oferta tiene `nbt` o es munición, las mismas claves (`AmmoId`, `GunId`, `AttachmentId`).

**Contenido inicial** (punto de partida, se ajusta después de probar):

- `general.json` vende: pan ×2 (2 cupones, stock 16), zanahorias ×3 (2, 16), manzanas ×3 (2, 12), vendas de First Aid ×2 (4, 8), munición de `tacz:glock_17` ×15 (3, 10), de `tacz:m870` ×6 (4, 6), hilo ×8 (2, 8), pepitas de hierro ×9 (3, 8). Compra: carne podrida ×16 (1 cupón, tope 8), cuero ×4 (2, 8), papel ×8 (1, 8), pepitas de hierro ×9 (2, 6), hilo ×8 (1, 8).
- `medico.json` vende: vendas ×2 (4, 12), curitas ×4 (3, 12), morfina ×1 (12, 4), manzana dorada ×1 (20, 2). Compra: vendas ×2 (2, 6), curitas ×4 (1, 6), morfina ×1 (6, 2).
- `armero.json` vende: munición de `tacz:glock_17`, `tacz:m1911`, `tacz:ump45`, `tacz:m870`, `tacz:ak47`, `tacz:m4a1` (3 a 8 cupones por cargador, stock 6 a 10), `tacz:glock_17` (40, 1) y `tacz:m870` (60, 1). Compra: munición de esos calibres (1 a 3 cupones por cargador, tope 6).
- Los objetos de First Aid usan los ids `firstaid:bandage`, `firstaid:plaster` y `firstaid:morphine`. Si First Aid no está instalado, `OfferStacks` los saltea.

- [ ] **Step 1: Test puro** `TradeDataTest`: parsear el JSON de arriba da 4 ofertas de venta y 1 de compra; la de `municion_de` tiene `kind = "municion_de"`, `id = "tacz:glock_17"`, `count = 15`; una entrada con `"precio": 0` se ignora; `cantidad` ausente vale 1.
- [ ] **Step 2:** Correr → falla. **Step 3:** Implementar `TradeData`. **Step 4:** Correr → OK.
- [ ] **Step 5:** `TradeDataLoader`, `OfferStacks` y los tres JSON. GameTest `tradeDataLoads`: `TradeDataLoader.get(GENERAL).sells()` no vacía y cada oferta con ítem vanilla da un `ItemStack` no vacío; `OfferStacks.stack` de `arma tacz:glock_17` tiene `GunFireMode` válido.
- [ ] **Step 6:** Commit "Comercio: datos por rol".

### Task 5: Plantillas, registro de puestos y comando colocar

**Files:** Create `tools/gen_puestos.py` (con el escritor NBT de `saqueadores/tools/gen_campamentos.py`); `src/main/resources/data/vectorga/structures/puesto/{fedra,luciernagas}.nbt`; `src/main/java/com/vectorga/outpost/{Outpost,OutpostData,OutpostPlacer}.java`; Modify `command/VectorgaCommand.java`, `VectorgaConfig.java`, `gametest/VectorgaGameTests.java`.

**Plantillas** (33 de ancho × 12 de alto × 33 de fondo, piso en y=0, aire arriba para despejar árboles):
- FEDRA: muro perimetral de rejas de hierro con postes de bloque de piedra, portón de entrada al sur, sacos de arena (bloques de lana marrón o `horror_element_mod` si hay un bloque equivalente; si no, lana marrón), 3 "contenedores" de 7×3×3 en concreto de color con la puerta abierta, carpa con mostrador. Grande: marcadores de los 3 comerciantes.
- Luciérnagas: edificio de ladrillo de 15×15 con ventanas tapiadas y una entrada, patio con barricadas de madera, mostrador adentro. Chico: marcador del comerciante general.
- Marcadores: bloques de estructura en modo DATA con metadata `comerciante:general`, `comerciante:medico`, `comerciante:armero` y `salida` (afuera del portón, a 2 bloques del muro). `OutpostPlacer` los reemplaza por aire.
- El script deja vistas de arriba en PNG para revisar y no usa texturas ni diseños de otros juegos.

**Interfaces — Produces:**
- `record Outpost(int id, BlockPos center, Variant variant, BlockPos exit, List<UUID> traders)`.
- `OutpostData extends SavedData` (en el overworld, nombre `vectorga_puestos`): `List<Outpost> all()`, `Outpost add(BlockPos center, Variant v, BlockPos exit, List<UUID> traders)`, `Optional<Outpost> at(double x, double z)` (el que contiene el punto en su zona), `Optional<Outpost> nearest(BlockPos)`, `StockLedger stock(int outpostId)`, `long lastWarnDay(int id)` y `setLastWarnDay(int id, long day)`. Guarda y lee el stock con `StockLedger.restore`.
- `OutpostPlacer.place(ServerLevel level, BlockPos center, Variant v) -> Outpost`: busca la altura media del terreno en el cuadrado de 33×33, coloca la plantilla centrada, rellena con tierra (hasta 8 bloques) bajo el piso donde haya aire o agua, procesa los marcadores, crea los comerciantes (Task 6) y registra el puesto.
- `OutpostPlacer.respawnMissingTraders(ServerLevel, Outpost) -> int`.
- Config sección `puestos`: `generarConMundo` true, `distancia` 1000, `radioZonaSegura` 24, `horaApertura` 6, `horaCierre` 22, `avisoCierreHoras` 1, `reposicionDias` 3.
- Comandos: `/vectorga puesto colocar <fedra|luciernagas>` (centro en el jugador), `/vectorga puestos` (lista id, variante, posición y "abierto" o "cerrado"), `/vectorga puesto reponer` (repone el stock y los comerciantes que falten del puesto más cercano y dice cuántos volvió a poner).

- [ ] **Step 1:** Escribir `tools/gen_puestos.py`, generar las dos plantillas y revisar las vistas de arriba.
- [ ] **Step 2: GameTests** (batch `puesto`, se ejecuta sola; cada prueba borra lo que puso):
  - `placeFedraSpawnsThreeTraders`: `OutpostPlacer.place` a 64 bloques de la prueba; el registro tiene el puesto y aparecen 3 comerciantes con roles general, médico y armero.
  - `placeLuciernagasSpawnsGeneral`: 1 comerciante, general.
  - `restockRespawnsMissingTraders`: después de colocar, `discard()` a uno; `respawnMissingTraders` devuelve 1 y vuelve a haber 3.
- [ ] **Step 3:** Push → CI falla (no existen las clases). **Step 4:** Implementar. **Step 5:** Push → CI verde. **Step 6:** Commit "Puestos: plantillas, registro y comando colocar".

### Task 6: Comerciantes

**Files:** Create `src/main/java/com/vectorga/trade/TraderRole.java`, `entity/TraderEntity.java`, `registry/ModEntities.java`, `client/TraderRenderer.java`, `client/ClientSetup.java`; `tools/gen_texturas_comerciantes.py`; `src/main/resources/assets/vectorga/textures/entity/comerciante/{general,medico,armero}.png`; `assets/vectorga/lang/{es_ar,es_es,en_us}.json`.

**Interfaces — Produces:**
- `enum TraderRole { GENERAL("general"), MEDICO("medico"), ARMERO("armero") }` con `id()` y `byId`.
- `TraderEntity extends PathfinderMob` (`vectorga:comerciante`): sin IA de movimiento (solo `LookAtPlayerGoal`), no empujable, sin gravedad de empuje, `setPersistenceRequired()`, nunca desaparece. `hurt(...)` devuelve false salvo `DamageTypes.FELL_OUT_OF_WORLD` y `GENERIC_KILL` (para que `/kill` funcione). Guarda `Rol` y `Puesto` (id) en NBT. `mobInteract` en el servidor abre la pantalla (Task 8) o, si el puesto está cerrado, manda el mensaje "El puesto está cerrado. Abre a las 6:00.".
- Nombre visible: "Comerciante", "Médico" y "Armero".
- Renderer con `HumanoidModel` (modelo de jugador) y una textura por rol. Las texturas se generan con el script: ropa de trabajo con colores distintos por rol (general marrón, médico blanco con cruz verde, armero oliva con chaleco). Son originales y no imitan personajes de ningún juego.

- [ ] **Step 1: GameTests** `traderIgnoresDamage` (un jugador de supervivencia le pega y un `generic` de 1000 no lo mata; sigue vivo y con la vida llena) y `traderDoesNotMove` (le empuja un zombi 40 ticks; no se mueve más de 0,1 bloques).
- [ ] **Step 2:** Push → falla. **Step 3:** Implementar entidad, registro, atributos, renderer y texturas. **Step 4:** CI verde. **Step 5:** Commit "Comerciantes: entidad invulnerable con 3 roles".

### Task 7: Zona segura y horario

**Files:** Create `src/main/java/com/vectorga/outpost/OutpostEvents.java`; Modify `VectorgaMod.java` (registrar eventos y el área protegida en Saqueadores), `libs/saqueadores-0.1.0.jar` (el de la Task 1), `gametest/VectorgaGameTests.java`.

**Interfaces — Consumes:** `ProtectedAreas.register("vectorga:puestos", ...)` (Task 1), `OutpostData.at(x, z)` (Task 5), `SafeZone`, `OutpostSchedule` (Task 2).

**Reglas** (todas sobre el overworld y solo dentro de la zona de un puesto):
- `LivingAttackEvent`: se cancela si la víctima está adentro, o si el atacante es un jugador adentro.
- `BlockEvent.BreakEvent` y `BlockEvent.EntityPlaceEvent`: se cancelan salvo para jugadores con permiso 2 o en creativo.
- `MobSpawnEvent.FinalizeSpawn` y `MobSpawnEvent.SpawnPlacementCheck`: se niegan para mobs `Enemy` dentro de la zona más 8 bloques.
- Cada 20 ticks del servidor, por cada puesto con algún jugador o mob a menos de radio + 32:
  - Los mobs `Enemy` adentro se mueven a `SafeZone.pushOut(..., margen 4)` en la superficie. Los comerciantes no cuentan.
  - En el aviso (`inWarning`), un título "El puesto cierra en una hora" a los jugadores adentro, una vez por día de juego (`lastWarnDay`).
  - Cerrado: los jugadores adentro (salvo creativo y espectador) se mueven a la `salida` del puesto con el mensaje "El puesto cerró. Abre a las 6:00.".
- Área protegida para Saqueadores: está protegido todo punto del overworld que esté en la zona de un puesto, abierto o cerrado.

- [ ] **Step 1: GameTests** (batch `zona`; colocan un puesto lejos y lo borran al final):
  - `damageBlockedInZone`: un zombi adentro ataca a un jugador adentro; la vida no baja.
  - `breakBlockedInZone`: un `FakePlayer` sin permiso no rompe un bloque del puesto (`BreakEvent` cancelado); con permiso 2, sí.
  - `monsterPushedOut`: un zombi en el centro termina a más de 24 bloques en ≤ 40 ticks.
  - `closedOutpostMovesPlayersOut`: `setDayTime(16500)`; un jugador adentro termina en la salida en ≤ 40 ticks.
  - `saqueadoresIgnorePlayersInZone`: un saqueador afuera, a 10 bloques de un jugador adentro y viéndolo; a los 60 ticks sigue `TRANQUILO`.
- [ ] **Step 2:** Push → falla. **Step 3:** Implementar. **Step 4:** CI verde. **Step 5:** Commit "Puestos: zona segura y horario".

### Task 8: Pantalla de comercio

**Files:** Create `src/main/java/com/vectorga/trade/{TradeMenu,TradeService,CouponWallet}.java`, `network/{ModNetwork,BuyPacket,SellPacket,TradeStatePacket}.java`, `client/TradeScreen.java`, `registry/ModMenus.java`; Modify `VectorgaGameTests.java`, lang.

**Interfaces — Produces:**
- `CouponWallet.count(Player) -> int`, `CouponWallet.take(Player, int) -> boolean` (todo o nada), `CouponWallet.give(Player, int)` (lo que no entra cae a los pies).
- `TradeService.buy(ServerPlayer p, Outpost o, TraderRole r, int offerIndex) -> TradeMath.Result` y `TradeService.sell(ServerPlayer p, Outpost o, TraderRole r, int offerIndex) -> TradeMath.Result`. Ambos chequean que el puesto esté abierto (`CERRADO`) y que el jugador esté a ≤ 8 bloques de un comerciante de ese rol en ese puesto (si no, `CERRADO`). `buy` cobra, descuenta stock y entrega (lo que no entra cae a los pies). `sell` saca un lote de los objetos que coinciden (`OfferStacks.matches`), paga y descuenta el tope. Un lote por llamada.
- `TradeMenu` (sin ranuras), abierto con `NetworkHooks.openScreen` mandando: id del puesto, rol, cupones del jugador y, por oferta visible, `ItemStack`, precio y restante. `TradeStatePacket` (S2C) manda lo mismo después de cada operación.
- `TradeScreen`: tres pestañas, **Comprar**, **Vender** y **Encargos**. Comprar y Vender son una lista con desplazamiento: ícono, nombre, cantidad, precio en cupones, restante, y un botón por fila. El botón queda gris si no alcanza o no queda. Encargos muestra "Los encargos diarios llegan pronto." hasta la parte 3b. Arriba se ve "Cupones: N". Los mensajes de `Result` van en la barra de acción en castellano: "No te alcanzan los cupones", "No queda stock", "No tenés lo que pide", "Ya no compra más hasta la reposición", "El puesto está cerrado".

- [ ] **Step 1: GameTests** (batch `comercio`, con un puesto colocado y su general):
  - `buyRemovesCouponsAndStock`: jugador con 10 cupones compra la oferta 0 de general (pan ×2 a 2); quedan 8 cupones, 2 panes y el restante baja en 1.
  - `buyWithoutCouponsFails`: con 1 cupón da `SIN_CUPONES` y no cambia nada.
  - `buyWithFullInventoryDrops`: inventario lleno de tierra; la compra da `OK` y aparece una entidad de ítem de pan cerca.
  - `lastLotSellsOnce`: stock restante 1; dos jugadores compran en el mismo tick; uno `OK` y el otro `SIN_STOCK`, y solo uno pagó.
  - `sellRespectsCap`: vender carne podrida ×16 hasta el tope 8 → la novena da `TOPE`.
  - `sellAmmoMatchesCaliber`: el armero compra munición de glock; con munición de otro calibre da `SIN_OBJETOS`.
  - `tradeFailsWhenClosed`: `setDayTime(17000)` → `CERRADO`.
  - `restockAfterThreeDays`: después de comprar, avanzar 3 días de juego → el restante vuelve al stock base.
- [ ] **Step 2:** Push → falla. **Step 3:** Implementar servicio, billetera, menú, paquetes y pantalla. **Step 4:** CI verde. **Step 5:** Commit "Comercio: pantalla de comprar y vender".

### Task 9: Generación con el mundo

**Files:** Create `src/main/java/com/vectorga/outpost/OutpostWorldgen.java`; Modify `VectorgaMod.java`.

**Interfaces — Consumes:** `OutpostGrid` (Task 2), `OutpostPlacer.place` (Task 5), `ChunkQueue` (ya existe).

- `ChunkEvent.Load` en el overworld con `isNewChunk()` y `generarConMundo`: si `OutpostGrid.isCandidate(cx, cz)` (semilla = semilla del mundo, `cellChunks` de la config), encola la celda.
- En `ServerTickEvent` (como máximo 1 puesto por tick): descarta si ya hay un puesto registrado en esa celda; si alguno de los 5×5 chunks alrededor es ciudad para Lost Cities (`getLostInfo(level).getChunkInfo(x, z).isCity()`), o si el centro de la superficie es agua o lava, no pone nada en esa celda. Si no, coloca con `OutpostGrid.variant(cell)`.
- Pure test `OutpostGridTest.cellOf`: `cellOf(chunk)` coincide con la celda del candidato, también con coordenadas negativas.

- [ ] **Step 1:** Test puro de `cellOf` → falla. **Step 2:** Implementar `cellOf` y `OutpostWorldgen`. **Step 3:** `tools/pruebas_logica.sh` OK y CI verde. **Step 4:** Commit "Puestos: aparecen con el mundo cada ~1000 bloques, fuera de las ciudades".

### Task 10: Instalar y probar en el juego

- [ ] Copiar el jar de `dev-puestos` (Vectorga) y el de `dev-zonas-protegidas` (Saqueadores) a `mods` de la copia del server y de Backup 4.
- [ ] Mundo nuevo con el perfil `vectorga`: `/vectorga puesto colocar fedra` cerca del spawn; revisar a ojo la plantilla, los 3 comerciantes y su apariencia.
- [ ] Probar la pantalla: comprar, vender, botones grises, pestaña Encargos con el aviso.
- [ ] Zona: un zombi no entra, no se puede romper el muro, a las 21:00 llega el aviso y a las 22:00 sale a la puerta.
- [ ] Ir con `/tp` a unas 3000 bloques y confirmar que apareció algún puesto (`/vectorga puestos`) y que no cayó en una ciudad.
- [ ] spark 5 minutos cerca de un puesto con zombis alrededor: sin picos atribuibles a `OutpostEvents`.
