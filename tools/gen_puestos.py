"""Genera las 2 plantillas de puesto de comercio (.nbt) y su vista de arriba (para revisar).

Uso: python3 tools/gen_puestos.py <raíz del proyecto> [carpeta para la vista]
Cada plantilla es de 33x12x33: piso en y=0 (se apoya en el terreno) y aire arriba para despejar árboles.
Marcadores (bloques de estructura en modo DATA, Vectorga los cambia por aire al colocar):
  comerciante:general / comerciante:medico / comerciante:armero  -> dónde va cada comerciante
  salida -> en qué dirección está el portón (la salida real queda afuera de la zona segura, en esa dirección)
Diseños originales: FEDRA (rejas, sacos de arena, contenedores) y Luciérnagas (edificio fortificado).
"""
import gzip
import os
import random
import struct
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
OUT = os.path.join(ROOT, "src/main/resources/data/vectorga/structures/puesto")
W, H, D = 33, 12, 33
C = 16  # centro

TAG_END, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 0, 3, 8, 9, 10


def w_str(s):
    b = s.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def payload(tag, v):
    if tag == TAG_INT:
        return struct.pack(">i", v)
    if tag == TAG_STRING:
        return w_str(v)
    if tag == TAG_LIST:
        elem_tag, items = v
        out = struct.pack(">b", elem_tag if items else TAG_END) + struct.pack(">i", len(items))
        for it in items:
            out += payload(elem_tag, it)
        return out
    if tag == TAG_COMPOUND:
        out = b""
        for name, (t, val) in v.items():
            out += struct.pack(">b", t) + w_str(name) + payload(t, val)
        return out + b"\x00"
    raise ValueError(tag)


def ints(*xs):
    return (TAG_LIST, (TAG_INT, list(xs)))


def parse(state):
    if "[" not in state:
        return state, {}
    name, rest = state[:-1].split("[", 1)
    props = dict(kv.split("=") for kv in rest.split(","))
    return name, props



BARS = "minecraft:iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]"
BARS_NS = "minecraft:iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]"
FENCE = "minecraft:spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]"
LANTERN = "minecraft:lantern[hanging=false,waterlogged=false]"


class Outpost:
    def __init__(self, name):
        self.name = name
        self.grid = {}
        self.nbt = {}
        self.markers = []
        for x in range(W):
            for z in range(D):
                for y in range(1, H):
                    self.grid[(x, y, z)] = "minecraft:air"

    def set(self, x, y, z, state, nbt=None):
        if 0 <= x < W and 0 <= y < H and 0 <= z < D:
            self.grid[(x, y, z)] = state
            if nbt:
                self.nbt[(x, y, z)] = nbt
            else:
                self.nbt.pop((x, y, z), None)

    def fill(self, x0, y0, z0, x1, y1, z1, state):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, state)

    def marker(self, x, y, z, meta):
        self.set(x, y, z, "minecraft:structure_block[mode=data]",
                 {"id": (TAG_STRING, "minecraft:structure_block"), "mode": (TAG_STRING, "DATA"),
                  "metadata": (TAG_STRING, meta)})
        self.markers.append(meta)

    def save(self):
        palette, index, blocks = [], {}, []
        for pos in sorted(self.grid):
            st = self.grid[pos]
            if st not in index:
                index[st] = len(palette)
                name, props = parse(st)
                entry = {"Name": (TAG_STRING, name)}
                if props:
                    entry["Properties"] = (TAG_COMPOUND, {k: (TAG_STRING, v) for k, v in props.items()})
                palette.append(entry)
            b = {"pos": ints(*pos), "state": (TAG_INT, index[st])}
            if pos in self.nbt:
                b["nbt"] = (TAG_COMPOUND, self.nbt[pos])
            blocks.append(b)
        root = {
            "DataVersion": (TAG_INT, 3465),
            "size": ints(W, H, D),
            "palette": (TAG_LIST, (TAG_COMPOUND, palette)),
            "blocks": (TAG_LIST, (TAG_COMPOUND, blocks)),
            "entities": (TAG_LIST, (TAG_COMPOUND, [])),
        }
        data = struct.pack(">b", TAG_COMPOUND) + w_str("") + payload(TAG_COMPOUND, root)
        os.makedirs(OUT, exist_ok=True)
        with open(os.path.join(OUT, self.name + ".nbt"), "wb") as f:
            f.write(gzip.compress(data))
        print(f"{self.name}: {len(blocks)} bloques, marcadores {sorted(self.markers)}")


