"""Writes the Midnight app logo as flat square pictures, sharp at every size, for the Google console (OAuth branding)
and later the Play listing. Run from the repository root: python docs/design/porcelain/icon/make-logo-hd.py [output folder]
The S and the dot are rebuilt from today's 432 px artwork with smoothed edges, so the large sizes are not blurry.
"""
import pathlib, sys
from PIL import Image, ImageChops, ImageDraw, ImageFilter

HERE = pathlib.Path(__file__).resolve().parent
SRC = HERE / "res/drawable-xxxhdpi/ic_launcher_foreground.png"
OUT = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else HERE
OUT.mkdir(parents=True, exist_ok=True)
SRC_SIZE, BIG = 432, 1024
alpha = Image.open(SRC).convert("RGBA").getchannel("A")


def shapes():
    px, seen, found = alpha.load(), set(), []
    for y in range(SRC_SIZE):
        for x in range(SRC_SIZE):
            if px[x, y] and (x, y) not in seen:
                stack, pts = [(x, y)], []
                seen.add((x, y))
                while stack:
                    cx, cy = stack.pop()
                    pts.append((cx, cy))
                    for n in ((cx + 1, cy), (cx - 1, cy), (cx, cy + 1), (cx, cy - 1)):
                        if 0 <= n[0] < SRC_SIZE and 0 <= n[1] < SRC_SIZE and px[n] and n not in seen:
                            seen.add(n)
                            stack.append(n)
                if len(pts) > 200:
                    found.append(pts)
    found.sort(key=len, reverse=True)
    out = []
    for pts in found[:2]:
        m = Image.new("L", (SRC_SIZE, SRC_SIZE), 0)
        for p in pts:
            m.putpixel(p, alpha.getpixel(p))
        out.append(m)
    return out


def crisp(mask):
    """Upscale a soft edge and pull it back to a clean one (an anti-aliased curve, not a blur)."""
    big = mask.resize((BIG * 2, BIG * 2), Image.BICUBIC).filter(ImageFilter.GaussianBlur(2.2))
    big = big.point(lambda v: 0 if v < 100 else 255 if v > 156 else int((v - 100) * 255 / 56))
    return big.resize((BIG, BIG), Image.LANCZOS)


S, DOT = [crisp(m) for m in shapes()]
# The adaptive icon puts the pair inside the middle 72 of 108 units; for a flat logo it is enlarged to fill the square nicely.
SCALE, SHIFT = 1.34, (-0.01, 0.0)


def place(mask):
    s = round(BIG * SCALE)
    big = mask.resize((s, s), Image.LANCZOS)
    out = Image.new("L", (BIG, BIG), 0)
    out.paste(big, ((BIG - s) // 2 + round(SHIFT[0] * BIG), (BIG - s) // 2 + round(SHIFT[1] * BIG)))
    return out


S, DOT = place(S), place(DOT)
bg = Image.new("RGBA", (BIG, BIG), (15, 18, 32, 255))
import numpy as np
yy, xx = np.mgrid[0:BIG, 0:BIG].astype("float32")
dist = np.sqrt((xx - 780) ** 2 + (yy - 190) ** 2)
strength = (np.clip(1 - dist / 780, 0, 1) ** 1.0 * 0.9 * 255).astype("uint8")
glow = Image.new("RGBA", (BIG, BIG), (38, 84, 240, 0))
glow.putalpha(Image.fromarray(strength, "L"))
bg.alpha_composite(glow)


def paint(base, mask, fill, shadow=None):
    if shadow:
        blur, dy, a = shadow
        sh = Image.new("RGBA", (BIG, BIG), (0, 0, 20, 0))
        sh.putalpha(ImageChops.offset(mask, 0, dy).filter(ImageFilter.GaussianBlur(blur)).point(lambda v: int(v * a)))
        base.alpha_composite(sh)
    layer = fill.copy() if isinstance(fill, Image.Image) else Image.new("RGBA", (BIG, BIG), fill)
    layer.putalpha(mask)
    base.alpha_composite(layer)


fade = Image.composite(Image.new("RGBA", (BIG, BIG), (190, 205, 255, 255)), Image.new("RGBA", (BIG, BIG), (255, 255, 255, 255)), Image.linear_gradient("L").resize((BIG, BIG)))
paint(bg, S, fade, (19, 14, 0.5))
paint(bg, DOT, (110, 150, 255, 255))
flat = bg.convert("RGB")

flat.save(OUT / "spent-logo-1024.png", optimize=True)
flat.resize((512, 512), Image.LANCZOS).save(OUT / "spent-play-icon-512.png", optimize=True)
flat.resize((120, 120), Image.LANCZOS).save(OUT / "spent-logo-120.png", optimize=True)
rounded = flat.convert("RGBA")
m = Image.new("L", (BIG * 3, BIG * 3), 0)
ImageDraw.Draw(m).rounded_rectangle((0, 0) + m.size, radius=int(BIG * 3 * 0.22), fill=255)
rounded.putalpha(m.resize((BIG, BIG), Image.LANCZOS))
rounded.save(OUT / "spent-logo-1024-rounded.png", optimize=True)
print("written to", OUT)
