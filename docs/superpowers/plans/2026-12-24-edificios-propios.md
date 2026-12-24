# Vectorga parte 2b: edificios propios en las ciudades — Plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que las ciudades de Lost Cities tengan siete edificios propios (almacén, farmacia, estacionamiento, comisaría, armería, supermercado y hospital), cada uno con su aspecto y su tabla de loot.

**Architecture:** Los edificios son datos de Lost Cities dentro del jar de Vectorga (`data/vectorga/lostcities/{parts,buildings,multibuildings}`), generados por un script Python (`tools/gen_edificios.py`) con paleta local de bloques vanilla. Vectorga reemplaza `citystyle_common` de Lost Cities para sumarlos a la lista de edificios, y amplía `chestloot` para que sus cofres usen tablas temáticas (`inbuilding`). El paso de Vectorga que amuebla los edificios de Lost Cities ambienta estos con muebles y objetos de los mods del modpack según el tipo de edificio (sin barriles extra), más la capa de abandono.

**Tech Stack:** igual que las partes anteriores (Forge 1.20.1, Lost Cities 1.20-7.5.13 desde `libs/`, JUnit 4 local, GameTests y prueba de servidor en GitHub Actions). Script con Python 3 y sus pruebas con `python3 tools/test_gen_edificios.py`.

**Spec:** Claude Doc https://claude.ai/artifact/YGLEGzGYN4dPwUjG8AFh1s — sección "Parte 2: edificios propios".

**Rama:** `edificios`, desde `puestos`.

## Global Constraints

- Siete tipos, con estos tamaños, pisos, loot y frecuencia:

| Edificio | Tamaño | Pisos | Loot | Frecuencia |
|---|---|---|---|---|
| Almacén | 1 chunk | 1 a 2 | comida, algo de materiales | común |
| Farmacia | 1 chunk | 1 a 2 | vendas, curitas, analgésicos | común |
| Estacionamiento | 1 chunk | 3 a 4 | chatarra y materiales en baúles | media |
| Comisaría | 1 chunk | 2 a 3 | pistolas, munición, cupones | rara |
| Supermercado | 2×2 chunks | 1 a 2 | mucha comida, materiales | rara |
| Hospital | 2×2 chunks | 4 a 6 | médico abundante, morfina, botiquines | rara |
| Armería | 1 chunk | planta baja + sótano | munición, accesorios, 30 % de arma por contenedor | muy rara |

- Lo que se ve: almacén con góndolas, mostrador y depósito atrás; farmacia con estantes, mostrador y trastienda; estacionamiento con pisos abiertos, rampas y autos abandonados hechos de bloques; comisaría con oficinas, celdas y sala de armas; supermercado con pasillos largos, cajas y depósito; hospital con guardia, salas, quirófano y farmacia interna; armería con sótano de puertas de hierro que se abren con una palanca escondida.
- Los edificios originales de Lost Cities siguen apareciendo.
- Estética TLOU: nada de diamantes ni loot de fantasía; nada sobrenatural.
- Diseños originales: sin logos ni marcas de juegos.

## Review Focus

1. Un bloque que no existe en la paleta haría fallar la carga de Lost Cities: la paleta local usa solo bloques vanilla → `test_gen_edificios.py` verifica que todo carácter usado está en la paleta y que todo id empieza con `minecraft:` (Task 1).
2. Si Lost Cities no carga los recursos de otro namespace, los edificios no aparecen sin ningún error: al arrancar el servidor Vectorga cuenta sus edificios en el registro de Lost Cities y lo escribe en el log; la prueba de servidor de CI falla si no son 7 (Task 4).
3. Reemplazar `citystyle_common` entero puede borrar algo de Lost Cities: el script lo arma a partir del original del jar y solo agrega entradas → test que compara que todas las claves y entradas originales siguen (Task 4).
4. Los cofres de los edificios propios usan la tabla temática y no la común: la entrada `inbuilding` tiene factor 1000 → GameTest de las tablas y test del JSON de condiciones (Task 3).
5. Los edificios propios no deben recibir muebles de living o cocina al azar: solo los de su ambiente → tests de `OwnBuildings.room` y de los pesos 0 (Task 5).

---

### Task 1: Generador de edificios y los cuatro de 1 chunk comunes y medios

