"""Genera los edificios propios de Vectorga como datos de Lost Cities (partes, edificios y multiedificios).

Uso: python3 tools/gen_edificios.py <raíz del proyecto> [carpeta para la vista de arriba]

Cada parte es un piso de 16x16 y 6 de alto (piso en y=0, paredes de y=1 a y=5; el techo de un piso es el piso del
de arriba, y el último lo tapa la parte "techo"). La fila z=0 es el lado norte, donde va la entrada.
Solo bloques vanilla: los muebles y objetos de otros mods los pone Vectorga después (ver city/OwnBuildings).
Los cofres y barriles con "loot": "chestloot" usan la tabla del edificio (conditions/chestloot.json, inbuilding).
"""
import json
import os
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
OUT = os.path.join(ROOT, "src/main/resources/data/vectorga/lostcities")
N, H = 16, 6
ALL_PARTS = []


class Part:
    def __init__(self, name):
        self.name = name
        self.g = [[[" "] * N for _ in range(N)] for _ in range(H)]  # g[y][z][x]
        self.pal = {}

    def p(self, ch, block, loot=False):
        e = {"char": ch, "block": block}
        if loot:
            e["loot"] = "chestloot"
        self.pal[ch] = e
        return ch

    def set(self, x, y, z, ch):
        if 0 <= x < N and 0 <= y < H and 0 <= z < N:
            self.g[y][z][x] = ch

    def fill(self, x0, y0, z0, x1, y1, z1, ch):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, ch)

    def get(self, x, y, z):
        return self.g[y][z][x]

    def save(self):
        data = {"xsize": N, "zsize": N, "palette": {"palette": list(self.pal.values())},
                "slices": [["".join(self.g[y][z]) for z in range(N)] for y in range(H)]}
        os.makedirs(os.path.join(OUT, "parts"), exist_ok=True)
        with open(os.path.join(OUT, "parts", self.name + ".json"), "w") as f:
            json.dump(data, f, indent=1)
        ALL_PARTS.append(self)
        return "vectorga:" + self.name


def shell(part, wall, floor, window=None, walls="nsew", entrance=None, entrance_w=2, height=5):
    """Piso, paredes en los lados pedidos (n=z0, s=z15, w=x0, e=x15), ventanas y entrada al norte."""
    part.fill(0, 0, 0, 15, 0, 15, floor)
    for y in range(1, height + 1):
        for i in range(N):
            if "n" in walls:
                part.set(i, y, 0, wall)
            if "s" in walls:
                part.set(i, y, 15, wall)
            if "w" in walls:
                part.set(0, y, i, wall)
            if "e" in walls:
                part.set(15, y, i, wall)
    if window:
        for i in range(3, 13, 4):
            for y in (2, 3):
                for side in walls:
                    x, z = {"n": (i, 0), "s": (i, 15), "w": (0, i), "e": (15, i)}[side]
                    part.set(x, y, z, window)
                    if side in "ns":
                        part.set(x + 1, y, z, window)
                    else:
                        part.set(x, y, z + 1, window)
    if entrance is not None:
        for y in (1, 2):
            for dx in range(entrance_w):
                part.set(entrance + dx, y, 0, " ")


def roof(name, top, edge, walls="nsew"):
    t = Part(name)
    t.p("r", top)
    t.p("e", edge)
    t.fill(0, 0, 0, 15, 0, 15, "r")
    for i in range(N):
        if "n" in walls:
            t.set(i, 1, 0, "e")
        if "s" in walls:
            t.set(i, 1, 15, "e")
        if "w" in walls:
            t.set(0, 1, i, "e")
        if "e" in walls:
            t.set(15, 1, i, "e")
    return t.save()


def building(name, floors, ground, upper=None, top=None, cellar=None, cellars=(0, 0)):
    parts = [{"part": g, "ground": True, "top": False, "cellar": False} for g in ground]
    for u in upper or []:
        parts.append({"part": u, "ground": False, "top": False, "cellar": False})
    for t in top or []:
        parts.append({"part": t, "top": True})
    for c in cellar or []:
        parts.append({"part": c, "cellar": True})
    data = {"filler": "#", "rubble": "}", "minfloors": floors[0], "maxfloors": floors[1],
            "mincellars": cellars[0], "maxcellars": cellars[1], "parts": parts}
    os.makedirs(os.path.join(OUT, "buildings"), exist_ok=True)
    with open(os.path.join(OUT, "buildings", name + ".json"), "w") as f:
        json.dump(data, f, indent=1)


