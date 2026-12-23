"""Genera las apariencias originales de los comerciantes (64x64, formato de skin de jugador).

Uso: python3 tools/gen_texturas_comerciantes.py <raíz del proyecto>
"""
import os
import random
import sys

from PIL import Image

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
OUT = os.path.join(ROOT, "src/main/resources/assets/vectorga/textures/entity/comerciante")
os.makedirs(OUT, exist_ok=True)


def clamp(v):
    return max(0, min(255, int(v)))


def tone(c, d):
    return (clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d), 255)


def fill(img, x, y, w, h, color, rnd, noise=10):
    for i in range(x, x + w):
        for j in range(y, y + h):
            img.putpixel((i, j), tone(color, rnd.randint(-noise, noise)))


def box(img, u, v, w, h, d, color, rnd, noise=10):
    """Pinta las 6 caras de una caja del formato de skin (u, v = esquina de la caja; w, h, d = medidas)."""
    fill(img, u + d, v, w, d, color, rnd, noise)              # arriba
    fill(img, u + d + w, v, w, d, tone(color, -20), rnd, noise)  # abajo
    fill(img, u, v + d, d, h, tone(color, -10), rnd, noise)   # derecha
    fill(img, u + d, v + d, w, h, color, rnd, noise)          # frente
    fill(img, u + d + w, v + d, d, h, tone(color, -10), rnd, noise)  # izquierda
    fill(img, u + d + w + d, v + d, w, h, tone(color, -15), rnd, noise)  # atrás


VARIANTS = [
    # general: ropa de trabajo marrón con delantal; médico: blanco con cruz verde; armero: oliva con chaleco
    dict(name="general", skin=(200, 156, 124), hair=(70, 50, 36), jacket=(116, 86, 58), pants=(64, 60, 52),
         boots=(44, 34, 26), mask="none", mask_color=None, apron=(150, 130, 100)),
    dict(name="medico", skin=(160, 116, 90), hair=(36, 32, 30), jacket=(222, 222, 216), pants=(90, 96, 104),
         boots=(40, 36, 32), mask="none", mask_color=None, cross=True),
    dict(name="armero", skin=(130, 92, 70), hair=(24, 24, 24), jacket=(86, 92, 60), pants=(60, 62, 50),
         boots=(32, 30, 26), mask="none", mask_color=None, vest=(58, 64, 44)),
]


def make(i, v):
    rnd = random.Random(2000 + i)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    # cabeza (u0 v0, 8x8x8)
    box(img, 0, 0, 8, 8, 8, v["skin"], rnd, 6)
    # pelo: arriba de la cabeza y parte alta de los costados y la nuca
    fill(img, 8, 0, 8, 8, v["hair"], rnd, 8)
    for (x, w) in ((0, 8), (16, 8), (24, 8)):
        fill(img, x, 8, w, 2, v["hair"], rnd, 8)
    fill(img, 24, 8, 8, 5, v["hair"], rnd, 8)
    fill(img, 8, 8, 8, 1, v["hair"], rnd, 8)
    # cara: ojos, cejas, boca
    eye_white, eye = (230, 230, 225, 255), (40, 50, 40, 255)
    for x in (9, 13):
        img.putpixel((x, 12), eye_white)
        img.putpixel((x + 1, 12), eye)
        img.putpixel((x, 11), tone(v["hair"], -10))
        img.putpixel((x + 1, 11), tone(v["hair"], -10))
    fill(img, 11, 14, 2, 1, tone(v["skin"], -40), rnd, 3)
    # barba de algunos días
    for x in range(9, 15):
        for y in (14, 15):
            if rnd.random() < 0.35:
                img.putpixel((x, y), tone(v["skin"], -55))
    # capa del sombrero/máscara (u32 v0)
    if v["mask"] == "bandana":
        fill(img, 40, 13, 8, 3, v["mask_color"], rnd, 12)   # frente: tapa boca y nariz
        fill(img, 32, 13, 8, 3, v["mask_color"], rnd, 12)
        fill(img, 48, 13, 8, 3, v["mask_color"], rnd, 12)
        fill(img, 56, 13, 8, 3, v["mask_color"], rnd, 12)
    elif v["mask"] == "hood":
        box(img, 32, 0, 8, 8, 8, v["mask_color"], rnd, 8)
        # abrir la cara de la capucha
        for x in range(41, 47):
            for y in range(10, 16):
                img.putpixel((x, y), (0, 0, 0, 0))
    elif v["mask"] == "balaclava":
        box(img, 32, 0, 8, 8, 8, v["mask_color"], rnd, 6)
        for x in range(41, 47):  # abertura de los ojos
            img.putpixel((x, 12), (0, 0, 0, 0))
            img.putpixel((x, 11), (0, 0, 0, 0))
    # torso (u16 v16, 8x12x4) y brazo derecho (u40 v16, 4x12x4), pierna derecha (u0 v16)
    box(img, 16, 16, 8, 12, 4, v["jacket"], rnd, 10)
    box(img, 40, 16, 4, 12, 4, v["jacket"], rnd, 10)
    box(img, 0, 16, 4, 12, 4, v["pants"], rnd, 8)
    # brazo izquierdo (u32 v48) y pierna izquierda (u16 v48)
    box(img, 32, 48, 4, 12, 4, v["jacket"], rnd, 10)
    box(img, 16, 48, 4, 12, 4, v["pants"], rnd, 8)
    # manos de piel en la punta de los brazos
    for (u, vv) in ((40, 16), (32, 48)):
        fill(img, u + 4, vv + 4 + 10, 4, 2, v["skin"], rnd, 6)
        fill(img, u, vv + 4 + 10, 4, 2, v["skin"], rnd, 6)
        fill(img, u + 8, vv + 4 + 10, 8, 2, v["skin"], rnd, 6)
    # botas
    for (u, vv) in ((0, 16), (16, 48)):
        fill(img, u, vv + 4 + 9, 16, 3, v["boots"], rnd, 6)
    # cinturón y cierre de la campera
    fill(img, 20, 20 + 9, 8, 1, (40, 32, 24), rnd, 4)
    fill(img, 23, 20, 2, 9, tone(v["jacket"], -25), rnd, 4)
    # detalles por rol
    if v.get("cross"):
        c = (40, 150, 70, 255)
        for (x, y) in ((21, 22), (22, 22), (23, 22), (22, 21), (22, 23)):
            img.putpixel((x, y), c)
        fill(img, 40, 24, 4, 2, (220, 220, 220), rnd, 4)  # brazalete
    if v.get("vest"):
        fill(img, 20, 20, 8, 8, v["vest"], rnd, 8)
        fill(img, 32, 20, 8, 8, v["vest"], rnd, 8)
        fill(img, 21, 22, 2, 2, tone(v["vest"], -30), rnd, 3)   # bolsillos
        fill(img, 25, 22, 2, 2, tone(v["vest"], -30), rnd, 3)
    if v.get("apron"):
        fill(img, 20, 24, 8, 8, v["apron"], rnd, 6)
    # manchas de suciedad
    for _ in range(15):
        x, y = rnd.randint(0, 63), rnd.randint(16, 63)
        p = img.getpixel((x, y))
        if p[3] > 0:
            img.putpixel((x, y), tone(p, -25))
    img.save(os.path.join(OUT, v["name"] + ".png"))


for i, v in enumerate(VARIANTS):
    make(i, v)
print("Apariencias de comerciantes generadas en", OUT)