**Files:** Create `tools/gen_edificios.py`, `tools/test_gen_edificios.py`; generados en `src/main/resources/data/vectorga/lostcities/parts/*.json` y `src/main/resources/data/vectorga/lostcities/buildings/{almacen,farmacia,estacionamiento,comisaria}.json`.

**Formato de Lost Cities** (visto en el jar 1.20-7.5.13):
- Parte: `{"xsize":16,"zsize":16,"palette":[{"char":"x","block":"minecraft:..."} ...],"slices":[6 capas de abajo hacia arriba, cada una 16 strings de 16 caracteres]}`. `" "` es aire. Un cofre con loot: `{"char":"C","block":"minecraft:chest[facing=north]","loot":"chestloot"}`; un barril igual con `minecraft:barrel[facing=up]`.
- Edificio: `{"filler":"#","rubble":"}","minfloors":N,"maxfloors":N,"mincellars":N,"maxcellars":N,"parts":[{"part":"vectorga:<parte>","ground":true|false,"top":true|false,"cellar":true|false}]}`.
- Multiedificio: `{"dimx":2,"dimz":2,"buildings":[["vectorga:x00","vectorga:x01"],["vectorga:x10","vectorga:x11"]]}`.

**Interfaces — Produces:**
- `gen_edificios.py <raíz> [carpeta vistas]` escribe partes, edificios y multiedificios, y una vista de arriba por piso (`edificios_arriba.png`).
- En el script, una clase `Part(name)` con `set(x, y, z, ch)`, `fill(...)`, `palette(ch, block, loot=False)` y `save()`; una función `building(name, floors=(min, max), cellars=(min, max), ground=[partes], upper=[partes], top=[partes], cellar=[partes])`.
- Nombres de partes: `<edificio>_<rol>[_n]`, con rol `planta`, `piso`, `techo` o `sotano`.

**Diseños** (paleta local vanilla, 16×16, altura de piso 6, piso en y=0 y techo en y=5 salvo el techo, que es la parte `top`):
- **Almacén** (1–2 pisos): fachada de ladrillo con vidriera al frente (lado norte), góndolas de estantes en filas (`spruce_planks` con `barrel` de loot cada tanto), mostrador con caja (`spruce_slab` + `stone_button`), depósito atrás separado por pared con puerta y 2 cofres. Piso de arriba: depósito con barriles.
- **Farmacia** (1–2 pisos): blanco (`white_concrete`/`quartz_block`), cruz verde de `lime_concrete` en la fachada (genérica, sin marca), estantes con barriles de loot, mostrador, trastienda con 2 cofres. Piso de arriba: oficina y depósito.
- **Estacionamiento** (3–4 pisos): pisos abiertos de `smooth_stone`, columnas cada 5 bloques, rampa de escalones de un lado, 2 o 3 "autos" por piso (bloques de concreto de color con vidrio arriba, 3×2×2) y un baúl de loot (cofre) en el baúl de algunos autos.
- **Comisaría** (2–3 pisos): `stone_bricks` y `blue_concrete`; planta baja con recepción y 3 celdas de `iron_bars`; primer piso con oficinas (escritorios de `spruce_slab`, cofres de loot); sala de armas con puerta de hierro y botón, 2 cofres.
- Cada planta baja tiene una entrada de 2 de ancho y 2 de alto en el lado norte.

- [ ] **Step 1: Test del generador** (`tools/test_gen_edificios.py`, corre el generador en una carpeta temporal y revisa):

```python
for p in parts():                      # cada parte generada
    assert p["xsize"] == 16 and p["zsize"] == 16
    assert len(p["slices"]) == 6 and all(len(s) == 16 and all(len(r) == 16 for r in s) for s in p["slices"])
    used = set("".join("".join(s) for s in p["slices"])) - {" "}
    assert used <= {e["char"] for e in p["palette"]}, p
    assert all(e["block"].startswith("minecraft:") for e in p["palette"])
for name in ["almacen", "farmacia", "estacionamiento", "comisaria"]:
    b = building(name)
    assert any(x.get("ground") for x in b["parts"]) and any(x.get("top") for x in b["parts"])
    assert all(x["part"].startswith("vectorga:") for x in b["parts"])
    assert any(e.get("loot") == "chestloot" for p in parts_of(b) for e in p["palette"])  # tiene loot
    assert has_entrance(ground_part(b))  # hueco de 2x2 en la pared norte de la planta baja
assert floors("estacionamiento") == (3, 4) and floors("comisaria") == (2, 3)
```

