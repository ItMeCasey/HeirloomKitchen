"""Writes every recipe, tag, loot table, trade and food value from docs/RECIPES.md. Run through gen_assets.py."""
import json
import re

from PIL import Image

from assetlib import ART, ROOT

ID = "heirloomkitchen"
ORCHARDS, FIELDS, PASTURES = "heirloomorchards", "heirloomfields", "heirloompastures"


def mc(*names):
    return [f"minecraft:{n}" for n in names]


def o(*names):
    return [f"{ORCHARDS}:{n}" for n in names]


def f(*names):
    return [f"{FIELDS}:{n}" for n in names]


def p(*names):
    return [f"{PASTURES}:{n}" for n in names]


def k(*names):
    return [f"{ID}:{n}" for n in names]


def c(*names):
    """Common tags other farming mods fill in."""
    return [f"#c:{n}" for n in names]


# what each name in docs/RECIPES.md stands for
INGREDIENTS = {
    "milk": mc("milk_bucket") + p("cow_milk_bottle"),
    "goat milk bottle": p("goat_milk_bottle"), "sheep milk bottle": p("sheep_milk_bottle"), "buffalo milk bottle": p("buffalo_milk_bottle"),
    "water": mc("water_bucket"), "sugar": mc("sugar"), "egg": ["#minecraft:eggs"] + p("duck_egg", "goose_egg", "turkey_egg", "quail_egg", "blue_egg", "brown_egg", "speckled_egg"),
    "honey": mc("honey_bottle") + p("buckwheat_honey", "clover_honey", "lavender_honey", "orchard_honey", "wildflower_honey"),
    "bread": mc("bread") + k("sourdough", "rye_bread", "oat_bread"),
    "wheat": mc("wheat"), "apple": mc("apple") + o("green_apple", "yellow_apple", "russet_apple", "crab_apple"),
    "carrot": mc("carrot") + f("purple_carrot"), "potato": mc("potato"),
    "beetroot": mc("beetroot"), "pumpkin": mc("pumpkin"), "cocoa": mc("cocoa_beans"),
    "sweet berries": mc("sweet_berries"), "kelp": mc("kelp", "dried_kelp"),
    "mushroom": mc("brown_mushroom", "red_mushroom") + f("white_button", "golden_oyster", "lions_mane", "shiitake") + c("mushrooms"),
    "porkchop": mc("porkchop"), "beef": mc("beef"),
    "chicken": mc("chicken"), "mutton": mc("mutton") + p("raw_goat"),
    "cooked porkchop": mc("cooked_porkchop"), "cooked chicken": mc("cooked_chicken"), "cooked beef": mc("cooked_beef"),
    "salmon": mc("salmon"), "cod": mc("cod"),
    "any fish": mc("cod", "salmon", "tropical_fish") + p("raw_trout", "raw_carp", "raw_perch", "raw_tilapia", "raw_catfish"),
    "cooked any fish": mc("cooked_cod", "cooked_salmon"),
    "salt": k("salt", "salt_jar") + c("dusts/salt"), "salt block": p("salt_block"),
    "cloves": k("cloves", "ground_cloves", "clove_jar"), "ground nutmeg": k("nutmeg", "ground_nutmeg", "nutmeg_jar"),
    "paprika": k("paprika", "paprika_jar"), "cumin jar": k("cumin_jar", "ground_cumin", "cumin_seeds"),
    "ground cinnamon": o("ground_cinnamon") + k("cinnamon_jar"), "dried ginger": f("dried_ginger") + k("ginger_jar"),
    "dried herbs": f("dried_herbs") + k("dried_herbs_jar"), "black pepper": f("ground_black_pepper", "black_pepper") + k("black_pepper_jar"),
    "turmeric powder": f("turmeric_powder") + k("turmeric_jar"), "saffron": f("dried_saffron", "saffron") + k("saffron_jar"),
    "lemon juice": o("lemon_juice", "lemon"), "olive oil": o("olive_oil") + c("oils/olive"), "maple syrup": o("maple_syrup"),
    "apple cider": o("apple_cider"), "banana bunch": o("banana_bunch"), "coconut": o("coconut"), "date": o("date"), "fig": o("fig"),
    "lemon": o("lemon"), "lime": o("lime"), "orange": o("orange"), "peach": o("peach"), "pear": o("pear"), "plum": o("plum"),
    "apricot": o("apricot"), "mango": o("mango"), "olive": o("olive"), "sour cherry": o("sour_cherry"),
    "dried apple": o("dried_apple"), "dried apricot": o("dried_apricot"),
    "shelled almond": o("shelled_almond"), "shelled hazelnut": o("shelled_hazelnut"), "shelled pecan": o("shelled_pecan"),
    "shelled pistachio": o("shelled_pistachio"), "shelled walnut": o("shelled_walnut"),
    "any nut": o("shelled_almond", "shelled_chestnut", "shelled_hazelnut", "shelled_pecan", "shelled_pistachio", "shelled_walnut") + c("nuts"),
    "roasted coffee beans": o("roasted_coffee_beans"),
    "soybean": f("soybean"), "cornmeal": f("cornmeal"), "rolled oats": f("rolled_oats"), "rye flour": f("rye_flour"),
    "buckwheat flour": f("buckwheat_flour"), "white rice": f("white_rice"), "rice": f("rice"), "barley": f("barley"), "hops": f("dried_hops", "hops"),
    "cured vanilla": f("cured_vanilla"), "dried tea": f("dried_tea"), "tea": f("tea"), "mint": f("mint"), "basil": f("basil"),
    "rosemary": f("rosemary"), "sage": f("sage"), "thyme": f("thyme"), "shiitake": f("shiitake"), "quinoa": f("quinoa"),
    "raisins": f("raisins"), "empty pouch": f("empty_pouch"),
    "strawberry": f("strawberry", "pineberry") + c("fruits/strawberry"), "blueberry": f("blueberry") + c("fruits/blueberry"),
    "raspberry": f("raspberry") + c("fruits/raspberry"), "grape": f("grape") + c("fruits/grape"),
    "tomato": f("tomato", "striped_tomato") + c("crops/tomato"), "onion": f("onion") + c("crops/onion"),
    "garlic": f("garlic") + c("crops/garlic"), "chili": f("chili", "ghost_pepper", "chili_powder") + k("chili_flakes_jar") + c("crops/chili_pepper"),
    "cabbage": f("cabbage", "giant_cabbage") + c("crops/cabbage"), "lettuce": f("lettuce", "giant_lettuce") + c("crops/lettuce"),
    "spinach": f("spinach") + c("crops/spinach"), "cucumber": f("cucumber") + c("crops/cucumber"), "radish": f("radish") + c("crops/radish"),
    "turnip": f("turnip") + c("crops/turnip"), "leek": f("leek") + c("crops/leek"), "celery": f("celery") + c("crops/celery"),
    "corn": f("corn", "glass_gem_corn") + c("crops/corn"), "peas": f("peas") + c("crops/peas"), "beans": f("beans") + c("crops/bean"),
    "pepper": f("pepper") + c("crops/bell_pepper"),
    "snail": p("snail"), "tallow": p("tallow"), "marrow bones": p("marrow_bones"),
    "raw venison": p("raw_venison"), "raw turkey": p("raw_turkey"), "raw duck": p("raw_duck"), "raw goose": p("raw_goose"),
    "raw crayfish": p("raw_crayfish"), "raw trout": p("raw_trout"), "raw catfish": p("raw_catfish"),
}
INGREDIENTS["any fruit"] = (mc("apple", "sweet_berries", "glow_berries", "melon_slice")
                            + INGREDIENTS["apple"] + o("apricot", "avocado", "banana_bunch", "date", "fig", "grapefruit", "lemon", "lime", "mango", "mulberry",
                                                       "orange", "peach", "pear", "persimmon", "plum", "pomegranate", "pomegranate_split", "sour_cherry", "sweet_cherry")
                            + f("strawberry", "blueberry", "raspberry", "grape", "pineapple", "cantaloupe", "moon_melon", "pineberry") + c("fruits"))
