"""Arma citystyle_common.json de Lost Cities con los edificios propios de Vectorga agregados.

Uso: python3 tools/gen_citystyle.py <raíz del proyecto>
Lee el original desde libs/lostcities-*.jar (no inventa nada) y solo suma entradas a las listas de edificios.
"""
import glob
import json
import os
import sys
import zipfile

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
PATH = "data/lostcities/lostcities/citystyles/citystyle_common.json"
OUT = os.path.join(ROOT, "src/main/resources", PATH)
BUILDINGS = [("vectorga:almacen", 0.3), ("vectorga:farmacia", 0.3), ("vectorga:estacionamiento", 0.15),
             ("vectorga:comisaria", 0.08), ("vectorga:armeria", 0.04)]
MULTI = [("vectorga:supermercado", 0.08), ("vectorga:hospital", 0.06)]


def original():
    jar = sorted(glob.glob(os.path.join(ROOT, "libs", "lostcities-*.jar")))[-1]
    with zipfile.ZipFile(jar) as z:
        return json.loads(z.read(PATH))


def build():
    d = original()
    sel = d["selectors"]
    for value, factor in BUILDINGS:
        sel["buildings"].append({"factor": factor, "value": value})
    for value, factor in MULTI:
        sel["multibuildings"].append({"factor": factor, "value": value})
    return d


if __name__ == "__main__":
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w") as f:
        json.dump(build(), f, indent=1)
    print("citystyle_common con", len(BUILDINGS), "edificios y", len(MULTI), "multiedificios propios")
