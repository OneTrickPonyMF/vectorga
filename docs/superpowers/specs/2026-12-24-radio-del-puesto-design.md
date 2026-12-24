# Radio del puesto — diseño corto

**Para qué:** que un jugador nuevo sepa dónde comerciar sin tener que encontrar un puesto de casualidad.

**Decidido con el dueño del server:** al empezar el segundo día de juego del jugador (contado desde su primera
conexión), se le revela **una sola vez** el puesto de comercio más cercano: mensaje de radio en el chat y un punto en
el minimapa/mapa de FTB Chunks ("Puesto FEDRA" / "Puesto Luciérnagas").

**Enfoques:** (A, elegido) waypoint con el comando propio de FTB Chunks (`/ftbchunks waypoint add <nombre> <pos>
[color]`), ejecutado por el server en nombre del jugador: no hace falta compilar contra FTB Chunks. (B) mandar el
paquete interno de FTB Chunks por reflexión: más frágil. (C) mapa de papel con marca: no es lo que se pidió.

**Reglas:**
- Día = día de Vectorga (`OutpostSchedule.day`). Se guarda el día de la primera conexión por jugador
  (datos `vectorga_radio`) y si ya se le reveló.
- Puesto elegido: el existente más cercano a menos de 1,5 × la distancia entre puestos; si no hay, se prueban las
  celdas de la grilla de puestos alrededor del jugador, de la más cercana a la más lejana (3×3), generando el puesto
  en el chunk candidato (mismas reglas que la generación con el mundo: ni en ciudad ni en agua). Si nada funciona,
  se reintenta al día siguiente.
- Mensaje: "Radio: FEDRA mantiene un puesto de comercio a 840 m al NE. Abre de 6 a 22." (Luciérnagas con su nombre).
- Sin FTB Chunks igual llega el mensaje.
- Comando de administrador: `/vectorga radio <jugador>` (lo revela ya, aunque ya se le haya revelado).

**Fuera de alcance:** revelar más puestos con el tiempo; marcar para todo el grupo.
