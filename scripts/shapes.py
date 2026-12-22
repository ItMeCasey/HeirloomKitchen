"""Writes shapes.json: the boxes of every station, tool and wheel model, which the game uses as its outline and collision.

Run through gen_assets.py. Boxes are [x0, y0, z0, x1, y1, z1] in model units for the model facing north, rounded out to half a
pixel. A rotated element is cut into pixel-wide pieces, so that a sloped roof does not become one big box."""
import itertools
import json
import math

from check_zfight import turn

GRID = 2  # steps per model unit
SLACK = 0.05  # the hair the generator insets faces by must not grow a box


def pieces(element):
    lo, hi = element["from"], element["to"]
    rotation = element.get("rotation")
    if not rotation:
        yield lo, hi
        return
    spin = "xyz".index(rotation["axis"])
    along = max((i for i in range(3) if i != spin), key=lambda i: hi[i] - lo[i])
    count = max(1, math.ceil(hi[along] - lo[along]))
    for n in range(count):
        a, b = list(lo), list(hi)
        a[along] = lo[along] + (hi[along] - lo[along]) * n / count
        b[along] = lo[along] + (hi[along] - lo[along]) * (n + 1) / count
        corners = [turn(c, rotation["origin"], rotation["axis"], rotation["angle"]) for c in itertools.product(*zip(a, b))]
        yield [min(c[i] for c in corners) for i in range(3)], [max(c[i] for c in corners) for i in range(3)]


def boxes(elements):
    out = []
    for element in elements:
        for lo, hi in pieces(element):
            out.append([math.floor((v + SLACK) * GRID) / GRID for v in lo] + [math.ceil((v - SLACK) * GRID) / GRID for v in hi])
    # a box wholly inside another adds nothing
    out = sorted({tuple(b) for b in out})
    return [list(b) for b in out if not any(o != b and all(o[i] <= b[i] and o[i + 3] >= b[i + 3] for i in range(3)) for o in out)]


def joined(found):
    """Puts boxes that line up end to end back into one."""
    found = [list(b) for b in found]
    for axis in (0, 2, 1):
        a, b = (i for i in range(3) if i != axis)
        found.sort(key=lambda box: (box[a], box[a + 3], box[b], box[b + 3], box[axis]))
        out = []
        for box in found:
            last = out[-1] if out else None
            if last and all(last[i] == box[i] for i in (a, a + 3, b, b + 3)) and box[axis] <= last[axis + 3]:
                last[axis + 3] = max(last[axis + 3], box[axis + 3])
            else:
                out.append(list(box))
        found = out
    return found


def write(m):
    shapes = {}
    for block in m.blocks:
        for look in ("idle", "busy"):
            name = f"{block['id']}_{look}"
            model = json.loads((m.out / f"models/block/{name}.json").read_text(encoding="utf-8"))
            shapes[name] = joined(boxes(model["elements"]))
    (m.out / "shapes.json").write_text(json.dumps(shapes, separators=(",", ":")) + "\n", encoding="utf-8", newline="\n")