def container(o, x0, z0, x1, z1, color, open_side):
    """Contenedor de carga de concreto, hueco, con un lado abierto hacia el centro."""
    o.fill(x0, 1, z0, x1, 3, z1, f"minecraft:{color}_concrete")
    o.fill(x0 + 1, 1, z0 + 1, x1 - 1, 2, z1 - 1, "minecraft:air")
    if open_side == "south":
        o.fill(x0 + 1, 1, z1, x1 - 1, 2, z1, "minecraft:air")
    elif open_side == "east":
        o.fill(x1, 1, z0 + 1, x1, 2, z1 - 1, "minecraft:air")
    elif open_side == "west":
        o.fill(x0, 1, z0 + 1, x0, 2, z1 - 1, "minecraft:air")


rnd = random.Random(7)
outposts = []

# ---------- FEDRA: rejas, sacos de arena, contenedores (grande: general, médico, armero) ----------
f = Outpost("fedra")
for x in range(W):
    for z in range(D):
        f.set(x, 0, z, rnd.choice(["minecraft:gravel", "minecraft:coarse_dirt", "minecraft:gravel"]))
f.fill(C - 2, 0, C - 6, C + 2, 0, 30, "minecraft:stone_bricks")      # camino al portón
f.fill(6, 0, C - 2, 26, 0, C + 2, "minecraft:stone_bricks")
# muro perimetral: postes de ladrillo de piedra cada 4 y rejas en el medio (anillo en 2 y 30)
for i in range(2, 31):
    for (x, z, bars) in ((i, 2, BARS), (i, 30, BARS), (2, i, BARS_NS), (30, i, BARS_NS)):
        post = (i - 2) % 4 == 0
        f.fill(x, 1, z, x, 3, z, "minecraft:stone_bricks" if post else bars)
        if post:
            f.set(x, 4, z, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]")
f.fill(C - 2, 1, 30, C + 2, 3, 30, "minecraft:air")                 # portón al sur
f.set(C - 3, 4, 30, LANTERN)
f.set(C + 3, 4, 30, LANTERN)
# sacos de arena en zigzag a la entrada
f.fill(C - 4, 1, 27, C, 1, 27, "minecraft:packed_mud")
f.fill(C - 4, 2, 27, C - 1, 2, 27, "minecraft:mud_brick_slab[type=bottom,waterlogged=false]")
f.fill(C, 1, 24, C + 4, 1, 24, "minecraft:packed_mud")
f.fill(C + 1, 2, 24, C + 4, 2, 24, "minecraft:mud_brick_slab[type=bottom,waterlogged=false]")
# contenedores: verde (médico) al oeste, rojo (armero) al este, azul de depósito al noroeste
container(f, 4, 10, 10, 14, "green", "east")
container(f, 22, 10, 28, 14, "red", "west")
container(f, 4, 19, 10, 23, "blue", "east")
f.marker(8, 1, 12, "comerciante:medico")
f.set(9, 1, 11, "minecraft:barrel[facing=up,open=false]")
f.set(9, 1, 13, "minecraft:white_wool")
f.marker(24, 1, 12, "comerciante:armero")
f.set(23, 1, 11, "minecraft:barrel[facing=up,open=false]")
f.set(23, 1, 13, "minecraft:iron_block")
f.set(6, 1, 21, "minecraft:barrel[facing=up,open=false]")
f.set(7, 1, 21, "minecraft:barrel[facing=up,open=false]")
# carpa del comerciante general al norte, con mostrador
for (x, z) in ((C - 4, 4), (C + 4, 4), (C - 4, 9), (C + 4, 9)):
    f.fill(x, 1, z, x, 3, z, FENCE)
f.fill(C - 4, 4, 4, C + 4, 4, 9, "minecraft:white_wool")
# mostrador de un bloque de alto (a la cintura) y el comerciante justo detrás
f.fill(C - 3, 1, 8, C + 3, 1, 8, "minecraft:spruce_planks")
f.set(C - 3, 2, 8, LANTERN)
f.marker(C, 1, 7, "comerciante:general")
f.set(C - 3, 1, 5, "minecraft:barrel[facing=up,open=false]")
f.set(C + 3, 1, 5, "minecraft:barrel[facing=up,open=false]")
f.set(C - 3, 2, 5, LANTERN)
# luces en postes
for (x, z) in ((6, 6), (26, 6), (6, 26), (26, 26)):
    f.fill(x, 1, z, x, 3, z, FENCE)
    f.set(x, 4, z, LANTERN)
f.marker(C, 1, 31, "salida")
f.save()
outposts.append(f)

# ---------- Luciérnagas: edificio de ladrillo fortificado (chico: comerciante general) ----------
l = Outpost("luciernagas")
for x in range(W):
    for z in range(D):
        l.set(x, 0, z, rnd.choice(["minecraft:grass_block[snowy=false]", "minecraft:coarse_dirt",
                                   "minecraft:grass_block[snowy=false]", "minecraft:dirt_path"]))
