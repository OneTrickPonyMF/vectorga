"""Pruebas del generador de edificios: corre tools/gen_edificios.py en una carpeta temporal y revisa lo generado.

Uso: python3 tools/test_gen_edificios.py
"""
import json
import os
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
TMP = tempfile.mkdtemp()
subprocess.run([sys.executable, os.path.join(HERE, "gen_edificios.py"), TMP], check=True, stdout=subprocess.DEVNULL)
BASE = os.path.join(TMP, "src/main/resources/data/vectorga/lostcities")
FAILS = []


def load(kind, name):
    with open(os.path.join(BASE, kind, name + ".json")) as f:
        return json.load(f)


def parts():
    d = os.path.join(BASE, "parts")
    return {n[:-5]: load("parts", n[:-5]) for n in os.listdir(d)}


def building(name):
    return load("buildings", name)


def pal(p):
    return p["palette"]["palette"] if isinstance(p["palette"], dict) else p["palette"]


def parts_of(b):
    return [load("parts", x["part"].split(":")[1]) for x in b["parts"]]


def ground_part(b):
    return load("parts", next(x for x in b["parts"] if x.get("ground"))["part"].split(":")[1])


def has_entrance(p):
    """Hueco de 2 de ancho y 2 de alto en la pared norte (fila z=0) de la planta baja."""
    s = p["slices"]
    for x in range(1, 14):
        if all(s[y][0][x + dx] == " " for y in (1, 2) for dx in (0, 1)):
            return True
    return False


def floors(name):
    b = building(name)
    return b["minfloors"], b["maxfloors"]


def check(cond, msg):
    if not cond:
        FAILS.append(msg)


ALL = parts()
for name, p in ALL.items():
    check(p["xsize"] == 16 and p["zsize"] == 16, name + ": tamaño")
    check(len(p["slices"]) == 6 and all(len(s) == 16 and all(len(r) == 16 for r in s) for s in p["slices"]),
          name + ": capas de 16x16 y 6 de alto")
    # Lost Cities lee la paleta de una parte como {"palette": {"palette": [...]}} (visto en top1x1_5 del jar)
    check(isinstance(p["palette"], dict) and isinstance(p["palette"].get("palette"), list), name + ": formato de paleta")
    entries = pal(p)
    used = set("".join("".join(s) for s in p["slices"])) - {" "}
    chars = {e["char"] for e in entries}
    check(used <= chars, name + ": caracteres sin paleta " + str(sorted(used - chars)))
    check(all(e["block"].startswith("minecraft:") for e in entries), name + ": bloque que no es vanilla")

for name in ["almacen", "farmacia", "estacionamiento", "comisaria"]:
    b = building(name)
    check(any(x.get("ground") for x in b["parts"]), name + ": sin planta baja")
    check(any(x.get("top") for x in b["parts"]), name + ": sin techo")
    check(all(x["part"].startswith("vectorga:") for x in b["parts"]), name + ": parte sin namespace vectorga")
    check(any(e.get("loot") == "chestloot" for p in parts_of(b) for e in pal(p)), name + ": sin loot")
    check(has_entrance(ground_part(b)), name + ": sin entrada al norte")

check(floors("almacen") == (1, 2), "almacén: pisos")
check(floors("farmacia") == (1, 2), "farmacia: pisos")
check(floors("estacionamiento") == (3, 4), "estacionamiento: pisos")
check(floors("comisaria") == (2, 3), "comisaría: pisos")

if True:
    a = building("armeria")
    check(a["mincellars"] == a["maxcellars"] == 1 and a["minfloors"] == a["maxfloors"] == 1, "armería: planta y sótano")
    cellar = load("parts", next(x for x in a["parts"] if x.get("cellar"))["part"].split(":")[1])
    loot = {e["char"] for e in pal(cellar) if e.get("loot")}
    n = sum(row.count(c) for s in cellar["slices"] for row in s for c in loot)
    check(n >= 4, "armería: sótano con menos de 4 contenedores (" + str(n) + ")")
    g = ground_part(a)
    blocks = " ".join(e["block"] for e in pal(g))
    check("iron_door" in blocks and "lever" in blocks, "armería: falta puerta de hierro o palanca")
    check(has_entrance(g), "armería: sin entrada")
    for multi, fl in (("supermercado", (1, 2)), ("hospital", (4, 6))):
        m = load("multibuildings", multi)
        check(m["dimx"] == 2 and m["dimz"] == 2, multi + ": no es 2x2")
        for row in m["buildings"]:
            for bn in row:
                check(os.path.exists(os.path.join(BASE, "buildings", bn.split(":")[1] + ".json")), multi + ": falta " + bn)
        check(floors(multi + "00") == fl, multi + ": pisos")

# Las escaleras tienen que llegar hasta y=5 para que desde el último escalón se suba al piso de arriba.
for name in ["almacen", "farmacia", "comisaria", "estacionamiento"]:
    g = ground_part(building(name))
    st = {e["char"] for e in pal(g) if "stairs" in e["block"]}
    top = max((y for y in range(6) for row in g["slices"][y] for ch in row if ch in st), default=-1)
    check(top == 5, name + ": la escalera llega solo hasta y=" + str(top))

# citystyle_common: conserva todo lo original y suma los 7 propios con sus pesos.
sys.path.insert(0, HERE)
import gen_citystyle  # noqa: E402
gen_citystyle.ROOT = os.path.join(HERE, "..")
orig = gen_citystyle.original()
cs_path = os.path.join(HERE, "..", "src/main/resources", gen_citystyle.PATH)
check(os.path.exists(cs_path), "falta citystyle_common.json generado")
if os.path.exists(cs_path):
    gen = json.load(open(cs_path))
    for k, v in orig.items():
        if k != "selectors":
            check(gen.get(k) == v, "citystyle: cambió " + k)
    for k, v in orig["selectors"].items():
        for e in v:
            check(e in gen["selectors"][k], "citystyle: se perdió " + str(e))
    want = {"vectorga:almacen": 0.3, "vectorga:farmacia": 0.3, "vectorga:estacionamiento": 0.15,
            "vectorga:comisaria": 0.08, "vectorga:armeria": 0.04}
    got = {e["value"]: e["factor"] for e in gen["selectors"]["buildings"] if e["value"].startswith("vectorga:")}
    check(got == want, "citystyle: edificios " + str(got))
    gotm = {e["value"]: e["factor"] for e in gen["selectors"]["multibuildings"] if e["value"].startswith("vectorga:")}
    check(gotm == {"vectorga:supermercado": 0.08, "vectorga:hospital": 0.06}, "citystyle: multiedificios " + str(gotm))

if FAILS:
    print("FALLAN %d:" % len(FAILS))
    for f in FAILS:
        print(" -", f)
    sys.exit(1)
print("OK (%d partes)" % len(ALL))
