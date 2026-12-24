"""Pruebas de las recetas de desarme generadas: cada una apunta a una tabla que existe."""
import glob
import json
import os
import unittest

DATA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "vectorga")


class DesarmeTest(unittest.TestCase):
    def test_scrapTablesExist(self):
        files = glob.glob(os.path.join(DATA, "item_scrapper", "recipes", "**", "*.json"), recursive=True)
        self.assertGreater(len(files), 40)
        for f in files:
            d = json.load(open(f))
            self.assertEqual(1, len(d))
            for entries in d.values():
                table = entries[0]["lootable"]["lootTable"]
                ns, path = table.split(":")
                self.assertTrue(os.path.exists(os.path.join(DATA, "loot_tables", path + ".json")), table)
                self.assertFalse(entries[0]["lootable"]["autoGenerateFromRecipe"])

    def test_bandageNeedsFirstAid(self):
        p = os.path.join(DATA, "..", "firstaid", "recipes", "bandage.json")
        d = json.load(open(p))
        self.assertEqual("forge:mod_loaded", d["conditions"][0]["type"])


if __name__ == "__main__":
    unittest.main()
