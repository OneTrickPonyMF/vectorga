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
