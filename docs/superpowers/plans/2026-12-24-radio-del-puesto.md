# Radio del puesto — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`).

**Goal:** al segundo día de juego de cada jugador, revelarle una vez el puesto más cercano (chat + waypoint de FTB Chunks).
**Architecture:** `RadioSchedule` puro decide cuándo; `OutpostRadio` (eventos + SavedData `vectorga_radio`) elige o
genera el puesto y lo anuncia; `OutpostWorldgen.tryPlaceCell` sale del tick actual para reusarse.
**Tech Stack:** Forge 1.20.1; JUnit local; GameTests en CI.
**Spec:** `docs/superpowers/specs/2026-12-24-radio-del-puesto-design.md`

## Global Constraints
- Rama `esporas` (sigue sin unirse a main). Textos en es_es, es_ar, en_us.
- FTB Chunks solo por comando (`ftbchunks waypoint add "<nombre>" <x> <y> <z> <color>`), sin dependencia de compilación.

## Review Focus
1. Jugador que se conecta por primera vez de noche → igual espera al día siguiente de Vectorga. → test puro `dueOnlyFromNextDay`.
2. Sin puestos cerca y celdas en ciudad/agua → no se marca nada y se reintenta otro día (no cada tick). → test puro `retryOncePerDay`.

### Task 1: Cuándo toca (puro)
**Files:** Create `outpost/RadioSchedule.java`; Test `src/test/java/com/vectorga/outpost/RadioScheduleTest.java`
**Produces:** `RadioSchedule.due(long firstDay, long today, boolean revealed, long lastTryDay) -> boolean` (true si no
revelado, `today >= firstDay + 1` y `today != lastTryDay`); `RadioSchedule.cellsByDistance(int cellX, int cellZ) -> List<int[]>` (3×3, la propia primero).
- [ ] Tests: `dueOnlyFromNextDay` (first 10: today 10 → false, 11 → true), `notAfterRevealed`, `retryOncePerDay` (lastTry 11, today 11 → false, 12 → true), `cellsStartWithOwn` (9 celdas, primera = propia, sin repetidas).
- [ ] FAIL → implementar → `tools/pruebas_logica.sh` OK → commit.

### Task 2: Elegir, generar y anunciar
**Files:** Create `outpost/OutpostRadio.java`; Modify `outpost/OutpostWorldgen.java` (extraer
`public static Optional<Outpost> tryPlaceCell(ServerLevel level, int cellX, int cellZ)`), `VectorgaMod.java`,
`command/VectorgaCommand.java` (`radio <jugador>`, permiso 2), lang ×3, GameTests en `SporeGameTests` → nuevo `RadioGameTests`.
**Produces:** `OutpostRadio.pick(ServerLevel, BlockPos) -> Optional<Outpost>`; `OutpostRadio.reveal(ServerPlayer) -> Optional<Outpost>` (manda chat `vectorga.radio.puesto` con variante, metros, rumbo y horario; corre el comando de waypoint con permiso 2 y salida suprimida; marca revelado); `RadioData` con `firstDay(UUID)`, `markRevealed`, `isRevealed`, `lastTry`.
- Chequeo cada 200 ticks y al conectarse (registra el primer día).
- [ ] GameTests: `radioPicksNearestOutpost` (puesto colocado con `outpostReady` a ~50 bloques → `pick` lo devuelve), `radioRevealMarksPlayer` (después de `reveal`, `isRevealed` y el mensaje llegó: se verifica con el valor devuelto y el flag), `radioCommandNeedsPermission`.
- [ ] CI verde → commit → instalar en la copia y en Backup 4.
