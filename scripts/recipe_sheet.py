"""Draft recipes and buffs for every Kitchen dish, for review. Writes docs/RECIPES.md: python scripts/recipe_sheet.py"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PROJECTS = ROOT.parent

# id | made at | ingredients | buff [; special]
# buffs: STR strength, WB water breathing, SAT slower hunger, RES resistance, SPD speed, ABS absorption,
# HASTE, JUMP, NV night vision, REGEN, FIRE fire resistance, WARM no freezing, SLOW slow falling, LUCK. A 2 means level II.
SHEET = """
## Cheese and dairy
curds | counter | milk rennet | ABS
butter | counter (churn) | cream_jug | ABS
cream_jug | counter (churn) | milk | ABS
yogurt | stove (pot) | milk | ABS
cream_cheese | counter | cream_jug rennet | ABS
cottage_cheese | counter | curds salt | ABS
ricotta | stove (pot) | milk lemon_juice | ABS
mascarpone | stove (pot) | cream_jug lemon_juice | ABS
string_cheese | counter (press) | curds salt water | ABS
halloumi | counter (press) | goat_milk_bottle sheep_milk_bottle rennet | ABS
feta | cellar barrel | sheep_milk_bottle rennet salt | ABS
buffalo_mozzarella | counter | buffalo_milk_bottle rennet salt | ABS
goat_cheese | counter (press) | goat_milk_bottle rennet | ABS
herbed_goat_cheese | counter | goat_cheese dried_herbs | ABS
cheddar | press, then rack | curds salt | ABS2
gouda | press, then rack | curds salt cheese_wax | ABS2
edam | press, then rack | curds cheese_wax | ABS2
swiss | press, then rack | curds rennet | ABS2
gruyere | press, then rack | curds salt rennet | ABS2
parmesan | press, then rack | curds salt salt | ABS2
provolone | press, then rack | curds cheesecloth | ABS2
havarti | press, then rack | curds cream_jug | ABS2
monterey_jack | press, then rack | curds cream_cheese | ABS2
colby | press, then rack | curds carrot | ABS2
pepper_jack | press, then rack | curds chili | ABS2;FIRE
muenster | press, then rack | curds paprika | ABS2
smoked_gouda | smoker | gouda | ABS2
brie | rack | curds cream_jug | ABS2
camembert | rack | curds salt cream_jug | ABS2
blue_cheese | rack | curds salt | ABS2;LUCK
stilton | rack | curds cream_jug salt | ABS2;LUCK
manchego | press, then rack | sheep_milk_bottle rennet salt | ABS2
pecorino | press, then rack | sheep_milk_bottle rennet salt salt | ABS2
sheep_cheese | press, then rack | sheep_milk_bottle rennet | ABS2
vanilla_ice_cream | ice box | milk sugar cured_vanilla | SPD
strawberry_ice_cream | ice box | milk sugar strawberry | SPD
chocolate_ice_cream | ice box | milk sugar cocoa | SPD
mango_sorbet | ice box | mango sugar | FIRE
honey_fruit_yogurt | crafting table | yogurt honey any_fruit | REGEN

## Doughs and pantry
flour_sack | mortar | wheat wheat wheat | none
bread_dough | counter | flour_sack water salt | none
pie_dough | counter | flour_sack butter | none
cake_batter | counter | flour_sack egg sugar | none
pasta_sheets | counter | flour_sack egg | none
dried_noodles | rack | pasta_sheets | SAT
tofu | counter (press) | soybean salt | RES
salt | mortar | salt_block | none

