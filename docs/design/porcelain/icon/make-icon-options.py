"""Six premium looks for the app icon, drawn from the same S and dot as today's icon. Preview only.
Run from the repository root: python docs/design/porcelain/icon/make-icon-options.py
Writes docs/design/porcelain/icon/icon-options.png. Nothing in the app changes.
"""
import pathlib
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

OUT = pathlib.Path(__file__).resolve().parent
SRC = OUT / "res/drawable-xxxhdpi/ic_launcher_foreground.png"
SIZE = 432

fg = Image.open(SRC).convert("RGBA")
alpha = fg.getchannel("A")


def parts():
    """The S and the dot as two masks, from the connected shapes in today's artwork."""
    px, seen, found = alpha.load(), set(), []
    for y in range(SIZE):
        for x in range(SIZE):
            if px[x, y] and (x, y) not in seen:
                stack, pts = [(x, y)], []
                seen.add((x, y))
                while stack:
                    cx, cy = stack.pop()
                    pts.append((cx, cy))
                    for n in ((cx + 1, cy), (cx - 1, cy), (cx, cy + 1), (cx, cy - 1)):
                        if 0 <= n[0] < SIZE and 0 <= n[1] < SIZE and px[n] and n not in seen:
                            seen.add(n)
                            stack.append(n)
                if len(pts) > 200:
                    found.append(pts)
    found.sort(key=len, reverse=True)
    masks = []
    for pts in found[:2]:
        m = Image.new("L", (SIZE, SIZE), 0)
        for p in pts:
            m.putpixel(p, alpha.getpixel(p))
        masks.append(m)
    return masks


S, DOT = parts()
BOTH = ImageChops.lighter(S, DOT)


def linear(a, b, angle=315):
    """A smooth diagonal blend from colour a to colour b."""
    import math
    import numpy as np
    y, x = np.mgrid[0:SIZE, 0:SIZE].astype("float32")
    t = (x * math.cos(math.radians(angle - 270)) + y * math.sin(math.radians(angle - 270)))
    t = (t - t.min()) / (t.max() - t.min())
    arr = np.zeros((SIZE, SIZE, 4), dtype="uint8")
    for i in range(3):
        arr[..., i] = (a[i] + (b[i] - a[i]) * t).astype("uint8")
    arr[..., 3] = 255
    return Image.fromarray(arr, "RGBA")


def glow(base, centre, radius, colour, strength):
    layer = Image.new("RGBA", (SIZE, SIZE), colour + (0,))
    mask = Image.radial_gradient("L").resize((radius * 2, radius * 2))
    mask = mask.point(lambda v: int((255 - v) * strength))
    full = Image.new("L", (SIZE, SIZE), 0)
    full.paste(mask, (centre[0] - radius, centre[1] - radius))
    layer.putalpha(full)
    base.alpha_composite(layer)


def paint(base, mask, colour_or_img, shadow=None):
    if shadow:
        blur, dy, a = shadow
        sh = Image.new("RGBA", (SIZE, SIZE), (0, 0, 20, 0))
        sh.putalpha(ImageChops.offset(mask, 0, dy).filter(ImageFilter.GaussianBlur(blur)).point(lambda v: int(v * a)))
        base.alpha_composite(sh)
    layer = colour_or_img if isinstance(colour_or_img, Image.Image) else Image.new("RGBA", (SIZE, SIZE), colour_or_img)
    layer = layer.copy()
    layer.putalpha(mask)
    base.alpha_composite(layer)


def gradient_fill(top, bottom):
    return Image.composite(Image.new("RGBA", (SIZE, SIZE), bottom), Image.new("RGBA", (SIZE, SIZE), top), Image.linear_gradient("L").resize((SIZE, SIZE)))


def options():
    out = {}

    a = linear((76, 116, 255), (26, 63, 214))
    paint(a, BOTH, (255, 255, 255, 255), (10, 8, 0.35))
    out["1. Royal blue"] = a

    b = Image.new("RGBA", (SIZE, SIZE), (15, 18, 32, 255))
    glow(b, (330, 80), 330, (38, 84, 240), 0.9)
    paint(b, S, gradient_fill((255, 255, 255, 255), (190, 205, 255, 255)), (8, 6, 0.5))
    paint(b, DOT, (110, 150, 255, 255))
    out["2. Midnight"] = b

    c = linear((250, 251, 255), (222, 227, 240), 300)
    paint(c, S, gradient_fill((60, 100, 255, 255), (24, 56, 205, 255)), (9, 7, 0.28))
    paint(c, DOT, (24, 56, 205, 255))
    out["3. Porcelain"] = c

    d = linear((88, 128, 255), (20, 52, 200))
    paint(d, S, gradient_fill((255, 255, 255, 255), (206, 219, 255, 255)), (12, 9, 0.4))
    paint(d, DOT, (255, 255, 255, 255), (12, 9, 0.4))
    out["4. Glass"] = d

    e = linear((28, 40, 96), (10, 14, 40), 300)
    glow(e, (216, 216), 230, (50, 90, 255), 0.55)
    paint(e, S, (255, 255, 255, 255), (8, 6, 0.5))
    paint(e, DOT, (255, 196, 76, 255))
    out["5. Gold dot"] = e

    f = linear((20, 28, 70), (6, 8, 26), 300)
    paint(f, S, gradient_fill((120, 160, 255, 255), (38, 84, 240, 255)), (10, 8, 0.45))
    paint(f, DOT, (255, 255, 255, 255))
    ring = Image.new("L", (SIZE, SIZE), 0)
    ImageDraw.Draw(ring).ellipse((40, 40, SIZE - 40, SIZE - 40), outline=70, width=3)
    paint(f, ring, (120, 160, 255, 255))
    out["6. Night ring"] = f
    return out


def masked(full, shape):
    edge = SIZE * 18 // 108
    view = full.crop((edge, edge, SIZE - edge, SIZE - edge))
    big = Image.new("L", (view.width * 4, view.height * 4), 0)
    d = ImageDraw.Draw(big)
    if shape == "circle":
        d.ellipse((0, 0) + big.size, fill=255)
    else:
        d.rounded_rectangle((0, 0) + big.size, radius=int(big.width * 0.3), fill=255)
    view.putalpha(big.resize(view.size, Image.LANCZOS))
    return view


def font(size):
    for f in ("segoeuib.ttf", "arialbd.ttf"):
        try:
            return ImageFont.truetype(f, size)
        except OSError:
            pass
    return ImageFont.load_default()


opts = options()
W, H = 1500, 980
sheet = Image.new("RGB", (W, H), (228, 230, 236))
draw = ImageDraw.Draw(sheet)
draw.text((40, 28), "App icon: six looks", fill=(16, 19, 32), font=font(34))
for i, (name, full) in enumerate(opts.items()):
    col, row = i % 3, i // 3
    x, y = 40 + col * 480, 100 + row * 440
    big = masked(full, "squircle").resize((250, 250), Image.LANCZOS)
    sheet.paste(big, (x, y), big)
    circle = masked(full, "circle").resize((110, 110), Image.LANCZOS)
    sheet.paste(circle, (x + 280, y + 8), circle)
    small = masked(full, "squircle").resize((56, 56), Image.LANCZOS)
    sheet.paste(small, (x + 306, y + 150), small)
    draw.text((x + 288, y + 214), "Spent.", fill=(75, 80, 100), font=font(16))
    draw.text((x, y + 272), name, fill=(16, 19, 32), font=font(26))
sheet.save(OUT / "icon-options.png")
print("done")