def stairs_up(part, x, z, step, landing=None):
    """Escalera de 5 escalones hacia el norte en la columna x (de z a z-4); el último queda a y=5, a un paso del piso
    de arriba (que tiene el hueco y un escalón de llegada: ver stairs_arrival)."""
    for i in range(5):
        part.set(x, 1 + i, z - i, step)
        for y in range(2 + i, 6):
            part.set(x, y, z - i, " ")


def stairs_arrival(part, x, z, step):
    """En el piso de arriba: hueco sobre la escalera de abajo y un escalón en el piso donde se llega."""
    part.p("K", step)
    for i in range(5):
        part.set(x, 0, z - i, " ")
    part.set(x, 0, z - 5, "K")


# ---------------------------------------------------------------- almacén
a = Part("almacen_planta")
shell(a, a.p("w", "minecraft:bricks"), a.p("f", "minecraft:spruce_planks"), a.p("v", "minecraft:glass_pane"),
      entrance=7)
a.p("s", "minecraft:spruce_planks")
a.p("l", "minecraft:barrel[facing=up]", loot=True)
a.p("m", "minecraft:spruce_slab[type=top]")
a.p("b", "minecraft:stone_button[face=floor,facing=north]")
a.p("C", "minecraft:chest[facing=north]", loot=True)
a.p("d", "minecraft:spruce_door[facing=south,half=lower,hinge=left]")
a.p("D", "minecraft:spruce_door[facing=south,half=upper,hinge=left]")
a.p("k", "minecraft:spruce_stairs[facing=north]")
# góndolas: 3 filas de estantes de 2 de alto, con barriles de loot en las puntas
for x in (4, 7, 10):
    a.fill(x, 1, 4, x, 2, 8, "s")
    a.set(x, 1, 4, "l")
# mostrador con caja junto a la entrada
a.fill(11, 1, 2, 13, 1, 2, "m")
a.set(12, 2, 2, "b")
# depósito atrás: pared con puerta, 2 cofres
a.fill(1, 1, 11, 14, 5, 11, "w")
a.set(7, 1, 11, "d")
a.set(7, 2, 11, "D")
a.set(2, 1, 14, "C")
a.set(13, 1, 14, "C")
stairs_up(a, 13, 14, "k", None)
almacen_planta = a.save()

a2 = Part("almacen_piso")
shell(a2, a2.p("w", "minecraft:bricks"), a2.p("f", "minecraft:spruce_planks"), a2.p("v", "minecraft:glass_pane"))
a2.p("l", "minecraft:barrel[facing=up]", loot=True)
a2.p("o", "minecraft:barrel[facing=up]")
for (x, z) in ((2, 2), (3, 2), (2, 3), (12, 2), (13, 2), (2, 12), (3, 13)):
    a2.set(x, 1, z, "o")
a2.set(2, 2, 2, "l")
a2.set(13, 1, 3, "l")
stairs_arrival(a2, 13, 14, "minecraft:spruce_stairs[facing=north]")
almacen_piso = a2.save()
almacen_techo = roof("almacen_techo", "minecraft:smooth_stone_slab[type=bottom]", "minecraft:brick_wall")
building("almacen", (1, 2), [almacen_planta], [almacen_piso], [almacen_techo])

# ---------------------------------------------------------------- farmacia
f = Part("farmacia_planta")
shell(f, f.p("w", "minecraft:white_concrete"), f.p("f", "minecraft:smooth_quartz"), f.p("v", "minecraft:glass_pane"),
      entrance=7)
f.p("x", "minecraft:lime_concrete")
f.p("s", "minecraft:white_concrete")
f.p("l", "minecraft:barrel[facing=up]", loot=True)
f.p("m", "minecraft:quartz_slab[type=top]")
f.p("C", "minecraft:chest[facing=south]", loot=True)
f.p("d", "minecraft:birch_door[facing=south,half=lower,hinge=left]")
f.p("D", "minecraft:birch_door[facing=south,half=upper,hinge=left]")
f.p("k", "minecraft:quartz_stairs[facing=north]")
# cruz verde en la fachada, sobre la entrada (genérica)
for (x, y) in ((7, 4), (8, 4), (7, 5), (8, 5), (6, 4), (9, 4)):
    f.set(x, y, 0, "x")