INGREDIENTS["any fruit juice"] = (o("apple_juice", "apricot_juice", "cherry_juice", "grapefruit_juice", "lemon_juice", "lime_juice", "mango_juice",
                                    "mulberry_juice", "orange_juice", "peach_juice", "pear_juice", "plum_juice", "pomegranate_juice")
                                  + k("apple_juice_glass", "grape_juice_glass", "orange_juice_glass"))
INGREDIENTS["any seed"] = mc("wheat_seeds", "beetroot_seeds", "pumpkin_seeds", "melon_seeds") + c("seeds")

# items of ours that are ingredients under their own name
OWN = ("curds butter cream jug yogurt cream cheese cottage cheese ricotta goat cheese gouda cheddar parmesan string cheese gruyere swiss "
       "monterey jack colby provolone brie blue cheese feta buffalo mozzarella")
for name in ("curds", "butter", "cream jug", "yogurt", "cream cheese", "gouda", "cheddar", "parmesan", "string cheese", "gruyere", "swiss",
             "monterey jack", "colby", "provolone", "brie", "blue cheese", "feta", "buffalo mozzarella", "ricotta", "goat cheese",
             "rennet", "cheese wax", "cheesecloth", "flour sack", "bread dough", "pie dough", "cake batter", "pasta sheets", "dried noodles",
             "cheese sauce", "tomato sauce", "pesto", "salsa", "mayonnaise", "hummus", "tortillas", "hardtack", "beef jerky", "dried fruit pouch",
             "chocolate bar", "candied nuts", "margherita pizza", "salami", "bone broth", "onion soup", "macaroni and cheese", "coffee",
             "fruit brandy", "plum wine", "wheat beer", "white wine", "red wine", "vanilla ice cream", "roast turkey", "mashed potatoes",
             "roast vegetables", "apple pie",
             "empty glass", "empty mug", "empty teacup", "empty wine bottle", "empty brandy bottle", "empty flask", "empty jam jar"):
    ident = name.replace(" ", "_")
    INGREDIENTS.setdefault(name, k(ident))

# docs/RECIPES.md words that stand for another item
ALIASES = {"2 salt": "salt"}

SHEETS = {"Cheese and dairy": "cheese", "Doughs and pantry": "pantry", "Bread and bakes": "bake", "Pies, cakes and sweets": "sweet",
          "Preserves and sauces": "preserve", "Cured and preserved": "cured", "Breakfast and light plates": "plate",
          "Sandwiches and handheld": "handheld", "Soups and stews": "soup", "Salads": "salad", "Pasta, rice and grains": "grain",
          "Roasts and mains": "main", "Drinks": "drink"}

EFFECTS = {"Absorption": "minecraft:absorption", "Luck": "minecraft:luck", "Fire Resistance": "minecraft:fire_resistance", "Speed": "minecraft:speed",
           "Regeneration": "minecraft:regeneration", "Resistance": "minecraft:resistance", "slower hunger": f"{ID}:slow_hunger",
           "Night Vision": "minecraft:night_vision", "no freezing": f"{ID}:warmth", "Strength": "minecraft:strength",
           "Water Breathing": "minecraft:water_breathing", "Haste": "minecraft:haste", "Slow Falling": "minecraft:slow_falling",
           "Jump Boost": "minecraft:jump_boost"}

