"""Finds faces that lie in the same plane, face the same way and overlap: the cause of z-fighting.

python scripts/check_zfight.py

Checks every block and item model the mod ships (rotated elements included, parents followed), and every counter tool
standing on the kitchen counter (which keeps its plain look under one). gen_assets.py runs it, so generating stops on a hit."""
import itertools
import json
import math
import sys
from pathlib import Path

ASSETS = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/heirloomkitchen"
CORNERS = {  # per face: the axis it is perpendicular to, its sign, the other two axes
    "west": (0, -1, 1, 2), "east": (0, 1, 1, 2), "down": (1, -1, 0, 2), "up": (1, 1, 0, 2), "north": (2, -1, 0, 1), "south": (2, 1, 0, 1)}
NEAR = 0.005  # model units


def elements(name):
    """The elements of a model such as block/stove, taken from its parents when it has none of its own."""
    path = ASSETS / f"models/{name}.json"
    if not path.exists():
        return []
    model = json.loads(path.read_text(encoding="utf-8"))
    if "elements" in model:
        return model["elements"]
    parent = model.get("parent", "")
    return elements(parent.split(":", 1)[1]) if parent.startswith("heirloomkitchen:") else []


def turn(point, origin, axis, angle):
    a, b = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    out = list(point)
    da, db = point[a] - origin[a], point[b] - origin[b]
    out[a], out[b] = origin[a] + da * c - db * s, origin[b] + da * s + db * c
    return out


def faces(element, lift=0.0, quarters=0):
    """(normal, corners) of each face drawn, after the element's rotation, a turn about the block's middle and a lift."""
    lo, hi = element["from"], element["to"]
    rotation = element.get("rotation")

    def place(point):
        if rotation:
            point = turn(point, rotation["origin"], rotation["axis"], rotation["angle"])
        point = turn(point, (8, 8, 8), "y", 90 * quarters)
        return [point[0], point[1] + lift, point[2]]

    for face in element.get("faces", CORNERS):
        axis, sign, u, v = CORNERS[face]
        quad = []
        for a, b in ((0, 0), (1, 0), (1, 1), (0, 1)):
            point = [0.0, 0.0, 0.0]
            point[axis] = hi[axis] if sign > 0 else lo[axis]
            point[u], point[v] = (hi if a else lo)[u], (hi if b else lo)[v]
            quad.append(place(point))
        outward = list(quad[0])
        start = [0.0, 0.0, 0.0]
        start[u], start[v], start[axis] = lo[u], lo[v], (hi[axis] if sign > 0 else lo[axis]) + sign
        normal = [round(p - q, 6) for p, q in zip(place(start), outward)]
        if (hi[u] - lo[u]) > 1e-6 and (hi[v] - lo[v]) > 1e-6:
            yield normal, quad


def area(polygon):
    return sum(x0 * y1 - x1 * y0 for (x0, y0), (x1, y1) in zip(polygon, polygon[1:] + polygon[:1])) / 2


def clip(subject, window):
    """Sutherland-Hodgman: the part of one convex polygon inside another, both counterclockwise."""
    for a, b in zip(window, window[1:] + window[:1]):
        def side(p):
            return (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0])

        out = []
        for p, q in zip(subject, subject[1:] + subject[:1]):
            dp, dq = side(p), side(q)
            if dp >= 0:
                out.append(p)
            if dp * dq < 0:
                t = dp / (dp - dq)
                out.append((p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t))
        subject = out
        if not subject:
            return []
    return subject


def overlap(first, second):
    """The shared area of two faces, or 0 when they are not in one plane facing one way."""
    (n, a), (m, b) = first, second
    if sum(x * y for x, y in zip(n, m)) < 0.9999 or abs(sum(n[i] * (b[0][i] - a[0][i]) for i in range(3))) > NEAR:
        return 0.0
    drop = max(range(3), key=lambda i: abs(n[i]))

    def flat(quad):
        polygon = [tuple(p[i] for i in range(3) if i != drop) for p in quad]
        return polygon if area(polygon) > 0 else polygon[::-1]

    shared = clip(flat(a), flat(b))
    return abs(area(shared)) if len(shared) > 2 else 0.0


def hits(groups):
    """Overlaps between faces of different elements; groups is a list of face lists, one per element."""
    found = []
    for (i, a), (j, b) in itertools.combinations(enumerate(groups), 2):
        for first in a:
            for second in b:
                size = overlap(first, second)
                if size > 1e-4:
                    found.append((i, j, first[0], [round(v, 3) for v in first[1][0]], round(size, 3)))
    return found


def check():
    """(name, hits) for every model and every tool-on-counter pairing."""
    names = sorted(f"{p.parent.name}/{p.stem}" for folder in ("block", "item") for p in (ASSETS / "models" / folder).glob("*.json"))
    for name in names:
        yield name, hits([list(faces(e)) for e in elements(name)])
    tools = ("mixing_bowl", "butter_churn", "cheese_press", "mortar_and_pestle")
    under = [list(faces(e)) for e in elements("block/kitchen_counter_idle")]
    for tool, look, quarters in itertools.product(tools, ("idle", "busy"), range(4)):
        over = [list(faces(e, 16, quarters)) for e in elements(f"block/{tool}_{look}")]
        # only pairs across the two blocks
        found = [h for h in hits(under + over) if h[0] < len(under) <= h[1]]
        yield f"kitchen_counter_idle under {tool}_{look} turned {90 * quarters}", found


def main():
    bad = checked = 0
    for name, found in check():
        checked += 1
        if found:
            print(f"{name}: {len(found)} overlapping coplanar faces")
            for i, j, normal, corner, size in found[:6]:
                print(f"  elements {i} and {j}, normal {normal}, at {corner}, area {size}")
        bad += len(found)
    print(f"z-fighting: {bad} hits in {checked} checks")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