- [ ] **Step 2:** `python3 tools/test_gen_edificios.py` → falla (no existe el generador).
- [ ] **Step 3:** Escribir el generador y los cuatro diseños; generar.
- [ ] **Step 4:** Test → OK; revisar la vista de arriba de cada piso.
- [ ] **Step 5:** Commit "Edificios: generador y almacén, farmacia, estacionamiento y comisaría".

### Task 2: Armería, supermercado y hospital

**Files:** Modify `tools/gen_edificios.py`, `tools/test_gen_edificios.py`; generados `buildings/{armeria,supermercado00..11,hospital00..11}.json`, `multibuildings/{supermercado,hospital}.json`.

- **Armería** (planta baja + 1 sótano, `minfloors=maxfloors=1`, `mincellars=maxcellars=1`): local con mostrador blindado (`iron_bars` sobre `polished_andesite`), estantes vacíos y 2 barriles de loot. Escalera al sótano detrás de una `iron_door` cerrada que se abre con una `lever` escondida en la pared de la trastienda, a la altura del piso y tapada a medias por un barril. Sótano con 4 cofres de loot y estantes.
- **Supermercado** (2×2 chunks, 1–2 pisos): pasillos largos de góndolas que cruzan los 4 chunks, 4 cajas junto a la entrada norte, depósito al sur con barriles. Partes `supermercado_<cx><cz>_planta|piso|techo`.
- **Hospital** (2×2 chunks, 4–6 pisos): planta baja con guardia (camas `white_bed`, mostrador, entrada de 4 de ancho al norte); pisos de salas con camas y biombos (`white_stained_glass_pane`); un piso puede ser quirófano (mesa de `smooth_quartz`, luces); farmacia interna en la planta baja con cofres. Cofres y barriles con loot en salas y farmacia.

- [ ] **Step 1: Tests nuevos:** `building("armeria")` tiene `mincellars == maxcellars == 1`, su sótano tiene ≥ 4 caracteres con loot y su planta baja tiene `iron_door` y `lever`; los multiedificios `supermercado` y `hospital` tienen `dimx == dimz == 2` y sus 4 edificios existen; `floors("hospital00") == (4, 6)`.
- [ ] **Step 2:** Correr → falla. **Step 3:** Implementar. **Step 4:** Correr → OK y revisar vistas. **Step 5:** Commit "Edificios: armería, supermercado y hospital".

### Task 3: Loot temático

**Files:** Create `src/main/resources/data/vectorga/loot_tables/chests/{almacen,farmacia,estacionamiento,comisaria,armeria,supermercado,hospital}.json`; Modify `src/main/resources/data/lostcities/lostcities/conditions/chestloot.json`, `gametest/VectorgaGameTests.java`; Create `tools/test_condiciones.py`.

**Contenido** (como las tablas de la parte 1: funciones de Saqueadores para armas y munición, `saqueadores:item_opcional` para First Aid):
- almacén: 3–5 objetos de comida simple vanilla (pan, papas, zanahorias, manzanas), algo de hilo y papel; cupones 10 % (1–2).
- supermercado: 4–7 de comida, materiales; cupones 15 % (1–3).
- farmacia: 2–4 de vendas, curitas, a veces morfina (10 %); cupones 10 %.
- hospital: 3–6 médicos, morfina 25 %, botiquín 15 %; cupones 15 %.
- estacionamiento: 2–4 de chatarra (pepitas de hierro, cadenas, cuero, hilo); cupones 5 %.
- comisaría: munición 3–10, pistola 15 % (`arma_al_azar` con clase pistola si la función lo permite; si no, arma al azar), cupones 40 % (2–5).
- armería: munición 6–16, accesorio TACZ 30 %, arma 30 %, cupones 25 %.
- `chestloot.json`: una entrada por edificio con `"inbuilding"` (lista con todos sus nombres, incluidos los 4 de cada multiedificio, con namespace `vectorga:`) y `"factor": 1000`.