f.set(7, 3, 0, "x")
f.set(8, 3, 0, "x")
# estantes contra las paredes laterales con barriles de loot
for z in range(3, 9):
    f.set(1, 1, z, "s" if z % 2 else "l")
    f.set(14, 1, z, "s" if z % 2 == 0 else "l")
# mostrador en L
f.fill(4, 1, 9, 11, 1, 9, "m")
# trastienda
f.fill(1, 1, 11, 14, 5, 11, "w")
f.set(4, 1, 11, "d")
f.set(4, 2, 11, "D")
f.set(2, 1, 14, "C")
f.set(9, 1, 14, "C")
stairs_up(f, 13, 14, "k", None)
farmacia_planta = f.save()

f2 = Part("farmacia_piso")
shell(f2, f2.p("w", "minecraft:white_concrete"), f2.p("f", "minecraft:spruce_planks"), f2.p("v", "minecraft:glass_pane"))
f2.p("l", "minecraft:barrel[facing=up]", loot=True)
f2.p("t", "minecraft:spruce_slab[type=top]")
f2.fill(1, 1, 7, 10, 5, 7, "w")
f2.set(5, 1, 7, " ")
f2.set(5, 2, 7, " ")
f2.fill(2, 1, 2, 4, 1, 2, "t")  # escritorio
f2.set(2, 1, 12, "l")
f2.set(9, 1, 2, "l")
stairs_arrival(f2, 13, 14, "minecraft:quartz_stairs[facing=north]")
farmacia_piso = f2.save()
farmacia_techo = roof("farmacia_techo", "minecraft:smooth_stone_slab[type=bottom]", "minecraft:quartz_slab[type=bottom]")
building("farmacia", (1, 2), [farmacia_planta], [farmacia_piso], [farmacia_techo])

# ---------------------------------------------------------------- estacionamiento
CAR_COLORS = ["red", "blue", "gray", "white", "black", "green"]


def car(part, x, z, color_ch, glass_ch, trunk_ch=None):
    """Auto abandonado de 2x3 (eje z), carrocería de concreto y vidrio arriba; baúl con loot al sur."""
    part.fill(x, 1, z, x + 1, 1, z + 2, color_ch)
    part.fill(x, 2, z + 1, x + 1, 2, z + 1, glass_ch)
    if trunk_ch:
        part.set(x, 1, z + 2, trunk_ch)


def parking(name, ground, seed):
    p = Part(name)
    shell(p, p.p("w", "minecraft:gray_concrete"), p.p("f", "minecraft:smooth_stone"), walls="nsew",
          entrance=6 if ground else None, entrance_w=4)
    # paredes bajas con aberturas (estacionamiento abierto): se vacían las filas y=3..4
    for y in (3, 4):
        for i in range(1, 15):
            for (x, z) in ((i, 0), (i, 15), (0, i), (15, i)):
                if p.get(x, y, z) == "w":
                    p.set(x, y, z, " ")
    p.p("c", "minecraft:stone_bricks")
    for x in (5, 10):
        for z in (5, 10):
            p.fill(x, 1, z, x, 5, z, "c")
    p.p("g", "minecraft:glass")
    p.p("T", "minecraft:chest[facing=south]", loot=True)
    p.p("y", "minecraft:yellow_concrete")
    for i in range(3):
        color = CAR_COLORS[(seed + i) % len(CAR_COLORS)]
        ch = p.p(str(i), "minecraft:%s_concrete" % color)
        car(p, 2 + i * 4, 9, ch, "g", "T" if (seed + i) % 2 == 0 else None)
    for x in (1, 6, 11):  # líneas amarillas
        p.set(x, 0, 12, "y")
    # rampa de escalones en el lado este, hacia el piso de arriba
    p.p("k", "minecraft:stone_stairs[facing=north]")
    for i in range(5):
        p.set(13, 1 + i, 14 - i, "k")
        p.set(14, 1 + i, 14 - i, "k")
        for y in range(2 + i, 6):
            p.set(13, y, 14 - i, " ")
            p.set(14, y, 14 - i, " ")
    if not ground:
        for i in range(5):  # hueco donde llega la rampa de abajo y escalón de llegada
            p.set(13, 0, 14 - i, " ")
            p.set(14, 0, 14 - i, " ")
        p.set(13, 0, 9, "k")
        p.set(14, 0, 9, "k")
    return p.save()


