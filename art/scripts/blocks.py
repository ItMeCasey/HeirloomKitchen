"""Kitchen block models: boxes with painted materials, baked into one atlas per block. python art/scripts/blocks.py

Writes art/models/blocks/<name>_{idle,busy}.json and art/textures/blocks/<name>.png. The front faces north."""
import itertools
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

ART = Path(__file__).resolve().parent.parent
PPU = 2  # texture pixels per model unit: 32 px a block
FACES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}

# name: (color, pattern)
MATERIALS = {
    "oak": ((168, 112, 64), "plank"), "oak_post": ((140, 90, 50), "post"), "dark": ((104, 66, 40), "plank"),
    "dark_post": ((82, 52, 32), "post"), "stave": ((150, 96, 52), "post"), "pale": ((196, 150, 96), "plank"),
    "endgrain": ((188, 130, 74), "endgrain"), "board": ((150, 100, 58), "plank"), "shingle": ((122, 76, 44), "plank"),
    "iron": ((66, 68, 78), "metal"), "black": ((34, 34, 40), "metal"), "steel": ((164, 170, 182), "metal"),
    "brass": ((212, 164, 66), "metal"), "copper": ((196, 106, 62), "metal"), "copper_hi": ((226, 140, 88), "metal"),
    "brick": ((168, 78, 58), "brick"), "stone": ((132, 130, 128), "cobble"), "marble": ((196, 196, 200), "speckle"),
    "soot": ((28, 24, 24), "speckle"), "coal": ((48, 40, 40), "cobble"),
    "ember": ((255, 128, 32), "fire"), "flame": ((255, 196, 64), "fire"),
    "mesh": ((70, 66, 66), "mesh"), "glass": ((200, 234, 244), "glass"), "ice": ((168, 214, 244), "speckle"),
    "cloth": ((168, 46, 44), "weave"), "linen": ((222, 210, 184), "weave"), "cream": ((232, 220, 192), "speckle"),
    "cheese": ((242, 184, 46), "speckle"), "cheese_in": ((250, 222, 122), "speckle"),
    "rind_red": ((170, 44, 40), "speckle"), "meat": ((150, 56, 44), "speckle"), "sausage": ((128, 52, 36), "speckle"),
    "ham": ((196, 110, 96), "speckle"), "bread": ((204, 142, 66), "speckle"), "crust": ((160, 98, 40), "speckle"),
    "fish": ((140, 154, 170), "speckle"), "apple": ((190, 40, 38), "speckle"), "green": ((92, 140, 56), "speckle"),
    "stoneware": ((214, 200, 170), "speckle"), "granite": ((138, 138, 144), "speckle"), "stripe": ((74, 108, 158), "speckle"), "batter": ((246, 224, 160), "speckle"),
    "carrot": ((232, 130, 36), "speckle"), "salt": ((236, 240, 244), "speckle"), "milk": ((240, 244, 248), "speckle"),
    "spice_red": ((186, 44, 30), "speckle"), "spice_gold": ((222, 160, 36), "speckle"), "spice_brown": ((132, 84, 46), "speckle"),
}
GLOWING = {"ember", "flame"}


def box(x0, y0, z0, x1, y1, z1, material):
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "material": material}


def shade(c, a):
    return tuple(max(0, min(255, int(v + a))) for v in c[:3])