- [ ] **Step 1: Tests.** `tools/test_condiciones.py`: cada edificio propio tiene su entrada `inbuilding` con factor 1000 y una tabla que existe. GameTests `ownBuildingLootTablesLoad` (las 7 tablas cargan y dan al menos un objeto en 20 tiradas), `pharmacyGivesHealing` (en 50 tiradas sale algo de First Aid o su reemplazo), `armoryGivesAmmo` (en 50 tiradas sale munición de TACZ), `noTreasureInOwnBuildings` (en 200 tiradas por tabla no sale diamante, esmeralda, oro ni libros encantados).
- [ ] **Step 2:** Correr/push → falla. **Step 3:** Escribir tablas y condiciones. **Step 4:** Tests OK y CI verde. **Step 5:** Commit "Edificios: loot temático por edificio".

### Task 4: Sumarlos a las ciudades

**Files:** Create `tools/gen_citystyle.py` (lee `citystyle_common.json` del jar de Lost Cities en `libs/` y agrega las entradas), `src/main/resources/data/lostcities/lostcities/citystyles/citystyle_common.json` (generado), `src/main/java/com/vectorga/city/OwnBuildings.java`; Modify `VectorgaMod.java`, `.github/workflows/build.yml`; Test `tools/test_gen_edificios.py` (nuevo caso).

**Pesos** (los originales van de 0,2 a 0,4 en `buildings` y de 0,05 a 0,2 en `multibuildings`):
- `buildings`: `vectorga:almacen` 0,3, `vectorga:farmacia` 0,3, `vectorga:estacionamiento` 0,15, `vectorga:comisaria` 0,08, `vectorga:armeria` 0,04.
- `multibuildings`: `vectorga:supermercado` 0,08, `vectorga:hospital` 0,06.

**Interfaces — Produces:**
- `OwnBuildings.TYPES` (los 7 nombres) y `OwnBuildings.countLoaded(ServerLevel) -> int`: cuántos de los 5 edificios y 2 multiedificios encuentra en los registros de Lost Cities (`getLostInfo(level).getBuildings().get(level, id)` y `getMultiBuildings()`).
- Al iniciar el servidor (`ServerStartedEvent`), log `Vectorga: N de 7 edificios propios cargados en Lost Cities` (WARN si N < 7).
- CI: la prueba de servidor falla si el log no tiene `7 de 7 edificios propios`.

- [ ] **Step 1: Test** en `test_gen_edificios.py`: el `citystyle_common.json` generado conserva todas las claves y entradas del original y agrega las 7 nuevas con los pesos de arriba.
- [ ] **Step 2:** Correr → falla. **Step 3:** Escribir `gen_citystyle.py`, generar, `OwnBuildings`, log y paso de CI. **Step 4:** Tests OK y CI verde con `7 de 7`. **Step 5:** Commit "Edificios: aparecen en las ciudades".

### Task 5: Ambientación con los mods del modpack y comando para encontrarlos

El usuario pidió ambientar con mods. Se usan los que **ya están en el modpack** (nadie tiene que descargar nada nuevo): Refurbished Furniture, Horror Element, Supplementaries, Farmer's Delight e Immersive Weathering. Igual que el amueblado de la parte 2a, Vectorga los pone después de que Lost Cities genera el chunk y saltea los bloques que no existan, así un mod que falte nunca rompe la generación.

**Files:** Modify `city/Furnishing.java` (ambientes nuevos), `city/CityEvents.java`, `city/FurnishingPlacer.java` (si hace falta para piezas sin `facing`), `command/VectorgaCommand.java`; Create `city/OwnBuildings.java` (lógica pura de qué edificio es y qué ambiente le toca); Tests `src/test/java/com/vectorga/city/OwnBuildingsTest.java`, `FurnishingTest.java`.

**Interfaces — Produces:**
- `OwnBuildings.typeOf(String buildingId) -> Optional<String>`: `"vectorga:hospital10"` → `"hospital"`, `"vectorga:farmacia"` → `"farmacia"`, `"lostcities:building1"` → vacío, `null` → vacío.
- `OwnBuildings.room(String type, int floorIndex, int cellars) -> Furnishing.Room`: el ambiente de cada piso según el edificio (abajo).
- `Furnishing.Room` suma: `FARMACIA`, `HOSPITAL_SALA`, `HOSPITAL_GUARDIA`, `SUPERMERCADO`, `ALMACEN`, `COMISARIA`, `ARMERIA`, `ESTACIONAMIENTO`, con peso 0 (nunca salen al azar en edificios de Lost Cities; solo los elige `OwnBuildings.room`).
- En `CityEvents.processChunk`, si el chunk es de un edificio propio: amuebla cada piso con `OwnBuildings.room(...)` (siempre, sin la chance por piso), no pone barriles extra, y sí pone la capa de abandono y las barricadas. El loot de los muebles que guardan cosas es la tabla del edificio (`vectorga:chests/<tipo>`).
- `/vectorga edificios [radio en chunks, 32 por defecto]` (permiso 2): lista los edificios propios cercanos con tipo, coordenadas y distancia, el más cercano primero.

