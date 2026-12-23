// Every call, event and datapack hook in docs/scripting.md, run by scripts/modjs_test.py in a real server with ModJS.
const ItemStack = Java.loadClass('net.minecraft.world.item.ItemStack');
const CraftingInput = Java.loadClass('net.minecraft.world.item.crafting.CraftingInput');
const Pos = Java.loadClass('net.minecraft.core.BlockPos');
const FakePlayerFactory = Java.loadClass('net.neoforged.neoforge.common.util.FakePlayerFactory');

let failures = 0;
function check(name, ok, seen) {
  if (!ok) failures++;
  console.log('SCRIPTTEST ' + (ok ? 'PASS ' : 'FAIL ') + name + (ok || seen === undefined ? '' : ' (saw ' + seen + ')'));
}
function attempt(name, test) {
  try {
    test();
  } catch (e) {
    check(name + ' threw ' + e, false);
  }
}
const same = (a, b) => ItemStack.isSameItemSameComponents(a, b);

const eaten = [];
const cooked = [];
check('on() takes dishEaten', HeirloomKitchen.on('dishEaten', event => eaten.push(event)) === true);
check('on() takes dishCooked', HeirloomKitchen.on('dishCooked', event => cooked.push(event)) === true);
check('on() refuses an event that does not exist', HeirloomKitchen.on('dishBurnt', () => {}) === false);
// one failing listener does not stop the others
HeirloomKitchen.on('dishEaten', () => { throw new Error('a listener that fails on purpose'); });
let after = 0;
HeirloomKitchen.on('dishEaten', () => { after++; });

const plate = foods => ({ id: 'heirloomkitchen:meal_plate',
  components: { 'heirloomkitchen:meal': { vessel: 'heirloomkitchen:plate', foods: foods } } });

ServerEvents.recipes(event => {
  event.custom({ type: 'heirloomkitchen:cooking', station: 'counter', time: 'counter',
    ingredients: [{ ingredient: 'minecraft:stick', count: 2 }], result: { id: 'heirloomkitchen:hardtack', count: 3 } }).id('scripttest:counter');
  // no recipe of the mod takes a sliced poisonous potato, so only this one makes it sliceable
  event.custom({ type: 'heirloomkitchen:shapeless', result: plate(['minecraft:cooked_beef']),
    ingredients: ['minecraft:flint', { 'neoforge:ingredient_type': 'heirloomkitchen:sliced', of: 'minecraft:poisonous_potato' }] }).id('scripttest:plate');
  event.custom({ type: 'minecraft:crafting_shapeless', category: 'misc', result: { id: 'minecraft:emerald' }, ingredients: [
    { 'neoforge:ingredient_type': 'neoforge:components', items: 'heirloomkitchen:meal_plate', components: plate(['minecraft:cooked_beef']).components }]
  }).id('scripttest:from_plate');
  event.remove({ id: 'heirloomkitchen:cooking/beef_stew' });
});

function recipe(server, id) {
  for (let holder of server.getRecipeManager().getRecipes()) {
    if (String(holder.id().identifier()) === id) return holder.value();
  }
  return null;
}
const grid = item => CraftingInput.of(1, 1, [item]);
const ItemRegistry = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries').ITEM;
const Ident = Java.loadClass('net.minecraft.resources.Identifier');
const stack = (id, count) => new ItemStack(ItemRegistry.getValue(Ident.parse(id)), count || 1);

