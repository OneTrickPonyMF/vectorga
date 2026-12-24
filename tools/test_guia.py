"""Revisa el libro de Patchouli de la guía: JSON válido, categorías, tipos de página y recetas citadas."""
import json
import pathlib
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources"
BOOK = ROOT / "data/vectorga/patchouli_books/guia/book.json"
CONTENT = ROOT / "assets/vectorga/patchouli_books/guia/en_us"
KNOWN_PAGES = {"patchouli:text", "patchouli:spotlight", "patchouli:crafting"}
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

    def test_entries_point_to_categories_and_known_pages(self):
        cats = {f"vectorga:{p.stem}" for p in (CONTENT / "categories").glob("*.json")}
        self.assertGreaterEqual(len(cats), 5)
        entries = list((CONTENT / "entries").rglob("*.json"))
        self.assertGreaterEqual(len(entries), 10)
        used = set()
        for e in entries:
            data = json.loads(e.read_text(encoding="utf-8"))
            self.assertIn(data["category"], cats, e.name)
            used.add(data["category"])
            self.assertTrue(data["pages"], e.name)
            for page in data["pages"]:
                self.assertIn(page["type"], KNOWN_PAGES, e.name)
                if page["type"] == "patchouli:crafting":
                    r = page["recipe"]
                    self.assertTrue(r in EXTERNAL_RECIPES or own_recipe_exists(r), f"{e.name}: {r}")
        self.assertEqual(cats, used)


if __name__ == "__main__":
    unittest.main()
