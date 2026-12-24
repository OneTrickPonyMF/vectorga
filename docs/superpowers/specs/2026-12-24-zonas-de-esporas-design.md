# Zonas de esporas, máscaras y HUD de encargos — diseño

## Para qué

Darle a lo subterráneo de las ciudades el miedo de The Last of Us: sótanos y túneles de subte
llenos de esporas donde sin máscara no se sobrevive, con infectados más fuertes y el mejor loot.
Las máscaras que ya trae el pack pasan a servir para algo, y los filtros se vuelven algo que se
busca, se compra con cupones y se fabrica.

Aparte, y chico: la ventanita de encargos pasa a mostrar los encargos aceptados del jugador con su
avance, no solo el rumbo.

## Lo que decidió el dueño del server

- Esporas **solo bajo tierra**: sótanos de edificios y túneles de subte de Lost Cities.
- Enfoque **C**: la zona se decide con un registro exacto de cajas (liviano, no atraviesa techos) y
  se ve con bloques de hongo propios que largan partículas.
- Sumar **infectados mutantes más fuertes** dentro de las zonas, usando los mods que ya están.
- HUD de encargos: **solo los del propio jugador**, con avance. Nada de compañeros.

Todo lo demás (números, nombres, detalles) son propuestas de Claude, marcadas al final.

## Objetivos, no objetivos y anti-objetivos

Objetivos
- Que bajar a un sótano o al subte sea una decisión: ¿tengo máscara y filtros?
- Que el riesgo pague: mejor loot, más cupones, filtros.
- Que la máscara del pack (Survival Instinct, LR Armor) tenga uso real.
- Que aguante 50 jugadores a 20 TPS.

No objetivos
- Esporas al aire libre o niebla sobre manzanas.
- Infección permanente, curas o enfermedades (el mod Cure sigue con lo suyo).
- Limpiar o quemar zonas: romper los hongos no limpia la zona.
- Ver encargos o avance de compañeros en el HUD.
- Máscara propia de Vectorga.

Anti-objetivos (fracaso aunque funcione)
- Que un jugador nuevo muera sin entender qué pasó: siempre hay aviso antes del daño.
- Que las esporas lastimen a alguien en la calle por estar arriba de un sótano.
- Que los mutantes se acumulen y bajen los TPS.
- Que los filtros sobren tanto que la máscara deje de importar.

## Enfoques considerados

| Enfoque | A favor | En contra |
|---|---|---|
| A. Registro de cajas por chunk | Exacto, liviano | Invisible si no se agrega nada |
| B. Bloques de esporas con radio | Visible, editable a mano | Atraviesa techos; buscar bloques cerca de 50 jugadores pesa |
| **C. Registro + bloques decorativos (elegido)** | Exacto, liviano y se ve | Romper hongos no limpia la zona |

## Cómo funciona

### 1. HUD de encargos (independiente)

Arriba a la derecha, un panel chico con los encargos **aceptados o cumplidos sin cobrar** del
jugador, uno por línea:

```
ENCARGOS
Cazar infectados        7/12
Recuperar paquete   340 m NE
Limpiar campamento  610 m SO
Conseguir vendas        4/10
Cazar saqueadores    ✔ cobrar
```

- Cazar: muertes contadas / total.
- Conseguir: cuántos de esos objetos lleva encima / total (el server cuenta el inventario).
- Recuperar y Limpiar: metros y rumbo, calculados en el cliente con la posición que manda el server
  (como hoy). Recuperar en zona de esporas muestra "(esporas)".
- Cumplido sin cobrar: "✔ cobrar".
- Una tecla (por defecto **J**, cambiable en Controles) lo esconde y lo muestra.
- Reemplaza al HUD actual de rumbo; el paquete que hoy manda destinos pasa a mandar filas completas
  cada 2 segundos.

### 2. Dónde hay esporas

Se decide cuando Vectorga procesa un chunk de ciudad recién generado (el mismo paso que amuebla).
Hoy ese paso ignora los chunks sin edificio; tiene que pasar a mirar también los túneles.

- **Sótanos**: un edificio con sótano tiene el 25 % de chance de tenerlo **entero** infectado
  (todos sus niveles). Los edificios propios de Vectorga quedan afuera (la armería ya tiene su
  sótano). En edificios de varios chunks la tirada es la misma para todo el edificio.
