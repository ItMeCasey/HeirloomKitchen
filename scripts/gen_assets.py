"""Builds Heirloom Kitchen's resources from art/. Run after changing art: python scripts/gen_assets.py"""
import json

from assetlib import ART, Mod

m = Mod("heirloomkitchen", "Heirloom Kitchen")
STATIONS = ("cutting_board stove cooking_pot oven grill wood_smoker fermenting_crock aging_rack butter_churn cheese_press "
            "mixing_bowl kettle still curing_barrel ice_box feast_table").split()
for ident in STATIONS:
    names = [f"{ident}_idle", f"{ident}_busy"]
    if not (ART / f"models/blocks/{names[0]}.json").exists():
        names = [ident]
    models = []
    for n in names:
        m.write(f"models/block/{n}.json", json.loads((ART / f"models/blocks/{n}.json").read_text(encoding="utf-8")))
        models.append(f"{m.id}:block/{n}")
    m.staged(ident, models)

for folder in ("items/food", "items/drink", "items/empty"):
    for png in sorted((ART / folder).glob("*.png")):
        m.item(png.stem, f"{folder}/{png.name}")
m.finish()
