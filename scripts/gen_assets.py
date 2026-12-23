"""Builds Heirloom Kitchen's resources from art/ and docs/RECIPES.md. Run after changing either: python scripts/gen_assets.py"""
import json
import shutil

from assetlib import ART, Mod
import check_zfight
import gen_data

m = Mod("heirloomkitchen", "Heirloom Kitchen")
BLOCKS = ("butcher_block stove oven grill kitchen_counter cellar_barrel wood_smoker still aging_rack ice_box feast_table "
          "larder spice_rack").split()
# stand on the kitchen counter, a pixel down from their block
COUNTER_TOOLS = ("mixing_bowl", "butter_churn", "cheese_press", "mortar_and_pestle")
TALL = ("larder", "wood_smoker", "ice_box", "aging_rack")
WHEELS = [png.stem for png in sorted((ART / "items/wheels").glob("*.png"))]
for ident in BLOCKS + WHEELS:
    models = []
    # a cheese wheel has a model for every quarter taken
    for n in (f"{ident}_idle", f"{ident}_busy") + ((f"{ident}_cut2", f"{ident}_cut3") if ident in WHEELS else ()):
        m.write(f"models/block/{n}.json", json.loads((ART / f"models/blocks/{n}.json").read_text(encoding="utf-8")))
        models.append(f"{m.id}:block/{n}")
    m.texture(f"textures/blocks/{ident}.png", f"block/{ident}")
    if ident in WHEELS:
        m.wheel(ident, models)
    elif ident in TALL:
        m.tall(ident, models)
    else:
        m.facing(ident, models)
for ident in COUNTER_TOOLS:
    models = []
    for n in (f"{ident}_idle", f"{ident}_busy"):
        m.write(f"models/block/{n}.json", json.loads((ART / f"models/blocks/{n}.json").read_text(encoding="utf-8")))
        models.append(f"{m.id}:block/{n}")
    m.texture(f"textures/blocks/{ident}.png", f"block/{ident}")
    m.counter_tool(ident, models)

for folder in ("items/food", "items/drink", "items/empty", "items/tools", "items/spices"):
    for png in sorted((ART / folder).glob("*.png")):
        if png.stem not in COUNTER_TOOLS:
            m.item(png.stem, f"{folder}/{png.name}")
# sliced food is one item that draws itself from the food it was cut from
m.write("items/sliced_food.json", {"model": {"type": f"{m.id}:sliced"}})
m.title("item", "sliced_food")
m.lang[f"food.{m.id}.sliced"] = "Sliced %s"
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
# chopping recipes with a result of their own; every other food comes off the butcher block sliced, with no recipe
CHOPPING = {f"{m.id}:{w}": (w.removesuffix("_wheel"), 4) for w in WHEELS}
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
# the name Jade's own settings screen gives these lines
m.lang["config.jade.plugin_heirloomkitchen.block"] = "Heirloom Kitchen"
m.finish()
assert check_zfight.main() == 0, "faces share a plane and would flicker"