**Piezas por ambiente** (ids verificados en los jars del modpack; `RF` = `refurbished_furniture:`, `HE` = `horror_element_mod:`, `SUP` = `supplementaries:`, `FD` = `farmersdelight:`, `IW` = `immersive_weathering:`):
- FARMACIA: `RF{tono}_storage_cabinet` (loot), `RF{madera}_drawer` (loot), `SUP:jar` ×2 sobre el mostrador o contra pared, `SUP:item_shelf`, `RF{tono}_fridge` (vacunas, sin loot), `RF{color}_basin`.
- HOSPITAL_GUARDIA / HOSPITAL_SALA: `HE:hospital_bed` ×2–3, `RF{madera}_drawer` (loot), `RF{tono}_storage_cabinet` (loot), `RF{color}_basin`; en guardia además `RF:computer` sobre `RF{madera}_desk`.
- SUPERMERCADO: `FD:potato_crate`, `FD:carrot_crate`, `FD:cabbage_crate`, `FD:tomato_crate`, `FD:onion_crate`, `RF{tono}_fridge` + `RF{tono}_freezer` (loot), `SUP:sack` (loot).
- ALMACEN: `FD:{madera}_cabinet` (loot), `SUP:sack` (loot), `FD:rice_bag`, `RF:crate` de la madera del piso (loot), `RF{color}_cooler`.
- COMISARIA: `RF{madera}_desk` + `RF:computer`, `RF{tono}_storage_cabinet` (loot), `SUP:notice_board`, `RF{madera}_chair`, `HE:barbed_wire` en la sala de armas.
- ARMERIA: `SUP:item_shelf` ×2, `RF{tono}_storage_cabinet` (loot), `RF:workbench`, `RF{madera}_crate` (loot).
- ESTACIONAMIENTO: `RF:recycle_bin`, `IW:oak_leaf_pile` ×2–3, `IW:moss` ×2 (sin loot; el loot va en los baúles de los autos de la parte).
- Abandono extra en edificios propios: `IW:oak_leaf_pile` y `IW:moss` en planta baja (0–2), además de lo de Horror Element.

- [ ] **Step 1: Tests puros** `OwnBuildingsTest`: los casos de `typeOf` de arriba; `room("hospital", 0, 0) == HOSPITAL_GUARDIA`, `room("hospital", 3, 0) == HOSPITAL_SALA`, `room("farmacia", 0, 0) == FARMACIA`, `room("armeria", -1, 1) == ARMERIA`. `FurnishingTest`: los ambientes nuevos tienen peso 0 (`pickRoom` nunca los devuelve en 10 000 tiradas) y `plan(..., Room.SUPERMERCADO, ...)` solo usa piezas de su lista.
- [ ] **Step 2:** Correr → falla. **Step 3:** Implementar; GameTest `ownBuildingCommandRuns` (el comando responde sin error aunque no haya ciudades) y GameTest `ownRoomsSkipMissingMods` (con el resolvedor del registro, en CI sin esos mods, un piso de FARMACIA no pone nada que no exista y no falla).
- [ ] **Step 4:** Tests OK y CI verde. **Step 5:** Commit "Edificios: ambientación con los mods del modpack y comando para encontrarlos".

### Task 6: Instalar y revisar en el juego

- [ ] Copiar el jar de `dev-edificios` a `mods` de Backup 4 y de la copia del server.
- [ ] Mundo nuevo con el perfil `vectorga`; ir a una ciudad y usar `/vectorga edificios`.
- [ ] Revisar a ojo cada tipo: fachada, entrada, interiores, que los cofres den loot temático y que Lootr los convierta.
- [ ] Ajustar pesos si alguno no aparece nunca o aparece demasiado.