## Bread and bakes
sourdough | oven | bread_dough bread_dough | SAT2
rye_bread | oven | rye_flour water salt | SAT
oat_bread | oven | bread_dough rolled_oats | SAT
cornbread | oven | cornmeal egg milk | SAT
corn_flatbread | oven | cornmeal water | SAT
tortillas | stove (pan) | cornmeal water salt | SAT
naan | oven | bread_dough yogurt | SAT
herb_focaccia | oven | bread_dough rosemary olive_oil | SAT;RES
garlic_bread | oven | bread_dough garlic butter | SAT;RES
cinnamon_bread | oven | bread_dough ground_cinnamon sugar | SAT;SPD
banana_bread | oven | cake_batter banana_bunch | SAT;SPD
bagel | oven | bread_dough water | SAT
pretzel | oven | bread_dough salt | SAT
croissant | oven | pie_dough butter butter | SAT2
scone | oven | flour_sack butter milk | SAT
hardtack | oven | flour_sack water | SAT
cinnamon_roll | oven | bread_dough ground_cinnamon butter sugar | SAT;SPD
sticky_bun | oven | bread_dough maple_syrup shelled_pecan | SAT2;SPD
doughnut | stove (pan) | bread_dough sugar | SPD
churros | stove (pan) | pie_dough sugar ground_cinnamon | SPD
blueberry_muffin | oven | cake_batter blueberry | SPD;NV
pancakes | stove (pan) | cake_batter milk maple_syrup | SAT;SPD
waffle | stove (pan) | cake_batter butter | SAT
crepe | stove (pan) | flour_sack egg milk | SAT
french_toast | stove (pan) | bread egg milk ground_cinnamon | SAT2
cheese_bread_roll | oven | bread_dough cheddar | SAT;ABS
cheese_straws | oven | pie_dough parmesan | SAT;ABS
cheese_danish | oven | pie_dough cream_cheese sugar | ABS;SPD
raspberry_danish | oven | pie_dough cream_cheese raspberry | ABS;SPD

## Pies, cakes and sweets
apple_pie | oven | pie_dough apple apple sugar | SPD;REGEN
cherry_pie | oven | pie_dough sour_cherry sour_cherry sugar | SPD;REGEN
blueberry_pie | oven | pie_dough blueberry blueberry sugar | SPD;NV
pecan_pie | oven | pie_dough shelled_pecan maple_syrup egg | SPD2
lemon_meringue_pie | oven | pie_dough lemon egg sugar | SPD;RES
peach_tart | oven | pie_dough peach sugar | SPD
strawberry_tart | oven | pie_dough strawberry cream_jug | SPD
raspberry_tart | oven | pie_dough raspberry cream_jug | SPD
lime_tart | oven | pie_dough lime egg sugar | SPD
fig_galette | oven | pie_dough fig honey | SPD;REGEN
apple_crumble | oven | apple rolled_oats butter sugar | SPD;SAT
pumpkin_hand_pie | oven | pie_dough pumpkin sugar ground_nutmeg | SPD;WARM
carrot_cake | oven | cake_batter carrot cream_cheese shelled_walnut | SPD;NV
chocolate_cake | oven | cake_batter cocoa butter | SPD2
cheesecake | oven | pie_dough cream_cheese egg sugar | ABS2;SPD
honey_cake | oven | cake_batter honey | SPD;REGEN
olive_oil_cake | oven | flour_sack olive_oil egg sugar | SPD
plum_cake | oven | cake_batter plum | SPD
fruit_cake | oven | cake_batter raisins dried_apricot candied_nuts | SPD2;SAT
hazelnut_torte | oven | shelled_hazelnut egg sugar cocoa butter | SPD2;REGEN
chocolate_eclair | oven | pie_dough cream_jug chocolate_bar | SPD2
cream_puff | oven | pie_dough cream_jug sugar | SPD
pistachio_baklava | oven | pie_dough shelled_pistachio honey butter | SPD2
bread_pudding | oven | bread milk egg sugar | SAT;REGEN
walnut_brownie | oven | flour_sack cocoa shelled_walnut butter sugar | SPD2
oatmeal_cookie | oven | rolled_oats butter sugar raisins | SPD;SAT
gingerbread_cookie | oven | flour_sack dried_ginger honey | SPD;WARM
shortbread | oven | flour_sack butter sugar | SPD
almond_biscotti | oven | flour_sack shelled_almond egg sugar | SPD
date_square | oven | date rolled_oats butter | SPD;SAT
macaron | oven | shelled_almond egg sugar | SPD
coconut_macaroons | oven | coconut egg sugar | SPD
strudel | oven | pie_dough apple raisins ground_cinnamon | SPD;SAT
chocolate_bar | stove (pot) | cocoa cocoa sugar | SPD
chocolate_truffles | counter | chocolate_bar cream_jug | SPD2
caramels | stove (pot) | sugar butter cream_jug | SPD
peanut_brittle | stove (pot) | sugar butter shelled_pecan | SPD
candied_nuts | stove (pot) | any_nut honey | SPD;SAT
nougat | stove (pot) | honey egg shelled_almond | SPD
marzipan | mortar | shelled_almond sugar | SPD
lollipop | stove (pot) | sugar any_fruit_juice | SPD
honey_drops | stove (pot) | honey sugar | REGEN
fruit_leather | rack | any_fruit honey | SPD
dried_fruit_pouch | crafting table | dried_apple dried_apricot empty_pouch | SPD;SAT
trail_mix | crafting table | any_nut raisins chocolate_bar | SPD;SAT