SOFT = "brie camembert blue_cheese stilton havarti muenster monterey_jack colby".split()
ALCOHOL = "pale_ale stout wheat_beer mead pear_cider red_wine white_wine plum_wine rice_wine fruit_brandy whiskey rum herbal_liqueur".split()
BEER = ("pale_ale", "stout", "wheat_beer")
ROASTS = "roast_chicken roast_turkey glazed_ham roast_duck roast_lamb_rack venison_roast stuffed_goose harvest_feast".split()
SWEETS = "chocolate_bar chocolate_truffles caramels peanut_brittle candied_nuts nougat marzipan lollipop honey_drops fruit_leather".split()
# foods that keep forever
KEEPS = set(SWEETS) | set(ALCOHOL) | set("""salt flour_sack dried_noodles hardtack dried_fruit_pouch trail_mix travel_ration pretzel tofu
        strawberry_jam blueberry_jam apricot_jam orange_marmalade apple_butter pickled_cucumbers pickled_onions pickled_beets sauerkraut kimchi
        mustard salami prosciutto pork_sausages smoked_bacon salted_pork black_pudding beef_jerky venison_jerky smoked_fish pemmican cheese_and_crackers
        almond_biscotti feta""".split())

# dishes whose picture is a plate, bowl, jar, pot or other vessel with the food in it: they cannot go on a plate
IN_VESSEL = """apple_butter apricot_jam barbecue_ribs bean_chili beef_stew blueberry_jam bone_broth burrito buttered_snails caesar_salad
    cake_batter cheese_and_crackers cheese_board cheese_fondue cheese_sauce chicken_noodle_soup chili_sauce chocolate_ice_cream coleslaw
    corn_chowder cottage_cheese crayfish_boil cream_jug cucumber_salad curry_rice dried_fruit_pouch dumplings egg_fried_rice fettuccine
    fish_sandwich french_onion_soup fried_catfish fried_cheese_sticks fried_eggs fruit_salad garden_salad glazed_ham greek_salad
    harvest_feast butter
    grilled_cheese grilled_trout ham_sandwich honey_fruit_yogurt hummus kebab kimchi lamb_stew lasagna leek_potato_soup loaded_nachos
    macaroni_and_cheese macaroni_gratin mango_sorbet maple_butter mascarpone mashed_potatoes mayonnaise mushroom_risotto mushroom_soup
    mustard omelette onion_soup orange_marmalade paella pancakes pesto pesto_pasta pickled_beets pickled_cucumbers pickled_onions
    pulled_pork_bun quinoa_salad ramen rice_and_beans ricotta roast_chicken roast_lamb_rack roast_turkey roast_vegetables salsa
    sauerkraut seafood_gumbo shakshuka soba_noodles spinach_pear_salad strawberry_jam stuffed_goose stuffed_peppers sushi_rolls
    tomato_sauce tomato_soup tomato_spaghetti trail_mix vanilla_ice_cream venison_roast venison_stew yogurt""".split()

# tier: hunger, saturation
TIERS = {"snack": (3, 2), "simple": (5, 6), "meal": (8, 10), "hearty": (10, 13), "feast": (14, 18), "drink": (2, 2)}
# containers that come back after eating or drinking
BOWL = "empty_stew_bowl"
CONTAINERS = {"glass": "empty_glass", "mug": "empty_mug", "teacup": "empty_teacup", "wine bottle": "empty_wine_bottle",
              "brandy bottle": "empty_brandy_bottle", "flask": "empty_flask", "jam jar": "empty_jam_jar"}


def parse_rows():
    """Every dish row of docs/RECIPES.md as (sheet, name, station, [(count, ingredient)], buffs, minutes)."""
    rows, sheet = [], None
    for line in (ROOT / "docs/RECIPES.md").read_text(encoding="utf-8").splitlines():
        if line.startswith("## "):
            sheet = SHEETS[line[3:].strip()]
        if not sheet or not line.startswith("|") or line.startswith("| Dish") or line.startswith("|---"):
            continue
        name, station, ingredients, _needs, buff = [cell.strip() for cell in line.strip("|").split("|")]
        parts = []
        for text in ingredients.split(","):
            text = text.strip()
            count, match = 1, re.match(r"(\d+) (.+)", text)
            if match:
                count, text = int(match.group(1)), match.group(2)
            parts.append((count, text))
        buffs, minutes = [], 0
        match = re.match(r"(.*) \((\d+) min\)", buff)
        if match:
            minutes = int(match.group(2))
            for word in match.group(1).split(","):
                word, level = word.strip(), 1
                if word.endswith(" II"):
                    word, level = word[:-3], 2
                buffs.append((EFFECTS[word], level))
        rows.append((sheet, name, station, parts, buffs, minutes))
    return rows


def tag_name(ingredient):
    return "ing/" + ingredient.replace(" ", "_")


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=1) + "\n", encoding="utf-8")


