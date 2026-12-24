# Vectorga parte 3b: encargos diarios — Plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que cada jugador reciba 3 encargos por día real (Conseguir, Cazar, Recuperar, Limpiar) en la pestaña Encargos de los comerciantes, con destino en pantalla, avance compartido con el equipo cercano, cobro en cupones y racha por días seguidos.

**Architecture:** Lógica pura con JUnit para todo lo que decide (día real con zona horaria, sorteo de encargos y destinos, premios, racha, reparto al equipo). `JobData` (SavedData en el overworld) guarda los encargos de cada jugador. `JobEvents` escucha muertes, el evento nuevo de Saqueadores "campamento vaciado" y la toma de paquetes. La pestaña Encargos de `TradeScreen` muestra y acepta/entrega/cobra por paquetes de red, y un overlay de cliente muestra hacia dónde ir. Los equipos salen de FTB Teams por reflexión (si no está, todo es individual).

**Tech Stack:** igual que la parte 3a (Forge 1.20.1, JUnit 4 local, GameTests en CI). Saqueadores recibe un cambio chico (evento y lista de campamentos), en una rama propia.

**Spec:** Claude Doc https://claude.ai/artifact/YGLEGzGYN4dPwUjG8AFh1s — "Parte 3: encargos diarios" y la fila `encargos` de "Configuración y comandos".

**Ramas:** Vectorga `encargos` desde `edificios`. Saqueadores `campamento-vaciado` desde `zonas-protegidas`.

## Global Constraints

- 3 encargos nuevos por jugador por día real; se renuevan a las 06:00 de `America/Argentina/Buenos_Aires` (hora y zona configurables); los no cumplidos se borran.
- Los mismos encargos en cualquier comerciante; se aceptan los que el jugador quiera; se cobra en cualquier puesto abierto.
- Encargo aceptado: dirección y metros en pantalla; a menos de 64 bloques del objetivo, columna de partículas.
- Tipos y premios base: Conseguir 4–6 cupones (10 vendas, 2 latas, 30 balas de un calibre; se los queda el comerciante); Cazar 5–8 (matar N infectados o saqueadores, cuentan si el jugador hizo daño); Recuperar 8–12 (paquete de suministros en un piso de un edificio de Lost Cities a 150–600 bloques del puesto, se borra al cambiar el día); Limpiar 12–18 (campamento de saqueadores poblado a 300–800 bloques; se cumple cuando Saqueadores avisa que quedó vacío).
- 20 % de los encargos suma un objeto al premio: munición, botiquín o accesorio.
- Destinos de Recuperar y Limpiar sorteados por equipo (FTB Teams) y por día: compañeros = mismos lugares. Un paso cumplido (matar, vaciar, tomar el paquete) cuenta para cada compañero a ≤ 64 bloques con ese encargo. Conseguir siempre por separado. Sin FTB Teams, individual.
- Racha: +10 % por cada día seguido con al menos un encargo cumplido, tope 50 %; un día sin cumplir ninguno la vuelve a 0.
- Abuso: cada encargo se cobra una vez; el paquete solo lo toma el equipo al que le tocó; matar a un saqueador herido por otro cuenta solo si el jugador también le hizo daño.
- Config `encargos`: hora de renovación 06:00, zona `America/Argentina/Buenos_Aires`, encargos por día 3, distancia de equipo 64, racha +10 % por día con tope 50 %.
- Comandos: `/vectorga encargos` (todos: tus encargos y racha), `/vectorga encargos renovar [jugador]` (permiso 2).
- Infectados de Cazar: etiqueta de entidades `vectorga:infectados` con los zombis del modpack (editable sin código).

## Review Focus

1. El día real cambia mientras el jugador está conectado: a las 06:00 los encargos se renuevan sin reconectar → `DailyCycleTest.dayChangesAtSixLocal` y GameTest `renewKeepsStreakRules` (Task 2, 4).
2. Un compañero lejos (> 64) no recibe el avance; uno cerca que no tiene ese encargo tampoco → `TeamShareTest` (Task 2).
3. Dos jugadores del mismo equipo cobran el mismo encargo: cada uno cobra el suyo una sola vez → GameTest `claimOnlyOnce` (Task 6).
4. Un paquete de otro equipo o de un día anterior: no se puede tomar / desaparece → GameTest `packageOnlyForItsTeam` y `oldPackageVanishes` (Task 5).
5. El campamento elegido para Limpiar ya no existe o fue vaciado por otro: el encargo no se puede cumplir ese día → se marca "sin destino" y se reemplaza por uno de Cazar al aceptarlo → `JobRollTest.noCampMeansHunt` (Task 2).

