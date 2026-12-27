# Notas, papelitos y casetes — diseño

## Para qué
Lore escondido en la ciudad. Las notas cuentan la vida común antes y durante el brote; los papelitos traen frases del grupo Vectorga; los casetes, audios memes del grupo. Premio para quien explora y para quien conoce al grupo.

## Qué ve el jugador
- **Nota** (`vectorga:nota`): sale en cofres de la ciudad según el lugar (cocina, farmacia, comisaría…). Click derecho abre una pantalla de papel con título, texto en páginas, "historia · parte X de N" y "Notas encontradas: X de Y" (por jugador).
- **Papelito** (`vectorga:papelito`): frase del grupo, papel amarillo rayado, sale en cualquier cofre de la ciudad, más raro. Contador propio.
- **Casete** (`vectorga:casete`): raro. Click derecho reproduce su audio pegado al jugador (≈24 bloques, lo oyen los de cerca); el ítem queda en espera mientras suena. Mensaje "♪ nombre".

## Reglas
- Contenido en datos: `data/vectorga/notas/<historia>.json`, `data/vectorga/notas/frases.json`, `data/vectorga/casetes/casetes.json` + `assets/vectorga/sounds/casetes/*.ogg` y su entrada en `sounds.json`. Agregar contenido = editar esos archivos (el audio requiere jar nuevo).
- Reparto por un global loot modifier sobre `vectorga:chests/*`; el lugar es el nombre de la tabla. `"cualquiera"` vale para todas. Se prefiere lo que ese jugador todavía no leyó/escuchó.
- Config `[notas]`: probNota 0.30, probPapelito 0.08, probCasete 0.03.
- Lo leído se guarda en los datos persistentes del jugador (sobrevive a la muerte).
- Comandos de prueba: `/vectorga nota <id>`, `/vectorga casete <id>` (permiso 2).
- La guía suma una entrada "Notas y casetes".

## Enfoques considerados
A. Libros vanilla / discos de música: cero código, pero sin lugar, sin contador y un disco por audio. B. Ítems propios con contenido en datos (elegido por el usuario): más trabajo inicial, agregar contenido es escribir texto o soltar audios.

## Fuera de alcance
Página dinámica en la guía (Patchouli no muestra datos por jugador); por eso el contador va en la pantalla de la nota.
