# Heirloom Kitchen

Cooking stations and dishes with food bonuses.

- Mod id: `heirloomkitchen`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- License: MIT

## What it does
Cooking stations and about 250 dishes and drinks with food bonuses.

## Content
14 stations reworked (2026-12-22) into 13 blocks and 9 tool items, about 250 dishes and drinks, signature effects and free-form dishes.

- Blocks: butcher block, stove, oven, grill, kitchen counter, cellar barrel, wood smoker, still, aging rack, ice box, feast table, larder, spice rack.
- Tool items, used at a block and part of its recipes, not consumed: knife, cooking pot, kettle, mixing bowl, whisk, butter churn, cheese press, fermenting crock, mortar and pestle.
- Butcher block: place a food (its icon lies on top), right-click with the knife; chop animation and sound; the icon splits into slices.
- Mixing bowl: right-click with the whisk to stir, with an animation. It makes doughs, batters, pasta, cheese sauce, butters, dressed salads, smoothies, eggnog and other mixed things (the `mixing bowl` rows of docs/RECIPES.md), and has its own recipe viewer category.
- Larder block: stores food and slows spoilage.
- Cheese: about 30 kinds; aged cheeses come as wheels that can be placed and cut.
- Spices: salt, nutmeg, cloves, paprika and cumin join the ones Fields and Orchards grow, with spice jars. Sources not decided for salt, nutmeg, cloves and cumin; paprika is ground from peppers.
- Spice rack block: stores and shows jars. Mortar and pestle: tool item for grinding.
- Works on its own (no other Heirloom mod required): spices are optional in most recipes and add an extra bonus; the wandering trader and the butcher villager sell only what no Heirloom mod grows (salt, cloves, nutmeg and cumin); the wandering trader charges a high price; recipe viewers hide dishes nobody could make with what is installed.
- Station play (decided 2026-12-22): cooking and aging stations open a menu screen with slots, including one for the tool. Stove, oven, grill, smoker and still burn any furnace fuel. Food cooks or ages on a timer and is never ruined. Only prep tools (knife, whisk, mortar, churn, press) are hands-on, in the world.
- Spoilage (decided 2026-12-22): only fresh meat, fish, milk, produce and cooked dishes spoil; dry, cured, aged and preserved foods and drinks do not. Stale food loses its buff first and later turns into compost.
- Ingredient grades lengthen a dish's buff by their average. Food values are a bit better than vanilla: simple dishes match bread, big meals beat steak.
- Harvest feast: set on the feast table and shared; everyone who eats gets all four buffs, the one exception to one meal buff at a time. Aged cheese takes two steps (press, then rack). Alcohol: several drinks in a short time give a brief screen wobble. Stations and tools are crafted vanilla-style, all available from the start.
- Easy recipes config option (off by default): tool recipes craft in a crafting grid with the tool as a kept ingredient. Timed stations (oven, smoker, still, aging rack, cellar barrel and the like) are still required.

## How it plays
Works alone on vanilla ingredients. Food spoils, with a config option to turn spoilage off. Other farming mods' items work through tags.

## Build choices (26.3, made while building)
- Every dish is read from docs/RECIPES.md by scripts/gen_data.py; recipes are datapack JSON (`heirloomkitchen:cooking`, `heirloomkitchen:chopping`, `heirloomkitchen:shapeless`). Food values and buffs per dish are config values (defaults in `foods.json`).
- Hand work happens at the kitchen counter: with the tool in its slot, right click with an empty hand (mortar, churn, press) or with a whisk (mixing bowl); sneak right click opens the menu. Holding a tool and clicking the counter sets it in the empty tool slot.
- Pot, kettle and crock are tool slot items on timed stations (stove and cellar barrel). Stove "pan" dishes need no tool.
- The butcher block takes several ingredients one by one for salsa and sausages.
- Soups and stews need a stew bowl and give it back.
- One extra spice or herb in a cooked dish's free slot seasons it: buffs last 25% longer.
- Fuel is counted as burn time, 200 a batch, so coal does eight and none is wasted.
- Numbers table tiers decide hunger and saturation; buff lengths are the ones in RECIPES.md, with roasts and the harvest feast at 10 minutes.
- A harvest feast set on the feast table gives 8 servings.
- Spices without the other mods: salt boiled from water on the stove (pot), nutmeg and cloves from jungle leaves, cumin seeds from grass; also the butcher villager and wandering trader.
- Easy recipes cover the counter's hand work and the butcher block, not pot or kettle cooking.
- Young cheese wheels, young whiskey and young rum are the first step of two step recipes.
- A finished batch joins a lot only when it is exactly the same stack (grade, seasoning and day). Otherwise it queues behind the result slot, up to 8 lots, and the next moves up when the slot is emptied. The station waits, spending no fuel, only when the queue is full.
- Hoppers and pipes: bottom takes results and containers, top feeds ingredients, sides feed fuel and tools (the counter's sides also take ingredients, since a standing tool covers its top). The upper half of a tall station and a standing counter tool pass through to the station. The butcher block takes food in and gives only finished cuts from below. An ingredient with no date gets none while it waits in a station, so the next one can stack onto it.
- Food is stamped with its day when carried or in kitchen storage; food in other chests starts aging once seen. Underground slows carried and larder food, not ordinary chests.
- Arc Effects is not used: none of its presets fits a chopping crumb or a tool stroke, so this mod has no setting for it.

## Plate, bowl and cup builder (asked 2026-12-22)
Plates, bowls and drinks are also built freely, as ordinary crafting-grid recipes (one special recipe, `heirloomkitchen:meal`), alongside the named dishes.

- Vessels: plate (new item, 3 clay balls in a row makes 3) with up to 3 foods; empty stew bowl with up to 4; empty mug or glass with a drink or liquid and up to 2 additions. Any mod's food or drink counts, by its food and consumable components, the `meal/foods` and `meal/drinks` tags; `meal/excluded` keeps items out.
- A recipe with a name of its own for the same grid wins. The vessel comes back after eating or drinking, and buckets, bottles and bowls come back from the grid.
- Icon: drawn at render time from the vessel, a liquid tinted from the contents (bowls and cups) and small copies of each ingredient's icon.
- Name: main ingredient first (the most filling; the drink for a cup); long names end in "with N More".
- Buff: the main ingredient's food group (`group/*` tags, else a named dish's own first buff): meat Strength, fish Water Breathing, grain slower hunger, vegetable Resistance, fruit Speed, dairy Absorption. Three groups, grade stars and one spice lengthen it. Food values add up. Same one-meal, one-drink limit. Spoils as its fastest-spoiling ingredient does.
- Numbers are in the `meals` config section: 5 minute buff, x1.5 for 3 groups, cap 20.
- Recipe viewers show example plates, bowls and cups on their own page.
- Each combination is its own linkable thing: the `heirloomkitchen:meal` component holds only vessel, drink and foods (sorted by id), viewers tell meals apart by it and show the recipe of the one looked up, and commands, datapacks, quests and ModJS can name it (docs/scripting.md). Lore is drawn from the component, so a meal given by command has it too.
- Barely Core has no item model registration, so the icon's model type is registered on NeoForge directly (`core-bypass`).