est_planta = parking("estacionamiento_planta", True, 0)
est_piso1 = parking("estacionamiento_piso_1", False, 2)
est_piso2 = parking("estacionamiento_piso_2", False, 4)
est_techo = roof("estacionamiento_techo", "minecraft:smooth_stone", "minecraft:stone_brick_wall")
building("estacionamiento", (3, 4), [est_planta], [est_piso1, est_piso2], [est_techo])

# ---------------------------------------------------------------- comisaría
c = Part("comisaria_planta")
shell(c, c.p("w", "minecraft:stone_bricks"), c.p("f", "minecraft:polished_andesite"), c.p("v", "minecraft:glass_pane"),
      entrance=7)
c.p("u", "minecraft:blue_concrete")
c.p("b", "minecraft:iron_bars")
c.p("m", "minecraft:spruce_slab[type=top]")
c.p("C", "minecraft:chest[facing=north]", loot=True)
c.p("i", "minecraft:iron_door[facing=north,half=lower,hinge=left]")
c.p("I", "minecraft:iron_door[facing=north,half=upper,hinge=left]")
c.p("n", "minecraft:stone_button[face=wall,facing=south]")
c.p("k", "minecraft:stone_brick_stairs[facing=north]")
c.p("e", "minecraft:white_bed[facing=south,part=head]")
c.p("E", "minecraft:white_bed[facing=south,part=foot]")
for i in range(N):  # franja azul en la fachada
    if c.get(i, 4, 0) == "w":
        c.set(i, 4, 0, "u")
# recepción
c.fill(5, 1, 4, 10, 1, 4, "m")
# 3 celdas al sur con rejas
c.fill(1, 1, 10, 14, 5, 10, "b")
for x in (5, 10):
    c.fill(x, 1, 11, x, 5, 14, "w")
for x0 in (1, 6, 11):
    c.set(x0 + 1, 1, 13, "E")
    c.set(x0 + 1, 1, 14, "e")
for x in (3, 8, 13):
    c.set(x, 1, 10, " ")
    c.set(x, 2, 10, " ")
# sala de armas al oeste con puerta de hierro y botón
c.fill(1, 1, 6, 4, 5, 6, "w")
c.fill(4, 1, 1, 4, 5, 6, "w")
c.set(4, 1, 3, "i")
c.set(4, 2, 3, "I")
c.set(5, 2, 2, "n")
c.set(1, 1, 1, "C")
c.set(1, 1, 5, "C")
stairs_up(c, 14, 8, "k", None)
comisaria_planta = c.save()

c2 = Part("comisaria_piso")
shell(c2, c2.p("w", "minecraft:stone_bricks"), c2.p("f", "minecraft:spruce_planks"), c2.p("v", "minecraft:glass_pane"))
c2.p("m", "minecraft:spruce_slab[type=top]")
c2.p("C", "minecraft:chest[facing=north]", loot=True)
c2.p("d", "minecraft:spruce_door[facing=south,half=lower,hinge=left]")
c2.p("D", "minecraft:spruce_door[facing=south,half=upper,hinge=left]")
# pasillo central este-oeste y oficinas a los lados
c2.fill(1, 1, 6, 13, 5, 6, "w")
c2.fill(1, 1, 10, 13, 5, 10, "w")
for x in (5, 9):
    c2.fill(x, 1, 1, x, 5, 5, "w")
    c2.fill(x, 1, 11, x, 5, 14, "w")
for x in (3, 7, 11):
    c2.set(x, 1, 6, "d")
    c2.set(x, 2, 6, "D")
    c2.set(x, 1, 10, "d")
    c2.set(x, 2, 10, "D")
for x0 in (1, 6, 10):
    c2.fill(x0 + 1, 1, 2, x0 + 2, 1, 2, "m")
    c2.set(x0 + 1, 1, 13, "C")