class Data:
    def __init__(self, m):
        self.m = m
        self.root = ROOT / "common/src/main/resources/data"
        self.used_tags = set()
        self.gated = set()
        self.sliced = set()
        self.foods = {}

    def recipe(self, path, value):
        if value["type"] == f"{ID}:shapeless":
            # an ingredient only another mod supplies: without it the recipe is not loaded
            tags = sorted({t for i in value["ingredients"] for t in tags_in(i)})
            conditions = [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": t}} for t in tags]
            if value.get("easy"):
                conditions.insert(0, {"type": f"{ID}:easy_recipes"})
            elif tags:
                self.gated.add(value["result"]["id"])
            if conditions:
                value = {"neoforge:conditions": conditions, **value}
        write(self.root / ID / "recipe" / f"{path}.json", value)

    def tag(self, path, values, namespace=ID, registry="item"):
        entries = []
        for value in values:
            external = not (value.startswith(("minecraft:", "#minecraft:", f"{ID}:", f"#{ID}:")))
            entry = {"id": value, "required": False} if external else value
            if entry not in entries:
                entries.append(entry)
        write(self.root / namespace / "tags" / registry / f"{path}.json", {"values": entries})

    def ing(self, name):
        """The ingredient a RECIPES.md word stands for. "sliced x" takes x only off the butcher block, never whole."""
        if name.startswith("sliced "):
            whole = self.ing(name[len("sliced "):])
            self.sliced.add(name[len("sliced "):])
            return {"neoforge:ingredient_type": f"{ID}:sliced", "of": whole}
        assert name in INGREDIENTS, f"no items for ingredient '{name}'"
        for value in INGREDIENTS[name]:
            if value.startswith(f"{ID}:"):
                assert value.split(":")[1] in self.m.items or value.split(":")[1] in {b["id"] for b in self.m.blocks}, value
        self.used_tags.add(name)
        return f"#{ID}:{tag_name(name)}"

    def cooking(self, path, station, parts, result, count=1, tool=None, time="stove", easy=False):
        inputs = [{"ingredient": self.ing(name), "count": n} for n, name in parts]
        recipe = {"type": f"{ID}:cooking", "station": station, "ingredients": inputs,
                  "result": {"id": f"{ID}:{result}", "count": count}, "time": time}
        if tool:
            recipe["tool"] = f"{ID}:{tool}"
        self.recipe(f"cooking/{path}", recipe)
        # whisk work keeps the whisk as well as the bowl
        kept = ("whisk",) if time == "whisk" else ()
        if easy and sum(n for n, _ in parts) + bool(tool) + len(kept) <= 9:
            self.crafting(f"easy/{path}", parts, result, count, tool=tool, easy=True, kept=kept)

    def crafting(self, path, parts, result, count=1, tool=None, easy=False, kept=()):
        ingredients = [self.ing(name) for n, name in parts for _ in range(n)]
        if tool:
            ingredients.append(f"#{ID}:knives" if tool == "knife" else f"{ID}:{tool}")
        ingredients += [f"{ID}:{name}" for name in kept]
        assert len(ingredients) <= 9, path
        recipe = {"type": f"{ID}:shapeless", "easy": easy, "category": "misc", "ingredients": ingredients,
                  "result": {"id": f"{ID}:{result}", "count": count}}
        self.recipe(f"crafting/{path}", recipe)

    def shaped(self, result, pattern, key, count=1):
        self.recipe(f"gear/{result}", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key,
                                       "result": {"id": f"{ID}:{result}", "count": count}})

    def shapeless(self, path, ingredients, result, count=1):
        self.recipe(f"gear/{path}", {"type": f"{ID}:shapeless", "category": "misc", "ingredients": ingredients,
                                     "result": {"id": f"{ID}:{result}", "count": count}})


def tags_in(ingredient):
    """The item tags an ingredient needs, through the sliced ingredient."""
    if isinstance(ingredient, dict):
        return tags_in(ingredient["of"]) if "of" in ingredient else []
    return [ingredient[1:]] if ingredient.startswith("#") else []


def young_sprites(m, ident, source):
    """A paler copy of a sprite, for a cheese or spirit that still has to age."""
    image = Image.open(ART / source).convert("RGBA")
    pale = Image.blend(image, Image.new("RGBA", image.size, (245, 242, 225, 255)), 0.4)
    pale.putalpha(image.getchannel("A"))
    target = m.out / f"textures/item/{ident}.png"
    pale.save(target)
    m.write(f"models/item/{ident}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{ID}:item/{ident}"}})
    m.item_model(ident, f"{ID}:item/{ident}")
    m.items.append(ident)
    m.title("item", ident)


def effect_icon(m, ident, source):
    target = m.out / f"textures/mob_effect/{ident}.png"
    target.parent.mkdir(parents=True, exist_ok=True)
    Image.open(ART / source).convert("RGBA").resize((18, 18), Image.NEAREST).save(target)