function meals(level) {
  const lunch = HeirloomKitchen.buildMeal('plate', ['minecraft:cooked_beef', 'minecraft:carrot']);
  check('buildMeal makes a plate', lunch !== null && String(lunch.getItem()) === 'heirloomkitchen:meal_plate', lunch);
  const read = HeirloomKitchen.readMeal(lunch);
  check('readMeal gives the vessel', read.vessel === 'heirloomkitchen:plate', read.vessel);
  check('readMeal gives an empty drink for a plate', read.drink === '', read.drink);
  check('readMeal gives the foods, sorted', read.foods.length === 2 && read.foods[0] === 'minecraft:carrot' && read.foods[1] === 'minecraft:cooked_beef', read.foods);
  check('readMeal gives the parts, main first', read.parts[0] === 'minecraft:cooked_beef', read.parts);
  check('readMeal gives name, stars and seasoned', read.name.length > 0 && read.stars === 1 && read.seasoned === false, [read.name, read.stars, read.seasoned]);
  console.log('SCRIPTTEST name of the plate: ' + read.name);
  const cup = HeirloomKitchen.buildMeal('empty_mug', ['minecraft:cookie', 'minecraft:milk_bucket']);
  check('a cup\'s drink is picked out', cup !== null && HeirloomKitchen.readMeal(cup).drink === 'minecraft:milk_bucket'
    && HeirloomKitchen.readMeal(cup).foods.length === 1, cup);
  check('a bowl and a glass are built', HeirloomKitchen.buildMeal('empty_stew_bowl', ['minecraft:bread']) !== null
    && HeirloomKitchen.buildMeal('heirloomkitchen:empty_glass', ['heirloomkitchen:apple_juice_glass']) !== null);
  const sliced = HeirloomKitchen.buildMeal('plate', ['heirloomkitchen:sliced/minecraft/' + ['car', 'rot'].join('')]);
  check('a sliced part is taken', sliced !== null && HeirloomKitchen.readMeal(sliced).foods[0] === 'heirloomkitchen:sliced/minecraft/carrot', sliced);
  let food = 'cooked_';
  food += 'beef';
  check('an id joined in the script is taken', HeirloomKitchen.buildMeal('plate', ['minecraft:' + food]) !== null);
  check('no plate, bowl or cup goes on a plate', ['heirloomkitchen:plate', 'heirloomkitchen:empty_stew_bowl', 'heirloomkitchen:beef_stew',
    'minecraft:mushroom_stew', 'heirloomkitchen:meal_plate'].every(id => HeirloomKitchen.buildMeal('plate', [id]) === null));
  check('wrong vessels, foods and cups give null', HeirloomKitchen.buildMeal('minecraft:bucket', ['minecraft:bread']) === null
    && HeirloomKitchen.buildMeal('plate', ['minecraft:stone']) === null && HeirloomKitchen.buildMeal('plate', ['no such food']) === null
    && HeirloomKitchen.buildMeal('plate', []) === null && HeirloomKitchen.buildMeal('empty_mug', ['minecraft:cookie']) === null);
  check('readMeal gives null for anything else', HeirloomKitchen.readMeal(stack('minecraft:bread')) === null);

  const all = HeirloomKitchen.foods();
  check('foods() lists full ids', all.length > 200 && all.indexOf('heirloomkitchen:beef_stew') >= 0, all.length);
  const stew = HeirloomKitchen.food('beef_stew');
  check('food() gives the numbers', stew.hunger > 0 && stew.saturation > 0 && stew.buffMinutes > 0 && stew.buffs.indexOf('minecraft:strength') >= 0,
    [stew.hunger, stew.saturation, stew.buffMinutes, stew.buffs]);
  check('food() reads every id foods() gives', Array.from(all).every(id => HeirloomKitchen.food(id) !== null));
  check('food() gives null for anything else', HeirloomKitchen.food('minecraft:bread') === null && HeirloomKitchen.food('nothing') === null);
  check('ids and Item.of() stand for stacks', HeirloomKitchen.buffs(level, Item.of('heirloomkitchen:beef_stew')).length === 2
    && HeirloomKitchen.buffs(level, 'heirloomkitchen:beef_stew').length === 2 && HeirloomKitchen.grade(Item.of('minecraft:bread')) === 1
    && HeirloomKitchen.isStale(level, 'minecraft:bread') === false && HeirloomKitchen.readMeal(Item.of('minecraft:bread')) === null
    && HeirloomKitchen.buildMeal('plate', [Item.of('minecraft:bread')]) !== null);
  check('grade() gives 1 for a plain stack', HeirloomKitchen.grade(stack('heirloomkitchen:beef_stew')) === 1);
  check('isStale() is false for new food', HeirloomKitchen.isStale(level, stack('heirloomkitchen:beef_stew')) === false);
  const buffs = HeirloomKitchen.buffs(level, stack('heirloomkitchen:beef_stew'));
  check('buffs() lists effect ids', buffs.length === 2 && buffs[0] === 'minecraft:strength', buffs);
}

