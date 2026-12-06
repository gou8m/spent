"""Writes the Midnight app icon (option 2) into the app's resources. Run from the repository root:
    python docs/design/porcelain/icon/make-icon-midnight.py
Dark navy tile with a blue glow in the corner, a white S that fades to pale blue, and a blue dot. The foreground and
background are separate pictures so Android can mask and move them (adaptive icon); the themed icon uses the shapes.
"""
import pathlib
from PIL import Image, ImageChops, ImageFilter

HERE = pathlib.Path(__file__).resolve().parent
RES = HERE.parents[3] / "android-app/app/src/main/res"
SRC = HERE / "res/drawable-xxxhdpi/ic_launcher_foreground.png"  # today's S and dot, kept as the shape source
SIZE = 432
DENSITIES = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}

alpha = Image.open(SRC).convert("RGBA").getchannel("A")


def shapes():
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


S, DOT = shapes()


def paint(base, mask, fill, shadow=None):
    if shadow:
        blur, dy, a = shadow
        sh = Image.new("RGBA", (SIZE, SIZE), (0, 0, 20, 0))
        sh.putalpha(ImageChops.offset(mask, 0, dy).filter(ImageFilter.GaussianBlur(blur)).point(lambda v: int(v * a)))
        base.alpha_composite(sh)
    layer = fill.copy() if isinstance(fill, Image.Image) else Image.new("RGBA", (SIZE, SIZE), fill)
    layer.putalpha(mask)
    base.alpha_composite(layer)


# Background: deep navy with a blue glow from the top right.
background = Image.new("RGBA", (SIZE, SIZE), (15, 18, 32, 255))
glow = Image.new("RGBA", (SIZE, SIZE), (38, 84, 240, 0))
ramp = Image.radial_gradient("L").resize((660, 660)).point(lambda v: int((255 - v) * 0.9))
full = Image.new("L", (SIZE, SIZE), 0)
full.paste(ramp, (330 - 330, 80 - 330))
glow.putalpha(full)
background.alpha_composite(glow)

# Foreground: the S fades from white to pale blue; the dot is the brand blue.
foreground = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
fade = Image.composite(Image.new("RGBA", (SIZE, SIZE), (190, 205, 255, 255)), Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 255)), Image.linear_gradient("L").resize((SIZE, SIZE)))
paint(foreground, S, fade, (8, 6, 0.5))
paint(foreground, DOT, (110, 150, 255, 255))

for name, px in DENSITIES.items():
    folder = RES / f"drawable-{name}"
    folder.mkdir(exist_ok=True)
    foreground.resize((px, px), Image.LANCZOS).save(folder / "ic_launcher_foreground.png")
    background.convert("RGB").resize((px, px), Image.LANCZOS).save(folder / "ic_launcher_background.png")
old = RES / "drawable/ic_launcher_background.xml"
if old.exists():
    old.unlink()
print("written")