stairs_arrival(c2, 14, 8, "minecraft:stone_brick_stairs[facing=north]")
comisaria_piso = c2.save()
comisaria_techo = roof("comisaria_techo", "minecraft:stone_brick_slab[type=bottom]", "minecraft:stone_brick_wall")
building("comisaria", (2, 3), [comisaria_planta], [comisaria_piso], [comisaria_techo])

# ---------------------------------------------------------------- armería (planta baja y sótano)
r = Part("armeria_planta")
shell(r, r.p("w", "minecraft:stone_bricks"), r.p("f", "minecraft:polished_andesite"), r.p("v", "minecraft:iron_bars"),
      entrance=7)
r.p("a", "minecraft:polished_andesite")
r.p("b", "minecraft:iron_bars")
r.p("s", "minecraft:spruce_planks")
r.p("l", "minecraft:barrel[facing=up]", loot=True)
r.p("o", "minecraft:barrel[facing=up]")
r.p("i", "minecraft:iron_door[facing=north,half=lower,hinge=left]")
r.p("I", "minecraft:iron_door[facing=north,half=upper,hinge=left]")
r.p("L", "minecraft:lever[face=wall,facing=north]")
r.p("h", "minecraft:ladder[facing=west]")
# mostrador blindado: andesita con rejas encima, con paso a un costado
r.fill(2, 1, 5, 12, 1, 5, "a")
r.fill(2, 2, 5, 12, 3, 5, "b")
# estantes vacíos contra las paredes y 2 barriles con loot
for z in range(6, 9):
    r.set(1, 1, z, "s")
    r.set(1, 2, z, "s")
r.set(14, 1, 7, "l")
r.set(1, 1, 3, "l")
# trastienda cerrada con puerta de hierro; la palanca está del lado del local, a ras del piso, tapada por un barril
r.fill(1, 1, 9, 14, 5, 9, "w")
r.set(7, 1, 9, "i")
r.set(7, 2, 9, "I")
r.set(8, 1, 8, "L")
r.set(9, 1, 8, "o")
# escalera de mano al sótano en la trastienda
r.set(14, 0, 14, "h")
r.set(14, 1, 14, "h")
armeria_planta = r.save()

rs = Part("armeria_sotano")
shell(rs, rs.p("w", "minecraft:stone_bricks"), rs.p("f", "minecraft:polished_andesite"))
rs.p("C", "minecraft:chest[facing=east]", loot=True)
rs.p("c", "minecraft:chest[facing=west]", loot=True)
rs.p("s", "minecraft:spruce_planks")
rs.p("h", "minecraft:ladder[facing=west]")
rs.p("n", "minecraft:lantern[hanging=true]")
for z in (3, 6, 9):
    rs.set(1, 1, z, "C")
rs.set(13, 1, 3, "c")
rs.set(13, 1, 6, "c")
for x in range(4, 11, 3):
    rs.fill(x, 1, 2, x, 2, 4, "s")
for y in range(1, 6):
    rs.set(14, y, 14, "h")
rs.set(7, 5, 7, "n")
armeria_sotano = rs.save()
armeria_techo = roof("armeria_techo", "minecraft:stone_brick_slab[type=bottom]", "minecraft:stone_brick_wall")
building("armeria", (1, 1), [armeria_planta], [], [armeria_techo], [armeria_sotano], cellars=(1, 1))


def multibuilding(name, rows):
    os.makedirs(os.path.join(OUT, "multibuildings"), exist_ok=True)
    with open(os.path.join(OUT, "multibuildings", name + ".json"), "w") as f:
        json.dump({"dimx": 2, "dimz": 2, "buildings": rows}, f, indent=1)


def sides(cx, cz):
    """Lados con pared exterior del chunk (cx, cz) dentro de un edificio de 2x2."""
    return ("w" if cx == 0 else "e") + ("n" if cz == 0 else "s")


def ladder_up(part, x, z, facing, ground_hole):
    """Escalera de mano de y=1 a y=5; con ground_hole también atraviesa el piso (viene de abajo)."""
    part.p("h", "minecraft:ladder[facing=%s]" % facing)
    for y in range(0 if ground_hole else 1, 6):
        part.set(x, y, z, "h")