## Preserves and sauces
strawberry_jam | stove (pot) | strawberry sugar empty_jam_jar | SPD
blueberry_jam | stove (pot) | blueberry sugar empty_jam_jar | NV
apricot_jam | stove (pot) | apricot sugar empty_jam_jar | SPD
orange_marmalade | stove (pot) | orange sugar empty_jam_jar | SPD
apple_butter | stove (pot) | apple apple ground_cinnamon empty_jam_jar | SPD
maple_butter | counter | butter maple_syrup | SAT
pickled_cucumbers | cellar barrel | cucumber salt | RES
pickled_onions | cellar barrel | onion salt | RES
pickled_beets | cellar barrel | beetroot salt | RES
sauerkraut | crock | cabbage salt | RES2
kimchi | crock | cabbage chili garlic salt | RES2;WARM
tomato_sauce | stove (pot) | tomato garlic basil | none
chili_sauce | stove (pot) | chili garlic salt | none
cheese_sauce | stove (pot) | cheddar milk butter | none
pesto | mortar | basil garlic olive_oil parmesan | none
salsa | butcher block | tomato onion chili lime | none
hummus | mortar | beans garlic olive_oil lemon | RES
mustard | mortar | any_seed salt | none
mayonnaise | mixing bowl | egg olive_oil lemon_juice | none

## Cured and preserved
salami | rack | porkchop salt black_pepper | STR
prosciutto | rack | porkchop salt salt | STR2
pork_sausages | butcher block | porkchop dried_herbs salt | STR
smoked_bacon | smoker | porkchop salt | STR
salted_pork | cellar barrel | porkchop salt | STR
black_pudding | stove (pan) | porkchop rolled_oats onion | STR2
beef_jerky | smoker | beef salt | STR
venison_jerky | smoker | raw_venison salt | STR;SPD
smoked_fish | smoker | any_fish salt | WB
pemmican | rack | beef_jerky tallow sweet_berries | STR;SAT
travel_ration | crafting table | hardtack beef_jerky dried_fruit_pouch | SAT2;SPD

## Breakfast and light plates
fried_eggs | stove (pan) | egg butter | SAT
omelette | stove (pan) | egg egg butter | SAT;ABS
cheese_omelette | stove (pan) | egg egg cheddar | SAT;ABS2
shakshuka | stove (pan) | egg tomato onion paprika | RES;FIRE
quiche | oven | pie_dough egg cream_jug spinach | RES;ABS
cheese_and_crackers | crafting table | cheddar hardtack | ABS
cheese_board | crafting table | brie gouda grape shelled_walnut | ABS2;LUCK
fried_cheese_sticks | stove (pan) | string_cheese flour_sack egg | ABS
cheese_fondue | stove (pot) | gruyere swiss white_wine bread | ABS2;WARM
buttered_snails | stove (pan) | snail butter garlic | RES;LUCK

## Sandwiches and handheld
ham_sandwich | crafting table | bread porkchop_cooked lettuce | STR;SAT
chicken_sandwich | crafting table | bread chicken_cooked lettuce | STR;SAT
fish_sandwich | crafting table | bread any_fish_cooked mayonnaise | WB;SAT
grilled_cheese | stove (pan) | bread cheddar butter | ABS;SAT
beef_burger | grill | bread beef lettuce tomato | STR2
cheeseburger | grill | bread beef cheddar | STR2;ABS
mushroom_burger | grill | bread mushroom lettuce | RES;SAT
pulled_pork_bun | smoker | bread porkchop apple_cider | STR2
vegetable_wrap | crafting table | tortillas lettuce cucumber hummus | RES2
taco | crafting table | tortillas beef_cooked salsa | STR;FIRE
burrito | crafting table | tortillas rice beans beef_cooked | STR;SAT2
cheese_quesadilla | stove (pan) | tortillas monterey_jack | ABS;SAT
loaded_nachos | oven | tortillas colby salsa beans | ABS2;FIRE
kebab | grill | mutton onion pepper | STR;RES
margherita_pizza | oven | bread_dough tomato_sauce buffalo_mozzarella basil | ABS2;RES
mushroom_pizza | oven | bread_dough tomato_sauce mushroom provolone | ABS;RES
cheese_pizza_slice | crafting table | margherita_pizza | ABS
calzone | oven | bread_dough tomato_sauce ricotta salami | STR;ABS