- **Túneles de subte** (tramos subterráneos, no los de superficie): el mundo se divide en regiones
  de 8×8 chunks y cada región tiene 30 % de chance de tener sus túneles infectados. Así quedan tramos
  seguidos y no chunks sueltos.
- **Estaciones subterráneas**: 40 % cada una, aparte de la región.
- Todo es determinístico con la semilla del mundo (mismo mundo, mismas zonas).
- Solo chunks nuevos: lo ya generado no cambia.

Cada zona se guarda como una caja vertical por chunk: `(chunk, yMin, yMax)`, en datos guardados
del mundo (`vectorga_esporas`). Un chunk puede tener más de una (sótano y túnel).

### 3. Cómo se ven

- Dos bloques propios, con texturas originales: **esporas en el piso** (capa fina, como alfombra de
  musgo) y **esporas colgantes** (del techo). Sin colisión, se rompen con la mano, no dropean nada.
- Se ponen de 6 a 12 por chunk infectado, en piso y techo libres dentro de la caja.
- Largan una partícula propia de espora (pálida, flota lento). La partícula sale del lado de cada
  jugador; no viaja por la red.
- Estando dentro de una zona, el cliente suma partículas alrededor del jugador para que el aire se
  vea cargado aunque no haya hongos cerca.

### 4. Sin máscara

Una vez por segundo el server mira si cada jugador está dentro de una caja (búsqueda directa por
chunk).

- Segundos 1 a 5: aviso. Tos, un velo verdoso en los bordes de la pantalla que se va cerrando y el
  texto "Esporas: ponete una máscara".
- Desde el segundo 5: daño cada 2 segundos, que ignora la armadura. Empieza en 1 corazón y sube
  medio corazón cada 10 segundos, hasta 3 corazones.
- Al salir, la exposición vuelve a cero después de 3 segundos afuera.
- Creativo y espectador no se ven afectados.
- El daño tiene su propio mensaje de muerte ("murió por las esporas").

La tos es un sonido `vectorga:tos`. Arranca con un sonido de vanilla como provisorio; el grupo puede
grabar el suyo y reemplazarlo, como las voces de los saqueadores.

### 5. Máscaras y filtros

- Sirve como máscara cualquier casco de la etiqueta `vectorga:mascaras`. Arranca con (todos
  opcionales, se verifica el id real en el jar):
  - Survival Instinct: máscara de gas, máscara hazmat, máscara de bombero.
  - LR Armor: casco de protección química, casco químico blindado.
- Filtro: `vectorga:filtro`, se apila de a 16.
- El filtro vive **en la máscara** (dato en el objeto): segundos que le quedan. Arranca vacía.
- Al estar en esporas con una máscara sin filtro, se carga uno solo del inventario (sonido de
  equipar). Si no hay, cuenta como sin máscara.
- Un filtro dura **5 minutos** y solo se gasta dentro de las esporas.
- El tooltip de la máscara muestra el filtro que le queda.
- HUD de máscara, solo dentro de las esporas, debajo del de encargos:
  `Filtro 3:42 · 2 de repuesto`. Con menos de 30 segundos se pone rojo.

### 6. Mutantes

- Cada 5 segundos, por cada jugador dentro de una zona: si hay menos de **6** infectados
  (etiqueta `vectorga:infectados`) a 32 bloques dentro de esa zona, aparece uno.
- Dónde: dentro de la misma caja, a 12 bloques o más de cualquier jugador, en piso sólido con dos
  bloques de aire arriba y oscuro.
- Qué: lista con pesos en datos (`data/vectorga/esporas/criaturas.json`); si un mod no está, esa
  entrada se saltea. Arranca con:

| Infectado | Mod | Peso |
|---|---|---|
| Zombi con cordyceps | Gore Edition | 30 |
| Crawler | Mutants Zombies | 20 |
| Zombi con cordyceps sin brazos | Gore Edition | 10 |
| Spitter | Mutants Zombies | 12 |
| Blister Zombie | Mutants Zombies | 10 |
| Stunner | DeaceasedBeast | 8 |
| Zombie Brute | Mutants Zombies | 7 |
| Mutant Brute | Mutants Zombies | 3 |

- Desaparecen como cualquier monstruo cuando no hay nadie cerca.

### 7. Premio por entrar

- Tabla nueva `vectorga:chests/esporas`: lo de `ciudad_raro`, más 50 % de 1 a 2 filtros y 4 a 10
  cupones. La usan los barriles que Vectorga pone en sótanos infectados.
