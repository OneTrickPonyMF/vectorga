"""Tablas de botín de los lanzamientos de suministros (mod dyairdrop) con cosas del modpack.

dyairdrop usa zombiekit:chests/<tipo>airdrop<nivel>; se generan también en dyairdrop: por las dudas.
Más nivel, más rondas.
"""
import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data"


def item(name, lo, hi, weight=10, nbt=None):
    e = {"type": "minecraft:item", "name": name, "weight": weight,
         "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}
    if nbt:
        e["functions"].append({"function": "minecraft:set_nbt", "tag": nbt})
    return e


def ammo(ammo_id, lo, hi, weight):
    return item("tacz:ammo", lo, hi, weight, '{AmmoId:"%s"}' % ammo_id)


AMMO = [ammo("tacz:9mm", 12, 30, 10), ammo("tacz:45acp", 10, 24, 6), ammo("tacz:556x45", 10, 30, 6),
        ammo("tacz:762x39", 10, 30, 5), ammo("tacz:12g", 6, 16, 6), ammo("tacz:308", 5, 12, 3)]
SCRAP = [item("vectorga:chatarra", 3, 8, 12), item("vectorga:piezas_arma", 1, 3, 8), item("vectorga:cinta", 1, 2, 5),
         item("minecraft:gunpowder", 2, 6, 8)]
MEDICAL = [item("vectorga:tela", 2, 5, 12), item("vectorga:alcohol", 1, 3, 10), item("vectorga:filtro", 1, 2, 8),
           item("minecraft:golden_apple", 1, 1, 2)]
FOOD = [item("minecraft:bread", 2, 5, 12), item("minecraft:cooked_beef", 2, 4, 8), item("minecraft:baked_potato", 2, 5, 8),
        item("minecraft:dried_kelp", 4, 10, 6), item("vectorga:filtro", 1, 1, 3)]
COUPONS = [item("vectorga:cupon", 2, 6, 1)]

KINDS = {
    "weaponairdrop": [AMMO, SCRAP],
    "medicalairdrop": [MEDICAL],
    "smallairdrop": [FOOD],
    "largeairdrop": [AMMO, SCRAP, MEDICAL, FOOD, COUPONS],
}


def table(kind, level):
    pools = []
    for entries in KINDS[kind]:
        rolls = level + 1 if kind != "largeairdrop" else max(1, (level + 1) // 2)
        pools.append({"rolls": rolls, "entries": entries})
    return {"type": "minecraft:chest", "pools": pools}


def main():
    for ns in ("zombiekit", "dyairdrop"):
        d = ROOT / ns / "loot_tables/chests"
        d.mkdir(parents=True, exist_ok=True)
        for kind in KINDS:
            for level in range(1, 6):
                (d / f"{kind}{level}.json").write_text(json.dumps(table(kind, level), indent=2) + "\n")


if __name__ == "__main__":
    main()