def dishes(data, rows):
    m = data.m
    aged = {name.replace(" ", "_") for sheet, name, station, *_ in rows
            if sheet == "cheese" and (station in ("press, then rack", "rack") or name == "smoked gouda")}
    for sheet, name, station, parts, buffs, minutes in rows:
        ident = name.replace(" ", "_")
        parts = [(n, t) for n, t in parts]
        soup = sheet == "soup" or name == "bone broth"
        if soup and not any(t in ("onion soup", "bone broth") for _, t in parts):
            INGREDIENTS.setdefault("empty stew bowl", k(BOWL))
            parts.append((1, "empty stew bowl"))
        container = BOWL if soup or name in ("ramen", "french onion soup") else None
        for _, text in parts:
            if text.startswith("empty "):
                container = CONTAINERS.get(text[len("empty "):], container)
        cheese_wheel = f"{ident}_wheel" if f"{ident}_wheel" in {b["id"] for b in m.blocks} else None

        if station == "crafting table":
            count = 4 if ident == "cheese_pizza_slice" else 1
            data.crafting(ident, parts, ident, count)
        elif station == "press, then rack":
            assert cheese_wheel, ident
            young = f"young_{ident}_wheel"
            young_sprites(m, young, f"items/wheels/{ident}_wheel.png")
            data.cooking(f"press_{ident}", "counter", parts, young, tool="cheese_press", time="press", easy=True)
            INGREDIENTS[young] = k(young)
            data.cooking(f"rack_{ident}", "rack", [(1, young)], cheese_wheel, time="cheese_fresh" if ident in SOFT else "cheese_hard")
        elif station == "rack" and cheese_wheel:
            data.cooking(ident, "rack", parts, cheese_wheel, time="cheese_fresh" if ident in SOFT else "cheese_hard")
        elif ident == "smoked_gouda":
            INGREDIENTS["gouda wheel"] = k("gouda_wheel")
            data.cooking(ident, "smoker", [(1, "gouda wheel")], cheese_wheel, time="smoker")
        elif station == "still, then barrel":
            young = f"young_{ident}"
            young_sprites(m, young, f"items/drink/{ident}.png")
            data.cooking(f"still_{ident}", "still", parts, young, time="still")
            INGREDIENTS[young] = k(young)
            data.cooking(f"barrel_{ident}", "barrel", [(1, young)], ident, time="wine")
        elif station == "butcher block":
            data.cooking(ident, "butcher_block", parts, ident, time="chop", easy=True, tool=None)
            data.crafting(f"easy_{ident}", parts, ident, tool="knife", easy=True)
            (data.root / ID / "recipe/crafting/easy" / f"{ident}.json").unlink(missing_ok=True)
        else:
            tool, time, count, at = None, "stove", 1, "counter"
            if station.startswith("counter"):
                tool = {"counter (churn)": "butter_churn", "counter (press)": "cheese_press"}.get(station)
                time = "churn" if tool == "butter_churn" else "press" if tool else "counter"
            elif station == "mortar":
                tool, time = "mortar_and_pestle", "mortar"
                count = 4 if ident == "salt" else 1
            elif station == "mixing bowl":
                tool, time = "mixing_bowl", "whisk"
            elif station.startswith("stove"):
                at, time = "stove", "stove"
                tool = {"stove (pot)": "cooking_pot", "stove (kettle)": "kettle"}.get(station)
                if ident == "tortillas":
                    count = 2
            elif station == "crock":
                at, tool, time = "barrel", "fermenting_crock", "pickles"
            elif station == "cellar barrel":
                at = "barrel"
                time = "beer" if ident in BEER else "wine" if ident in ALCOHOL else "pickles"
            elif station == "rack":
                at, time = "rack", "drying"
            elif station == "smoker":
                at, time = "smoker", "smoker"
            elif station == "still":
                at, time = "still", "still"
            elif station == "ice box":
                at, time = "ice_box", "ice_box"
            elif station == "feast table":
                at, time = "feast_table", "feast"
            elif station in ("oven", "grill"):
                at, time = station.replace(" ", "_"), station
            else:
                raise ValueError(f"unknown station {station} for {name}")
            data.cooking(ident, at, parts, ident, count, tool=tool, time=time,
                         easy=at == "counter" and tool is not None)

        # food values
        eaten = ident in m.items and (buffs or sheet == "drink")
        if not eaten:
            continue
        if sheet == "drink":
            tier = "drink"
        elif ident in ROASTS:
            tier = "feast"
        elif sheet == "cheese" or ident in SWEETS:
            tier = "snack"
        elif sheet in ("bake", "preserve", "cured", "pantry") or ident in ("fried_eggs", "cheese_and_crackers"):
            tier = "simple"
        elif sheet in ("salad", "handheld", "plate") or (sheet == "soup" and "stew" not in ident) or ident in ("trail_mix", "travel_ration"):
            tier = "meal"
        else:
            tier = "hearty"
        if ident == "cheese_pizza_slice":
            tier = "simple"
        hunger, saturation = TIERS[tier]
        spoil = "none"
        if not (ident in KEEPS or ident in aged or tier == "drink"):
            spoil = "cooked"
        data.foods[ident] = {"drink": sheet == "drink", "tier": tier, "hunger": hunger, "saturation": saturation,
                             "minutes": 10 if tier == "feast" else minutes,
                             "buffs": ",".join(f"{effect}@{level}" for effect, level in buffs),
                             "alcohol": ident in ALCOHOL, "spoil": spoil, **({"container": container} if container else {})}