---

### Task 1: Saqueadores — evento de campamento vaciado y lista de campamentos

Repo `saqueadores`, rama `campamento-vaciado`.

**Files:** Create `src/main/java/com/saqueadores/api/CampClearedEvent.java`, `api/Camps.java`; Modify `camp/CampManager.java` (o donde muere un miembro), `combat/CombatEvents.java` (registro de quién pegó), `gametest/SaqueadorGameTests.java`.

**Interfaces — Produces:**
- `CampClearedEvent extends net.minecraftforge.eventbus.api.Event` con `ServerLevel level()`, `BlockPos core()`, `Set<UUID> players()` (jugadores que dañaron a algún miembro en los últimos 5 minutos de juego). Se publica en `MinecraftForge.EVENT_BUS` cuando `alive` pasa a 0 por una muerte (no por `markEmpty`).
- `Camps.populated(ServerLevel level) -> List<BlockPos>`: núcleos de campamentos del overworld con `alive > 0`.

- [ ] **Step 1: GameTest** `campClearedEventNamesTheKillers`: un campamento con 1 miembro (usar la colocación manual que ya usan las pruebas de campamento), un jugador real le pega y lo mata; un listener de prueba recibe el evento con ese núcleo y ese jugador; `Camps.populated` ya no lo lista.
- [ ] **Step 2:** Push → falla. **Step 3:** Implementar: mapa en memoria `núcleo → (jugador → tick del último daño)` alimentado en `LivingHurtEvent` de miembros de campamento; al llegar `alive` a 0 en `memberDied`, publicar con los de los últimos 6000 ticks y limpiar. **Step 4:** CI verde. **Step 5:** Commit; copiar el jar a `vectorga/libs/saqueadores-0.3.0.jar` (renombrar y actualizar `gradle.properties`).

### Task 2: Lógica pura de encargos

**Files:** Create `src/main/java/com/vectorga/jobs/{DailyCycle,JobType,Job,JobRoll,Rewards,Streak,TeamShare}.java`; Tests `src/test/java/com/vectorga/jobs/*Test.java`.

**Interfaces — Produces:**
- `DailyCycle.dayKey(Instant now, ZoneId zone, LocalTime renewAt) -> long`: número de día (días desde 1970) contando que el día empieza a `renewAt` hora local.
- `enum JobType { CONSEGUIR, CAZAR, RECUPERAR, LIMPIAR }`.
- `record Job(int slot, JobType type, String target, int amount, int rewardBase, String bonusItem, State state, int progress)` con `enum State { OFRECIDO, ACEPTADO, CUMPLIDO, COBRADO }`; `target` según el tipo: id de ítem/oferta de Conseguir (`firstaid:bandage`, `municion:tacz:glock_17`...), `infectados` o `saqueadores` en Cazar, posición `x,y,z` en Recuperar y Limpiar; `bonusItem` null o un id.
- `JobRoll.roll(long worldSeed, UUID player, long day, int count) -> List<Job>`: sorteo reproducible; tipos con pesos Conseguir 35, Cazar 35, Recuperar 20, Limpiar 10; nunca dos iguales de Recuperar o Limpiar en el mismo día; premio base al azar dentro del rango del tipo; `bonusItem` con 20 %.
- `JobRoll.destinationSeed(long worldSeed, String teamOrPlayer, long day, JobType type) -> long`: misma semilla para el mismo equipo, día y tipo (los destinos concretos los elige la Task 5 con esta semilla).
- `JobRoll.withoutCamp(Job j) -> Job`: convierte un Limpiar sin campamento en Cazar de saqueadores (amount 5, premio de Cazar).
- `Streak.next(int streak, long lastDoneDay, long today) -> int` (si `lastDoneDay == today - 1` suma 1; si es hoy, igual; si no, 1) y `Streak.bonus(int streak) -> double` (`min(0.5, 0.1 * (streak - 1))`, es decir +10 % desde el segundo día seguido).
- `Rewards.coupons(int base, int streak) -> int` (redondeo hacia arriba).
- `TeamShare.receivers(List<Member> team, Member actor, double maxDist, Predicate<Member> hasJob) -> List<Member>` con `record Member(UUID id, double x, double z)`: los compañeros (sin el actor) a ≤ maxDist que tienen el encargo.

- [ ] **Step 1: Tests** (valores exactos):

