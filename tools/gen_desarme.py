"""Recetas de la mesa de desarme (Item Scrapper) y sus tablas de loot de chatarra.

Uso: python3 tools/gen_desarme.py   (escribe en src/main/resources/data/vectorga)
"""
import json
import os
import shutil

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "vectorga")
REC = os.path.join(ROOT, "item_scrapper", "recipes")
LOOT = os.path.join(ROOT, "loot_tables", "desarme")

COLORS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan",
          "purple", "blue", "brown", "green", "red", "black"]
WOODS = ["oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "crimson", "warped"]

GROUPS = {
    "metal": ["minecraft:" + i for i in [
        "iron_sword", "iron_pickaxe", "iron_axe", "iron_shovel", "iron_hoe",
        "iron_helmet", "iron_chestplate", "iron_leggings", "iron_boots",
        "chainmail_helmet", "chainmail_chestplate", "chainmail_leggings", "chainmail_boots",
        "bucket", "cauldron", "rail", "iron_bars", "minecart", "shears", "iron_door", "iron_trapdoor", "lantern"]],
    "electro": ["refurbished_furniture:" + i for i in [
        "light_fridge", "dark_fridge", "light_microwave", "dark_microwave", "light_stove", "dark_stove",
        "light_toaster", "dark_toaster", "light_range_hood", "dark_range_hood", "computer", "television",
        "frying_pan"] + [w + "_" + t + "_ceiling_fan" for w in WOODS for t in ("light", "dark")]],
    "municion": ["tacz:ammo"],
    "tela": ["minecraft:leather_helmet", "minecraft:leather_chestplate", "minecraft:leather_leggings",
             "minecraft:leather_boots"] + ["minecraft:" + c + "_wool" for c in COLORS],
}


def count(lo, hi):
    return [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]


TABLES = {
    "metal": {"pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "vectorga:chatarra",
                                                  "functions": count(2, 4)}]}]},
    "electro": {"pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "vectorga:chatarra", "functions": count(2, 5)}]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": 0.25}],
         "entries": [{"type": "minecraft:item", "name": "vectorga:piezas_arma"}]}]},
    "municion": {"pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:gunpowder", "functions": count(1, 2)}]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": 0.5}],
         "entries": [{"type": "minecraft:item", "name": "vectorga:chatarra"}]}]},
    "tela": {"pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "vectorga:tela",
                                                 "functions": count(2, 3)}]}]},
}


def recipe(item, group):
    return {item: [{
        "requiredHits": 3.0,
        "explosionChance": 0.0,
        "explosionPower": 0.0,
        "useDurabilityMultiplier": False,
        "roundingType": "STANDARD",
        "lootable": {"autoGenerateFromRecipe": False, "lootTable": "vectorga:desarme/" + group},
    }]}


def main():
    shutil.rmtree(REC, ignore_errors=True)
    os.makedirs(LOOT, exist_ok=True)
    n = 0
    for group, items in GROUPS.items():
        os.makedirs(os.path.join(REC, group), exist_ok=True)
        for item in items:
            name = item.replace(":", "_")
            with open(os.path.join(REC, group, name + ".json"), "w") as f:
                json.dump(recipe(item, group), f, indent=2)
            n += 1
        with open(os.path.join(LOOT, group + ".json"), "w") as f:
            json.dump(TABLES[group], f, indent=2)
    print("recetas de desarme:", n)


if __name__ == "__main__":
    main()
