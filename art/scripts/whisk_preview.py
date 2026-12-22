"""Preview of the whisk stirring the mixing bowl. Writes art/previews/whisk.gif."""
import math
from pathlib import Path
from PIL import Image, ImageDraw

ART = Path(__file__).resolve().parent.parent
bowl = Image.open(ART / "concepts/bowl_batter.png").convert("RGBA")
whisk = Image.open(ART / "concepts/whisk.png").convert("RGBA")
whisk = whisk.crop(whisk.getbbox())
W, H, TOP, DEPTH = 128, 176, 48, 20
CX, CY = 65, 49 + TOP
FRAMES = 16
frames = []
for f in range(FRAMES):
    a = f / FRAMES * math.tau
    tx, ty = CX + 24 * math.cos(a), CY + 6 * math.sin(a)
    im = Image.new("RGBA", (W, H), (86, 88, 108, 255))
    im.alpha_composite(bowl, (0, TOP))
    d = ImageDraw.Draw(im)
    # swirl trailing the whisk
    for r, lag, col in ((1.0, 0, (214, 186, 140, 255)), (.68, 1.6, (224, 200, 158, 255)), (1.25, 3.3, (226, 204, 164, 255))):
        rx, ry = 27 * r, 8.5 * r
        start = math.degrees(a - lag) - 110
        d.arc((CX - rx, CY - ry, CX + rx, CY + ry), start, start + 90, fill=col, width=2)
    # the whisk leans with the stroke; everything below the batter is hidden
    layer = Image.new("RGBA", (W, H))
    layer.alpha_composite(whisk, (round(tx - whisk.width / 2), round(ty + DEPTH - whisk.height)))
    layer = layer.rotate(-16 * math.cos(a) - 6, Image.NEAREST, center=(tx, ty))
    layer.paste((0, 0, 0, 0), (0, round(ty), W, H))
    im.alpha_composite(layer)
    d.arc((tx - 11, ty - 4, tx + 11, ty + 4), 0, 180, fill=(255, 248, 230, 255), width=2)
    for k in (0, 1, 2):
        p = (f + k * 5) % FRAMES
        if p < 5:
            x = tx + (-1) ** k * (10 + p * 2)
            y = ty - 9 * math.sin(p / 4 * math.pi)
            d.rectangle((x, y, x + 1, y + 1), fill=(246, 231, 201, 255))
    frames.append(im.resize((W * 4, H * 4), Image.NEAREST).convert("RGB"))
frames[0].save(ART / "previews/whisk.gif", save_all=True, append_images=frames[1:], duration=60, loop=0)
frames[3].save(ART / "previews/whisk_frame.png")