function recipes(server, level) {
  const made = recipe(server, 'scripttest:plate');
  const potato = HeirloomKitchen.buildMeal('plate', ['minecraft:cooked_beef']);
  check('a script recipe gives a composed plate', made !== null && same(made.assemble(grid(stack('minecraft:flint'))), potato));
  const Sliced = Java.loadClass('com.itmecasey.heirloomkitchen.neoforge.Sliced');
  check('a food only a script recipe takes sliced can be sliced', Sliced.used(server, stack('minecraft:poisonous_potato')) === true
    && Sliced.used(server, stack('minecraft:rotten_flesh')) === false);
  const back = recipe(server, 'scripttest:from_plate');
  check('a script recipe takes exactly that plate', back !== null && back.matches(grid(potato), level)
    && !back.matches(grid(HeirloomKitchen.buildMeal('plate', ['minecraft:bread'])), level));
  check('a script can remove a dish', recipe(server, 'heirloomkitchen:cooking/beef_stew') === null);
  const given = server.getCommands();
  given.performPrefixedCommand(server.createCommandSourceStack(), 'forceload add 0 0');
  [['plate', 'heirloomkitchen:meal_plate[heirloomkitchen:meal={vessel:"heirloomkitchen:plate",foods:["minecraft:cooked_beef","minecraft:baked_potato"]}]',
      HeirloomKitchen.buildMeal('plate', ['minecraft:baked_potato', 'minecraft:cooked_beef'])],
    ['cup', 'heirloomkitchen:meal_cup[heirloomkitchen:meal={vessel:"heirloomkitchen:empty_mug",drink:"minecraft:milk_bucket",foods:["minecraft:cookie"]}]',
      HeirloomKitchen.buildMeal('empty_mug', ['minecraft:milk_bucket', 'minecraft:cookie'])]].forEach(entry => {
    const name = entry[0], id = entry[1], item = entry[2];
    // the documented /give text, put in a barrel because the server has no player
    given.performPrefixedCommand(server.createCommandSourceStack(), 'setblock 0 201 0 minecraft:barrel');
    given.performPrefixedCommand(server.createCommandSourceStack(), 'item replace block 0 201 0 container.0 with ' + id);
    check('the command\'s ' + name + ' equals the script\'s', same(level.getBlockEntity(new Pos(0, 201, 0)).getItem(0), item));
    given.performPrefixedCommand(server.createCommandSourceStack(), 'setblock 0 201 0 minecraft:air');
  });
}

function eating(level) {
  const player = FakePlayerFactory.getMinecraft(level);
  const meal = HeirloomKitchen.buildMeal('plate', ['minecraft:cooked_beef']);
  [stack('heirloomkitchen:beef_stew'), stack('heirloomkitchen:red_wine'), meal].forEach(food => {
    const heard = eaten.length;
    const before = food.copy();
    const id = String(food.getItem());
    food.finishUsingItem(level, player);
    const event = eaten[eaten.length - 1];
    check('dishEaten for ' + id, eaten.length === heard + 1 && event.item === id && same(event.stack, before)
      && event.player.getUUID().equals(player.getUUID()), eaten.length - heard);
  });
  check('a failing listener does not stop the next', after === 3, after);
  check('the startup script heard them too', global.startupEaten === 3, global.startupEaten);
}