```java
// DailyCycleTest
ZoneId ar = ZoneId.of("America/Argentina/Buenos_Aires");
long d1 = DailyCycle.dayKey(Instant.parse("2026-12-24T08:59:00Z"), ar, LocalTime.of(6, 0)); // 05:59 AR
long d2 = DailyCycle.dayKey(Instant.parse("2026-12-24T09:00:00Z"), ar, LocalTime.of(6, 0)); // 06:00 AR
assertEquals(d1 + 1, d2);
// JobRollTest
assertEquals(JobRoll.roll(1L, U, 100, 3), JobRoll.roll(1L, U, 100, 3));
assertNotEquals(JobRoll.roll(1L, U, 100, 3), JobRoll.roll(1L, U, 101, 3));
assertEquals(3, JobRoll.roll(1L, U, 100, 3).size());
// en 500 días: ningún día con dos Recuperar o dos Limpiar; premios dentro de los rangos; bonus entre 10 % y 30 % de los encargos
assertEquals(JobRoll.destinationSeed(1L, "equipoA", 100, JobType.RECUPERAR), JobRoll.destinationSeed(1L, "equipoA", 100, JobType.RECUPERAR));
assertEquals(JobType.CAZAR, JobRoll.withoutCamp(limpiar).type());     // noCampMeansHunt
// StreakTest
assertEquals(2, Streak.next(1, 99, 100)); assertEquals(1, Streak.next(4, 97, 100)); assertEquals(3, Streak.next(3, 100, 100));
assertEquals(0.0, Streak.bonus(1), 1e-9); assertEquals(0.1, Streak.bonus(2), 1e-9); assertEquals(0.5, Streak.bonus(9), 1e-9);
assertEquals(15, Rewards.coupons(12, 3));  // racha 3 → +20 %: 12 * 1.2 = 14.4, redondeo hacia arriba = 15
// TeamShareTest: actor en (0,0); A en (10,0) con el encargo → recibe; B en (100,0) → no; C en (5,0) sin el encargo → no
```

- [ ] **Step 2:** `tools/pruebas_logica.sh` → falla. **Step 3:** Implementar. **Step 4:** OK. **Step 5:** Commit "Encargos: lógica pura".

### Task 3: Datos, configuración y etiqueta de infectados

**Files:** Create `src/main/resources/data/vectorga/encargos/conseguir.json` (pedidos de abajo), `src/main/resources/data/vectorga/tags/entity_types/infectados.json`; Modify `VectorgaConfig.java` (sección `encargos`).

- Pedidos de Conseguir (cada uno con cantidad y la forma de reconocerlo, igual que las ofertas de compra de los comerciantes, `TradeData.Offer`): `firstaid:bandage` ×10 (si no existe se saltea), `minecraft:bread` ×6 ("latas" no existen en vanilla; el pan hace de comida no perecedera), `municion_de tacz:glock_17` ×30, `municion_de tacz:ak47` ×30, `minecraft:leather` ×8, `minecraft:string` ×16. `JobRoll` recibe la cantidad de pedidos disponibles y elige por índice.
- Etiqueta `vectorga:infectados`: `minecraft:zombie`, `minecraft:zombie_villager`, `minecraft:husk`, `minecraft:drowned`, y con `"required": false` los zombis de los mods del modpack (ids verificados en los jars de Backup 4 al implementar: MutantsZombies, UndeadNights, gore_edition, DeceasedBeast).
- Config `encargos`: `horaRenovacion` "06:00", `zonaHoraria` "America/Argentina/Buenos_Aires", `porDia` 3, `distanciaEquipo` 64, `rachaPorDia` 0.10, `rachaTope` 0.50.
- GameTest `infectedTagLoads`: el zombi vanilla está en la etiqueta; `conseguirDataLoads`: hay al menos 4 pedidos válidos.

### Task 4: Encargos del jugador, renovación y comandos

**Files:** Create `jobs/JobData.java` (SavedData), `jobs/Teams.java` (FTB Teams por reflexión), `jobs/JobEvents.java`; Modify `command/VectorgaCommand.java`, `VectorgaMod.java`.

- `JobData`: por jugador `day`, `List<Job>`, `streak`, `lastDoneDay`; `jobsFor(ServerPlayer)` renueva si `day != hoy` (borra los no cumplidos; la racha se recalcula con `Streak` al cumplir).
- `Teams.teamKey(ServerPlayer) -> String` (id del equipo de FTB Teams o el UUID del jugador) y `Teams.members(ServerPlayer) -> List<ServerPlayer>` (conectados del mismo equipo).
- Renovación en vivo: cada 20 s se compara el día; a quien está conectado se le avisa "Tenés encargos nuevos" en el chat.
- `/vectorga encargos`: lista los 3 con estado y avance, y la racha. `/vectorga encargos renovar [jugador]`: fuerza renovación (borra y sortea con el día actual + un contador de renovaciones para que salgan otros).
- GameTests: `jobsRenewOnNewDay` (cambiar el día de `JobData` a ayer → al pedirlos salen 3 nuevos), `renewCommandWorks`.