# ---------------------------------------------------------------- supermercado (2x2 chunks, 1 a 2 pisos)
rows = [[None, None], [None, None]]
for cx in (0, 1):
    for cz in (0, 1):
        tag = "%d%d" % (cx, cz)
        walls = sides(cx, cz)
        g = Part("supermercado_%s_planta" % tag)
        shell(g, g.p("w", "minecraft:light_gray_concrete"), g.p("f", "minecraft:smooth_stone"),
              g.p("v", "minecraft:glass_pane"), walls=walls, entrance=7 if cz == 0 else None, entrance_w=2)
        g.p("s", "minecraft:white_concrete")
        g.p("l", "minecraft:barrel[facing=up]", loot=True)
        g.p("o", "minecraft:barrel[facing=up]")
        g.p("m", "minecraft:smooth_quartz_slab[type=top]")
        g.p("y", "minecraft:yellow_concrete")
        if cz == 0:
            # cajas junto a la entrada y el comienzo de las góndolas
            for x in (3, 11):
                g.fill(x, 1, 3, x + 1, 1, 3, "m")
            for x in (3, 7, 11):
                g.fill(x, 1, 7, x, 2, 15, "s")
                g.set(x, 1, 7, "l")
            g.set(1, 0, 2, "y")
        else:
            # góndolas que siguen y depósito al fondo
            for x in (3, 7, 11):
                g.fill(x, 1, 0, x, 2, 8, "s")
            g.fill(0 if cx == 1 else 1, 1, 10, 15 if cx == 0 else 14, 5, 10, "w")
            g.set(7, 1, 10, " ")
            g.set(7, 2, 10, " ")
            for x in range(2, 14, 3):
                g.set(x, 1, 13, "l" if x % 2 else "o")
                g.set(x, 2, 13, "o")
            if cx == 1:
                ladder_up(g, 14, 14, "west", False)
        sp = g.save()
        u = Part("supermercado_%s_piso" % tag)
        shell(u, u.p("w", "minecraft:light_gray_concrete"), u.p("f", "minecraft:smooth_stone"),
              u.p("v", "minecraft:glass_pane"), walls=walls)
        u.p("l", "minecraft:barrel[facing=up]", loot=True)
        u.p("o", "minecraft:barrel[facing=up]")
        for x in range(3, 13, 4):
            u.set(x, 1, 3, "o")
            u.set(x, 1, 12, "l")
        if cx == 1 and cz == 1:
            ladder_up(u, 14, 14, "west", True)
        su = u.save()
        t = roof("supermercado_%s_techo" % tag, "minecraft:smooth_stone_slab[type=bottom]",
                 "minecraft:light_gray_concrete", walls=walls)
        building("supermercado" + tag, (1, 2), [sp], [su], [t])
        rows[cx][cz] = "vectorga:supermercado" + tag
multibuilding("supermercado", rows)

