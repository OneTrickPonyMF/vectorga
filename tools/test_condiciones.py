"""Pruebas de chestloot.json: cada edificio propio tiene su entrada inbuilding con factor 1000 y una tabla que existe.

Uso: python3 tools/test_condiciones.py
"""
import json
import os
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
RES = os.path.join(ROOT, "src/main/resources/data")
cond = json.load(open(os.path.join(RES, "lostcities/lostcities/conditions/chestloot.json")))["values"]
EXPECT = {
    "almacen": ["vectorga:almacen"], "farmacia": ["vectorga:farmacia"],
    "estacionamiento": ["vectorga:estacionamiento"], "comisaria": ["vectorga:comisaria"],
    "armeria": ["vectorga:armeria"],
    "supermercado": ["vectorga:supermercado%d%d" % (x, z) for x in (0, 1) for z in (0, 1)],
    "hospital": ["vectorga:hospital%d%d" % (x, z) for x in (0, 1) for z in (0, 1)],
}
fails = []
for kind, names in EXPECT.items():
    table = "vectorga:chests/" + kind
    entries = [c for c in cond if c.get("value") == table]
    if not entries:
        fails.append(kind + ": sin entrada en chestloot")
        continue
    e = entries[0]
    got = e.get("inbuilding")
    got = [got] if isinstance(got, str) else got
    if sorted(got or []) != sorted(names):
        fails.append(kind + ": inbuilding " + str(got))
    if e.get("factor") != 1000:
        fails.append(kind + ": factor " + str(e.get("factor")))
    if not os.path.exists(os.path.join(RES, "vectorga/loot_tables/chests", kind + ".json")):
        fails.append(kind + ": falta la tabla")
if fails:
    print("FALLAN:", *fails, sep="\n - ")
    sys.exit(1)
print("OK (%d edificios)" % len(EXPECT))
