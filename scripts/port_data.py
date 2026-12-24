"""Writes the loot tables of Minecraft 26.1.2 and 26.2 from the 26.3 ones. Run after gen_data.py."""
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FROM = ROOT / "common/src/main/resources/data/heirloomkitchen/loot_table"
TO = ROOT / "version-26.1/src/main/resources/data/heirloomkitchen/loot_table"

# the named tool checks of 26.3, spelled out as vanilla does before it
TOOLS = {
    "minecraft:tool/can_shear": {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}},
    "minecraft:tool/can_silk_touch": {"condition": "minecraft:match_tool", "predicate": {"predicates": {
        "minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}},
}


def condition(value):
    if isinstance(value, str):
        return TOOLS[value]
    value = dict(value)
    kind = value.pop("type")
    if kind == "minecraft:match_block":
        return {"condition": "minecraft:block_state_property", "block": value["blocks"], "properties": value.get("state", {})}
    if "terms" in value:
        value["terms"] = [condition(term) for term in value["terms"]]
    return {"condition": kind, **value}


def loot(value):
    """Pools, entries and functions: the conditions and functions become lists under their older names."""
    if isinstance(value, list):
        return [loot(each) for each in value]
    if not isinstance(value, dict):
        return value
    out = {}
    for key, each in value.items():
        if key == "condition":
            out["conditions"] = [condition(each)]
        elif key == "modifier":
            out["functions"] = []
            for function in each if isinstance(each, list) else [each]:
                function = loot(function)
                out["functions"].append({"function": function.pop("type"), **function})
        else:
            out[key] = loot(each)
    return out


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=1) + "\n", encoding="utf-8", newline="\n")


def main():
    shutil.rmtree(TO, ignore_errors=True)
    for source in sorted(FROM.rglob("*.json")):
        write(TO / source.relative_to(FROM), loot(json.loads(source.read_text(encoding="utf-8"))))
    # the loot modifiers name their conditions the newer way too
    for source in sorted((FROM.parent / "loot_modifiers").glob("*.json")):
        value = json.loads(source.read_text(encoding="utf-8"))
        value["conditions"] = [condition(value.pop("condition"))]
        write(TO.parent / "loot_modifiers" / source.name, value)


main()