# ---------------------------------------------------------------- hospital (2x2 chunks, 4 a 6 pisos)
rows = [[None, None], [None, None]]
for cx in (0, 1):
    for cz in (0, 1):
        tag = "%d%d" % (cx, cz)
        walls = sides(cx, cz)
        g = Part("hospital_%s_planta" % tag)
        shell(g, g.p("w", "minecraft:white_concrete"), g.p("f", "minecraft:smooth_quartz"),
              g.p("v", "minecraft:glass_pane"), walls=walls, entrance=12 if (cz == 0 and cx == 0) else None,
              entrance_w=4)
        g.p("e", "minecraft:white_bed[facing=north,part=head]")
        g.p("E", "minecraft:white_bed[facing=north,part=foot]")
        g.p("m", "minecraft:quartz_slab[type=top]")
        g.p("C", "minecraft:chest[facing=north]", loot=True)
        g.p("l", "minecraft:barrel[facing=up]", loot=True)
        g.p("x", "minecraft:lime_concrete")
        if cz == 0:
            # guardia: mostrador y camas
            g.fill(3, 1, 4, 9, 1, 4, "m")
            for x in (3, 6, 9):
                g.set(x, 1, 9, "e")
                g.set(x, 1, 10, "E")
            if cx == 0:
                for (x, y) in ((13, 4), (14, 4), (13, 5), (14, 5)):
                    g.set(x, y, 0, "x")
        else:
            # farmacia interna
            g.fill(1, 1, 6, 14, 5, 6, "w")
            g.set(7, 1, 6, " ")
            g.set(7, 2, 6, " ")
            for x in (2, 5, 8, 11):
                g.set(x, 1, 13, "C")
            g.set(13, 1, 9, "l")
            if cx == 1:
                ladder_up(g, 14, 14, "west", False)
        hp = g.save()
        uppers = []
        for kind in ("sala", "quirofano"):
            u = Part("hospital_%s_%s" % (tag, kind))
            shell(u, u.p("w", "minecraft:white_concrete"), u.p("f", "minecraft:smooth_quartz"),
                  u.p("v", "minecraft:glass_pane"), walls=walls)
            u.p("e", "minecraft:white_bed[facing=south,part=head]")
            u.p("E", "minecraft:white_bed[facing=south,part=foot]")
            u.p("g", "minecraft:white_stained_glass_pane")
            u.p("l", "minecraft:barrel[facing=up]", loot=True)
            u.p("q", "minecraft:smooth_quartz")
            u.p("n", "minecraft:lantern[hanging=true]")
            if kind == "sala":
                for x in (2, 6, 10):
                    u.set(x, 1, 2, "e")
                    u.set(x, 1, 3, "E")
                    u.fill(x + 2, 1, 1, x + 2, 2, 3, "g")
                u.set(13, 1, 12, "l")
            else:
                u.fill(6, 1, 7, 8, 1, 8, "q")
                u.set(7, 5, 7, "n")
                u.set(7, 5, 8, "n")
                u.set(2, 1, 12, "l")
                u.set(12, 1, 2, "l")
            if cx == 1 and cz == 1:
                ladder_up(u, 14, 14, "west", True)
            uppers.append(u.save())
        t = roof("hospital_%s_techo" % tag, "minecraft:smooth_stone_slab[type=bottom]", "minecraft:white_concrete",
                 walls=walls)
        building("hospital" + tag, (4, 6), [hp], uppers, [t])
        rows[cx][cz] = "vectorga:hospital" + tag
multibuilding("hospital", rows)

if PREVIEW:
    from PIL import Image
    COLORS = {"concrete": (150, 150, 150), "white": (235, 235, 235), "glass": (170, 210, 235), "brick": (150, 70, 50),
              "plank": (140, 105, 65), "barrel": (110, 75, 40), "chest": (210, 160, 40), "door": (90, 60, 30),
              "slab": (190, 180, 160), "stairs": (120, 120, 120), "stone": (130, 130, 130), "andesite": (140, 140, 140),
              "bars": (200, 200, 210), "bed": (230, 230, 230), "lime": (90, 200, 60), "blue": (40, 60, 160),
              "yellow": (230, 200, 40), "red": (170, 40, 40), "black": (30, 30, 30), "green": (60, 110, 40),
              "gray": (110, 110, 110), "quartz": (225, 220, 210), "button": (100, 100, 100), "lever": (100, 100, 100)}

    def color(block):
        n = block.split("[")[0].split(":")[1]
        for k in ("chest", "barrel", "door", "bed", "bars", "glass", "stairs", "lime", "yellow", "red_", "blue",
                  "black", "green", "white", "gray", "brick", "plank", "slab", "quartz", "andesite", "stone", "concrete",
                  "button", "lever"):
            if k in n:
                return COLORS.get(k.strip("_"), (200, 0, 0))
        return (200, 0, 200)

    tiles = []
    for part in ALL_PARTS:
        img = Image.new("RGB", (N, N))
        for x in range(N):
            for z in range(N):
                col = (20, 20, 20)
                for y in range(min(H - 1, 2), -1, -1):  # vista "en corte" a la altura de los ojos
                    ch = part.g[y][z][x]
                    if ch != " ":
                        col = color(part.pal[ch]["block"])
                        break
                img.putpixel((x, z), col)
        tiles.append(img.resize((N * 10, N * 10), Image.NEAREST))
    cols = 6
    rows = (len(tiles) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * 170, rows * 170), (40, 40, 40))
    for i, t in enumerate(tiles):
        sheet.paste(t, ((i % cols) * 170, (i // cols) * 170))
    sheet.save(os.path.join(PREVIEW, "edificios_arriba.png"))
    print("vista:", os.path.join(PREVIEW, "edificios_arriba.png"))
print("partes:", len(ALL_PARTS))
