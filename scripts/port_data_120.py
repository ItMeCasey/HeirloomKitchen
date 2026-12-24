#!/usr/bin/env python3
"""Writes the 1.20.1 data from the 1.21.1 data: folders are plural there, and results and tool checks are written differently."""
import json
import pathlib
import shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / 'version-1.21.1/src'
OUT = ROOT / 'version-1.20.1/src'
FOLDERS = {'recipe': 'recipes', 'loot_table': 'loot_tables'}
TAGS = {'item': 'items', 'block': 'blocks'}


def predicates(value):
    """Rewrites every match_tool predicate, wherever it sits."""
    if isinstance(value, list):
        return [predicates(v) for v in value]
    if not isinstance(value, dict):
        return value
    if value.get('condition') == 'minecraft:match_tool':
        predicate = value['predicate']
        if isinstance(predicate.get('items'), str):
            predicate['items'] = [predicate['items']]
        inner = predicate.pop('predicates', {}).get('minecraft:enchantments')
        if inner:
            predicate['enchantments'] = [{'enchantment': e['enchantments'], 'levels': e['levels']} for e in inner]
    return {k: predicates(v) for k, v in value.items()}


# this version's location check knows no biome tags, and the loaders name theirs differently, so the mod has its own
BIOMES = {
    'c:is_cold': ['snowy_plains', 'ice_spikes', 'snowy_taiga', 'snowy_beach', 'snowy_slopes', 'frozen_peaks', 'jagged_peaks', 'grove',
                  'frozen_river', 'frozen_ocean', 'deep_frozen_ocean', 'cold_ocean', 'deep_cold_ocean', 'taiga', 'old_growth_pine_taiga',
                  'old_growth_spruce_taiga', 'windswept_hills', 'windswept_gravelly_hills', 'windswept_forest'],
    'c:is_hot': ['desert', 'badlands', 'eroded_badlands', 'wooded_badlands', 'savanna', 'savanna_plateau', 'windswept_savanna'],
}


def tables(value):
    """Rewrites loot tables: table references take a name, there is no all_of, and biome tags are the mod's own condition."""
    if isinstance(value, list):
        out = []
        for v in value:
            if isinstance(v, dict) and v.get('condition') == 'minecraft:all_of':
                out.extend(tables(v['terms']))
            else:
                out.append(tables(v))
        return out
    if not isinstance(value, dict):
        return value
    if value.get('function') == 'minecraft:enchanted_count_increase':
        value = {'function': 'minecraft:looting_enchant', 'count': value['count']}
    if value.get('type') == 'minecraft:loot_table' and 'value' in value:
        value['name'] = value.pop('value')
    if value.get('condition') == 'minecraft:location_check':
        biomes = value.get('predicate', {}).get('biomes')
        if isinstance(biomes, str) and biomes.startswith('#'):
            tag = biomes[1:]
            if tag in BIOMES:
                tag = 'heirloomkitchen:' + tag.split(':')[1]
            return {'condition': 'heirloomkitchen:biome_tag', 'tag': tag}
    return {k: tables(v) for k, v in value.items()}


def recipe(data):
    result = data.get('result')
    if isinstance(result, dict) and 'id' in result:
        if data['type'] in ('minecraft:smelting', 'minecraft:smoking', 'minecraft:campfire_cooking'):
            data['result'] = result['id']
        elif data['type'].startswith('minecraft:'):
            result['item'] = result.pop('id')
    return data


def convert(source_root, out_root):
    shutil.rmtree(out_root, ignore_errors=True)
    for source in source_root.rglob('*.json'):
        parts = list(source.relative_to(source_root).parts)
        if 'data_maps' in parts:
            continue
        text = source.read_text(encoding='utf-8')
        # Forge names these biome tags its own way on this version
        if 'biome_modifier' in parts:
            text = text.replace('#c:is_', '#forge:is_')
        # named differently, or not in the game yet
        text = text.replace('"minecraft:short_grass"', '"minecraft:grass"')
        data = json.loads(text)
        if 'tags' in parts:
            data['values'] = [v for v in data['values'] if v != 'minecraft:ominous_bottle']
        # this Forge reads conditions under another name
        if 'forge:condition' in data:
            only = data.pop('forge:condition')
            data = {'conditions': only['values'] if only['type'] == 'forge:and' else [only], **data}
        if parts[0] == 'data':
            if parts[2] == 'recipe':
                data = recipe(data)
            elif parts[2] == 'loot_table':
                data = predicates(tables(data))
            elif parts[2] == 'tags':
                parts[3] = TAGS.get(parts[3], parts[3])
            parts[2] = FOLDERS.get(parts[2], parts[2])
        path = out_root.joinpath(*parts)
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(data, indent=1) + '\n', encoding='utf-8', newline='\n')


def main():
    # assets for every loader, then each loader's own data; one Forge jar serves NeoForge on this version
    convert(SOURCE / 'main/resources', OUT / 'main/resources')
    for loader in ('forge', 'fabric'):
        convert(SOURCE / loader / 'resources', OUT / loader / 'resources')


if __name__ == '__main__':
    main()
    import see_through
    see_through.main()