def pantry(data):
    """Grinding, jars, containers, tools, blocks and the ways to get spices."""
    m = data.m
    INGREDIENTS.update({"nutmeg": k("nutmeg"), "whole cloves": k("cloves"), "cumin seeds": k("cumin_seeds"), "grinding pepper": INGREDIENTS["pepper"]})
    for source, result in (("nutmeg", "ground_nutmeg"), ("whole cloves", "ground_cloves"), ("cumin seeds", "ground_cumin"), ("grinding pepper", "paprika")):
        data.cooking(result, "counter", [(1, source)], result, tool="mortar_and_pestle", time="mortar", easy=True)
    # salt boiled out of water, so it never depends on a trader or another mod
    data.cooking("salt_from_water", "stove", [(1, "water")], "salt", tool="cooking_pot", time="evaporate")

    jars = {"black_pepper_jar": f("ground_black_pepper"), "chili_flakes_jar": f("chili_powder"), "cinnamon_jar": o("ground_cinnamon"),
            "clove_jar": k("ground_cloves", "cloves"), "cumin_jar": k("ground_cumin"), "dried_herbs_jar": f("dried_herbs"),
            "ginger_jar": f("dried_ginger"), "nutmeg_jar": k("ground_nutmeg"), "paprika_jar": k("paprika"),
            "saffron_jar": f("dried_saffron"), "salt_jar": k("salt"), "turmeric_jar": f("turmeric_powder")}
    for jar, contents in jars.items():
        data.tag(f"jar/{jar}", contents)
        data.shapeless(jar, [f"#{ID}:jar/{jar}", f"{ID}:empty_spice_jar"], jar)
    data.tag("spice_jars", k(*jars, "empty_spice_jar"))
    seasonings = k("salt", "cloves", "ground_cloves", "nutmeg", "ground_nutmeg", "ground_cumin", "cumin_seeds", "paprika", *jars)
    seasonings += f("ground_black_pepper", "chili_powder", "dried_herbs", "dried_ginger", "dried_saffron", "turmeric_powder") + o("ground_cinnamon")
    data.tag("seasonings", seasonings)

    plank, glass, iron, brick, stick = "#minecraft:planks", "minecraft:glass", "minecraft:iron_ingot", "minecraft:brick", "minecraft:stick"
    log, stone, clay = "#minecraft:logs", "minecraft:cobblestone", "minecraft:clay_ball"
    data.shaped("empty_glass", ["# #", "###"], {"#": glass}, 3)
    data.shaped("empty_mug", ["# #", "###"], {"#": clay}, 3)
    data.shaped("empty_teacup", ["# #", " B "], {"#": clay, "B": "minecraft:bone_meal"}, 3)
    data.shaped("empty_wine_bottle", [" # ", "# #", "###"], {"#": glass}, 4)
    data.shaped("empty_brandy_bottle", [" G ", "# #", " # "], {"#": glass, "G": "minecraft:gold_nugget"}, 2)
    data.shaped("empty_flask", [" L ", "# #", " # "], {"#": glass, "L": "minecraft:leather"}, 2)
    data.shaped("empty_jam_jar", [" S ", "# #", "###"], {"#": glass, "S": plank}, 4)
    data.shaped("empty_spice_jar", [" S ", "# #", " # "], {"#": glass, "S": plank}, 4)
    data.shaped("empty_stew_bowl", ["#C#", " # "], {"#": brick, "C": clay}, 3)
    data.shaped("plate", ["###"], {"#": clay}, 3)
    data.shaped("knife", [" I", "S "], {"I": iron, "S": stick})
    data.shaped("cheese_knife", [" I ", " I ", " S "], {"I": "minecraft:iron_nugget", "S": stick})
    data.shaped("cooking_pot", ["I I", "I I", "ICI"], {"I": iron, "C": "minecraft:copper_ingot"})
    data.shaped("kettle", [" I ", "I I", "III"], {"I": "minecraft:copper_ingot"})
    data.shaped("mixing_bowl", ["# #", " # "], {"#": "minecraft:smooth_stone"})
    data.shaped("whisk", [" II", " II", "S  "], {"I": "minecraft:iron_nugget", "S": stick})
    data.shaped("butter_churn", [" S ", "#S#", "###"], {"S": stick, "#": plank})
    data.shaped("cheese_press", ["SIS", "# #", "###"], {"S": stick, "I": iron, "#": plank})
    data.shaped("fermenting_crock", [" S ", "# #", "###"], {"S": plank, "#": clay})
    data.shaped("mortar_and_pestle", [" S", "# ", "##"], {"S": stick, "#": stone})
    data.shapeless("rennet", ["minecraft:brown_mushroom", "minecraft:brown_mushroom", "minecraft:short_grass"], "rennet", 2)
    data.shapeless("cheese_wax", ["minecraft:honeycomb"], "cheese_wax", 4)
    data.shaped("cheesecloth", ["###"], {"#": "minecraft:string"}, 2)

    data.shaped("butcher_block", ["###", "L L", "L L"], {"#": plank, "L": log})
    data.shaped("stove", ["III", "# #", "###"], {"I": iron, "#": brick if False else "minecraft:bricks"})
    data.shaped("oven", ["###", "# #", "###"], {"#": "minecraft:bricks"})
    data.shaped("grill", ["BBB", "# #", "# #"], {"B": "minecraft:iron_bars", "#": stone})
    data.shaped("kitchen_counter", ["SSS", "# #", "###"], {"S": "minecraft:smooth_stone", "#": plank})
    data.shaped("cellar_barrel", ["#I#", "# #", "#I#"], {"#": plank, "I": iron})
    data.shaped("wood_smoker", ["###", "# #", "#F#"], {"#": log, "F": "minecraft:campfire"})
    data.shaped("still", [" C ", "C C", "#F#"], {"C": "minecraft:copper_ingot", "#": "minecraft:bricks", "F": "minecraft:furnace"})
    data.shaped("aging_rack", ["SSS", "S S", "###"], {"S": stick, "#": plank})
    data.shaped("ice_box", ["#I#", "# #", "#I#"], {"#": plank, "I": "minecraft:copper_ingot"})
    data.shaped("feast_table", ["WWW", "###", "L L"], {"W": "#minecraft:wool", "#": plank, "L": log})
    data.shaped("larder", ["###", "#C#", "###"], {"#": plank, "C": "minecraft:chest"})
    data.shaped("spice_rack", ["###", "S S", "###"], {"#": "#minecraft:wooden_slabs", "S": stick})

    data.tag("knives", k("knife", "cheese_knife"))
    data.tag("tools", k("knife", "cheese_knife", "cooking_pot", "kettle", "mixing_bowl", "whisk", "butter_churn", "cheese_press",
                        "fermenting_crock", "mortar_and_pestle"))
    data.tag("ice", mc("ice", "packed_ice", "blue_ice", "snow_block"))
    data.tag("spoils/fresh", mc("beef", "porkchop", "chicken", "mutton", "rabbit", "cod", "salmon", "tropical_fish", "pufferfish", "milk_bucket")
             + p("raw_buffalo", "raw_carp", "raw_catfish", "raw_crayfish", "raw_duck", "raw_goat", "raw_goose", "raw_perch", "raw_quail",
                 "raw_tilapia", "raw_trout", "raw_turkey", "raw_venison", "cow_milk_bottle", "goat_milk_bottle", "sheep_milk_bottle", "buffalo_milk_bottle")
             )
    produce = mc("apple", "melon_slice", "sweet_berries", "glow_berries", "carrot", "potato", "beetroot", "pumpkin", "brown_mushroom", "red_mushroom")
    for key in ("tomato onion garlic cabbage lettuce spinach cucumber radish turnip leek celery corn peas beans pepper chili strawberry "
                "blueberry raspberry grape mint basil rosemary sage thyme").split():
        produce += [v for v in INGREDIENTS[key] if v.startswith((ORCHARDS, FIELDS)) and "powder" not in v]
    produce += [v for v in INGREDIENTS["any fruit"] if v.startswith(ORCHARDS)]
    data.tag("spoils/produce", produce)
    data.tag("spoils/cooked", mc("bread", "cooked_beef", "cooked_porkchop", "cooked_chicken", "cooked_mutton", "cooked_rabbit", "cooked_cod",
                                 "cooked_salmon", "baked_potato", "mushroom_stew", "rabbit_stew", "beetroot_soup", "pumpkin_pie")
             + k(*sorted(i for i, food in data.foods.items() if food["spoil"] == "cooked")))


