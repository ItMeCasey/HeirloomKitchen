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

## Kitchen recipes

Recipe types: `heirloomkitchen:cooking` (the stations and counter tools), `heirloomkitchen:chopping` (the butcher block) and
`heirloomkitchen:shapeless` (a crafting grid recipe whose dish takes its ingredients' average grade). Add them with a data
pack or `event.custom`, and remove or replace the mod's own by id, such as `heirloomkitchen:cooking/beef_stew`.

```js
ServerEvents.recipes(event => {
  event.custom({ type: 'heirloomkitchen:cooking', station: 'counter', time: 'counter',
    ingredients: [{ ingredient: 'minecraft:stick', count: 2 }], result: { id: 'heirloomkitchen:hardtack', count: 3 } })
  event.remove({ id: 'heirloomkitchen:cooking/beef_stew' })
})
```

`station` is `counter`, `stove`, `oven`, `grill`, `smoker`, `still`, `rack`, `barrel`, `ice_box`, `feast_table` or
`butcher_block`; `tool` is the item in the tool slot or on the counter; `time` names a time or stroke count from the config
and `ticks` sets an exact one. A food can be sliced once some recipe takes it sliced:
`{ "neoforge:ingredient_type": "heirloomkitchen:sliced", "of": "minecraft:apple" }`.

## ModJS

The `HeirloomKitchen` global, in startup and server scripts:

| Call | Gives |
| --- | --- |
| `buildMeal(vessel, ids)` | The composed stack, or null when something cannot go in that vessel. `vessel` is `"plate"`, `"empty_stew_bowl"`, `"empty_mug"` or `"empty_glass"`; a cup needs one drink, which is picked out of `ids`. A sliced part is written `heirloomkitchen:sliced/<mod>/<food>` |
| `readMeal(stack)` | `vessel`, `drink` (empty for plates and bowls), `foods`, `parts` (main first), `name`, `stars`, `seasoned`; null when the stack is not a composed meal |
| `foods()` | The full id of every dish and drink, such as `heirloomkitchen:beef_stew` |
| `food(id)` | `hunger`, `saturation`, `buffMinutes` and `buffs` (`effect@level`, comma separated) for one of those ids (the namespace may be left out); null for anything else |
| `grade(stack)`, `isStale(level, stack)`, `buffs(level, stack)` | Stars from 1 to 5, whether it is stale, and the ids of the effects it gives |
| `stationAt(level, x, y, z)` | `station`, `recipe` (being made, or empty), `servings`, `items` (every slot) and `queue` (finished lots waiting behind the result slot, next first), all copies; null when there is no station |
| `on(event, listener)` | Listens to an event; false when there is no such event |

| Event | Fires | Fields |
| --- | --- | --- |
| `dishEaten` | When a player eats or drinks a dish, a composed meal, sliced food or a feast serving | `player`, `item`, `stack` |
| `dishCooked` | When a station or a counter tool finishes a batch | `level`, `pos`, `item`, `stack` |

`item` is the id and `stack` a copy. A `stack` argument is a stack from an event, an id or `Item.of(...)`. Lists have
`length` and `[0]`; `Array.from(list)` makes an array.

```js
let lunch = HeirloomKitchen.buildMeal("plate", ["minecraft:cooked_beef", "minecraft:carrot"])
console.log(HeirloomKitchen.readMeal(lunch).name)

HeirloomKitchen.on("dishEaten", event => {
  console.log(event.player.getName().getString() + " had " + event.item)
})
```

## KubeJS

With KubeJS installed the mod writes `heirloomkitchen.js` into `kubejs/startup_scripts/` and `kubejs/server_scripts/` (once,
never overwriting them), which put the same calls in `global.HeirloomKitchen`. There is no KubeJS build for NeoForge 26.3, so
this has been compiled but never run with KubeJS; there the datapack recipes above are what scripts and packs change.