x0, z0, x1, z1 = 9, 7, 23, 21
l.fill(x0, 0, z0, x1, 0, z1, "minecraft:spruce_planks")
for x in range(x0, x1 + 1):
    for z in range(z0, z1 + 1):
        if x in (x0, x1) or z in (z0, z1):
            for y in range(1, 6):
                l.set(x, y, z, rnd.choice(["minecraft:bricks", "minecraft:bricks", "minecraft:mossy_cobblestone"]))
l.fill(x0, 6, z0, x1, 6, z1, "minecraft:spruce_slab[type=bottom,waterlogged=false]")
# ventanas tapiadas con tablas
for (x, z) in ((12, z0), (20, z0), (x0, 11), (x0, 17), (x1, 11), (x1, 17), (12, z1), (20, z1)):
    l.fill(x, 2, z, x, 3, z, "minecraft:stripped_spruce_wood[axis=y]")
l.fill(C, 1, z1, C, 2, z1, "minecraft:air")                       # puerta al sur
l.fill(C - 1, 1, z1 + 1, C - 1, 2, z1 + 1, FENCE)
l.fill(C + 1, 1, z1 + 1, C + 1, 2, z1 + 1, FENCE)
# mostrador adentro y el comerciante detrás
# mostrador de un bloque de alto (a la cintura) y el comerciante justo detrás
l.fill(C - 4, 1, 12, C + 4, 1, 12, "minecraft:stripped_spruce_log[axis=x]")
l.set(C - 4, 1, 12, "minecraft:barrel[facing=up,open=false]")
l.set(C + 4, 1, 12, "minecraft:barrel[facing=up,open=false]")
l.set(C + 3, 2, 12, LANTERN)
l.marker(C, 1, 11, "comerciante:general")
l.set(C - 5, 1, 9, "minecraft:barrel[facing=up,open=false]")
l.set(C + 5, 1, 9, "minecraft:barrel[facing=up,open=false]")
l.set(C, 5, 14, "minecraft:lantern[hanging=true,waterlogged=false]")
l.set(C - 5, 1, 18, "minecraft:red_bed[facing=north,occupied=false,part=foot]")
l.set(C - 5, 1, 17, "minecraft:red_bed[facing=north,occupied=false,part=head]")
l.set(C + 5, 1, 18, "minecraft:crafting_table")
# patio: barricada de troncos y cercas con huecos, a ~13 bloques del centro
for i in range(3, 30):
    for (x, z) in ((i, 3), (i, 29), (3, i), (29, i)):
        if abs(x - C) <= 2 and z == 29:
            continue  # entrada
        if (i * 7) % 11 == 0:
            continue  # huecos
        l.set(x, 1, z, "minecraft:spruce_log[axis=y]" if i % 3 == 0 else FENCE)
for (x, z) in ((C - 3, 29), (C + 3, 29)):
    l.fill(x, 1, z, x, 2, z, "minecraft:spruce_log[axis=y]")
    l.set(x, 3, z, LANTERN)
l.set(6, 1, 25, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
l.marker(C, 1, 31, "salida")
l.save()
outposts.append(l)

if PREVIEW:
    from PIL import Image
    def color(st):
        n = st.split("[")[0].split(":")[1]
        table = [("air", None), ("structure_block", (255, 0, 255)), ("concrete", None), ("barrel", (160, 110, 50)),
                 ("wool", (230, 230, 230)), ("iron_bars", (200, 200, 210)), ("stone_brick", (140, 140, 140)),
                 ("brick", (150, 70, 50)), ("mossy", (90, 120, 80)), ("mud", (120, 95, 70)), ("gravel", (125, 120, 115)),
                 ("dirt", (120, 90, 60)), ("grass", (80, 140, 60)), ("spruce", (110, 80, 50)), ("lantern", (255, 200, 80)),
                 ("iron_block", (220, 220, 230)), ("campfire", (255, 140, 0)), ("bed", (200, 40, 40)),
                 ("crafting", (160, 120, 70))]
        if "concrete" in n:
            return {"green": (60, 110, 40), "red": (140, 40, 40), "blue": (50, 60, 140)}[n.split("_")[0]]
        for k, v in table:
            if k in n:
                return v
        return (200, 0, 0)
    imgs = []
    for o in outposts:
        img = Image.new("RGB", (W, D))
        for x in range(W):
            for z in range(D):
                top = None
                for y in range(H - 1, -1, -1):
                    col = color(o.grid.get((x, y, z), "minecraft:air"))
                    if col:
                        top = col
                        break
                img.putpixel((x, z), top or (0, 0, 0))
        imgs.append(img.resize((W * 12, D * 12), Image.NEAREST))
    sheet = Image.new("RGB", (W * 12 * 2 + 20, D * 12), (30, 30, 30))
    for i, im in enumerate(imgs):
        sheet.paste(im, (i * (W * 12 + 20), 0))
    sheet.save(os.path.join(PREVIEW, "puestos_arriba.png"))
    print("vista:", os.path.join(PREVIEW, "puestos_arriba.png"))
