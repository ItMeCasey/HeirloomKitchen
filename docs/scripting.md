# Scripting

## The composed meal component

Plates, bowls, mugs and glasses made in the crafting grid are three items, `heirloomkitchen:meal_plate`,
`heirloomkitchen:meal_bowl` and `heirloomkitchen:meal_cup`. What is in one is the `heirloomkitchen:meal` component:

| Field | Meaning |
| --- | --- |
| `vessel` | `heirloomkitchen:plate`, `heirloomkitchen:empty_stew_bowl`, `heirloomkitchen:empty_mug` or `heirloomkitchen:empty_glass` |
| `drink` | A cup's drink or liquid; left out for plates and bowls |
| `foods` | One id for each other food |

The order of `foods` does not matter: it is stored sorted by id, so the same ingredients always compare equal. Grade stars
are `heirloomkitchen:grade` (2 to 5) and a spice is `heirloomkitchen:seasoned=true`. Name, lore, buffs, food values and
icon are worked out from these.

## Commands

```
/give @s heirloomkitchen:meal_plate[heirloomkitchen:meal={vessel:"heirloomkitchen:plate",foods:["minecraft:cooked_beef","minecraft:baked_potato"]}]
/give @s heirloomkitchen:meal_cup[heirloomkitchen:meal={vessel:"heirloomkitchen:empty_mug",drink:"minecraft:milk_bucket",foods:["minecraft:cookie"]}]
```

## Datapack recipes, ingredients and quests

As a result:

```json
{ "id": "heirloomkitchen:meal_plate",
  "components": { "heirloomkitchen:meal": { "vessel": "heirloomkitchen:plate", "foods": ["minecraft:cooked_beef"] } } }
```

As an ingredient:

```json
{ "neoforge:ingredient_type": "neoforge:components", "items": "heirloomkitchen:meal_plate",
  "components": { "heirloomkitchen:meal": { "vessel": "heirloomkitchen:plate", "foods": ["minecraft:cooked_beef"] } } }
```

A quest that matches components matches one exact meal by the same `heirloomkitchen:meal` value.

## ModJS

The `HeirloomKitchen` global:

| Call | Gives |
| --- | --- |
| `buildMeal(vessel, ids)` | The composed stack, or null. `vessel` is `"plate"`, `"empty_stew_bowl"`, `"empty_mug"` or `"empty_glass"`; a cup's drink is picked out of `ids`. A sliced part is written `heirloomkitchen:sliced/<mod>/<food>` |
| `readMeal(stack)` | `vessel`, `drink`, `foods`, `parts` (main first), `name`, `stars`, `seasoned`; null when the stack is not a composed meal |
| `foods()` | The full id of every dish and drink, such as `heirloomkitchen:beef_stew` |
| `food(id)` | `hunger`, `saturation`, `buffMinutes` and `buffs` for one of those ids (the namespace may be left out); null for anything else |
| `grade(stack)`, `isStale(level, stack)`, `buffs(level, stack)` | What a stack counts as |
| `stationAt(level, x, y, z)` | `station`, `recipe`, `servings`, `items` (every slot) and `queue` (finished lots waiting behind the result slot, next first) |
| `on("dishEaten" or "dishCooked", listener)` | Events |

```js
var lunch = HeirloomKitchen.buildMeal("plate", ["minecraft:cooked_beef", "minecraft:carrot"])
```