## Soups and stews
mushroom_soup | stove (pot) | mushroom mushroom cream_jug | RES;NV
tomato_soup | stove (pot) | tomato tomato basil | RES;WARM
onion_soup | stove (pot) | onion onion butter | RES;WARM
french_onion_soup | oven | onion_soup bread gruyere | RES;WARM
leek_potato_soup | stove (pot) | leek potato milk | RES2;WARM
corn_chowder | stove (pot) | corn potato cream_jug | SAT2;WARM
bone_broth | stove (pot) | marrow_bones onion celery | REGEN;WARM
chicken_noodle_soup | stove (pot) | chicken dried_noodles carrot celery | REGEN;WARM
beef_stew | stove (pot) | beef potato carrot onion | STR2;WARM
lamb_stew | stove (pot) | mutton potato turnip rosemary | STR2;WARM
venison_stew | stove (pot) | raw_venison mushroom sweet_berries | STR2;SPD
seafood_gumbo | stove (pot) | raw_crayfish cod celery white_rice | WB2;WARM
bean_chili | stove (pot) | beans tomato chili cumin_jar | RES;FIRE
ramen | stove (pot) | bone_broth dried_noodles egg porkchop | STR;SAT2

## Salads
garden_salad | crafting table | lettuce cucumber radish | RES
caesar_salad | crafting table | lettuce parmesan chicken_cooked bread | RES;STR
greek_salad | crafting table | cucumber tomato olive feta | RES2
cucumber_salad | crafting table | cucumber yogurt mint | RES;FIRE
coleslaw | crafting table | cabbage carrot mayonnaise | RES
spinach_pear_salad | crafting table | spinach pear shelled_walnut blue_cheese | RES2;LUCK
quinoa_salad | crafting table | quinoa cucumber lemon_juice | RES;SPD
fruit_salad | crafting table | any_fruit any_fruit any_fruit | SPD2;REGEN

## Pasta, rice and grains
tomato_spaghetti | stove (pot) | pasta_sheets tomato_sauce | SAT2;RES
pesto_pasta | stove (pot) | pasta_sheets pesto | SAT2;RES
fettuccine | stove (pot) | pasta_sheets cream_jug parmesan | SAT2;ABS
lasagna | oven | pasta_sheets tomato_sauce ricotta beef | STR;SAT2
macaroni_and_cheese | stove (pot) | dried_noodles cheese_sauce | SAT2;ABS
macaroni_gratin | oven | macaroni_and_cheese gruyere bread | SAT2;ABS2
soba_noodles | stove (pot) | buckwheat_flour water leek | SAT2;SPD
dumplings | stove (pot) | flour_sack porkchop cabbage | STR;SAT
egg_fried_rice | stove (pan) | white_rice egg peas | SAT2
mushroom_risotto | stove (pot) | white_rice shiitake parmesan white_wine | SAT2;NV
rice_and_beans | stove (pot) | white_rice beans | SAT2;RES
sushi_rolls | counter | white_rice salmon kelp | WB2;SPD
paella | stove (pan) | white_rice raw_crayfish chicken saffron | WB;STR
curry_rice | stove (pot) | white_rice chicken turmeric_powder paprika | STR;FIRE
stuffed_peppers | oven | pepper white_rice beef tomato_sauce | STR;RES