- Estaciones infectadas: 1 a 2 barriles de suministros con esa tabla.
- Filtros en el resto del juego:
  - Loot: `ciudad_comun` poco (3 %), `ciudad_raro` más (10 %), botiquín de baño nada.
  - Comerciante general: vende filtros a 4 cupones, 6 por reposición.
  - Receta: carbón (o carbón vegetal) + 2 papel + lana + pepita de hierro → 1 filtro.
- La tabla de armas de Zombie Siege también ignora `vectorga:chests/esporas`.

### 8. Encargos en esporas

- Al sortear Recuperar, 30 % de chance de que el paquete vaya a una zona de esporas conocida a
  150–600 bloques del puesto. Si no hay ninguna conocida, va a un edificio normal.
- Paga un 50 % más y se ve como "Recuperar paquete (esporas)" en la pantalla y en el HUD.

### 9. Configuración (`vectorga-common.toml`, sección `esporas`)

| Valor | Por defecto |
|---|---|
| activado | true |
| chanceSotano | 0.25 |
| chanceTunel (por región) | 0.30 |
| chanceEstacion | 0.40 |
| duracionFiltroSegundos | 300 |
| segundosAviso | 5 |
| danioInicial / danioMaximo (vida) | 2.0 / 6.0 |
| mutantes activados / tope | true / 6 |
| chanceRecuperarEnEsporas | 0.30 |

### 10. Comandos (administrador)

- `/vectorga esporas` — si estás en una zona y cuántas hay a 128 bloques.
- `/vectorga esporas crear <desde> <hasta>` — marca una caja a mano (para lugares armados a mano o
  para probar).
- `/vectorga esporas borrar` — borra las zonas del chunk donde estás.

## Rendimiento

- Una búsqueda por jugador por segundo en un mapa por chunk.
- Mutantes: una búsqueda de entidades por jugador cada 5 segundos, solo dentro de zonas.
- Partículas solo en el cliente.

## Pruebas

Lógica pura (JUnit, local):
- Sorteo de zonas: determinístico por semilla, regiones de túnel, edificio de varios chunks con la
  misma tirada.
- Cajas: contiene/no contiene en los bordes (el piso de la calle arriba del sótano no cuenta).
- Exposición: aviso, curva de daño, tope, vuelta a cero al salir.
- Filtro: se gasta solo en esporas, carga automática, sin filtros = sin máscara.
- Filas del HUD: texto y avance por tipo de encargo.

GameTests (CI):
- Jugador sin máscara en una zona: no recibe daño antes del aviso y sí después.
- Con máscara y filtro: no recibe daño y el filtro baja.
- Máscara sin filtro y un filtro en el inventario: se carga solo.
- Arriba del sótano infectado: sin daño.
- Creativo: sin daño.
- Mutantes: aparecen dentro de la caja y respetan el tope.
- Tabla `esporas` carga y da filtros o cupones.
- `/vectorga esporas crear` y `borrar`.
- Las filas del HUD que arma el server para Cazar y Conseguir.

Prueba del server en CI: el registro de zonas tiene que tener al menos una zona después de generar
el área de prueba con el perfil de Lost Cities (se loguea "N zonas de esporas").

## Lo que queda para quien lo construya

- La altura exacta de los túneles y estaciones a partir de `getRailLevel()`: hay que verificarla
  mirando el mundo generado (CI o copia del server).
- El id real de cada máscara de Survival Instinct y LR Armor en su registro.
- La textura de los dos bloques, la partícula y el ícono del filtro (originales, generados como los
  demás).
- El sonido provisorio de la tos.

## Decisiones de Claude (para revisar)

- Todos los porcentajes, duraciones, daños, precios y pesos de mutantes de este documento.
- Sótano infectado entero, no por nivel; edificios propios de Vectorga sin esporas.
- Túneles por regiones de 8×8 chunks para que salgan tramos seguidos.
- Filtro dentro de la máscara y carga automática desde el inventario.
- "Pantalla borrosa" como velo verdoso en los bordes, no un desenfoque real (el desenfoque necesita
  sombreadores y choca con Oculus).
- Tos con sonido de vanilla provisorio.
- Tecla J para esconder el HUD.
- Los pasillos subterráneos entre edificios de Lost Cities quedan afuera: su API no dice dónde están.