def paint(material, w, h, rng):
    base, pattern = MATERIALS[material]
    image = Image.new("RGBA", (w, h))
    grain = 14 if pattern in ("speckle", "cobble", "endgrain") else 7
    for y in range(h):
        for x in range(w):
            image.putpixel((x, y), shade(base, rng.randint(-grain, grain)) + (255,))
    d = ImageDraw.Draw(image)

    def line(x0, y0, x1, y1, a):
        d.line([x0, y0, x1, y1], fill=shade(base, a) + (255,))

    if pattern == "glass":
        # mostly clear, so that what is inside shows: two edges and a glint
        d.rectangle([0, 0, w - 1, h - 1], fill=base + (36,))
        d.line([0, 0, 0, h - 1], fill=base + (170,))
        d.line([w - 1, 0, w - 1, h - 1], fill=base + (170,))
        d.point((w // 4, h // 2), fill=(255, 255, 255, 150))
        return image
    if pattern == "plank":
        for y in range(0, h, 7):
            line(0, y, w, y, -46)
            line(0, y + 1, w, y + 1, 20)
            for _ in range(w // 8):
                x = rng.randrange(w)
                line(x, y + rng.randint(2, 5), x + rng.randint(3, 8), y + rng.randint(2, 5), rng.choice((-24, 18)))
    elif pattern == "post":
        for x in range(0, w, 6):
            line(x, 0, x, h, -42)
            line(x + 1, 0, x + 1, h, 22)
            for _ in range(h // 8):
                y = rng.randrange(h)
                line(x + rng.randint(2, 4), y, x + rng.randint(2, 4), y + rng.randint(3, 7), -22)
    elif pattern == "endgrain":
        for y in range(0, h, 6):
            for x in range(0, w, 6):
                tone = 26 if (x // 6 + y // 6) % 2 else -30
                for yy in range(y, min(h, y + 6)):
                    for xx in range(x, min(w, x + 6)):
                        image.putpixel((xx, yy), shade(base, tone + rng.randint(-8, 8)) + (255,))
                d.rectangle([x + 2, y + 2, x + 3, y + 3], outline=shade(base, tone - 24) + (255,))
    elif pattern == "brick":
        for row, y in enumerate(range(0, h, 6)):
            d.line([0, y, w, y], fill=(186, 172, 158, 255))
            for x in range(row % 2 * 5, w, 10):
                d.line([x, y, x, y + 5], fill=(186, 172, 158, 255))
            line(0, y + 1, w, y + 1, 24)
    elif pattern == "cobble":
        for _ in range(w * h // 22 + 1):
            x, y = rng.randrange(w), rng.randrange(h)
            d.ellipse([x - 3, y - 2, x + 3, y + 2], fill=shade(base, rng.randint(-24, 28)) + (255,), outline=shade(base, -48) + (255,))
    elif pattern == "weave":
        for y in range(h):
            for x in range(y % 2, w, 2):
                image.putpixel((x, y), shade(base, -16) + (255,))
    elif pattern == "mesh":
        for y in range(h):
            for x in range(w):
                wire = (x + y) % 6 == 0 or (x - y) % 6 == 0
                image.putpixel((x, y), (150, 144, 138, 255) if wire else (0, 0, 0, 0))
    elif pattern == "fire":
        for y in range(h):
            for x in range(w):
                heat = (y / max(1, h - 1)) * 90 - 50 + rng.randint(-40, 40)
                image.putpixel((x, y), shade(base, heat) + (255,))
    if pattern in ("metal", "plank", "post", "speckle", "weave") and w > 2 and h > 2:
        k = 1.0 if pattern == "metal" else 0.6
        line(0, 0, w - 1, 0, int(44 * k))
        line(0, 0, 0, h - 1, int(26 * k))
        line(0, h - 1, w - 1, h - 1, int(-44 * k))
        line(w - 1, 0, w - 1, h - 1, int(-30 * k))
    if pattern == "metal" and w >= 14 and h >= 14:
        for x in (2, w - 4):
            for y in (2, h - 4):
                d.rectangle([x, y, x + 1, y + 1], fill=shade(base, -40) + (255,))
                d.point((x, y), fill=shade(base, 70) + (255,))
    return image


def face_size(e, face):
    return tuple(max(1, int(math.ceil((e["to"][i] - e["from"][i]) * PPU - 1e-6))) for i in FACES[face])


def bake(name, models):
    """One atlas for all of a block's models; faces of the same material and size share a patch."""
    keys = sorted({(e["material"], *face_size(e, f)) for elements in models.values() for e in elements for f in FACES},
                  key=lambda k: (-k[2], -k[1], k[0]))
    size = 64
    while True:
        spots, x, y, row = {}, 0, 0, 0
        for key in keys:
            _, w, h = key
            if x + w > size:
                x, y, row = 0, y + row, 0
            spots[key] = (x, y)
            x, row = x + w, max(row, h)
        if y + row <= size and max(k[1] for k in keys) <= size:
            break
        size *= 2
    atlas = Image.new("RGBA", (size, size))
    for (material, w, h), spot in spots.items():
        atlas.paste(paint(material, w, h, random.Random(f"{material}{w}x{h}")), spot)
    (ART / "textures/blocks").mkdir(parents=True, exist_ok=True)
    atlas.save(ART / f"textures/blocks/{name}.png")
    unit = 16 / size
    texture = f"heirloomkitchen:block/{name}"
    for model, elements in models.items():
        out = []
        for e in elements:
            faces = {}
            for f in FACES:
                w, h = face_size(e, f)
                x, y = spots[(e["material"], w, h)]
                faces[f] = {"uv": [x * unit, y * unit, (x + w) * unit, (y + h) * unit], "texture": "#atlas"}
            element = {"from": [round(v, 3) for v in e["from"]], "to": [round(v, 3) for v in e["to"]], "faces": faces}
            if "rotation" in e:
                element["rotation"] = e["rotation"]
            if e["material"] in GLOWING:
                element["light_emission"] = 15
            out.append(element)
        (ART / f"models/blocks/{model}.json").write_text(json.dumps(
            {"parent": "minecraft:block/block", "textures": {"atlas": texture, "particle": texture}, "elements": out},
            separators=(",", ":")) + "\n", encoding="utf-8")


def settle(elements):
    """Insets a face by 0.02 wherever two boxes share a plane, face the same way and overlap, which would flicker."""
    boxes = [{**e, "from": list(e["from"]), "to": list(e["to"])} for e in elements]
    for _ in range(40):
        moved = False
        for a, b in itertools.combinations([e for e in boxes if "rotation" not in e], 2):
            for axis in range(3):
                for end, step in (("from", 0.02), ("to", -0.02)):
                    if abs(a[end][axis] - b[end][axis]) < 1e-6 and all(
                            min(a["to"][o], b["to"][o]) - max(a["from"][o], b["from"][o]) > 1e-6 for o in range(3) if o != axis):
                        b[end][axis] = round(b[end][axis] + step, 3)
                        moved = True
        if not moved:
            return boxes
    raise ValueError("faces still share a plane")


# ---- shapes

def disc(cx, cz, r, y0, y1, material):
    """Three slabs that read as a round shape seen from above."""
    a, b = r * 0.45, r * 0.75
    return [box(cx - r, y0, cz - a, cx + r, y1, cz + a, material),
            box(cx - b, y0 + 0.02, cz - b, cx + b, y1 - 0.02, cz + b, material),
            box(cx - a, y0 + 0.04, cz - r, cx + a, y1 - 0.04, cz + r, material)]


def legs(material, y1, inset=1, width=2, y0=0):
    a, b = inset, 16 - inset - width
    return [box(x, y0, z, x + width, y1, z + width, material) for x in (a, b) for z in (a, b)]


def frame(x0, y0, x1, y1, z0, z1, material, t=1):
    """Four bars around an opening in the front."""
    return [box(x0, y0, z0, x1, y0 + t, z1, material), box(x0, y1 - t, z0, x1, y1, z1, material),
            box(x0, y0 + t, z0, x0 + t, y1 - t, z1, material), box(x1 - t, y0 + t, z0, x1, y1 - t, z1, material)]


# ---- the blocks: each returns (always there, added when in use)

def butcher_block():
    e = [box(0, 10, 0, 16, 14, 16, "endgrain"), box(0.5, 9, 0.5, 15.5, 10, 15.5, "dark")] + legs("dark_post", 9, 1, 2.5)
    e += [box(3.5, 6.5, 2, 12.5, 8.5, 3, "dark"), box(3.5, 6.5, 13, 12.5, 8.5, 14, "dark"),
          box(2, 2, 3.5, 3, 4, 12.5, "dark"), box(13, 2, 3.5, 14, 4, 12.5, "dark"), box(3, 2.5, 7, 13, 3.5, 9, "dark")]
    # knife rail with a cleaver on the right side
    e += [box(16, 11, 3, 16.4, 12, 13, "iron"), box(16.4, 7.5, 6, 16.8, 10.5, 10, "steel"), box(16.4, 10.5, 9, 16.8, 13, 10, "oak_post")]
    busy = [box(3, 14, 4, 7, 15, 8, "apple"), box(8, 14, 5, 9, 15.2, 9, "cream"), box(9.6, 14, 5, 10.6, 15, 9, "cream"),
            box(11, 14, 3, 13, 14.6, 5, "apple"), box(3, 14, 11, 10, 14.4, 13, "steel"), box(10, 14, 11.4, 13.5, 14.8, 12.6, "dark")]
    return e, busy


def stove():
    e = legs("black", 2, 0.5, 2) + [box(0.5, 2, 1, 15.5, 13, 15, "iron"), box(0, 13, 0, 16, 14, 16, "black"),
                                     box(0, 1.6, 0.6, 16, 2, 15.4, "black")]
    e += [box(1, 11.2, 0, 15, 11.8, 0.6, "brass"), box(2, 11.3, 0.6, 2.6, 11.7, 1, "brass"), box(13.4, 11.3, 0.6, 14, 11.7, 1, "brass")]
    e += frame(3, 3, 13, 10, 0.3, 1, "black") + [box(5, 8, 0, 11, 8.6, 0.3, "brass")]
    e += [box(4, 4, 0.6, 12, 5, 1, "iron"), box(4, 6, 0.6, 12, 6.6, 1, "iron")]
    for x in (1.5, 13):
        e += [box(x, 5, 0.4, x + 1.5, 6.5, 1, "brass"), box(x, 8, 0.4, x + 1.5, 9.5, 1, "brass")]
    for x in (4.5, 11.5):
        e += disc(x, 6, 2.8, 14, 14.5, "iron") + disc(x, 6, 1.4, 14.5, 14.8, "soot")
    e += disc(12, 13, 1.6, 14, 20, "black") + disc(12, 13, 2.1, 20, 21, "iron")
    e += [box(15.5, 4, 4, 15.8, 10, 12, "black"), box(0.2, 4, 4, 0.5, 10, 12, "black"), box(3, 3, 15, 13, 11, 15.4, "black")]
    busy = [box(4, 4.2, 0.65, 12, 5.8, 0.95, "ember"), box(5, 6.8, 0.7, 11, 8, 0.96, "flame")]
    busy += disc(4.5, 6, 2.2, 14.8, 15, "ember")
    return e, busy


def oven():
    e = [box(0, 0, 0, 16, 2, 16, "stone"), box(0.5, 2, 0.5, 15.5, 4, 15.5, "stone"), box(0, 4, 0, 16, 5, 16, "marble")]
    e += [box(1, 5, 1, 4, 12, 15, "brick"), box(12, 5, 1, 15, 12, 15, "brick"), box(4, 5, 12, 12, 12, 15, "brick"),
          box(4, 5, 11.5, 12, 12, 12, "soot")]
    # the arched mouth and dome, stepped
    e += [box(4, 10, 1, 5.5, 12, 12, "brick"), box(10.5, 10, 1, 12, 12, 12, "brick"), box(5.5, 11, 1, 10.5, 12, 12, "brick")]
    e += [box(1.5, 12, 1.5, 14.5, 14, 14.5, "brick"), box(3, 14, 3, 13, 15.5, 13, "brick"), box(5, 15.5, 5, 11, 16.5, 11, "brick")]
    e += [box(3.5, 5, 0.3, 4.3, 10.5, 1, "stone"), box(11.7, 5, 0.3, 12.5, 10.5, 1, "stone"), box(5, 11.2, 0.3, 11, 12.4, 1, "stone"),
          box(4.3, 10.2, 0.4, 5.6, 11.5, 1, "stone"), box(10.4, 10.2, 0.4, 11.7, 11.5, 1, "stone")]
    e += disc(11, 11, 1.6, 15, 19, "stone")
    busy = [box(4.5, 5, 9, 11.5, 6, 11.4, "coal"), box(5, 6, 10, 7, 8.5, 11, "flame"), box(7, 6, 10.2, 9, 9.5, 11.2, "ember"),
            box(9, 6, 10, 11, 8, 11, "flame")]
    return e, busy


def grill():
    e = [box(1, 0, 1, 15, 3, 15, "stone"), box(1, 3, 1, 3, 10, 15, "stone"), box(13, 3, 1, 15, 10, 15, "stone"),
         box(3, 3, 13, 13, 10, 15, "stone"), box(3, 3, 1, 13, 5, 3, "stone"), box(3, 3, 3, 13, 4, 13, "coal")]
    e += [box(0.5, 10, 0.5, 3.5, 11, 15.5, "marble"), box(12.5, 10, 0.5, 15.5, 11, 15.5, "marble"), box(3.5, 10, 13, 12.5, 11, 15.5, "marble")]
    e += [box(x, 9, 1, x + 0.6, 9.6, 13, "iron") for x in (3.4, 5.2, 7, 8.8, 10.6, 12)]
    e += [box(3, 8.6, 1.4, 13, 9, 2, "black"), box(3, 8.6, 11.8, 13, 9, 12.4, "black"), box(4, 7.5, 0.2, 12, 8.3, 1, "black")]
    busy = [box(3.5, 4, 3.5, 12.5, 5, 12.5, "ember"), box(5, 5, 6, 7, 6.5, 8, "flame")]
    return e, busy


def kitchen_counter():
    e = [box(1, 0, 2, 15, 1.5, 15, "black"), box(0.5, 1.5, 1, 15.5, 13, 16, "dark"), box(0, 13, 0, 16, 15, 16, "marble")]
    e += frame(1, 9, 15, 12.5, 0.4, 1, "oak", 0.6) + [box(1.6, 9.6, 0.7, 14.4, 11.9, 1, "oak"), box(6, 10.4, 0.1, 10, 11.2, 0.7, "brass")]
    for x0, x1, knob in ((1, 7.8, 6.4), (8.2, 15, 9)):
        e += frame(x0, 2, x1, 8.6, 0.4, 1, "oak", 0.8) + [box(x0 + 0.8, 2.8, 0.7, x1 - 0.8, 7.8, 1, "oak_post"),
                                                          box(knob, 5.5, 0.1, knob + 0.8, 7, 0.7, "brass")]
    e += [box(15.5, 3, 3, 15.8, 11, 14, "oak"), box(0.2, 3, 3, 0.5, 11, 14, "oak")]
    # what lies on the counter is drawn by the game
    return e, []


def cellar_barrel():
    e = [box(1, 0, 2, 3, 3, 14, "dark_post"), box(13, 0, 2, 15, 3, 14, "dark_post"), box(3, 1, 3, 13, 2, 4, "dark"),
         box(3, 1, 12, 13, 2, 13, "dark")]
    # lying along z: stacked slabs make the round end
    for z0, z1, grow, mat in ((1, 4, 0, "stave"), (4, 12, 0.6, "stave"), (12, 15, 0, "stave"),
                              (2.6, 3.8, 0.3, "iron"), (12.2, 13.4, 0.3, "iron")):
        for k, (w, y0, y1) in enumerate(((4, 2.6, 4), (5.6, 4, 6), (6.4, 6, 11), (5.6, 11, 13), (4, 13, 14.4))):
            e.append(box(8 - w - grow, y0 - (grow if k == 0 else 0), z0, 8 + w + grow, y1 + (grow if k == 4 else 0), z1, mat))
    e += [box(4, 5, 0.7, 12, 12, 1, "pale"), box(7.2, 5.5, -0.5, 8.8, 7, 0.7, "brass"), box(7.6, 4.4, -0.5, 8.4, 5.5, 0.1, "brass"),
          box(7.4, 7, -0.3, 8.6, 7.6, 0.3, "brass")]
    busy = [box(6.5, 14.4, 6.5, 9.5, 15.4, 9.5, "cream"), box(7.3, 15.4, 7.3, 8.7, 17, 8.7, "glass"), box(7.7, 3.2, -0.4, 8.3, 4.4, 0, "spice_red")]
    return e, busy


def wood_smoker():
    e = legs("dark_post", 2, 1.5, 2) + [box(1.5, 2, 2, 14.5, 3, 14.5, "dark"), box(2, 3, 12.5, 14, 25, 14, "dark"),
                                         box(2, 3, 2.5, 3.5, 25, 12.5, "dark"), box(12.5, 3, 2.5, 14, 25, 12.5, "dark")]
    e += [box(3.5, 3, 2.5, 12.5, 4, 12.5, "soot"), box(3.5, 24, 2.5, 12.5, 25, 12.5, "dark")]
    # firebox drawer below, smoking chamber above
    e += frame(2, 3, 14, 9, 1.6, 2.5, "oak", 1.2) + frame(2, 9, 14, 25, 1.6, 2.5, "oak", 1.2)
    # the chamber door: a framed pane, so what hangs inside shows, on two hinges with a latch across from them
    e += frame(3.3, 10.3, 12.7, 23.7, 1.3, 1.9, "dark", 1.1) + [box(4.4, 16.5, 1.4, 11.6, 17.3, 1.85, "dark"),
                                                              box(4.4, 11.4, 1.6, 11.6, 16.5, 1.7, "glass"), box(4.4, 17.3, 1.6, 11.6, 22.6, 1.7, "glass")]
    e += [box(2.2, y, 1.1, 4.2, y + 1.4, 1.28, "iron") for y in (12, 20.6)]
    e += [box(11.8, 16, 0.7, 12.5, 18, 1.28, "iron")]
    # the firebox door: iron bars over the coals
    e += frame(3.3, 4.3, 12.7, 7.7, 1.3, 1.9, "iron", 0.6) + [box(x, 4.9, 1.45, x + 0.5, 7.1, 1.75, "iron") for x in (5.1, 6.6, 8.1, 9.6, 11.1 - 0.3)]
    e += [box(2.2, 5.4, 1.1, 3.8, 6.6, 1.28, "black"), box(11.9, 5.5, 0.8, 12.4, 6.5, 1.28, "black")]
    # pitched roof: two boards tipped 22.5 degrees, with the gable ends filled under them
    for z0, z1 in ((2.1, 2.9), (12.8, 13.8)):
        for k in range(6):
            y = 25 + k * 0.5
            half = min(6.4, (27.9 - y) / math.tan(math.radians(22.5)))
            if half > 0.5:
                e.append(box(8 - half, y, z0, 8 + half, y + 0.5, z1, "dark"))
    # the two boards cross at the ridge, so one is a hair shorter at each end to keep their gable faces apart
    for x0, x1, angle, inset in ((-0.6, 8, 22.5, 0), (8, 16.6, -22.5, 0.02)):
        e.append({**box(x0, 28, 1 + inset, x1, 29, 15 - inset, "shingle"),
                  "rotation": {"origin": [8, 29, 8], "axis": "z", "angle": angle}})
    e += [box(7.2, 28.6, 0.8, 8.8, 29.4, 15.2, "dark_post")]
    e += [box(10.5, 26, 9, 13, 31, 11.5, "iron"), box(10, 31, 8.5, 13.5, 31.8, 12, "black")]
    e += [box(3.5, 21.6, 6.5, 12.5, 22.2, 7.1, "iron"), box(3.5, 9, 2.5, 12.5, 9.6, 12.5, "iron")]
    busy = [box(4, 4, 4, 12, 5, 11, "coal"), box(5, 5, 6, 7, 6.4, 8, "ember"), box(9, 5, 4, 11, 6, 6, "flame")]
    return e, busy


def still():
    e = [box(0.5, 0, 2, 10.5, 2, 14, "stone"), box(1.5, 2, 3, 9.5, 3, 13, "brick")]
    e += disc(5.5, 8, 4.4, 3, 5, "copper") + disc(5.5, 8, 5, 5, 9, "copper_hi") + disc(5.5, 8, 4.2, 9, 11, "copper")
    e += disc(5.5, 8, 5.2, 6.2, 6.9, "brass") + disc(5.5, 8, 2, 11, 13.5, "copper_hi") + disc(5.5, 8, 2.6, 13.5, 14.2, "brass")
    e += [box(5, 14.2, 7.5, 6, 16, 8.5, "copper"), box(6, 15, 7.5, 13.5, 16, 8.5, "copper"), box(12.5, 10, 7.5, 13.5, 15, 8.5, "copper")]
    e += disc(13, 8, 2.8, 0, 9, "stave") + disc(13, 8, 3, 1.5, 2.3, "iron") + disc(13, 8, 3, 6.5, 7.3, "iron")
    e += [box(11.6, 9, 6.6, 14.4, 9.6, 9.4, "copper"), box(12.6, 3.5, 3.5, 13.4, 4.3, 5.3, "brass")]
    e += [box(11.5, 0, 1, 14.5, 0.4, 4, "glass"), box(11.5, 0.4, 1, 14.5, 2.6, 4, "glass"), box(12.4, 2.6, 1.9, 13.6, 3.4, 3.1, "glass")]
    busy = [box(12.8, 2.8, 2.6, 13.2, 3.8, 3.4, "spice_gold"),
            box(2.5, 0.4, 1.6, 8.5, 1.8, 2, "ember")]
    return e, busy


def aging_rack():
    e = legs("dark_post", 32, 0, 1.6)
    for y in (1, 7, 13, 19, 25):
        e += [box(0.4, y, 0.6, 15.6, y + 0.8, 15.4, "oak")]
    e += [box(1.6, 30.5, 0.2, 14.4, 31.5, 1.2, "dark"), box(1.6, 30.5, 14.8, 14.4, 31.5, 15.8, "dark")]
    # what ages on the shelves is drawn by the game
    return e, []


def ice_box():
    e = legs("dark_post", 1.5, 1, 2) + [box(1, 1.5, 2, 15, 29, 15, "pale"), box(0.5, 1.5, 1.5, 15.5, 2.5, 15.5, "oak"),
                                        box(0.5, 29, 1, 15.5, 31, 15.5, "oak"), box(2, 31, 2.5, 14, 32, 14, "dark")]
    e += frame(1.5, 16, 14.5, 28.5, 1.2, 2, "oak", 1) + frame(1.5, 3, 14.5, 15, 1.2, 2, "oak", 1)
    e += [box(11.5, 18, 0.4, 12.5, 23, 2, "steel"), box(11.5, 8, 0.4, 12.5, 13, 2, "steel")]
    e += [box(1.6, y, 0.8, 2.8, y + 1, 1.2, "iron") for y in (4, 13, 17, 27)]
    e += [box(15, 3, 3, 15.3, 27, 14, "oak"), box(0.7, 3, 3, 1, 27, 14, "oak")]
    busy = [box(3, 2.5, 0.9, 6, 3.6, 2, "ice"), box(6.5, 2.5, 1.1, 8.5, 4.2, 2, "ice"), box(9, 2.5, 0.8, 12, 3.3, 2, "ice"),
            box(4, 15, 0.9, 5, 16, 2, "ice"), box(10, 15, 0.8, 12.5, 16, 2, "ice")]
    return e, busy


def feast_table():
    e = legs("dark_post", 11, 1, 2.6) + [box(0, 11, 0, 16, 13, 16, "dark"), box(3.6, 2.5, 7, 12.4, 4, 9, "dark"),
                                         box(1.5, 2.5, 3.6, 3.1, 4, 12.4, "dark"), box(12.9, 2.5, 3.6, 14.5, 4, 12.4, "dark")]
    e += [box(4.5, 13, -0.2, 11.5, 13.2, 16.2, "cloth"), box(4.5, 9, -0.4, 11.5, 13.2, -0.2, "cloth"),
          box(4.5, 9, 16.2, 11.5, 13.2, 16.4, "cloth")]
    busy = disc(8, 8, 3.2, 13.2, 13.7, "steel")
    busy += [box(2, 13, 12, 3, 15.5, 13, "brass"), box(2.2, 15.5, 12.2, 2.8, 16.6, 12.8, "flame")]
    return e, busy


def larder():
    e = legs("dark_post", 1.5, 1, 2) + [box(1, 1.5, 2.5, 2, 30, 15, "oak_post"), box(14, 1.5, 2.5, 15, 30, 15, "oak_post"),
                                        box(2, 1.5, 14, 14, 30, 15, "dark"), box(2, 1.5, 2.5, 14, 2.5, 14, "dark"),
                                        box(0.5, 30, 1.5, 15.5, 31, 15.5, "oak"), box(1.5, 31, 2.5, 14.5, 32, 14.5, "dark")]
    e += [box(2, y, 3, 14, y + 0.6, 14, "board") for y in (8, 14, 20, 25)]
    closed = []
    for x0, x1, h in ((2, 7.95, 6.6), (8.05, 14, 8.6)):
        closed += frame(x0, 2, x1, 30, 1.8, 2.8, "oak", 1) + [box(x0 + 1, 15, 1.9, x1 - 1, 16.2, 2.7, "oak"),
                                                             box(x0 + 1, 16.2, 2.2, x1 - 1, 29, 2.5, "mesh"),
                                                             box(x0 + 1, 3, 2.2, x1 - 1, 15, 2.5, "oak_post"),
                                                             box(h, 14, 1.2, h + 0.8, 18, 1.8, "iron")]
    for x in (2.2, 13):
        closed += [box(x, y, 1.5, x + 0.8, y + 1.4, 1.8, "iron") for y in (5, 26)]
    # open: the doors swung out to the sides, shelves stocked
    stocked = [box(1.2, 2, -3, 2, 30, 2.5, "oak"), box(14, 2, -3, 14.8, 30, 2.5, "oak"),
               box(2.6, 2.5, 5, 6, 6.5, 9, "linen"), box(7, 2.5, 6, 10, 6, 10, "linen"), box(10.5, 2.5, 4, 13.5, 5, 7, "crust")]
    stocked += disc(5.2, 6.5, 2.6, 8.6, 11.5, "cheese") + disc(11, 7, 2.2, 8.6, 11, "rind_red")
    stocked += [box(x, 14.6, 4, x + 2, 17.6, 6, m) for x, m in ((2.8, "spice_red"), (6, "spice_gold"), (9.2, "green"))]
    stocked += [box(x, 20.6, 4, x + 1.8, 23, 5.8, m) for x, m in ((2.8, "spice_brown"), (5.2, "green"), (7.6, "cream"), (10.6, "salt"))]
    stocked += [box(x, 25.6, 4, x + 2.6, 28, 7, m) for x, m in ((3, "bread"), (9, "crust"))]
    stocked += [box(x, 21, 9, x + 1, 25, 10, "sausage") for x in (4, 7.5, 11)]
    return e, closed, stocked


def spice_rack():
    e = [box(1, 1, 15, 15, 15, 16, "dark"), box(0, 0, 11, 1.2, 16, 16, "oak_post"), box(14.8, 0, 11, 16, 16, 16, "oak_post")]
    for y in (0.5, 5.5, 10.5):
        e += [box(1.2, y, 11, 14.8, y + 0.8, 15, "oak"), box(1.2, y + 1.8, 11, 14.8, y + 2.4, 11.5, "oak")]
    e += [box(1.2, 15, 11, 14.8, 16, 15, "oak")]
    # the jars on the shelves are the ones stored in it, drawn by the game, so the rack in use looks like the empty one
    return e, []


# wheel name: (rind, inside)
WHEELS = {
    "cheddar": ((240, 140, 20), (250, 176, 44)), "gouda": ((180, 32, 36), (250, 198, 56)), "swiss": ((240, 190, 50), (250, 220, 110)),
    "parmesan": ((196, 148, 84), (240, 214, 150)), "brie": ((236, 236, 232), (248, 226, 150)), "camembert": ((230, 230, 224), (244, 218, 140)),
    "blue_cheese": ((216, 206, 170), (228, 224, 196)), "provolone": ((236, 204, 110), (248, 226, 150)), "havarti": ((236, 216, 156), (248, 232, 180)),
    "monterey_jack": ((240, 230, 196), (248, 242, 216)), "colby": ((236, 140, 24), (250, 190, 70)), "pepper_jack": ((236, 220, 170), (246, 236, 200)),
    "gruyere": ((168, 120, 40), (232, 190, 80)), "manchego": ((84, 72, 56), (238, 214, 140)), "pecorino": ((40, 36, 36), (236, 212, 136)),
    "muenster": ((226, 112, 20), (248, 220, 170)), "edam": ((194, 30, 34), (248, 208, 90)), "stilton": ((188, 170, 128), (232, 226, 196)),
    "smoked_gouda": ((110, 60, 30), (220, 162, 68)), "sheep_cheese": ((216, 200, 164), (244, 236, 208)),
}


# Wheels are built from half-unit rows that trace a circle. Textures run across the rows (by position on top, by angle
# round the side) and the lighting is painted in, so the steps do not read as strips.
STEP = 0.5
HEIGHT = 6


def rows(cx, cz, r, inside=lambda x, z: True):
    """Runs of cells along x, one per row, whose centers are in the circle and pass the test."""
    for k in range(int(2 * r / STEP)):
        z = cz - r + k * STEP
        run = None
        for i in range(int(2 * r / STEP) + 1):
            x = cx - r + i * STEP
            mx, mz = x + STEP / 2, z + STEP / 2
            keep = (mx - cx) ** 2 + (mz - cz) ** 2 <= r * r + 0.3 and inside(mx, mz)
            if keep and run is None:
                run = x
            elif not keep and run is not None:
                yield round(run, 2), round(z, 2), round(x, 2), round(z + STEP, 2)
                run = None


def part(x0, z0, x1, z1, y0, y1, kind, center, cut=()):
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "kind": kind, "center": center, "cut": set(cut)}


def wheel():
    """The board, the whole cheese, and the cheese with one, two and three quarters taken; a wedge lies where they were."""
    mid = (8, 8)
    board = [part(*run, 0, 1.2, "board", mid) for run in rows(8, 8, 7.5)]
    whole = [part(*run, 1.2, 1.2 + HEIGHT, "cheese", mid) for run in rows(8, 8, 6)]
    tip = (9, 7)

    def in_wedge(x, z):
        a = math.degrees(math.atan2(tip[1] - z, x - tip[0]))
        return 18 <= a <= 72

    wedge = []
    for x0, z0, x1, z1 in rows(*tip, 5.5, in_wedge):
        flat = [f for f, (px, pz) in (("west", (x0 - STEP / 2, z0 + STEP / 2)), ("east", (x1 + STEP / 2, z0 + STEP / 2)),
                                     ("south", ((x0 + x1) / 2, z1 + STEP / 2)), ("north", ((x0 + x1) / 2, z0 - STEP / 2)))
                if math.hypot(px - tip[0], pz - tip[1]) < 5]
        wedge.append(part(x0, z0, x1, z1, 1.2, 1.2 + HEIGHT, "cheese", tip, flat))
    # quarters go north east, south east, then south west
    quarters = (lambda x, z: x > 8 and z < 8, lambda x, z: x > 8 and z > 8, lambda x, z: x < 8 and z > 8)
    cuts = []
    for taken in range(1, 4):
        def gone(x, z):
            return (x - 8) ** 2 + (z - 8) ** 2 <= 36.3 and any(q(x, z) for q in quarters[:taken])

        left = []
        for x0, z0, x1, z1 in rows(8, 8, 6, lambda x, z: not any(q(x, z) for q in quarters[:taken])):
            across = [x0 + STEP / 2 + i * STEP for i in range(int(round((x1 - x0) / STEP)))]
            flat = [f for f, points in (("west", [(x0 - STEP / 2, z0 + STEP / 2)]), ("east", [(x1 + STEP / 2, z0 + STEP / 2)]),
                                        ("south", [(x, z1 + STEP / 2) for x in across]), ("north", [(x, z0 - STEP / 2) for x in across]))
                    if any(gone(*p) for p in points)]
            left.append(part(x0, z0, x1, z1, 1.2, 1.2 + HEIGHT, "cheese", mid, flat))
        cuts.append(left + wedge)
    return board, whole, cuts


def noisy(color, w, h, rng, level=lambda x, y: 1.0, grain=5):
    image = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            k, n = level(x, y), rng.randint(-grain, grain)
            image.putpixel((x, y), tuple(max(0, min(255, int(c * k + n))) for c in color) + (255,))
    return image


# face: the axis it is across, and which end of the box it is on
SIDES = {"west": (0, "from"), "east": (0, "to"), "down": (1, "from"), "up": (1, "to"), "north": (2, "from"), "south": (2, "to")}


def split_rows(elements):
    """Cuts each row wherever a row against it starts or ends, so that every face is either wholly hidden or wholly seen."""
    def meet(a, b, i):
        return a["from"][i] <= b["to"][i] and b["from"][i] <= a["to"][i]

    out = []
    for e in elements:
        x0, x1 = e["from"][0], e["to"][0]
        cuts = sorted({x0, x1} | {x for o in elements if meet(e, o, 1) and meet(e, o, 2)
                                  for x in (o["from"][0], o["to"][0]) if x0 < x < x1})
        for a, b in zip(cuts, cuts[1:]):
            out.append({**e, "from": [a, *e["from"][1:]], "to": [b, *e["to"][1:]]})
    return out


def hidden(element, face, others):
    """Whether another box lies against this face and covers all of it. The crack overlay draws hidden faces, and they show
    through as stripes where the rows meet, so the model leaves them out."""
    axis, end = SIDES[face]
    against = "to" if end == "from" else "from"
    return any(abs(o[against][axis] - element[end][axis]) < 1e-6 and all(
        o["from"][i] <= element["from"][i] + 1e-6 and o["to"][i] >= element["to"][i] - 1e-6 for i in range(3) if i != axis)
        for o in others)


def bake_wheel(name, rind, inside, models):
    rng = random.Random(name)
    wood = MATERIALS["board"][0]
    atlas = Image.new("RGBA", (64, 64))

    def rim(x, y):
        d = math.hypot(x - 15.5, y - 15.5)
        return 0.84 if d > 10.5 else 1.08 if d > 9 else 1.0

    atlas.paste(noisy(rind, 32, 32, rng, rim), (0, 0))
    atlas.paste(noisy(wood, 32, 32, rng, lambda x, y: 0.72 if y % 6 == 0 else 1.0, 8), (32, 0))
    # round the side: 64 columns of angle, lit from the front left
    for row, color, high in ((32, rind, 12), (44, wood, 3)):
        atlas.paste(noisy(color, 64, high, rng,
                          lambda x, y: (0.76 + 0.2 * math.cos(x / 64 * math.tau - math.radians(235))) * (1.06 if y == 0 else 0.9 if y == high - 1 else 1.0),
                          3), (0, row))
    atlas.paste(noisy(inside, 24, 12, rng, lambda x, y: 0.94 if y in (0, 11) else 1.0), (0, 48))
    atlas.paste(noisy(inside, 24, 12, rng, lambda x, y: 0.82 if y in (0, 11) else 0.86), (24, 48))
    atlas.save(ART / f"textures/blocks/{name}.png")
    unit = 16 / 64
    texture = f"heirloomkitchen:block/{name}"

    def uv(x0, y0, x1, y1):
        return {"uv": [round(v * unit, 4) for v in (x0, y0, x1, y1)], "texture": "#atlas"}

    for model, elements in models.items():
        out = []
        rows_whole, elements = elements, split_rows(elements)
        for e in elements:
            (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
            board = e["kind"] == "board"
            ox = 32 if board else 0
            faces = {"up": uv(ox + 2 * x0, 2 * z0, ox + 2 * x1, 2 * z1), "down": uv(ox + 2 * x0, 2 * z0, ox + 2 * x1, 2 * z1)}
            for f, (px, pz) in (("north", ((x0 + x1) / 2, z0)), ("south", ((x0 + x1) / 2, z1)),
                                ("west", (x0, (z0 + z1) / 2)), ("east", (x1, (z0 + z1) / 2))):
                if f in e["cut"]:
                    along = x0 if f in ("north", "south") else z0
                    ix = (0 if f in ("east", "west") else 24) + along % 8 * 2
                    faces[f] = uv(ix, 48, min(ix + 2 * max(x1 - x0 if f in ("north", "south") else z1 - z0, 0.5), 48), 60)
                    continue
                angle = math.atan2(pz - e["center"][1], px - e["center"][0]) % math.tau
                column = min(63, int(angle / math.tau * 64))
                faces[f] = uv(column, 44 if board else 32, column + 1, 47 if board else 44)
            faces = {f: uv_of for f, uv_of in faces.items() if not hidden(e, f, rows_whole + elements)}
            if faces:
                out.append({"from": e["from"], "to": e["to"], "shade_direction_override": "up", "faces": faces})
        (ART / f"models/blocks/{model}.json").write_text(json.dumps(
            {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"atlas": texture, "particle": texture},
             "elements": out}, separators=(",", ":")) + "\n", encoding="utf-8")


# ---- tools that stand on the kitchen counter, drawn from the counter's top (y 0) and lowered onto it

def mixing_bowl():
    e = disc(8, 8, 3.2, 0, 1, "stoneware")
    # an open round wall in two courses, a blue stripe between them
    for y0, y1, grow, material in ((1, 3, 0, "stoneware"), (3, 4, 0.5, "stripe"), (4, 5.4, 0.8, "stoneware")):
        r = 3.6 + grow
        e += [box(8 - r * 0.6, y0, 8 - r, 8 + r * 0.6, y1, 8 - r + 1.2, material),
              box(8 - r * 0.6, y0, 8 + r - 1.2, 8 + r * 0.6, y1, 8 + r, material),
              box(8 - r, y0, 8 - r * 0.6, 8 - r + 1.2, y1, 8 + r * 0.6, material),
              box(8 + r - 1.2, y0, 8 - r * 0.6, 8 + r, y1, 8 + r * 0.6, material)]
        for x in (8 - r * 0.6 - 0.6, 8 + r * 0.6 - 0.8):
            for z in (8 - r * 0.6 - 0.6, 8 + r * 0.6 - 0.8):
                e.append(box(x, y0 + 0.02, z, x + 1.4, y1 - 0.02, z + 1.4, material))
    busy = disc(8, 8, 3.1, 1.02, 3.4, "batter")
    return e, busy


def butter_churn():
    e = disc(8, 8, 4, 0, 3, "stave") + disc(8, 8, 3.5, 3, 7, "stave") + disc(8, 8, 3, 7, 10, "stave")
    e += disc(8, 8, 4.2, 0.8, 1.6, "iron") + disc(8, 8, 3.7, 4.6, 5.4, "iron") + disc(8, 8, 3.2, 8.4, 9.2, "iron")
    e += disc(8, 8, 2.6, 10, 10.8, "pale") + disc(8, 8, 1.2, 10.8, 11.5, "dark")
    up = [box(7.4, 11.5, 7.4, 8.6, 15.2, 8.6, "pale"), box(6.2, 15.2, 7.2, 9.8, 16, 8.8, "oak")]
    down = [box(7.4, 11.5, 7.4, 8.6, 12.4, 8.6, "pale"), box(6.2, 12.4, 7.2, 9.8, 13.2, 8.8, "oak")]
    return e, up, down


def cheese_press():
    e = [box(2, 0, 3, 14, 1.5, 13, "oak"), box(3, 1.5, 7, 4.6, 12.5, 9, "dark_post"), box(11.4, 1.5, 7, 13, 12.5, 9, "dark_post"),
         box(2.6, 12.5, 6.8, 13.4, 14, 9.2, "dark")]
    up = disc(8, 8, 3.5, 6.5, 7.5, "board") + [box(7.3, 7.5, 7.3, 8.7, 12.5, 8.7, "iron"), box(7.3, 14, 7.3, 8.7, 15.6, 8.7, "iron"),
                                               box(4.5, 15.6, 7.6, 11.5, 16.4, 8.4, "iron")]
    down = disc(8, 8, 3.5, 4.5, 5.5, "board") + [box(7.3, 5.5, 7.3, 8.7, 12.5, 8.7, "iron"), box(7.3, 14, 7.3, 8.7, 14.4, 8.7, "iron"),
                                                 box(4.5, 14.4, 7.6, 11.5, 15.2, 8.4, "iron")]
    return e, up, down


def mortar_and_pestle():
    # a thick stone bowl on a narrow foot, grain in it, the pestle leaning at rest or held upright and ground down
    e = disc(8, 8, 2.6, 0, 1.2, "granite")
    for y0, y1, r in ((1.2, 3, 2.9), (3, 5.2, 3.4)):
        e += [box(8 - r * 0.6, y0, 8 - r, 8 + r * 0.6, y1, 8 - r + 1.4, "granite"),
              box(8 - r * 0.6, y0, 8 + r - 1.4, 8 + r * 0.6, y1, 8 + r, "granite"),
              box(8 - r, y0, 8 - r * 0.6, 8 - r + 1.4, y1, 8 + r * 0.6, "granite"),
              box(8 + r - 1.4, y0, 8 - r * 0.6, 8 + r, y1, 8 + r * 0.6, "granite")]
        for x in (8 - r * 0.6 - 0.6, 8 + r * 0.6 - 0.8):
            for z in (8 - r * 0.6 - 0.6, 8 + r * 0.6 - 0.8):
                e.append(box(x, y0 + 0.02, z, x + 1.4, y1 - 0.02, z + 1.4, "granite"))
    e += disc(8, 8, 1.8, 1.22, 2.4, "board")
    # the pestle is a short stack of steps, so that it leans without a rotated box
    up = [box(8.4, 2.4, 7.2, 10, 3.8, 8.8, "pale"), box(9.2, 3.8, 7.4, 10.4, 5.4, 8.6, "pale"),
          box(9.8, 5.4, 7.4, 11, 7, 8.6, "pale"), box(10.4, 7, 7.4, 11.6, 8, 8.6, "pale")]
    down = [box(6.4, 2.4, 7.2, 8, 3.6, 8.8, "pale"), box(6.6, 3.6, 7.4, 7.8, 8.6, 8.6, "pale")]
    return e, up, down


COUNTER_TOOLS = (mixing_bowl, butter_churn, cheese_press, mortar_and_pestle)


def lowered(elements):
    return [{**e, "from": [e["from"][0], e["from"][1] - 1, e["from"][2]], "to": [e["to"][0], e["to"][1] - 1, e["to"][2]]}
            for e in elements]


STATIONS = (butcher_block, stove, oven, grill, kitchen_counter, cellar_barrel, wood_smoker, still, aging_rack, ice_box, feast_table,
            larder, spice_rack)


def main():
    out = ART / "models/blocks"
    out.mkdir(parents=True, exist_ok=True)
    for folder in (out, ART / "textures/blocks"):
        for old in folder.glob("*"):
            old.unlink()
    for build in STATIONS:
        name, parts = build.__name__, build()
        idle = parts[0] + parts[1] if len(parts) == 3 else parts[0]
        busy = parts[0] + parts[-1]
        bake(name, {f"{name}_idle": settle(idle), f"{name}_busy": settle(busy)})
    for build in COUNTER_TOOLS:
        name, parts = build.__name__, build()
        idle = parts[0] + parts[1] if len(parts) == 3 else parts[0]
        busy = parts[0] + parts[-1]
        bake(name, {f"{name}_idle": settle(lowered(idle)), f"{name}_busy": settle(lowered(busy))})
    board, whole, cuts = wheel()
    for cheese, (rind, inside) in WHEELS.items():
        looks = {"idle": whole, "busy": cuts[0], "cut2": cuts[1], "cut3": cuts[2]}
        bake_wheel(f"{cheese}_wheel", rind, inside, {f"{cheese}_wheel_{look}": board + rest for look, rest in looks.items()})


if __name__ == "__main__":
    main()
