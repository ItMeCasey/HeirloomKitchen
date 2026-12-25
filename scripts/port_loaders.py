"""Writes the recipes Forge and Fabric read, from the NeoForge ones. Run after gen_data.py."""
import json
import re
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "common/src/main/resources/data"
MODS_OWN = ("minecraft", "heirloomkitchen")


def members(tag, seen=()):
    """The items our tag files put in a tag, or None when the tag also takes items we cannot list."""
    namespace, path = tag.split(":")
    file = DATA / namespace / "tags/item" / f"{path}.json"
    if not file.exists():
        return None
    out = []
    for value in json.loads(file.read_text(encoding="utf-8"))["values"]:
        name = value["id"] if isinstance(value, dict) else value
        if name.startswith("#"):
            inner = members(name[1:], seen + (tag,)) if name[1:] not in seen else []
            if inner is None:
                return None
            out += inner
        else:
            out.append(name)
    return out


def optional_items(tag):
    """The named items of a tag that is nothing but optional entries: without them it is normally empty."""
    namespace, path = tag.split(":")
    file = DATA / namespace / "tags/item" / f"{path}.json"
    values = json.loads(file.read_text(encoding="utf-8"))["values"] if file.exists() else []
    if not all(isinstance(value, dict) and value.get("required") is False for value in values):
        return None
    return [value["id"] for value in values if not value["id"].startswith("#")] or None


def has_items(tag):
    """Forge's tag_empty sees no tags when the server starts, so its recipes ask for the items instead."""
    items = members(tag) or optional_items(tag)
    if items is None or any(item.split(":")[0] in MODS_OWN for item in items):
        return None
    each = [{"type": "forge:item_exists", "item": item} for item in items]
    return each[0] if len(each) == 1 else {"type": "forge:or", "values": each}


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding='utf-8', newline='\n')


# data in the two other loaders' own words
def forge_condition(c):
    if c['type']=='neoforge:not' and c['value']['type']=='neoforge:tag_empty': return has_items(c['value']['tag'])
    assert not c['type'].startswith('neoforge:'),c
    return dict(c)
def fabric_condition(c):
    t=c['type']
    if t=='neoforge:not':
        if c['value']['type']=='neoforge:tag_empty': return {'condition':'fabric:tags_populated','values':[c['value']['tag']]}
        return {'condition':'fabric:not','value':fabric_condition(c['value'])}
    assert not t.startswith('neoforge:'),t
    return {'condition':t}
def ingredients(value,loader):
    if isinstance(value,list): return [ingredients(x,loader) for x in value]
    if not isinstance(value,dict): return value
    out={k:ingredients(x,loader) for k,x in value.items()}
    if 'neoforge:ingredient_type' in out:
        kind=out.pop('neoforge:ingredient_type'); out={('type' if loader=='forge' else 'fabric:type'):kind,**out}
    return out
for loader in ('forge','fabric'):
    to=ROOT/'version-26/src'/loader/'resources/data'
    shutil.rmtree(to,ignore_errors=True)
    for f in sorted(DATA.rglob('*.json')):
        text=f.read_text(encoding='utf-8')
        if 'loot_modifiers' in f.parts or not re.search(r'neoforge:(conditions|ingredient_type)',text): continue
        value=json.loads(text); cond=value.pop('neoforge:conditions',None)
        value=ingredients(value,loader)
        if cond:
            if loader=='forge':
                each=[x for x in (forge_condition(c) for c in cond) if x]
                if each: value={'forge:condition':each[0] if len(each)==1 else {'type':'forge:and','values':each},**value}
            else:
                value={'fabric:load_conditions':[fabric_condition(c) for c in cond],**value}
        assert 'neoforge:' not in json.dumps(value),f
        write(to/f.relative_to(DATA),json.dumps(value,indent=1)+'\n')

