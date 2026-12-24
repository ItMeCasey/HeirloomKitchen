"""1.20.1 and 1.21.1 draw a block solid unless told otherwise, so clear pixels come out black. This picks a layer for every
block from its textures: written into its models for Forge and NeoForge, and listed for the Fabric client to register.
Run by the data porting scripts."""
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ID = "heirloomkitchen"
ASSETS = ROOT / "common/src/main/resources/assets" / ID
ORDER = ["cutout", "cutout_mipped", "translucent"]


def load(path):
    return json.loads(path.read_text(encoding="utf-8"))


def models_of(value):
    """Every model a block state file names."""
    if isinstance(value, dict):
        if isinstance(value.get("model"), str):
            yield value["model"]
        for child in value.values():
            yield from models_of(child)
    elif isinstance(value, list):
        for child in value:
            yield from models_of(child)


def chain(name, out):
    """The model and its parents of this mod, the model itself first."""
    models = []
    while name and name.startswith(ID + ":"):
        for base in (out, ASSETS):
            path = base / "models" / (name.split(":", 1)[1] + ".json")
            if path.exists():
                break
        else:
            break
        models.append((name, load(path)))
        name = models[-1][1].get("parent")
    return models


def layer(models):
    textures = {}
    for _, model in reversed(models):
        textures.update(model.get("textures", {}))
    clear = part = False
    for texture in textures.values():
        if not texture.startswith(ID + ":"):
            continue
        path = ASSETS / "textures" / (texture.split(":", 1)[1] + ".png")
        if not path.exists():
            continue
        alpha = Image.open(path).convert("RGBA").getchannel("A").histogram()
        clear |= sum(alpha[:255]) > 0
        part |= sum(alpha[16:240]) > 0
    if not clear:
        return None
    if part:
        return "translucent"
    leaves = any(str(model.get("parent", "")).endswith("block/leaves") for _, model in models) or any("leaves" in t for t in textures.values())
    return "cutout_mipped" if leaves else "cutout"


def main():
    for version in ("1.20.1", "1.21.1"):
        resources = ROOT / f"version-{version}/src/main/resources"
        out = resources / "assets" / ID
        layers = {}
        for state in sorted((ASSETS / "blockstates").glob("*.json")):
            found = []
            for name in set(models_of(load(state))):
                models = chain(name, out)
                kind = models and layer(models)
                if not kind:
                    continue
                found.append(kind)
                target = out / "models" / (name.split(":", 1)[1] + ".json")
                target.parent.mkdir(parents=True, exist_ok=True)
                model = dict(models[0][1], render_type="minecraft:" + kind)
                target.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8", newline="\n")
            if found:
                layers[f"{ID}:{state.stem}"] = max(found, key=ORDER.index)
        out.mkdir(parents=True, exist_ok=True)
        (out / "render_layers.json").write_text(json.dumps(layers, indent=2) + "\n", encoding="utf-8", newline="\n")
        print(version, len(layers), "see-through blocks")


if __name__ == "__main__":
    main()
