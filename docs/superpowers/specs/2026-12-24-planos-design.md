# Planos de armas en el armero — diseño corto

**Para qué:** que las armas se desbloqueen explorando o comprando. El pack ya trae TaCZ Blueprints: las armas no se
fabrican en la mesa de armero hasta usar su plano (desbloqueo permanente, **individual**: decidido por el dueño, así
el grupo se complementa); los planos ya salen en cofres (5 %).

**Decidido:** desbloqueo individual (no se toca el mod). El armero vende una selección que **rota** (propuesta de
Claude, no objetada).

**Reglas (propuesta de Claude):**
- El armero de cada puesto ofrece 3 planos al azar, distintos, que cambian en cada reposición (3 días); la selección
  depende del puesto y del período (semilla del mundo).
- Pesos y precios por tipo de arma (de TACZ): pistola 100/8 cupones, subfusil 80/12, escopeta 60/12, rifle 50/18,
  francotirador 30/24, ametralladora 20/30, lanzacohetes 15/35, otro 20/15. En datos:
  `data/vectorga/planos/armero.json`.
- Plano = ítem `taczblueprints:blueprint_<tipo>` con NBT `{GunId:"<ns>:gun/<arma>"}` (formato del mod). Stock 1 cada uno.
- Sin TaCZ Blueprints instalado no se ofrece nada.
- Explorando: armería 30 % y comisaría 15 % (config del mod: `lootTableOverrides`).
- Encargos: el premio extra puede ser un plano (pistola o subfusil, al azar).

**Enfoques:** (A, elegido) ofertas dinámicas que se suman a las fijas del armero; (B) todos los planos fijos en el
JSON: más de 150 líneas y nada que explorar.
