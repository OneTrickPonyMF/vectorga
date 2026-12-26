# Eventos del server (diseño corto)

**Para qué:** que pasen cosas que obliguen al grupo a juntarse y moverse a un mismo lugar.
**Aprobado por el usuario (26/12):** las tres partes de abajo, con consecuencia si no defienden el puesto.

## Qué ya había en el modpack
- dyairdrop: un avión tira una caja cerca de un jugador cada tanto; al minuto llegan enemigos (pillagers/zombis/husks)
  y a los 5 minutos se la "roban". Su botín es de Minecraft común (diamante, netherite, tótems): no pega con el pack.
- Undead Nights: noche de horda cada 5 días contra los jugadores, donde estén. Queda como está.

## 1. Suministros (configuración, sin código nuevo)
- dyairdrop `enemylist` = saqueadores e infectados del pack.
- Vectorga trae tablas propias que reemplazan las de dyairdrop (`zombiekit:chests/*airdropN`, las que usa el mod):
  grande = mezcla; armas = piezas, pólvora, munición; médica = vendas, alcohol, tela, filtros; chica = comida, filtros.
  Más nivel, más cantidad. Planos de arma en las de armas y grandes vía `lootTableOverrides` de TaCZ Blueprints.

## 2. Puesto bajo ataque (Vectorga, nuevo)
- Una vez por día de juego, a las 15 h, si pasaron `cadaDias` (4) desde el último y hay ≥ `minJugadores` (2)
  conectados: se elige el puesto ya generado más cercano a un jugador al azar (a ≤ 1500 bloques).
- Aviso por chat a todos + punto en el mapa (FTB Chunks) + barra de jefe a los que están a ≤ 160 bloques
  ("Puesto bajo ataque — ola 1/3") con el tiempo que queda.
- 3 olas; cada una aparece a 28–40 bloques del centro cuando la anterior murió (o a los 60 s). Tamaño:
  4 + 3 × jugadores conectados, × 1 / 1,3 / 1,6, tope 30. Criaturas de `data/vectorga/asedio/criaturas.json`
  (mismo formato que esporas, con "desdeDia"). Caminan hacia el centro si no tienen a quién atacar.
- Durante el ataque la zona segura de ese puesto no empuja infectados y los comerciantes no atienden.
- Gana: las 3 olas muertas antes de 8 minutos → cada jugador que estuvo cerca cobra `recompensa` (6) cupones y el
  puesto repone su stock. Pierde: se acaba el tiempo → el puesto queda cerrado hasta el día siguiente.
- `/vectorga asedio empezar|terminar` para probar.

## Enfoques considerados
- A (elegido): suministros por configuración del mod que ya está + asedio propio en Vectorga.
- B: hacer también los suministros en Vectorga. Duplica algo que ya funciona; descartado.
- C: solo configurar Undead Nights para que ataque puestos. No sabe de puestos; descartado.

## Decisiones de Claude
Hora 15, cada 4 días, 8 minutos, 3 olas, 6 cupones, tamaños y distancias: todo en `vectorga-common.toml`.
Las olas se cuentan por marca en las criaturas ("vectorga_asedio"); InControl no las bloquea (igual que esporas).
