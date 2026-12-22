"""Kitchen station models, built from vanilla block textures. Run from anywhere: python art/scripts/blocks.py"""
import io
import json
import zipfile
from pathlib import Path

from PIL import Image

ART = Path(__file__).resolve().parent.parent
JAR = zipfile.ZipFile(Path.home() / ".gradle/caches/fabric-loom/26.3/minecraft-client.jar")


def box(x0, y0, z0, x1, y1, z1, tex):
    faces = {f: {"texture": "#" + tex} for f in ("north", "south", "east", "west", "up", "down")}
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces}


def model(name, textures, elements):
    textures = {k: f"minecraft:block/{v}" for k, v in textures.items()}
    textures["particle"] = textures[next(iter(textures))]
    (ART / "models" / "blocks").mkdir(parents=True, exist_ok=True)
    (ART / "models" / "blocks" / f"{name}.json").write_text(
        json.dumps({"parent": "minecraft:block/block", "textures": textures, "elements": elements}, indent=1) + "\n", encoding="utf-8")


def legs(tex, height, inset=1, width=2):
    a, b = inset, 16 - inset - width
    return [box(x, 0, z, x + width, height, z + width, tex) for x in (a, b) for z in (a, b)]


def walls(tex, x0, y0, z0, x1, y1, z1, t=2):
    return [box(x0, y0, z0, x1, y0 + t, z1, tex), box(x0, y0 + t, z0, x1, y1, z0 + t, tex), box(x0, y0 + t, z1 - t, x1, y1, z1, tex),
            box(x0, y0 + t, z0 + t, x0 + t, y1, z1 - t, tex), box(x1 - t, y0 + t, z0 + t, x1, y1, z1 - t, tex)]


def station(name, textures, idle, busy=None):
    model(f"{name}_idle" if busy else name, textures, idle)
    if busy:
        model(f"{name}_busy", textures, idle + busy)


station("cutting_board", {"wood": "stripped_oak_log", "iron": "iron_block", "grip": "dark_oak_planks", "veg": "melon_side"},
        [box(2, 0, 4, 14, 1, 12, "wood"), box(10, 1, 10, 14, 2, 11, "iron"), box(6, 1, 10, 10, 2, 11, "grip")],
        [box(4, 1, 5, 9, 3, 8, "veg")])
station("stove", {"body": "smooth_stone", "top": "iron_block", "door": "furnace_front", "fire": "furnace_front_on", "knob": "coal_block"},
        [box(0, 0, 1, 16, 13, 16, "body"), box(0, 13, 0, 16, 14, 16, "top"), box(3, 14, 3, 7, 15, 7, "knob"), box(9, 14, 9, 13, 15, 13, "knob"),
         box(3, 2, 0, 13, 9, 1, "door")], [box(4, 3, -0.1, 12, 8, 0, "fire")])
station("cooking_pot", {"iron": "cauldron_side", "rim": "iron_block", "stew": "brown_mushroom_block"},
        walls("iron", 2, 0, 2, 14, 10, 14) + [box(0, 7, 6, 2, 8, 10, "rim"), box(14, 7, 6, 16, 8, 10, "rim")],
        [box(4, 2, 4, 12, 8, 12, "stew")])
station("oven", {"brick": "bricks", "dark": "coal_block", "fire": "campfire_fire", "bread": "hay_block_side", "stone": "smooth_stone"},
        [box(0, 0, 0, 16, 4, 16, "stone"), box(0, 4, 0, 3, 12, 16, "brick"), box(13, 4, 0, 16, 12, 16, "brick"), box(3, 4, 13, 13, 12, 16, "brick"),
         box(0, 12, 0, 16, 16, 16, "brick"), box(3, 4, 12, 13, 12, 13, "dark")],
        [box(4, 4, 8, 12, 6, 12, "fire"), box(5, 4, 3, 11, 7, 7, "bread")])
station("grill", {"stone": "cobblestone", "iron": "iron_block", "coal": "coal_block", "ember": "magma", "meat": "nether_wart_block"},
        walls("stone", 1, 0, 1, 15, 8, 15) + [box(3, 2, 3, 13, 4, 13, "coal")] + [box(x, 8, 2, x + 1, 9, 14, "iron") for x in (3, 6, 9, 12)],
        [box(3, 4, 3, 13, 5, 13, "ember"), box(4, 9, 4, 8, 11, 9, "meat"), box(9, 9, 8, 12, 11, 12, "meat")])
station("wood_smoker", {"wood": "spruce_planks", "log": "spruce_log", "iron": "iron_block", "dark": "coal_block", "fire": "campfire_fire"},
        legs("log", 3) + [box(2, 3, 2, 14, 14, 14, "wood"), box(1, 14, 1, 15, 15, 15, "log"), box(10, 15, 10, 13, 16, 13, "iron"),
                          box(5, 5, 1, 11, 12, 2, "dark")], [box(6, 5, 0.5, 10, 8, 1, "fire")])
station("fermenting_crock", {"clay": "brown_terracotta", "lid": "terracotta", "foam": "mushroom_stem"},
        [box(3, 0, 3, 13, 2, 13, "clay"), box(2, 2, 2, 14, 10, 14, "clay"), box(3, 10, 3, 13, 12, 13, "clay"), box(4, 12, 4, 12, 13, 12, "lid"),
         box(7, 13, 7, 9, 15, 9, "lid")], [box(2, 10, 6, 3, 12, 10, "foam"), box(10, 13, 6, 12, 14, 8, "foam")])
