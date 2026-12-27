"""Genera las texturas originales de Vectorga.

Uso: python3 tools/gen_texturas.py <raíz del proyecto>
- item/cupon.png: cupón de racionamiento de 16x16 (papel gastado, borde, sello rojo y renglones).
"""
import os
import random
import sys
from PIL import Image

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
OUT = os.path.join(ROOT, "src/main/resources/assets/vectorga/textures/item")

PAPER = (214, 199, 160, 255)
PAPER_DARK = (183, 165, 122, 255)
EDGE = (120, 98, 62, 255)
INK = (70, 64, 52, 255)
STAMP = (150, 38, 32, 255)


def cupon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    # papel apaisado de 14x10 (x 1..14, y 3..12)
    for x in range(1, 15):
        for y in range(3, 13):
            px[x, y] = PAPER
    # borde
    for x in range(1, 15):
        px[x, 3] = EDGE
        px[x, 12] = EDGE
    for y in range(3, 13):
        px[1, y] = EDGE
        px[14, y] = EDGE
    # troquel en el borde derecho (cupón cortado de una tira)
    for y in (5, 7, 9, 11):
        px[14, y] = PAPER_DARK
    # manchas de uso
    for x, y in ((3, 11), (4, 11), (12, 4), (11, 10)):
        px[x, y] = PAPER_DARK
    # renglones de texto
    for x in range(3, 9):
        px[x, 5] = INK
    for x in range(3, 11):
        px[x, 7] = INK
    for x in range(3, 7):
        px[x, 9] = INK
    # sello redondo rojo
    for x, y in ((11, 6), (12, 6), (10, 7), (13, 7), (10, 8), (13, 8), (11, 9), (12, 9), (11, 7), (12, 8)):
        px[x, y] = STAMP
    img.save(os.path.join(OUT, "cupon.png"))


os.makedirs(OUT, exist_ok=True)
def paquete():
    """Paquete de suministros: caja de cartón con cinta y una cruz roja (16x16), para el ítem y el bloque."""
    rnd = random.Random(31)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in range(16):
        for y in range(16):
            n = rnd.randint(-10, 10)
            img.putpixel((x, y), (160 + n, 118 + n, 70 + n, 255))
    for i in range(16):
        img.putpixel((i, 0), (110, 78, 44, 255)); img.putpixel((i, 15), (110, 78, 44, 255))
        img.putpixel((0, i), (110, 78, 44, 255)); img.putpixel((15, i), (110, 78, 44, 255))
        img.putpixel((7, i), (200, 190, 160, 255)); img.putpixel((8, i), (200, 190, 160, 255))
    for (x, y) in ((3, 4), (3, 5), (3, 6), (2, 5), (4, 5)):
        img.putpixel((x, y), (180, 30, 30, 255))
    img.save(os.path.join(OUT, "paquete.png"))
    blocks = os.path.join(os.path.dirname(OUT), "block")
    os.makedirs(blocks, exist_ok=True)
    img.save(os.path.join(blocks, "paquete.png"))


cupon()
paquete()
print("Texturas escritas en", OUT)


# --- Esporas ---------------------------------------------------------------
SPORE = [(196, 192, 132, 255), (176, 171, 112, 255), (214, 208, 158, 255), (150, 146, 96, 255)]
MOLD = [(96, 104, 70, 255), (118, 124, 84, 255), (80, 86, 58, 255)]


def esporas_suelo():
    """Capa de hongo sobre el piso: manchas pálidas y verdosas, con huecos (16x16)."""
    rnd = random.Random(71)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for x in range(16):
        for y in range(16):
            r = rnd.random()
            if r < 0.55:
                px[x, y] = rnd.choice(MOLD)
            elif r < 0.85:
                px[x, y] = rnd.choice(SPORE)
    for _ in range(6):  # bolitas de esporas
        x, y = rnd.randrange(1, 15), rnd.randrange(1, 15)
        px[x, y] = SPORE[2]
        px[x + 1, y] = SPORE[0]
    img.save(os.path.join(BLOCK_OUT, "esporas_suelo.png"))