## First iteration
Tonight: project scaffold with blocks and items registered with their art. No mechanics.

## Later
All mechanics, recipes, recipe viewers, ModJS and KubeJS, wiki, listing and release.

## Dependencies
Barely Core (required). Arc Effects, Kitted, addon of another mod and guide book: not asked before tonight's scaffold; none assumed, Casey to confirm.

Arc Effects (optional): when it is installed, vanilla particle effects (fire, smoke, steam, sparks, crumbs and the like) and the mod's own animations can be replaced with Arc Effects ones, with a config option to turn this off. This applies only to the Heirloom mods' own blocks, tools and animals; vanilla effects elsewhere in the world are never changed. Without it, everything works as before.

Every number (food values, buffs and their lengths, spoil times and storage rates, station times, growth, breeding, soil, production and trade prices) is a config option; the values in the series numbers table are only defaults.

Config screen: every option is editable in game from the mod list's Config button, through Barely Core's config screen. The mod list shows the mod's icon and banner (`iconFile` and `bannerFile`).

## Look
Detailed 32px textures on normal blocks; vanilla shapes for anything vanilla already has; empty versions of new containers. See art/.

## Questions asked
- Q: What should playing the Heirloom mods feel like? A: Cozy but deep.
- Q: Which mod is built first? A: Orchards, then Fields, Pastures and Kitchen.
- Q: How are traits shown? A: Visible grades.
- Q: Public or private repositories? A: Public.
- Q: How far should each build go tonight? A: Scaffold with art.
- Q: New biomes for the trees? A: No, vanilla biomes and rare ancient trees.
- Q: Minecraft versions newer than NeoForge 26.3? A: Not asked; 26.4 exists and can be a later port.

## Compatibility (required for the first release)

- [x] BEI, JEI, REI, EMI (whatever this Minecraft version and loader has), or "adds no items, blocks, fluids or recipes"
- [x] SMWTI or Jade, or "adds no blocks or entities"
- [x] ModJS global, then the KubeJS bridge and datapack JSON (no KubeJS build for 26.3: datapack JSON)

## Playthrough changes (2026-12-22)

Sliced food
- One item, `heirloomkitchen:sliced_food`, for every food of every mod. Its `heirloomkitchen:source` component names the food. It is named "Sliced X", fills, spoils, buffs and keeps its grade as X does, and its icon is X's own icon cut into four strips when drawn (flat icons on the slant, blocks straight across).
- A food can be sliced only while some loaded recipe takes it sliced (datapack and script recipes count), and it is not a drink, a meal or served in a vessel; what is not eaten raw is added by tag `sliceable` (mushrooms, chilies and the like). Cheese wheels keep their own chopping recipes and give cheese pieces. Strokes: `cooking.sliceChops`.
- It is hidden from BEI's item list; each sliced food still has its chopping page there.
- Recipes that say "sliced" in docs/RECIPES.md take only the sliced form (datapack ingredient `heirloomkitchen:sliced`, field `of`). 47 recipes: sandwiches, burgers, wraps, pizzas, salads, soups and stews, pies and a few more. Mixes made on the butcher block itself (salsa, sausages) still take whole food.
- In meal data a sliced part is written `heirloomkitchen:sliced/<mod>/<food>`.

Plates, bowls and cups
- Only food goes on. Refused: empty vessels, composed meals, drinks (except the one drink of a cup), and every dish whose picture is a vessel with food in it (tag `meal/in_vessel`). That includes roast chicken, mashed potatoes, the salads, soups, stews and jams. A cup's picture shows its drink as color only.

Counter tools
- Mixing bowl, butter churn, cheese press and mortar and pestle are blocks that stand on the kitchen counter; the counter uses them as its tool and clicking them is clicking the counter. They break if the counter goes, and a recipe grid hands them back. One found in an old counter's tool slot is set on top.

Icons
- Cheese wheels and the four counter tools show their block model in the inventory. Young (unaged) wheels are items only and keep their flat picture.