shelves = legs("post", 16, 0, 2) + [box(0, y, 0, 16, y + 1, 16, "wood") for y in (1, 8, 15)]
station("aging_rack", {"wood": "spruce_planks", "post": "stripped_spruce_log", "cheese": "yellow_terracotta", "meat": "red_terracotta"}, shelves,
        [box(2, 2, 3, 7, 5, 8, "cheese"), box(9, 2, 8, 14, 5, 13, "cheese"), box(4, 9, 5, 7, 14, 8, "meat"), box(10, 9, 9, 13, 14, 12, "meat")])
station("butter_churn", {"wood": "spruce_planks", "band": "iron_block", "handle": "stripped_oak_log", "butter": "yellow_concrete"},
        [box(4, 0, 4, 12, 11, 12, "wood"), box(3, 2, 3, 13, 3, 13, "band"), box(3, 8, 3, 13, 9, 13, "band"), box(5, 11, 5, 11, 12, 11, "wood"),
         box(7, 12, 7, 9, 16, 9, "handle")], [box(5, 12, 5, 11, 13, 11, "butter")])
station("cheese_press", {"wood": "oak_planks", "post": "stripped_oak_log", "iron": "iron_block", "curd": "mushroom_stem"},
        [box(1, 0, 3, 15, 3, 13, "wood"), box(1, 3, 6, 3, 16, 10, "post"), box(13, 3, 6, 15, 16, 10, "post"), box(3, 14, 6, 13, 16, 10, "post"),
         box(7, 10, 7, 9, 14, 9, "iron"), box(4, 9, 4, 12, 10, 12, "wood")], [box(5, 3, 5, 11, 9, 11, "curd")])
station("mixing_bowl", {"clay": "white_terracotta", "rim": "light_blue_terracotta", "dough": "birch_planks", "handle": "stripped_oak_log"},
        walls("clay", 3, 0, 3, 13, 7, 13) + [box(3, 7, 3, 13, 8, 4, "rim"), box(3, 7, 12, 13, 8, 13, "rim")],
        [box(5, 2, 5, 11, 6, 11, "dough"), box(9, 6, 7, 10, 13, 8, "handle")])
station("kettle", {"copper": "copper_block", "dark": "coal_block", "steam": "white_wool"},
        [box(4, 0, 4, 12, 7, 12, "copper"), box(5, 7, 5, 11, 8, 11, "copper"), box(7, 8, 7, 9, 9, 9, "dark"), box(12, 3, 7, 15, 4, 9, "copper"),
         box(14, 4, 7, 15, 7, 9, "copper"), box(3, 9, 7, 4, 11, 9, "dark"), box(3, 11, 7, 13, 12, 9, "dark"), box(12, 8, 7, 13, 11, 9, "dark")],
        [box(14, 8, 7, 16, 10, 9, "steam")])
station("still", {"copper": "copper_block", "pipe": "cut_copper", "stone": "smooth_stone", "glass": "glass", "spirit": "honey_block_top"},
        [box(1, 0, 3, 10, 3, 13, "stone"), box(2, 3, 4, 9, 10, 12, "copper"), box(3, 10, 5, 8, 12, 11, "copper"), box(5, 12, 7, 7, 15, 9, "pipe"),
         box(7, 14, 7, 14, 15, 9, "pipe"), box(13, 7, 7, 14, 14, 9, "pipe"), box(11, 0, 6, 16, 7, 11, "glass")], [box(12, 1, 7, 15, 5, 10, "spirit")])
station("curing_barrel", {"wood": "barrel_side", "top": "barrel_top", "open": "barrel_top_open", "salt": "calcite"},
        walls("wood", 2, 0, 2, 14, 14, 14), [box(4, 2, 4, 12, 12, 12, "salt")])
station("ice_box", {"wood": "birch_planks", "iron": "iron_block", "ice": "packed_ice", "trim": "stripped_birch_log"},
        [box(1, 0, 1, 15, 2, 15, "trim"), box(1, 2, 2, 15, 14, 15, "wood"), box(1, 14, 1, 15, 16, 15, "trim"), box(12, 7, 1, 13, 11, 2, "iron"),
         box(2, 9, 1.5, 4, 10, 2, "iron"), box(2, 3, 1.5, 4, 4, 2, "iron")], [box(3, 2, 1.4, 13, 3, 2, "ice")])
station("feast_table", {"wood": "dark_oak_planks", "leg": "stripped_dark_oak_log", "cloth": "red_wool", "plate": "quartz_block_top",
                        "food": "hay_block_side", "meat": "nether_wart_block"},
        legs("leg", 11, 1, 3) + [box(0, 11, 0, 16, 13, 16, "wood"), box(5, 13, 0, 11, 13.2, 16, "cloth")],
        [box(2, 13, 2, 6, 14, 6, "plate"), box(10, 13, 10, 14, 14, 14, "plate"), box(6, 13.2, 6, 11, 16, 10, "meat"), box(11, 13, 3, 14, 15, 6, "food")])