## Roasts and mains
mashed_potatoes | stove (pot) | potato potato butter milk | SAT2
roast_vegetables | oven | carrot turnip onion olive_oil | RES2
cheesy_baked_potato | oven | potato cheddar butter | SAT;ABS
roast_chicken | oven | chicken dried_herbs butter | STR2
roast_turkey | oven | raw_turkey bread sage butter | STR2;SAT2
glazed_ham | oven | porkchop honey cloves | STR2;SAT
roast_duck | oven | raw_duck orange honey | STR2;SPD
roast_lamb_rack | oven | mutton rosemary garlic | STR2;RES
venison_roast | oven | raw_venison thyme red_wine | STR2;SPD
stuffed_goose | oven | raw_goose apple bread sage | STR2;RES;SAT
barbecue_ribs | grill | porkchop porkchop maple_syrup chili | STR2;FIRE
grilled_trout | grill | raw_trout butter lemon | WB2;SPD
fried_catfish | stove (pan) | raw_catfish cornmeal | WB2;SAT
crayfish_boil | stove (pot) | raw_crayfish corn potato paprika | WB2;FIRE
meat_pot_pie | oven | pie_dough beef carrot peas | STR2;WARM
harvest_feast | feast table | roast_turkey mashed_potatoes roast_vegetables apple_pie | STR2;RES2;SAT2;REGEN

