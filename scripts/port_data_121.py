#!/usr/bin/env python3
"""Writes the 1.21.1 data and item models from the 26.1 ones: ingredients are objects there, and each item has a models/item file."""
import json
import pathlib
import shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent
# the shared data is in the 26.x shape too, so the 1.x builds leave common's data out and take these copies, one per
# loader: the shared files, then that loader's own
SHARED = [ROOT / 'common/src/main/resources/data', ROOT / 'version-26.1/src/main/resources/data']
OUT = ROOT / 'version-1.21.1/src'
ASSETS = ROOT / 'common/src/main/resources/assets/heirloomkitchen'
# item models drawn by code, and the plain model each stands in with
STANDS = {'meal_plate': 'heirloomkitchen:item/plate', 'meal_bowl': 'heirloomkitchen:item/empty_stew_bowl',
          'meal_cup': 'heirloomkitchen:item/empty_mug', 'sliced_food': 'minecraft:item/bread'}


def ingredient(value):
    if isinstance(value, list):
        return [ingredient(v) for v in value]
    if isinstance(value, str):
        value = 'minecraft:chain' if value == 'minecraft:iron_chain' else value
        return {'tag': value[1:]} if value.startswith('#') else {'item': value}
    # an ingredient of our own kind, around another one
    out = dict(value)
    if 'neoforge:ingredient_type' in out:
        out = {'type': out.pop('neoforge:ingredient_type'), **out}
    if 'of' in out:
        out['of'] = ingredient(out['of'])
    return out


def recipe(data):
    if 'ingredient' in data:
        data['ingredient'] = ingredient(data['ingredient'])
    if 'ingredients' in data:
        # a cooking recipe pairs each ingredient with a count
        data['ingredients'] = [{**v, 'ingredient': ingredient(v['ingredient'])} if isinstance(v, dict) and 'ingredient' in v
                               else ingredient(v) for v in data['ingredients']]
    if 'key' in data:
        data['key'] = {k: ingredient(v) for k, v in data['key'].items()}
    return data


def loot(value):
    """Later versions name a condition or function by "type" and allow one without a list; here the old names are read, and
    anything else is silently ignored."""
    if isinstance(value, list):
        return [loot(v) for v in value]
    if not isinstance(value, dict):
        return value
    out = {}
    for key, inner in value.items():
        if key in ('modifier', 'condition') and not isinstance(inner, str):
            name = 'function' if key == 'modifier' else 'condition'
            out[name + 's'] = [part(v, name) for v in (inner if isinstance(inner, list) else [inner])]
        else:
            out[key] = loot(inner)
    return out


def part(value, name):
    """One condition or function."""
    out = loot(value)
    out[name] = out.pop('type')
    if 'predicate' in out:
        out['predicate'] = {k.removeprefix('minecraft:'): v for k, v in out['predicate'].items()}
    return out


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1) + '\n', encoding='utf-8', newline='\n')


def data_for(loader):
    out = OUT / loader / 'resources'
    shutil.rmtree(out, ignore_errors=True)
    own = [] if loader == 'neoforge' else [ROOT / 'version-26/src' / loader / 'resources/data']
    files = {}
    for base in SHARED + own:
        for source in base.rglob('*.json'):
            files[source.relative_to(base)] = source
    for name, source in sorted(files.items()):
        # trades are code on this version; NeoForge alone reads loot modifier files
        if 'villager_trade' in name.parts or ('loot_modifiers' in name.parts and loader != 'neoforge'):
            continue
        data = json.loads(source.read_text(encoding='utf-8'))
        if 'recipe' in name.parts:
            data = recipe(data)
        elif 'tags' in name.parts:
            # the tag of every egg came later
            data['values'] = ['minecraft:egg' if v == '#minecraft:eggs' else v for v in data['values']]
        elif 'loot_table' in name.parts or 'loot_modifiers' in name.parts:
            data = loot(data)
        write(out / 'data' / name, data)
    if loader == 'neoforge':
        # the list of global loot modifiers comes from a file here; later versions find them
        names = sorted('heirloomkitchen:' + f.stem for f in (out / 'data/heirloomkitchen/loot_modifiers').glob('*.json'))
        write(out / 'data/neoforge/loot_modifiers/global_loot_modifiers.json', {'replace': False, 'entries': names})


def main():
    shutil.rmtree(OUT / 'main/resources', ignore_errors=True)
    for loader in ('neoforge', 'forge', 'fabric'):
        data_for(loader)
    for item in (ASSETS / 'items').glob('*.json'):
        model = STANDS.get(item.stem) or json.loads(item.read_text(encoding='utf-8'))['model'].get('model')
        if model and model != 'heirloomkitchen:item/' + item.stem:
            write(OUT / 'main/resources/assets/heirloomkitchen/models/item' / item.name, {'parent': model})


if __name__ == '__main__':
    main()
    import see_through
    see_through.main()
