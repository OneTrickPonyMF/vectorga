# Fabricación con chatarra — diseño

## Para qué
Que el loot que hoy sobra sirva: se junta o se desarma en materiales (chatarra, piezas de arma, tela, alcohol,
cinta) y con eso se fabrica munición, armas, molotovs, vendas, dagas y filtros. Las armas buenas cuestan piezas, que
son raras y se buscan en comisarías, armerías y zonas de esporas. El dueño del server delegó el diseño ("con tus
ideas y vamos puliéndolos") y aprobó el enfoque A para probar cómo se siente.

## Objetivos, no objetivos, anti-objetivos
- Objetivo: un ciclo juntar → desarmar → fabricar que use lo que ya existe en el pack.
- No objetivo (por ahora): banco de trabajo propio con mejoras por niveles (enfoque B).
- Anti-objetivo: que con hierro solo se fabrique cualquier arma; que la chatarra sobre tanto que nada cueste.

## Enfoques
| | |
|---|---|
| **A (elegido)** | Materiales propios + datos sobre mods existentes: mesa de desarme de Item Scrapper (recetas con `lootTable`), recetas de TACZ/LR Tactical/First Aid reemplazadas por Vectorga. Rápido, sin pantallas nuevas. |
| B | Banco de trabajo propio estilo TLOU con mejoras por niveles: más fiel, mucho más trabajo. Después, si A queda corto. |

## Materiales (ítems de Vectorga, texturas originales)
`chatarra` (64), `piezas_arma` (16), `tela` (64), `alcohol` (16), `cinta` (32).

## De dónde salen
Loot (los cofres comunes siguen dando de 3 a 6 objetos: entradas dentro del pool principal):
- ciudad_comun: chatarra 1–3, tela 1–2, cinta 1. ciudad_raro: piezas 20 %.
- cocina: alcohol. botiquín: alcohol y tela. oficina: chatarra.
- comisaría 40 % piezas, armería 60 % (1–2), estacionamiento 30 % piezas + chatarra 2–5, esporas 30 % piezas.

Mesa de desarme (Item Scrapper, 3 golpes, devuelve una tabla de loot de Vectorga):
- Herramientas, espadas y armaduras de hierro/cota, baldes, calderos, rieles, barras, vagonetas → chatarra 2–4.
- Electrodomésticos de Refurbished Furniture (heladeras, freezers, microondas, cocinas, tostadoras, campanas,
  computadora, televisor, ventilador, sartén) → chatarra 2–5 y 25 % una pieza.
- Armadura de cuero → tela 2–3. Lana → tela 2.

## Para qué sirven (recetas reemplazadas, mismos ids)
- **Munición TACZ** (todos los paquetes de armas): lingotes/pepitas/bloques de metal → chatarra (mitad, redondeado
  para arriba, mínimo 1; bloque = 9). La pólvora queda.
- **Armas TACZ**: metal → chatarra igual que arriba; diamantes, esmeraldas y otros raros → 1 pieza cada uno; además
  piezas = entre 2 y 6 según el total de material original (total/8 redondeado).
- **Accesorios TACZ**: metal → chatarra.
- **Molotov** (LR Tactical): alcohol + tela + botella → 2. **Daga**: 3 chatarra + cinta + palo.
- **Vendas** (First Aid): 2 tela + alcohol → 2. **Filtro**: chatarra + 2 tela + carbón.

## Comercio y encargos
- General: vende cinta (2 cupones) y alcohol (3); compra chatarra (16 → 1 cupón, tope 8).
- Armero: compra piezas (1 → 2 cupones, tope 6); vende piezas (6 cupones, stock 3).
- Encargos Conseguir: piezas ×2, tela ×6, chatarra ×16.

## Restricciones
- Las recetas de los paquetes de armas de TACZ se cargan como paquete de datos en posición BOTTOM, así que los datos
  de un mod deberían ganarles con el mismo id. Se verifica con una prueba sobre `tacz:ammo/45acp` antes de generar el
  resto. Si no ganan, munición y armas quedan como están y el resto sigue.
- Vectorga se carga después de LR Tactical, First Aid e Item Scrapper (orden en mods.toml, opcional).
- Las recetas de los paquetes que no están en las pruebas (daffas, Elite X, LR Add) se generan desde los archivos del
  server con un script.

## Decisiones de Claude
Todos los números; mitad de metal → chatarra; piezas por total de material; reemplazar en vez de agregar recetas.