## Drinks
apple_juice_glass | crafting table | apple apple empty_glass | SPD
orange_juice_glass | crafting table | orange orange empty_glass | SPD;RES
grape_juice_glass | crafting table | grape grape empty_glass | SPD
pink_lemonade | crafting table | lemon raspberry sugar empty_glass | SPD2
berry_smoothie | crafting table | strawberry blueberry yogurt empty_glass | REGEN
mango_smoothie | crafting table | mango banana_bunch yogurt empty_glass | REGEN;FIRE
milkshake | crafting table | vanilla_ice_cream milk empty_glass | ABS
eggnog | stove (pot) | milk egg sugar ground_nutmeg empty_mug | ABS;WARM
hot_chocolate | stove (pot) | milk cocoa sugar empty_mug | ABS;WARM
mulled_cider | stove (pot) | apple_cider ground_cinnamon cloves empty_mug | STR;WARM
black_tea | stove (kettle) | dried_tea water empty_teacup | HASTE
green_tea | stove (kettle) | tea water empty_teacup | HASTE;REGEN
mint_tea | stove (kettle) | mint water empty_teacup | REGEN
ginger_tea | stove (kettle) | dried_ginger water empty_teacup | REGEN;WARM
chamomile_tea | stove (kettle) | dried_herbs water empty_teacup | REGEN;SLOW
chai | stove (kettle) | dried_tea milk ground_cinnamon cloves empty_teacup | HASTE;WARM
coffee | stove (kettle) | roasted_coffee_beans water empty_mug | HASTE2
latte | stove (kettle) | coffee milk empty_mug | HASTE;ABS
iced_coffee | ice box | coffee milk empty_glass | HASTE2;FIRE
pale_ale | cellar barrel | barley hops water empty_mug | STR
stout | cellar barrel | barley hops roasted_coffee_beans empty_mug | STR;RES
wheat_beer | cellar barrel | wheat hops water empty_mug | STR;SAT
mead | cellar barrel | honey honey water empty_wine_bottle | STR;REGEN
pear_cider | cellar barrel | pear pear empty_wine_bottle | STR;SPD
red_wine | cellar barrel | grape grape grape empty_wine_bottle | STR;REGEN
white_wine | cellar barrel | grape grape sugar empty_wine_bottle | STR;LUCK
plum_wine | cellar barrel | plum plum sugar empty_wine_bottle | STR;SLOW
rice_wine | cellar barrel | rice water empty_wine_bottle | STR;JUMP
fruit_brandy | still | plum_wine any_fruit empty_brandy_bottle | STR2
whiskey | still, then barrel | wheat_beer corn empty_brandy_bottle | STR2;WARM
rum | still, then barrel | sugar sugar water empty_brandy_bottle | STR2;JUMP
herbal_liqueur | still | fruit_brandy dried_herbs honey empty_flask | STR;REGEN
"""

BUFFS = {"STR": "Strength", "WB": "Water Breathing", "SAT": "slower hunger", "RES": "Resistance", "SPD": "Speed",
         "ABS": "Absorption", "HASTE": "Haste", "JUMP": "Jump Boost", "NV": "Night Vision", "REGEN": "Regeneration",
         "FIRE": "Fire Resistance", "WARM": "no freezing", "SLOW": "Slow Falling", "LUCK": "Luck"}
VANILLA = set("wheat water sugar egg milk honey apple carrot potato beetroot pumpkin cocoa mushroom beef porkchop chicken mutton cod "
              "salmon kelp bread sweet_berries".split())
# stand-ins that several items satisfy, and cooked vanilla meat
GENERIC = {"any_fruit", "any_nut", "any_seed", "any_fish", "any_fish_cooked", "any_fruit_juice", "porkchop_cooked",
           "chicken_cooked", "beef_cooked"}


def ids(mod):
    path = PROJECTS / f"Heirloom{mod}/common/src/main/resources/assets/heirloom{mod.lower()}/content.json"
    content = json.loads(path.read_text(encoding="utf-8"))
    return set(content["items"]) | {b["id"] for b in content["blocks"]}


MODS = {name: ids(name) for name in ("Kitchen", "Orchards", "Fields", "Pastures")}
missing = {}
# the wandering trader sells only what no Heirloom mod grows
PANTRY = set("salt cloves nutmeg ground_cloves ground_nutmeg cumin_seeds cumin_jar".split())


def needs(token):
    if token == "paprika":
        return "Fields"
    if token in PANTRY or token in VANILLA or token in GENERIC or token in MODS["Kitchen"]:
        return None
    for name in ("Orchards", "Fields", "Pastures"):
        if token in MODS[name]:
            return name
    missing[token] = missing.get(token, 0) + 1
    return "nothing yet"


def buff(code, count):
    minutes = 3 if count <= 2 else 5 if count <= 4 else 10
    if code == "none":
        return "ingredient, no buff"
    parts = [BUFFS[c.rstrip("2")] + (" II" if c.endswith("2") else "") for c in code.split(";")]
    return f"{', '.join(parts)} ({minutes} min)"


def main():
    lines = ["# Recipes and buffs (draft for review, nothing built from this yet)", "",
             "- Plates, bowls, cups, glasses and bottles come back after eating or drinking.",
             "- One meal buff and one drink buff at a time; a new one replaces the old. The shared harvest feast is the exception.",
             "- Several alcoholic drinks in a short time give a brief screen wobble.",
             "- Length follows effort: 1-2 ingredients 3 min, 3-4 ingredients 5 min, 5 or more 10 min.",
             "- The wandering trader and the butcher villager sell only salt, cloves, nutmeg and cumin. \"Needs\" names the other Heirloom mods a dish "
             "requires; without them, recipe viewers hide it.", ""]
    dishes = []
    for row in SHEET.strip().split("\n"):
        if row.startswith("## "):
            lines += ["", row, "", "| Dish | Made at | Ingredients | Needs | Buff |", "|---|---|---|---|---|"]
        elif row:
            ident, station, items, code = (x.strip() for x in row.split("|"))
            items = items.split()
            dishes.append(ident)
            other = sorted({n for n in map(needs, items) if n})
            pretty = ", ".join((f"{items.count(i)} " if items.count(i) > 1 else "") + ("cooked " + i[:-7].replace("_", " ") if i.endswith("_cooked") else i.replace("_", " ")) for i in dict.fromkeys(items))
            lines.append(f"| {ident.replace('_', ' ')} | {station} | {pretty} | {', '.join(other) or '-'} | {buff(code, len(items))} |")
    assert len(dishes) == len(set(dishes)), sorted({d for d in dishes if dishes.count(d) > 1})
    (ROOT / "docs").mkdir(exist_ok=True)
    (ROOT / "docs/RECIPES.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    tools = set("butter_churn cheese_knife cheese_press cheese_wax cheesecloth cooking_pot fermenting_crock kettle knife "
                "mixing_bowl mortar_and_pestle rennet whisk".split())
    other = {i for i in MODS["Kitchen"] if i.startswith(("empty_", "sliced_")) or i.endswith(("_jar", "_wheel")) or i in tools}
    blocks = set("butcher_block stove oven grill kitchen_counter cellar_barrel wood_smoker still aging_rack ice_box feast_table larder spice_rack".split())
    spices = set("cloves ground_cloves ground_cumin ground_nutmeg nutmeg paprika cumin_seeds".split())
    print("dishes", len(dishes), "without a row:", sorted(MODS["Kitchen"] - set(dishes) - other - blocks - spices))
    print("ingredients nothing provides:", missing)


main()
