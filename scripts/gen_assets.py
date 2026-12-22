"""Builds Heirloom Kitchen's resources from art/ and docs/RECIPES.md. Run after changing either: python scripts/gen_assets.py"""
import json
import shutil

from assetlib import ART, Mod
import gen_data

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

for folder in ("items/food", "items/drink", "items/empty", "items/tools", "items/spices", "items/sliced"):
    for png in sorted((ART / folder).glob("*.png")):
        m.item(png.stem, f"{folder}/{png.name}")
# the composed plate, bowl and cup draw themselves; the liquids are tinted by their contents
for ident, label in (("meal_plate", "Plate"), ("meal_bowl", "Bowl"), ("meal_cup", "Cup")):
    m.write(f"items/{ident}.json", {"model": {"type": f"{m.id}:meal"}})
    m.title("item", ident, label)
for png in sorted((ART / "items/liquid").glob("*.png")):
    m.sprite(f"meal_liquid_{png.stem}", f"items/liquid/{png.name}")
m.lang.update({f"meal.{m.id}.{key}": value for key, value in {
    "plate": "Plate", "bowl": "Bowl", "mug": "Mug", "glass": "Glass", "one": "%1$s %2$s", "with": "%1$s with %2$s %3$s",
    "comma": "%1$s, %2$s", "and": "%1$s and %2$s", "more": "%1$s %2$s with %3$s More"}.items()})
# an ingredient is named for what it is, not what it came in
m.lang.update({f"meal.{m.id}.part.{key}": value for key, value in {
    "milk_bucket": "Milk", "water_bucket": "Water", "potion": "Water", "honey_bottle": "Honey", "cow_milk_bottle": "Cow Milk",
    "goat_milk_bottle": "Goat Milk", "sheep_milk_bottle": "Sheep Milk", "buffalo_milk_bottle": "Buffalo Milk",
    "apple_juice_glass": "Apple Juice", "grape_juice_glass": "Grape Juice", "orange_juice_glass": "Orange Juice"}.items()})
# what the butcher block turns each thing into; more can be added or changed by datapack
CHOPPING = {f"minecraft:{n}": (f"sliced_{n}", 1) for n in "apple carrot potato beetroot porkchop beef chicken mutton rabbit cod salmon bread".split()}
CHOPPING.update({f"{m.id}:{n}": (f"sliced_{n}", 1) for n in "salami pork_sausages sourdough rye_bread".split()})
CHOPPING["minecraft:cooked_beef"] = ("sliced_brisket", 1)
CHOPPING.update({f"{m.id}:{w}": (w.removesuffix("_wheel"), 4) for w in WHEELS})
data = ART.parent / "common/src/main/resources/data"
shutil.rmtree(data, ignore_errors=True)


def write_data(path, value):
    (data / path).parent.mkdir(parents=True, exist_ok=True)
    (data / path).write_text(json.dumps(value, indent=1) + "\n", encoding="utf-8")


for source, (result, count) in CHOPPING.items():
    assert result in m.items, result
    write_data(f"{m.id}/recipe/chopping/{source.split(':')[1]}.json",
               {"type": f"{m.id}:chopping", "ingredient": source, "result": {"id": f"{m.id}:{result}", "count": count}, "chops": 4})
gen_data.run(m)
m.finish()
