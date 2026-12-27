"""Revisa el libro de Patchouli de la guía: JSON válido, categorías, tipos de página y recetas citadas."""
import json
import pathlib
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources"
BOOK = ROOT / "data/vectorga/patchouli_books/guia/book.json"
CONTENT = ROOT / "assets/vectorga/patchouli_books/guia/en_us"
KNOWN_PAGES = {"patchouli:text", "patchouli:spotlight", "patchouli:crafting"}
# Objetos verificados en el modpack: si Patchouli no encuentra un objeto, no carga el libro entero.
KNOWN_ITEMS = {
    "minecraft:compass", "minecraft:paper", "minecraft:gunpowder", "minecraft:anvil", "minecraft:written_book",
    "vectorga:cupon", "vectorga:paquete", "vectorga:filtro", "vectorga:esporas_suelo", "vectorga:esporas_colgantes",
    "vectorga:chatarra", "vectorga:piezas_arma", "vectorga:tela", "vectorga:alcohol", "vectorga:cinta",
    "vectorga:nota", "vectorga:papelito", "vectorga:casete",
    "tacz:gun_smith_table", "taczblueprints:blueprint_pistol", "taczblueprints:blueprint_rifle",
    "item_scrapper:scrapper_block", "item_scrapper:scrapping_hammer",
    "survival_instinct:gas_mask_helmet", "survival_instinct:hazmat_helmet", "survival_instinct:fire_fighter_helmet",
    "lrarmor:chemical_protective_helmet", "lrarmor:armored_chemical_helmet",
}
EXTERNAL_RECIPES = {"item_scrapper:scrapper_block", "item_scrapper:scrapping_hammer"}


def own_recipe_exists(rid):
    ns, path = rid.split(":")
    return ns == "vectorga" and (ROOT / f"data/vectorga/recipes/{path}.json").exists()


class GuiaTest(unittest.TestCase):
    def test_book_is_itemless(self):
        book = json.loads(BOOK.read_text(encoding="utf-8"))
        self.assertTrue(book["dont_generate_book"])
        self.assertTrue(book["use_resource_pack"])
        # Patchouli exige custom_book_item cuando no genera el libro ("Malformed item ID" si falta).
        self.assertRegex(book.get("custom_book_item", ""), r"^[a-z0-9_.-]+:[a-z0-9_./-]+$")

    def test_reference_items_are_shown(self):
        shown = set()
        for e in (CONTENT / "entries").rglob("*.json"):
            for page in json.loads(e.read_text(encoding="utf-8"))["pages"]:
                if page["type"] == "patchouli:spotlight":
                    shown.add(page["item"])
        for item in ("tacz:gun_smith_table", "taczblueprints:blueprint_pistol", "vectorga:esporas_suelo",
                     "survival_instinct:gas_mask_helmet", "vectorga:cupon", "vectorga:paquete"):
            self.assertIn(item, shown)

    def test_entries_point_to_categories_and_known_pages(self):
        cats = {f"vectorga:{p.stem}" for p in (CONTENT / "categories").glob("*.json")}
        for c in (CONTENT / "categories").glob("*.json"):
            self.assertIn(json.loads(c.read_text(encoding="utf-8"))["icon"], KNOWN_ITEMS, c.name)
        self.assertGreaterEqual(len(cats), 5)
        entries = list((CONTENT / "entries").rglob("*.json"))
        self.assertGreaterEqual(len(entries), 10)
        used = set()
        for e in entries:
            data = json.loads(e.read_text(encoding="utf-8"))
            self.assertIn(data["category"], cats, e.name)
            self.assertIn(data["icon"], KNOWN_ITEMS, e.name)
            self.assertNotRegex(json.dumps(data, ensure_ascii=False), r"\d+ cupones|por \d+ cup",
                                f"{e.name}: los precios de los comerciantes no van en la guía")
            used.add(data["category"])
            self.assertTrue(data["pages"], e.name)
            for page in data["pages"]:
                self.assertIn(page["type"], KNOWN_PAGES, e.name)
                if page["type"] == "patchouli:spotlight":
                    self.assertIn(page["item"], KNOWN_ITEMS, e.name)
                if page["type"] == "patchouli:crafting":
                    r = page["recipe"]
                    self.assertTrue(r in EXTERNAL_RECIPES or own_recipe_exists(r), f"{e.name}: {r}")
        self.assertEqual(cats, used)


if __name__ == "__main__":
    unittest.main()