def viewer_lists(data):
    """Sliced food is one item drawn from whatever it was cut from, so BEI's list has no entry of its own for it."""
    write(data.root / ID / "bei_hidden/sliced.json", {"items": [f"{ID}:sliced_food"]})


def meals(data):
    """What the plate, bowl and cup recipe goes by: the food groups, what counts as a drink and what stays out."""
    def pick(*names):
        return [v for n in names for v in INGREDIENTS[n] if not v.startswith("#minecraft:eggs")]

    groups = {
        "meat": pick("porkchop", "beef", "chicken", "mutton", "cooked porkchop", "cooked chicken", "cooked beef", "raw venison",
                     "raw turkey", "raw duck", "raw goose", "snail")
                + mc("cooked_mutton", "rabbit", "cooked_rabbit") + p("raw_buffalo", "raw_goat", "raw_quail")
                + c("foods/raw_meat", "foods/cooked_meat"),
        "fish": pick("any fish", "cooked any fish", "raw crayfish") + c("foods/raw_fish", "foods/cooked_fish"),
        "grain": pick("bread", "wheat", "cornmeal", "rolled oats", "rye flour", "buckwheat flour", "white rice", "rice", "barley",
                      "quinoa", "corn", "tortillas", "hardtack") + c("foods/bread", "crops/wheat", "crops/rice"),
        "dairy": pick("milk", "goat milk bottle", "sheep milk bottle", "buffalo milk bottle", "butter", "cream jug", "yogurt",
                      "cream cheese", "cheddar", "gouda", "parmesan", "string cheese", "gruyere", "swiss", "monterey jack", "colby",
                      "provolone", "brie", "blue cheese", "feta", "buffalo mozzarella", "ricotta", "goat cheese", "curds", "egg"),
        "vegetable": pick("carrot", "potato", "beetroot", "pumpkin", "mushroom", "tomato", "onion", "garlic", "cabbage", "lettuce",
                          "spinach", "cucumber", "radish", "turnip", "leek", "celery", "peas", "beans", "pepper", "chili", "kelp",
                          "soybean", "shiitake", "olive") + mc("baked_potato") + c("foods/vegetable"),
        "fruit": [v for v in pick("any fruit", "any fruit juice", "raisins", "dried apple", "dried apricot", "banana bunch", "coconut", "date")
                  if v != "heirloomorchards:olive"] + mc("melon_slice", "golden_carrot")[:1] + c("foods/fruit", "foods/berry"),
    }
    for name, values in groups.items():
        data.tag(f"group/{name}", values)
    data.tag("meal/drinks", mc("milk_bucket", "water_bucket", "honey_bottle") + p("cow_milk_bottle", "goat_milk_bottle",
             "sheep_milk_bottle", "buffalo_milk_bottle") + INGREDIENTS["any fruit juice"] + o("apple_cider", "perry") + c("drinks"))
    data.tag("meal/foods", c("foods"))
    data.tag("meal/excluded", mc("golden_apple", "enchanted_golden_apple", "chorus_fruit", "suspicious_stew", "rotten_flesh",
             "spider_eye", "poisonous_potato", "pufferfish", "ominous_bottle") + k("harvest_feast"))
    # anything a recipe wants sliced that is not eaten as it is
    cut = [v for name in sorted(data.sliced) for v in INGREDIENTS[name] if not v.endswith(("_powder", "_jar"))]
    data.tag("sliceable", list(dict.fromkeys(cut + mc("brown_mushroom", "red_mushroom", "pumpkin") + c("mushrooms"))))
    data.tag("meal/in_vessel", k(*IN_VESSEL) + mc("mushroom_stew", "rabbit_stew", "beetroot_soup", "suspicious_stew") + c("foods/soup"))
    data.recipe("gear/meal", {"type": f"{ID}:meal"})


