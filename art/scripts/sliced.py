"""Draws each cut food's icon from the whole one: three slices pulled apart. python art/scripts/sliced.py"""
import io
import zipfile
from pathlib import Path

from PIL import Image

ART = Path(__file__).resolve().parent.parent
JAR = zipfile.ZipFile(Path.home() / ".gradle/caches/fabric-loom/26.3/minecraft-client.jar")
VANILLA = "apple carrot potato beetroot porkchop beef chicken mutton rabbit cod salmon bread".split()
OWN = "salami pork_sausages sourdough rye_bread".split()


def cut(image):
    box = image.getbbox()
    body = image.crop(box)
    w, h = body.size
    gap = max(1, image.width // 16)
    out = Image.new("RGBA", image.size)
    edges = [0, w // 3, w * 2 // 3, w]
    left = (image.width - w - 2 * gap) // 2
    for i in range(3):
        piece = body.crop((edges[i], 0, edges[i + 1], h)).copy()
        # the fresh cut face is a shade paler
        if i:
            for y in range(h):
                for x in range(min(gap, piece.width)):
                    r, g, b, a = piece.getpixel((x, y))
                    if a:
                        piece.putpixel((x, y), (min(255, r + 45), min(255, g + 40), min(255, b + 30), a))
        at = (left + edges[i] + i * gap, box[1] + (gap if i == 1 else 0))
        out.alpha_composite(piece.crop((max(0, -at[0]), 0, piece.width, min(piece.height, image.height - at[1]))), (max(0, at[0]), at[1]))
    return out


def main():
    target = ART / "items/sliced"
    target.mkdir(parents=True, exist_ok=True)
    for name in VANILLA:
        image = Image.open(io.BytesIO(JAR.read(f"assets/minecraft/textures/item/{name}.png"))).convert("RGBA")
        cut(image).save(target / f"sliced_{name}.png")
    for name in OWN:
        cut(Image.open(ART / f"items/food/{name}.png").convert("RGBA")).save(target / f"sliced_{name}.png")


if __name__ == "__main__":
    main()
