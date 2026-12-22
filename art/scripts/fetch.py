"""Downloads the PixelLab food sprites and names them. Run once per batch."""
import io
import urllib.request
from pathlib import Path

from PIL import Image, ImageDraw

ART = Path(__file__).resolve().parent.parent
URL = "https://backblaze.pixellab.ai/file/pixellab-characters/objects/36262a20-cef9-4b5c-9383-e88225a38f12/{}/rotations/frame_{}.png"
# repainted by hand after download; keep the local file
HAND_EDITED = {"empty_mug"}
BATCHES = {
    "bakes": ("5f983718-2dd4-49bc-a1e7-f85cc6677677", """rye_bread corn_flatbread sourdough oat_bread herb_focaccia pretzel bagel naan tortillas
        cornbread cinnamon_bread banana_bread apple_pie cherry_pie blueberry_pie pecan_pie lemon_meringue_pie peach_tart strawberry_tart
        pumpkin_hand_pie meat_pot_pie quiche raspberry_tart fig_galette carrot_cake chocolate_cake apple_crumble cheesecake croissant
        cinnamon_roll blueberry_muffin raspberry_danish chocolate_eclair cream_puff honey_cake olive_oil_cake pistachio_baklava
        walnut_brownie oatmeal_cookie almond_biscotti date_square macaron pancakes waffle crepe french_toast scone doughnut
        margherita_pizza mushroom_pizza calzone garlic_bread cheese_straws hazelnut_torte lime_tart plum_cake gingerbread_cookie
        fruit_cake shortbread churros strudel bread_pudding sticky_bun coconut_macaroons"""),
    "meals": ("e06d833d-75d2-4d5e-87a1-9e92a4fda02e", """tomato_soup onion_soup leek_potato_soup corn_chowder chicken_noodle_soup beef_stew
        lamb_stew venison_stew seafood_gumbo bean_chili bone_broth mushroom_soup garden_salad caesar_salad fruit_salad coleslaw
        spinach_pear_salad greek_salad quinoa_salad cucumber_salad ham_sandwich beef_burger chicken_sandwich grilled_cheese
        pulled_pork_bun fish_sandwich mushroom_burger vegetable_wrap taco burrito tomato_spaghetti pesto_pasta fettuccine lasagna ramen
        soba_noodles egg_fried_rice mushroom_risotto rice_and_beans sushi_rolls paella curry_rice stuffed_peppers dumplings omelette
        fried_eggs shakshuka mashed_potatoes roast_chicken roast_turkey glazed_ham roast_duck roast_lamb_rack sliced_brisket
        venison_roast stuffed_goose grilled_trout fried_catfish crayfish_boil buttered_snails kebab barbecue_ribs harvest_feast
        roast_vegetables"""),
    "larder": ("03f0710c-8f45-4237-93c8-105314c8c055", """cheddar goat_cheese sheep_cheese buffalo_mozzarella blue_cheese brie yogurt
        honey_fruit_yogurt vanilla_ice_cream strawberry_ice_cream chocolate_ice_cream mango_sorbet pork_sausages salami smoked_bacon
        beef_jerky prosciutto smoked_fish black_pudding venison_jerky strawberry_jam blueberry_jam apricot_jam orange_marmalade
        apple_butter pickled_cucumbers pickled_onions sauerkraut kimchi pickled_beets tomato_sauce pesto chili_sauce mustard mayonnaise
        salsa hummus maple_butter peanut_brittle chocolate_bar chocolate_truffles caramels fruit_leather honey_drops candied_nuts
        nougat marzipan lollipop trail_mix hardtack pemmican dried_fruit_pouch travel_ration salted_pork butter curds dried_noodles
        bread_dough flour_sack pie_dough cake_batter pasta_sheets cream_jug tofu"""),
    "drinks": ("79c7ac28-3bb1-4bc3-a967-b791eccf5e96", """apple_juice_glass orange_juice_glass grape_juice_glass pink_lemonade
        berry_smoothie mango_smoothie mulled_cider pear_cider red_wine white_wine plum_wine mead pale_ale stout wheat_beer rice_wine
        black_tea green_tea mint_tea ginger_tea chamomile_tea coffee latte hot_chocolate chai iced_coffee fruit_brandy whiskey rum
        herbal_liqueur milkshake eggnog empty_wine_bottle empty_mug empty_teacup empty_glass empty_jam_jar empty_stew_bowl
        empty_brandy_bottle empty_flask"""),
}

for batch, (obj, names) in BATCHES.items():
    names = names.split()
    sheet = Image.new("RGBA", (8 * 120, (len(names) + 7) // 8 * 120), (86, 88, 108, 255))
    draw = ImageDraw.Draw(sheet)
    for i, name in enumerate(names):
        request = urllib.request.Request(URL.format(obj, i), headers={"User-Agent": "Mozilla/5.0"})
        im = Image.open(io.BytesIO(urllib.request.urlopen(request).read())).convert("RGBA")
        folder = "empty" if name.startswith("empty_") else "drink" if batch == "drinks" else "food"
        out = ART / "items" / folder / f"{name}.png"
        if name in HAND_EDITED:
            im = Image.open(out).convert("RGBA")
        else:
            im.save(out)
        x, y = i % 8 * 120, i // 8 * 120
        sheet.alpha_composite(im.resize((96, 96), Image.NEAREST), (x + 12, y + 4))
        draw.text((x + 4, y + 104), name, fill="white")
    sheet.save(ART / "sheets" / f"{batch}.png")
    print(batch, len(names))
