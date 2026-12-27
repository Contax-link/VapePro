#!/usr/bin/env python3
"""Icona originale Vape Pro: fondo nero, goccia/vapore, scritta VAPE."""
import os
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(__file__), "..")
S = 1024
BG = (11, 15, 20, 255)
ACCENT = (53, 208, 186, 255)
WHITE = (242, 245, 248, 255)

def font(size):
    for p in ["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
              "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"]:
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()

def draw_icon(size, foreground_only=False):
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0) if foreground_only else BG)
    d = ImageDraw.Draw(img)
    # goccia centrale
    cx, top, r = S // 2, 90, 165
    d.polygon([(cx, top), (cx - r, top + 265), (cx + r, top + 265)], fill=ACCENT)
    d.ellipse([cx - r, top + 265 - r, cx + r, top + 265 + r], fill=ACCENT)
    # riflesso
    d.ellipse([cx - 82, top + 215, cx - 30, top + 320], fill=(255, 255, 255, 160))
    # onde vapore ai lati della goccia
    for x in (cx - 300, cx + 300):
        pts = [(x + int(28 * ((i % 2) * 2 - 1)), 190 + i * 55) for i in range(6)]
        d.line(pts, fill=WHITE, width=26, joint="curve")
    # scritta VAPE PRO
    f = font(195)
    txt = "VAPE"
    box = d.textbbox((0, 0), txt, font=f)
    d.text(((S - (box[2] - box[0])) / 2 - box[0], 590), txt, font=f, fill=WHITE)
    f2 = font(125)
    txt2 = "P R O"
    box2 = d.textbbox((0, 0), txt2, font=f2)
    d.text(((S - (box2[2] - box2[0])) / 2 - box2[0], 800), txt2, font=f2, fill=ACCENT)
    return img.resize((size, size), Image.LANCZOS)

densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
fg_densities = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
for name, size in densities.items():
    folder = os.path.join(ROOT, "res", f"mipmap-{name}")
    os.makedirs(folder, exist_ok=True)
    draw_icon(size).save(os.path.join(folder, "ic_launcher.png"))
    draw_icon(size).save(os.path.join(folder, "ic_launcher_round.png"))
for name, size in fg_densities.items():
    folder = os.path.join(ROOT, "res", f"drawable-{name}")
    os.makedirs(folder, exist_ok=True)
    # foreground adaptive: contenuto nella safe zone centrale (~66%)
    base = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    inner = draw_icon(680, foreground_only=True)
    base.alpha_composite(inner, ((S - 680) // 2, (S - 680) // 2))
    base.resize((size, size), Image.LANCZOS).save(os.path.join(folder, "ic_launcher_foreground.png"))
# anteprima da mostrare a Fabio
draw_icon(512).save(os.path.expanduser("~/workspace/your_files/Vape-Pro-icona.png"))
print("icone create")
