"""Builds the notification (status bar) icon from the launcher's S and dot, plus a before/after preview.
Run from the repository root: python docs/design/porcelain/icon/make-notification-icon.py
Android draws this icon as a one-colour silhouette, so only the shape counts; the app tints it blue.
"""
import base64, io, os, pathlib, subprocess, tempfile
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[4]
RES = ROOT / "android-app/app/src/main/res"
OUT = pathlib.Path(__file__).resolve().parent
CHROME = os.environ.get("CHROME", "C:/Program Files/Google/Chrome/Application/chrome.exe")

alpha = Image.open(RES / "drawable-xxxhdpi/ic_launcher_foreground.png").convert("RGBA").getchannel("A")
mark = alpha.crop(alpha.point(lambda a: 255 if a > 8 else 0).getbbox())


def icon(px):
    """White S and dot on a clear square, with the 1/12 margin Android asks for."""
    room = px * 20 / 24
    scale = min(room / mark.width, room / mark.height)
    big = mark.resize((round(mark.width * scale), round(mark.height * scale)), Image.LANCZOS)
    mask = Image.new("L", (px, px), 0)
    mask.paste(big, ((px - big.width) // 2, (px - big.height) // 2))
    out = Image.new("RGBA", (px, px), (255, 255, 255, 0))
    out.putalpha(mask)
    return out


for name, px in {"mdpi": 24, "hdpi": 36, "xhdpi": 48, "xxhdpi": 72, "xxxhdpi": 96}.items():
    icon(px).save(RES / f"drawable-{name}" / "ic_stat_alert.png")

buf = io.BytesIO()
icon(288).save(buf, "PNG")
new = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()
BELL = "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.89,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"


def bell(size):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24"><path fill="#fff" d="{BELL}"/></svg>'


def mine(size):
    return f'<img src="{new}" width="{size}" height="{size}">'


def column(title, glyph, circle):
    card = lambda t, b: f'<div class="card"><i style="background:{circle}">{glyph(24)}</i><div><small>Spent · now</small><b>{t}</b><small>{b}</small></div></div>'
    return f'<section><h2>{title}</h2><div class="bar"><span>9:41 {glyph(22)}</span><span>▮▮▮ 82%</span></div>{card("Bill due soon", "Open Spent to see it.")}{card("Loan reminder", "A repayment date is here or close.")}<div class="zoom" style="background:{circle}">{glyph(110)}</div></section>'


html = f"""<!doctype html><meta charset="utf-8"><style>
body{{margin:0;width:1000px;height:600px;background:#E4E6EC;font:15px Segoe UI,Arial,sans-serif;display:flex;gap:40px;padding:30px 40px;box-sizing:border-box}}
section{{width:440px}}h2{{margin:0 0 14px;font-size:24px;color:#101320}}
.bar{{background:#101320;color:#fff;border-radius:18px;padding:12px 20px;display:flex;justify-content:space-between;font-weight:600}}.bar span{{display:flex;align-items:center;gap:12px}}
.card{{background:#fff;border-radius:26px;padding:16px;margin-top:14px;display:flex;gap:14px;color:#101320}}.card i{{width:44px;height:44px;border-radius:50%;display:flex;align-items:center;justify-content:center;flex:none}}
.card b,.card small{{display:block}}.card small{{color:#5E6376}}
.zoom{{width:170px;height:170px;border-radius:50%;margin:30px auto 0;display:flex;align-items:center;justify-content:center}}
</style>{column("Today", bell, "#6B6F7B")}{column("New", mine, "#2654F0")}"""

with tempfile.TemporaryDirectory() as tmp:
    page = pathlib.Path(tmp) / "p.html"
    page.write_text(html, encoding="utf-8")
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", "--window-size=1000,600",
                    f"--screenshot={OUT / 'notification-icon.png'}", page.as_uri()], check=True, capture_output=True)
print("done")