def esporas_colgantes():
    """Hilos de hongo que cuelgan del techo con bolsas de esporas en las puntas (16x16, cruz)."""
    rnd = random.Random(73)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for x in range(1, 15, 2):
        length = rnd.randrange(5, 15)
        for y in range(length):
            px[x, y] = rnd.choice(MOLD)
        px[x, length] = SPORE[0]
        if length + 1 < 16:
            px[x, length + 1] = SPORE[2]
        if x + 1 < 16 and rnd.random() < 0.5:
            px[x + 1, length] = SPORE[1]
    img.save(os.path.join(BLOCK_OUT, "esporas_colgantes.png"))


def espora_particulas():
    """Tres partículas de espora: punto pálido con halo (8x8)."""
    for i, size in enumerate((1, 2, 3)):
        img = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
        px = img.load()
        c = 3
        for x in range(8):
            for y in range(8):
                d = abs(x - c) + abs(y - c)
                if d < size:
                    px[x, y] = SPORE[2]
                elif d == size:
                    px[x, y] = (SPORE[1][0], SPORE[1][1], SPORE[1][2], 140)
        img.save(os.path.join(PARTICLE_OUT, "espora_%d.png" % i))


def filtro():
    """Filtro de máscara: cilindro gris con rosca y rejilla (16x16)."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    body = (92, 96, 100, 255)
    light = (140, 145, 150, 255)
    dark = (56, 58, 62, 255)
    for x in range(3, 13):
        for y in range(4, 14):
            px[x, y] = body
    for y in range(4, 14):
        px[3, y] = dark
        px[12, y] = dark
        px[5, y] = light
    for x in range(3, 13):
        px[x, 4] = dark
        px[x, 13] = dark
    for x in range(5, 11):  # rosca
        px[x, 2] = dark
        px[x, 3] = light
    for x in (6, 8, 10):  # rejilla
        for y in (7, 9, 11):
            px[x, y] = dark
    px[9, 6] = (186, 160, 64, 255)  # etiqueta amarilla
    px[10, 6] = (186, 160, 64, 255)
    img.save(os.path.join(OUT, "filtro.png"))


BLOCK_OUT = os.path.join(ROOT, "src/main/resources/assets/vectorga/textures/block")
PARTICLE_OUT = os.path.join(ROOT, "src/main/resources/assets/vectorga/textures/particle")
os.makedirs(BLOCK_OUT, exist_ok=True)
os.makedirs(PARTICLE_OUT, exist_ok=True)
esporas_suelo()
esporas_colgantes()
espora_particulas()
filtro()


# --- Materiales de chatarra -------------------------------------------------
def _img():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def chatarra():
    """Pedazos de metal oxidado y abollado."""
    rnd = random.Random(101)
    img = _img()
    px = img.load()
    metal = [(120, 124, 128, 255), (96, 100, 104, 255), (150, 154, 158, 255)]
    rust = [(138, 78, 42, 255), (110, 62, 34, 255)]
    shapes = [(2, 9, 7, 14), (7, 6, 13, 11), (4, 3, 9, 7), (10, 11, 14, 14)]
    for x0, y0, x1, y1 in shapes:
        for x in range(x0, x1):
            for y in range(y0, y1):
                px[x, y] = rnd.choice(rust) if rnd.random() < 0.3 else rnd.choice(metal)
        for x in range(x0, x1):
            px[x, y0] = metal[2]
    img.save(os.path.join(OUT, "chatarra.png"))


def piezas_arma():
    """Resorte, corredera y un tornillo sobre un trapo."""
    img = _img()
    px = img.load()
    dark = (52, 54, 58, 255)
    mid = (88, 92, 98, 255)
    light = (140, 146, 152, 255)
    for x in range(2, 12):  # corredera
        px[x, 5] = light
        px[x, 6] = mid
        px[x, 7] = dark
    px[12, 6] = mid
    for i, x in enumerate(range(3, 13)):  # resorte
        px[x, 11 if i % 2 else 10] = light
        px[x, 12 if i % 2 else 11] = mid
    px[13, 2] = light  # tornillo
    px[13, 3] = mid
    px[12, 2] = mid
    img.save(os.path.join(OUT, "piezas_arma.png"))


def tela():
    """Trapo doblado, beige con rayas."""
    img = _img()
    px = img.load()
    base = (196, 182, 150, 255)
    shade = (160, 146, 116, 255)
    line = (128, 92, 70, 255)
    for x in range(2, 14):
        for y in range(4, 13):
            px[x, y] = shade if (x + y) % 5 == 0 else base
    for x in range(2, 14):
        px[x, 7] = line
        px[x, 12] = shade
    for y in range(4, 13):
        px[2, y] = shade
    img.save(os.path.join(OUT, "tela.png"))


def alcohol():
    """Botella de alcohol con etiqueta blanca y cruz roja."""
    img = _img()
    px = img.load()
    glass = (176, 206, 214, 200)
    liquid = (214, 226, 230, 220)
    edge = (96, 120, 128, 255)
    for y in range(6, 15):
        for x in range(5, 11):
            px[x, y] = liquid if y > 7 else glass
        px[4, y] = edge
        px[11, y] = edge
    for x in range(4, 12):
        px[x, 15] = edge
    for y in range(2, 6):
        px[7, y] = edge
        px[8, y] = glass
    px[7, 1] = (60, 60, 60, 255)
    px[8, 1] = (60, 60, 60, 255)
    for x in range(5, 11):
        for y in range(9, 13):
            px[x, y] = (236, 236, 230, 255)
    px[8, 10] = (190, 40, 40, 255)
    px[7, 11] = (190, 40, 40, 255)
    px[8, 11] = (190, 40, 40, 255)
    px[9, 11] = (190, 40, 40, 255)
    px[8, 12] = (190, 40, 40, 255)
    img.save(os.path.join(OUT, "alcohol.png"))


def cinta():
    """Rollo de cinta gris."""
    img = _img()
    px = img.load()
    tape = (150, 154, 160, 255)
    dark = (100, 104, 110, 255)
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 3 <= d <= 6.5:
                px[x, y] = dark if d > 5.8 or d < 3.6 else tape
    for x in range(10, 15):  # punta suelta
        px[x, 13] = tape
        px[x, 14] = dark
    img.save(os.path.join(OUT, "cinta.png"))


def nota():
    """Hoja de papel con renglones escritos y una esquina doblada."""
    img = _img()
    px = img.load()
    paper = (232, 221, 194, 255)
    edge = (170, 150, 110, 255)
    ink = (70, 60, 50, 255)
    for x in range(3, 13):
        for y in range(1, 15):
            px[x, y] = edge if x in (3, 12) or y in (1, 14) else paper
    for y in (4, 6, 8, 10):
        for x in range(5, 11 if y != 10 else 8):
            px[x, y] = ink
    for x, y in ((11, 1), (12, 1), (12, 2)):  # esquina doblada
        px[x, y] = (0, 0, 0, 0)
    px[11, 2] = edge
    img.save(os.path.join(OUT, "nota.png"))


def papelito():
    """Papelito amarillo rayado, un poco torcido."""
    img = _img()
    px = img.load()
    yellow = (240, 220, 120, 255)
    edge = (190, 165, 70, 255)
    rule = (150, 175, 205, 255)
    ink = (60, 50, 90, 255)
    for x in range(2, 14):
        for y in range(3, 13):
            if (x + y) % 11 == 0 and y in (3, 12):
                continue
            px[x, y] = edge if x in (2, 13) or y in (3, 12) else yellow
    for y in (5, 7, 9, 11):
        for x in range(3, 13):
            px[x, y] = rule
    for x in range(4, 11):
        px[x, 6] = ink
    for x in range(4, 8):
        px[x, 8] = ink
    img.save(os.path.join(OUT, "papelito.png"))


def casete():
    """Casete negro con etiqueta clara y dos carretes."""
    img = _img()
    px = img.load()
    body = (40, 40, 44, 255)
    edge = (20, 20, 22, 255)
    label = (225, 205, 160, 255)
    stripe = (200, 70, 50, 255)
    hole = (110, 110, 115, 255)
    for x in range(1, 15):
        for y in range(3, 13):
            px[x, y] = edge if x in (1, 14) or y in (3, 12) else body
    for x in range(3, 13):
        for y in range(4, 9):
            px[x, y] = label
    for x in range(3, 13):
        px[x, 5] = stripe
    for cx in (5, 10):
        px[cx, 7] = hole
        px[cx + 1, 7] = hole
    px[5, 7] = edge
    px[11, 7] = edge
    for x in range(5, 11):
        px[x, 11] = (70, 70, 74, 255)
    img.save(os.path.join(OUT, "casete.png"))


chatarra()
piezas_arma()
tela()
alcohol()
cinta()
nota()
papelito()
casete()