function cooking(server, level, done) {
  const run = line => server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), line);
  run('forceload add 0 0');
  run('setblock 4 200 4 minecraft:air');
  run('setblock 4 200 4 heirloomkitchen:kitchen_counter[facing=north]');
  check('stationAt gives null where there is none', HeirloomKitchen.stationAt(level, 4, 210, 4) === null);
  const counter = level.getBlockEntity(new Pos(4, 200, 4));
  const empty = HeirloomKitchen.stationAt(level, 4, 200, 4);
  check('stationAt reads an empty counter', empty.station === 'counter' && empty.recipe === '' && empty.servings === 0 && empty.queue.length === 0
    && empty.items.length === counter.getContainerSize(), [empty.station, empty.recipe, empty.items.length]);
  let slot = -1;
  for (let i = 0; i < counter.getContainerSize() && slot < 0; i++) {
    if (counter.canPlaceItem(i, stack('minecraft:stick'))) slot = i;
  }
  counter.setItem(slot, stack('minecraft:stick', 2));
  Utils.runAfter(20, () => attempt('stationAt while cooking', () => {
    const busy = HeirloomKitchen.stationAt(level, 4, 200, 4);
    check('stationAt gives the recipe being made', busy.recipe === 'scripttest:counter', busy.recipe);
    check('stationAt gives what is in it', Array.from(busy.items).filter(item => String(item.getItem()) === 'minecraft:stick').length === 1);
  }));
  Utils.runAfter(300, () => attempt('dishCooked', () => {
    check('dishCooked fires once for the batch', cooked.length === 1, cooked.length);
    const event = cooked[0];
    check('dishCooked says what and where', event.item === 'heirloomkitchen:hardtack' && event.stack.getCount() === 3
      && event.pos.getX() === 4 && event.pos.getY() === 200 && event.level === level, [event.item, event.stack, event.pos]);
    event.stack.setCount(1);
    const full = HeirloomKitchen.stationAt(level, 4, 200, 4);
    check('changing the event\'s stack leaves the station alone', Array.from(full.items).some(item => String(item.getItem()) === 'heirloomkitchen:hardtack' && item.getCount() === 3));
    // two more lots, the second one graded, so that it waits behind the result
    const Grade = Java.loadClass('com.itmecasey.heirloomkitchen.neoforge.Grade');
    counter.setItem(slot, Grade.mark(stack('minecraft:stick', 2), 5, false));
    check('grade() reads stars', HeirloomKitchen.grade(counter.getItem(slot)) === 5);
    Utils.runAfter(300, () => attempt('the queue', () => {
      const queued = HeirloomKitchen.stationAt(level, 4, 200, 4).queue;
      check('stationAt gives the lots waiting', queued.length === 1 && HeirloomKitchen.grade(queued[0]) === 5, queued.length);
      run('setblock 4 200 4 minecraft:air');
      run('forceload remove 0 0');
      done();
    }));
  }));
}

function finish(server) {
  console.log('SCRIPTTEST DONE failures=' + (failures + (global.failures || 0)));
  server.halt(false);
}

if (global.reloading) {
  // the second run of this file, after /reload
  global.reloading = false;
  Utils.runAfter(100, () => {
    const server = global.server;
    const level = server.overworld();
    attempt('after a reload', () => {
      const before = global.startupEaten;
      stack('heirloomkitchen:beef_stew').finishUsingItem(level, FakePlayerFactory.getMinecraft(level));
      check('after a reload a server listener hears a dish once', eaten.length === 1, eaten.length);
      check('the script\'s old listeners are gone', global.oldEaten.length === global.oldCount, global.oldEaten.length);
      check('the startup listener still hears it once', global.startupEaten === before + 1, global.startupEaten - before);
    });
    finish(server);
  });
} else {
  ServerEvents.loaded(event => {
    const server = event.server;
    const level = server.overworld();
    attempt('meals', () => meals(level));
    attempt('recipes', () => recipes(server, level));
    attempt('eating', () => eating(level));
    attempt('cooking', () => cooking(server, level, () => {
      global.reloading = true;
      global.server = server;
      global.failures = failures;
      global.oldEaten = eaten;
      global.oldCount = eaten.length;
      server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), 'reload');
    }));
  });
}
