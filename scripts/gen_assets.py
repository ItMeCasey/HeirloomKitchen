"""Builds Heirloom Kitchen's resources from art/. Run after changing art: python scripts/gen_assets.py"""
import json

from assetlib import ART, Mod

m = Mod("heirloomkitchen", "Heirloom Kitchen")
BLOCKS = ("butcher_block stove oven grill kitchen_counter cellar_barrel wood_smoker still aging_rack ice_box feast_table "
          "larder spice_rack").split()
TALL = ("larder", "wood_smoker", "ice_box", "aging_rack")
WHEELS = [png.stem for png in sorted((ART / "items/wheels").glob("*.png"))]
for ident in BLOCKS + WHEELS:
    models = []
    for n in (f"{ident}_idle", f"{ident}_busy"):
        m.write(f"models/block/{n}.json", json.loads((ART / f"models/blocks/{n}.json").read_text(encoding="utf-8")))
        models.append(f"{m.id}:block/{n}")
    m.texture(f"textures/blocks/{ident}.png", f"block/{ident}")
    # a wheel's inventory icon is its sprite; the other blocks show their model
    sprite = f"items/wheels/{ident}.png" if ident in WHEELS else None
    if ident in TALL:
        m.tall(ident, models)
    else:
        m.facing(ident, models, sprite=sprite)

for folder in ("items/food", "items/drink", "items/empty", "items/tools", "items/spices"):
    for png in sorted((ART / folder).glob("*.png")):
        m.item(png.stem, f"{folder}/{png.name}")
m.finish()