### Task 5: Destinos y cumplimiento (Cazar, Recuperar, Limpiar)

**Files:** Create `jobs/Destinations.java`, `jobs/SupplyPackageBlock.java` + item `vectorga:paquete`, registro de bloque e ítem, textura original; Modify `jobs/JobEvents.java`.

- Al **aceptar** un Recuperar: con `destinationSeed`, se busca un chunk de ciudad con edificio entre 150 y 600 bloques del puesto donde se aceptó (hasta 40 intentos con `getChunkInfo`, `isCity`, `getNumFloors > 0`); se coloca el bloque `vectorga:paquete` en un piso al azar (celda `FLOOR_AIR` de `BarrelSpots`) con `equipo` y `día` en su block entity; el destino queda en el encargo. Si ya hay un paquete de ese equipo y día, se usa ese (los compañeros comparten). Si no hay ciudad, el encargo pasa a Cazar.
- Tomar el paquete (clic derecho): solo si `equipo` coincide y es el mismo día; da el ítem `vectorga:paquete` con `equipo`/`día` en NBT, el bloque desaparece, y cumple el Recuperar del jugador y de compañeros a ≤ 64 con ese encargo. Un paquete de otro día desaparece al cargarse o al tocarlo.
- Al **aceptar** un Limpiar: `Camps.populated`, filtrados a 300–800 bloques del puesto, elegido con `destinationSeed`. Sin candidatos → `JobRoll.withoutCamp`. Cumplimiento: `CampClearedEvent` con el núcleo del encargo y el jugador en `players()` (y compañeros cercanos).
- **Cazar**: `LivingDeathEvent`; si la víctima está en `vectorga:infectados` (o es saqueador para el de saqueadores) y el jugador le hizo daño (mapa en memoria víctima → jugadores que pegaron, alimentado en `LivingHurtEvent`), suma 1 al jugador y a compañeros cercanos con ese encargo.
- GameTests: `huntCountsOnlyWithDamage`, `packageOnlyForItsTeam`, `oldPackageVanishes`, `campClearedCompletesClean` (publicar a mano un `CampClearedEvent` con el núcleo del encargo).

### Task 6: Pestaña Encargos, entregar y cobrar

**Files:** Create `network/JobsStatePacket.java`, `network/JobActionPacket.java`; Modify `client/TradeScreen.java`, `network/ModNetwork.java`, `jobs/JobService.java` (nuevo).

- `JobService.accept(p, outpost, slot)`, `deliver(p, outpost, slot)` (Conseguir: saca los objetos con `OfferStacks.matches`), `claim(p, outpost, slot)`: requiere puesto abierto y comerciante a ≤ 8; paga `Rewards.coupons(base, streak)` y el `bonusItem`; marca `COBRADO`; actualiza racha.
- La pestaña Encargos lista los 3: tipo, qué pedir, avance, premio (con la racha aplicada) y un botón según el estado: **Aceptar**, **Entregar** (Conseguir con los objetos en el inventario), **Cobrar** (cumplido) o "Cobrado".
- GameTests: `deliverConseguirPays`, `claimOnlyOnce` (dos compañeros con el mismo Cazar cumplido: cada uno cobra una vez; la segunda vez de cada uno no paga), `streakAddsTenPercent`.

### Task 7: Guía en pantalla y partículas

**Files:** Create `client/JobHud.java` (overlay), `network/JobTargetsPacket.java`; Modify `jobs/JobEvents.java`.

- Cada 2 s el servidor manda a cada jugador los destinos de sus encargos aceptados no cumplidos (Recuperar y Limpiar).
- Overlay arriba a la derecha: "Recuperar: 340 m al NE" (punto cardinal de 8 direcciones relativo al jugador) por encargo.
- A ≤ 64 bloques del destino, el servidor manda partículas (`END_ROD`) en una columna de 20 bloques sobre el objetivo, solo a ese jugador, cada 1 s.
- Prueba pura `JobHudTest.cardinal`: (0,-1) → "N", (1,1) → "SE", y metros redondeados.

### Task 8: Instalar y probar

- [ ] Saqueadores `campamento-vaciado` y Vectorga `encargos` en `mods` de Backup 4 y de la copia del server.
- [ ] En un puesto: ver la pestaña Encargos, aceptar uno de cada tipo, seguir la guía, cumplir y cobrar; `/vectorga encargos renovar` para probar otros.
