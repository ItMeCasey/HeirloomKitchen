"""Turns art/ into the mod's resources and content.json, the list the mod registers from. Run through gen_assets.py."""
import io
import json
import re
import shutil
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "art"
JAR = Path.home() / ".gradle/caches/fabric-loom/26.3/minecraft-client.jar"
WOOD_PARTS = ("stairs", "slab", "fence", "fence_gate", "button", "pressure_plate", "door", "trapdoor")


class Mod:
    def __init__(self, mod_id, name):
        self.id, self.name = mod_id, name
        self.out = ROOT / "common/src/main/resources/assets" / mod_id
        if self.out.exists():
            shutil.rmtree(self.out)
        self.blocks, self.items, self.lang = [], [], {f"itemGroup.{mod_id}": name}
        self.jar = zipfile.ZipFile(JAR)

    def write(self, path, data):
        target = self.out / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(data, indent=1) + "\n", encoding="utf-8")

    def texture(self, source, name):
        """Copies art/<source> to textures/<name>.png and returns the texture id."""
        target = self.out / f"textures/{name}.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy(ART / source, target)
        return f"{self.id}:{name}"

    def recorded(self):
        """Copies the clips in art/sounds to sounds/ and returns each event's list for sounds.json."""
        events = json.loads((ART / "sounds/volumes.json").read_text(encoding="utf-8"))
        for name in [n for clips in events.values() for n in clips]:
            target = self.out / f"sounds/{name}.ogg"
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ART / f"sounds/{name}.ogg", target)
        return {event: [{"name": f"{self.id}:{name}", "volume": volume} for name, volume in clips.items()] for event, clips in events.items()}

    def title(self, key, ident, label=None):
        self.lang[f"{key}.{self.id}.{ident}"] = label or ident.replace("_", " ").title()

    def item_model(self, ident, model):
        self.write(f"items/{ident}.json", {"model": {"type": "minecraft:model", "model": model}})

    def sprite(self, ident, source):
        tex = self.texture(source, f"item/{ident}")
        # knives and the whisk are held by the handle, as the game's own tools are
        parent = "handheld" if ident == "whisk" or ident.endswith("knife") else "generated"
        self.write(f"models/item/{ident}.json", {"parent": f"minecraft:item/{parent}", "textures": {"layer0": tex}})
        self.item_model(ident, f"{self.id}:item/{ident}")

    def item(self, ident, source, label=None):
        self.sprite(ident, source)
        self.items.append(ident)
        self.title("item", ident, label)

    def block(self, ident, kind, sprite=None, model=None, has_item=True, label=None, **extra):
        self.blocks.append({"id": ident, "type": kind, "item": has_item, **extra})
        self.title("block", ident, label)
        if has_item:
            if sprite:
                self.sprite(ident, sprite)
            elif model:
                self.item_model(ident, model)

    def variants(self, ident, mapping):
        self.write(f"blockstates/{ident}.json", {"variants": mapping})

    def model(self, name, parent, textures):
        self.write(f"models/block/{name}.json", {"parent": parent, "textures": textures})
        return f"{self.id}:block/{name}"

    def cube(self, ident, source, **kw):
        m = self.model(ident, "minecraft:block/cube_all", {"all": self.texture(source, f"block/{ident}")})
        self.variants(ident, {"": {"model": m}})
        self.block(ident, "cube", model=m, **kw)

    def leaves(self, ident, source):
        m = self.model(ident, "minecraft:block/leaves", {"all": self.texture(source, f"block/{ident}")})
        self.variants(ident, {"": {"model": m}})
        self.block(ident, "leaves", model=m)

    def cross(self, ident, source, sprite=None, has_item=True):
        m = self.model(ident, "minecraft:block/cross", {"cross": self.texture(source, f"block/{ident}")})
        self.variants(ident, {"": {"model": m}})
        self.block(ident, "plant", sprite=sprite or source, has_item=has_item)

    def pillar(self, ident, side, top):
        tex = {"side": self.texture(side, f"block/{ident}"), "end": self.texture(top, f"block/{ident}_top")}
        m = self.model(ident, "minecraft:block/cube_column", tex)
        h = self.model(f"{ident}_horizontal", "minecraft:block/cube_column_horizontal", tex)
        self.variants(ident, {"axis=y": {"model": m}, "axis=z": {"model": h, "x": 90}, "axis=x": {"model": h, "x": 90, "y": 90}})
        self.block(ident, "pillar", model=m)

    def staged(self, ident, models, sprite=None, has_item=True, label=None):
        """A block with a stage property, one model id per stage."""
        self.variants(ident, {(f"stage={i}" if len(models) > 1 else ""): {"model": m} for i, m in enumerate(models)})
        self.block(ident, "staged", sprite=sprite, model=models[0], has_item=has_item, label=label, stages=len(models))

    def facing(self, ident, models, sprite=None):
        """A two-stage block that faces the player who places it; models are drawn facing north."""
        turns = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
        self.variants(ident, {f"facing={face},stage={i}": {"model": model, **({"y": y} if y else {})}
                              for face, y in turns for i, model in enumerate(models)})
        self.block(ident, "station", sprite=sprite, model=models[0])

    def wheel(self, ident, models):
        """A cheese wheel: a model for each count of quarters taken, turned to face the player who set it down."""
        turns = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
        self.variants(ident, {f"facing={face},slices={i}": {"model": model, **({"y": y} if y else {})}
                              for face, y in turns for i, model in enumerate(models)})
        self.block(ident, "station", model=models[0])

    def counter_tool(self, ident, models):
        """A tool that stands on the counter: two looks, facing the player, shown larger than life in a slot."""
        turns = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
        self.variants(ident, {f"facing={face},stage={i}": {"model": model, **({"y": y} if y else {})}
                              for face, y in turns for i, model in enumerate(models)})
        # the bowl and mortar are low and small, so they are drawn larger and moved up to the middle of the slot
        lift, size = {"mixing_bowl": (5.8, 1.15), "mortar_and_pestle": (4.6, 1.15)}.get(ident, (0, 0.78))
        display = {"gui": {"rotation": [30, 225, 0], "translation": [0, lift, 0], "scale": [size, size, size]}}
        self.write(f"models/item/{ident}.json", {"parent": models[0], "display": display})
        self.blocks.append({"id": ident, "type": "countertool", "item": True})
        self.title("block", ident)
        self.item_model(ident, f"{self.id}:item/{ident}")

    def tall(self, ident, models):
        """Two blocks high and facing the player. The lower half draws the whole model; the upper half draws nothing."""
        turns = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
        empty = self.model(f"{ident}_top", "minecraft:block/block", {"particle": f"{self.id}:block/{ident}"})
        variants = {}
        for face, y in turns:
            for i, model in enumerate(models):
                variants[f"facing={face},half=lower,stage={i}"] = {"model": model, **({"y": y} if y else {})}
                variants[f"facing={face},half=upper,stage={i}"] = {"model": empty}
        self.variants(ident, variants)
        # its own inventory model, shrunk so both blocks fit in a slot
        display = {"gui": {"rotation": [30, 225, 0], "translation": [0, -2.5, 0], "scale": [0.4, 0.4, 0.4]},
                   "ground": {"translation": [0, 2, 0], "scale": [0.18, 0.18, 0.18]},
                   "fixed": {"translation": [0, -2, 0], "scale": [0.32, 0.32, 0.32]},
                   "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.22, 0.22, 0.22]},
                   "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, -2, 0], "scale": [0.24, 0.24, 0.24]}}
        self.write(f"models/item/{ident}.json", {"parent": models[0], "display": display})
        self.blocks.append({"id": ident, "type": "tall", "item": True})
        self.title("block", ident)
        self.item_model(ident, f"{self.id}:item/{ident}")

    def vanilla(self, path):
        return self.jar.read(f"assets/minecraft/{path}").decode("utf-8")

    def wood_parts(self, set_name, textures, sprites):
        """Stairs, slab, fence and the rest, copied from vanilla oak's definitions with this set's textures."""
        planks = f"{self.id}:block/{set_name}_planks"
        door_top, door_bottom, trapdoor = (self.texture(textures[k], f"block/{set_name}_{k}") for k in ("door_top", "door_bottom", "trapdoor"))
        for part in WOOD_PARTS:
            ident = f"{set_name}_{part}"
            raw = self.vanilla(f"blockstates/oak_{part}.json")
            for model_name in sorted(set(re.findall(rf"minecraft:block/(oak_{part}[a-z_]*)", raw))):
                body = self.vanilla(f"models/block/{model_name}.json")
                self.write(f"models/block/{model_name.replace('oak_', set_name + '_')}.json", json.loads(self._swap(body, planks, door_top, door_bottom, trapdoor)))
            self.write(f"blockstates/{ident}.json", json.loads(raw.replace("minecraft:block/oak_", f"{self.id}:block/{set_name}_")))
            item = self.vanilla(f"items/oak_{part}.json")
            if part == "door":
                self.block(ident, part, sprite=sprites["door"])
                continue
            model = json.loads(item)["model"]["model"].split("/")[1]
            if model.endswith("_inventory"):
                body = self.vanilla(f"models/block/{model}.json")
                self.write(f"models/block/{model.replace('oak_', set_name + '_')}.json", json.loads(self._swap(body, planks, door_top, door_bottom, trapdoor)))
            self.block(ident, part, model=f"{self.id}:block/{model.replace('oak_', set_name + '_')}")

    def _swap(self, body, planks, door_top, door_bottom, trapdoor):
        for old, new in (("minecraft:block/oak_planks", planks), ("minecraft:block/oak_door_top", door_top),
                         ("minecraft:block/oak_door_bottom", door_bottom), ("minecraft:block/oak_trapdoor", trapdoor)):
            body = body.replace(f'"{old}"', f'"{new}"')
        return body

    def finish(self):
        self.write("lang/en_us.json", dict(sorted(self.lang.items())))
        self.write("content.json", {"blocks": self.blocks, "items": self.items})
        ids = [b["id"] for b in self.blocks] + self.items
        dupes = sorted({i for i in ids if ids.count(i) > 1})
        assert not dupes, f"registered twice: {dupes}"
        missing = set()
        for model in (self.out / "models").rglob("*.json"):
            for ref in json.loads(model.read_text(encoding="utf-8")).get("textures", {}).values():
                if ref.startswith(self.id + ":") and not (self.out / f"textures/{ref.split(':')[1]}.png").exists():
                    missing.add(ref)
        assert not missing, f"models point at textures that do not exist: {sorted(missing)}"
        print(f"{self.id}: {len(self.blocks)} blocks, {len(self.items)} items")