def loot(data):
    m = data.m
    wheels = {b["id"] for b in m.blocks if b["id"].endswith("_wheel")}
    for block in m.blocks:
        ident = block["id"]

        def state(values):
            return {"type": "minecraft:match_block", "blocks": f"{ID}:{ident}", "state": values}

        terms = [{"type": "minecraft:survives_explosion"}]
        if block["type"] == "tall":
            terms.append(state({"half": "lower"}))
        if ident in wheels:
            terms.append(state({"slices": "0"}))
        pools = [{"rolls": 1, "condition": terms[0] if len(terms) == 1 else {"type": "minecraft:all_of", "terms": terms},
                  "entries": [{"type": "minecraft:item", "name": f"{ID}:{ident}"}]}]
        if ident in wheels:
            cheese = ident[:-len("_wheel")]
            for cut in (1, 2, 3):
                pools.append({"rolls": 1, "condition": state({"slices": str(cut)}), "entries": [{
                    "type": "minecraft:item", "name": f"{ID}:{cheese}",
                    "modifier": [{"type": "minecraft:set_count", "count": 4 - cut}]}]})
        write(data.root / ID / "loot_table/blocks" / f"{ident}.json", {"type": "minecraft:block", "pools": pools})
    # spices found in the world
    for name, blocks, item, chance in (("nutmeg_from_jungle_leaves", ["minecraft:jungle_leaves"], "nutmeg", 0.01),
                                       ("cloves_from_jungle_leaves", ["minecraft:jungle_leaves"], "cloves", 0.01),
                                       ("cumin_from_grass", ["minecraft:short_grass", "minecraft:tall_grass", "minecraft:short_dry_grass",
                                                             "minecraft:tall_dry_grass"], "cumin_seeds", 0.01)):
        write(data.root / ID / "loot_table/extra" / f"{name}.json", {"type": "minecraft:block", "pools": [{
            "rolls": 1, "condition": {"type": "minecraft:random_chance", "chance": chance},
            "entries": [{"type": "minecraft:item", "name": f"{ID}:{item}"}]}]})
        terms = [{"type": "neoforge:loot_table_id", "loot_table_id": f"minecraft:blocks/{b.split(':')[1]}"} for b in blocks]
        write(data.root / ID / "loot_modifiers" / f"{name}.json", {
            "type": "neoforge:add_table", "table": f"{ID}:extra/{name}", "condition": {"type": "minecraft:any_of", "terms": terms}})


def trades(data):
    offers = {"butcher": [("salt", 4, "salt_butcher"), ("cloves", 2, "spice_butcher"), ("nutmeg", 2, "spice_butcher"), ("cumin_seeds", 2, "spice_butcher")],
              "wandering_trader": [("salt", 4, "salt_trader"), ("cloves", 2, "spice_trader"), ("nutmeg", 2, "spice_trader"), ("cumin_seeds", 2, "spice_trader")]}
    for who, list_ in offers.items():
        ids = []
        for item, count, price in list_:
            path = f"{who}/{item}"
            write(data.root / ID / "villager_trade" / f"{path}.json", {
                "wants": {"id": "minecraft:emerald", "count": {"type": f"{ID}:config", "name": price}},
                "gives": {"id": f"{ID}:{item}", "count": count},
                "max_uses": 12, "xp": 1, "reputation_discount": 0.05})
            ids.append(f"{ID}:{path}")
        tag = "butcher/level_1" if who == "butcher" else "wandering_trader/common"
        write(data.root / "minecraft/tags/villager_trade" / f"{tag}.json", {"values": ids})


# the mod's sound events and their subtitles; the clips and volumes are in art/sounds
SOUNDS = {
    "whisk": "Whisk swishes",
    "churn": "Butter churns",
    "press": "Cheese press creaks",
    "mortar": "Pestle grinds",
    "chop": "Knife chops",
    "chop_board": "Knife chops",
    "cheese_cut": "Cheese is cut",
    "stove": "Stove crackles",
    "grill": "Grill crackles",
    "still": "Still bubbles",
    "smoker": "Wood smoker smolders",
}


def sounds(m):
    recorded = m.recorded()
    m.write("sounds.json", {name: {"subtitle": f"subtitles.{ID}.{name}", "sounds": recorded[name]} for name in SOUNDS})
    m.lang.update({f"subtitles.{ID}.{name}": subtitle for name, subtitle in SOUNDS.items()})


def lang(m, data):
    m.lang.update({
        f"recipe_type.{ID}.cooking": "Cooking",
        f"effect.{ID}.slow_hunger": "Slower Hunger",
        f"effect.{ID}.warmth": "No Freezing",
        f"food.{ID}.seasoned": "Seasoned",
        f"food.{ID}.stale": "Stale",
        f"gui.{ID}.hands": "By Hand",
        f"gui.{ID}.chopping": "Chopping",
        f"gui.{ID}.assembly": "Plates, Bowls and Cups",
        f"gui.{ID}.easy": "Easy Recipes",
        f"gui.{ID}.seconds": "%s s",
        f"gui.{ID}.minutes": "%s min",
        f"gui.{ID}.days": "%s d",
    })


def run(m):
    data = Data(m)
    rows = parse_rows()
    dishes(data, rows)
    pantry(data)
    meals(data)
    viewer_lists(data)
    for name in sorted(data.used_tags):
        data.tag(tag_name(name), INGREDIENTS[name])
    loot(data)
    trades(data)
    lang(m, data)
    sounds(m)
    effect_icon(m, "slow_hunger", "items/food/sourdough.png")
    effect_icon(m, "warmth", "items/drink/hot_chocolate.png")
    m.write("foods.json", data.foods)
    recipes = data.root / ID / "recipe"
    # the self test checks that every one of these loads
    m.write("recipes.json", sorted(f"{ID}:{path.relative_to(recipes).with_suffix('').as_posix()}" for path in recipes.rglob("*.json")))
    # results of recipes with conditions, so that one whose recipe is not loaded is still known to need another mod
    m.write("gated.json", sorted(data.gated))
    print(f"{len(rows)} dishes read, {len(data.foods)} foods, {len(data.used_tags)} ingredient tags")
