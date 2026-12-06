"""Builds the corrected blue app icon from the current launcher artwork. Run from the repository root:
    python docs/design/porcelain/icon/make-icon.py
It does not touch the app. The files in icon/res are ready to copy into android-app/app/src/main/res when building.

The fix: the old artwork had the dot about 41px (of 432) below the bottom of the S. The dot now sits on the S's
baseline, and the pair is centred by eye: halfway between the centre of its outline and the centre of its weight.
"""
import pathlib
from PIL import Image, ImageDraw, ImageFont

ROOT = pathlib.Path(__file__).resolve().parents[4]
OUT = pathlib.Path(__file__).resolve().parent
OLD = ROOT / "android-app/app/src/main/res/drawable-xxxhdpi/ic_launcher_foreground.png"
BLUE_FROM, BLUE_TO, DOT = (76, 116, 255), (26, 63, 214), (220, 229, 255)
SIZE, GAP = 432, 12
DENSITIES = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}

old = Image.open(OLD).convert("RGBA")
alpha = old.getchannel("A")


def parts():
    """The connected shapes in the old artwork, biggest first: the S, then the dot."""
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
    return sorted(found, key=len, reverse=True)


def cut(pts, colour):
    xs, ys = [p[0] for p in pts], [p[1] for p in pts]
    img = Image.new("RGBA", (max(xs) - min(xs) + 1, max(ys) - min(ys) + 1), colour + (0,))
    for x, y in pts:
        img.putpixel((x - min(xs), y - min(ys)), colour + (alpha.getpixel((x, y)),))
    return img


s_pts, dot_pts = parts()[:2]
s, dot = cut(s_pts, (255, 255, 255)), cut(dot_pts, DOT)

# horizontal place: halfway between centring the outline and centring the weight of ink
s_mid = s.width / 2
dot_mid = s.width + GAP + dot.width / 2
outline_mid = (s.width + GAP + dot.width) / 2
weight_mid = (len(s_pts) * s_mid + len(dot_pts) * dot_mid) / (len(s_pts) + len(dot_pts))
left = round(SIZE / 2 - (outline_mid + weight_mid) / 2)
top = round((SIZE - s.height) / 2)

foreground = Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 0))
foreground.alpha_composite(s, (left, top))
foreground.alpha_composite(dot, (left + s.width + GAP, top + s.height - dot.height))

# everything must stay inside the 66dp circle that no launcher mask may cut
for x, y in ((x, y) for x in range(SIZE) for y in range(SIZE) if foreground.getpixel((x, y))[3] > 20):
    assert (x - SIZE / 2) ** 2 + (y - SIZE / 2) ** 2 <= (SIZE * 33 / 108) ** 2, f"outside the safe circle at {x},{y}"

for name, px in DENSITIES.items():
    folder = OUT / "res" / f"drawable-{name}"
    folder.mkdir(parents=True, exist_ok=True)
    foreground.resize((px, px), Image.LANCZOS).save(folder / "ic_launcher_foreground.png")
(OUT / "res" / "drawable").mkdir(parents=True, exist_ok=True)
(OUT / "res" / "drawable" / "ic_launcher_background.xml").write_text(
    '<?xml version="1.0" encoding="utf-8"?>\n<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">\n'
    '    <gradient\n        android:angle="315"\n        android:startColor="#%02X%02X%02X"\n        android:endColor="#%02X%02X%02X"\n        android:type="linear" />\n</shape>\n'
    % (BLUE_FROM + BLUE_TO),
    encoding="utf-8",
)


def gradient(a, b, size):
    ramp = Image.linear_gradient("L").rotate(45, expand=True).resize((size * 2, size * 2)).crop((size // 2, size // 2, size * 3 // 2, size * 3 // 2))
    return Image.composite(Image.new("RGB", (size, size), b), Image.new("RGB", (size, size), a), ramp).convert("RGBA")


def launcher(fg, a, b, shape):
    """What the phone shows: background plus foreground, cropped to the visible 72dp and masked."""
    full = gradient(a, b, SIZE)
    full.alpha_composite(fg)
    edge = SIZE * 18 // 108
    view = full.crop((edge, edge, SIZE - edge, SIZE - edge))
    big = Image.new("L", (view.width * 4, view.height * 4), 0)
    draw = ImageDraw.Draw(big)
    if shape == "circle":
        draw.ellipse((0, 0) + big.size, fill=255)
    else:
        draw.rounded_rectangle((0, 0) + big.size, radius=big.width * (0.42 if shape == "squircle" else 0.22), fill=255)
    view.putalpha(big.resize(view.size, Image.LANCZOS))
    return view


launcher(foreground, BLUE_FROM, BLUE_TO, "squircle").save(OUT / "icon-blue.png")


def font(size):
    for f in ("segoeuib.ttf", "arialbd.ttf"):
        try:
            return ImageFont.truetype(f, size)
        except OSError:
            pass
    return ImageFont.load_default()


sheet = Image.new("RGB", (1200, 760), (228, 230, 236))
draw = ImageDraw.Draw(sheet)
rows = (("Today", old, (29, 107, 58), (15, 61, 34)), ("Fixed", foreground, BLUE_FROM, BLUE_TO))
for r, (title, fg, a, b) in enumerate(rows):
    y = 60 + r * 350
    draw.text((40, y - 40), title, fill=(16, 19, 32), font=font(30))
    for i, shape in enumerate(("circle", "squircle", "rounded square")):
        icon = launcher(fg, a, b, shape).resize((220, 220), Image.LANCZOS)
        x = 40 + i * 280
        sheet.paste(icon, (x, y + 10), icon)
        draw.text((x + 110, y + 255), shape, fill=(75, 80, 100), font=font(20), anchor="mm")
    small = launcher(fg, a, b, "circle").resize((96, 96), Image.LANCZOS)
    sheet.paste(small, (950, y + 60), small)
    draw.text((998, y + 185), "Spent.", fill=(16, 19, 32), font=font(20), anchor="mm")
    draw.text((998, y + 255), "app drawer size", fill=(75, 80, 100), font=font(20), anchor="mm")
sheet.save(OUT / "icon-before-after.png")
print("S placed at", (left, top), "size", s.size, "dot", dot.size)
