from PIL import Image, ImageDraw, ImageFont
FONT = "app/src/main/assets/NotoSansOldTurkic.ttf"
DENS = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}

def yuvarlak_maske(boy):
    m = Image.new("L", (boy*4, boy*4), 0)
    ImageDraw.Draw(m).ellipse((0, 0, boy*4-1, boy*4-1), fill=255)
    return m.resize((boy, boy), Image.LANCZOS)

def arka(boy):
    im = Image.new("RGB", (boy, boy), (11, 15, 20))
    d = ImageDraw.Draw(im)
    for i in range(boy):
        t = i / max(1, boy-1)
        r = int(18 + (32-18)*t); g = int(26 + (44-26)*t); b = int(34 + (58-34)*t)
        d.line([(0, i), (boy, i)], fill=(r, g, b))
    return im

def ikon(boy):
    im = arka(boy).convert("RGBA")
    d = ImageDraw.Draw(im)
    f = ImageFont.truetype(FONT, int(boy*0.60))
    yazi = "\U00010C45\U00010C07\U00010C3C\U00010C1A"  # 𐱅𐰇𐰼𐰚
    # ölç
    kutu = d.textbbox((0, 0), yazi, font=f)
    w = kutu[2]-kutu[0]; h = kutu[3]-kutu[1]
    x = (boy - w)/2 - kutu[0]
    y = (boy - h)/2 - kutu[1]
    d.text((x, y), yazi, font=f, fill=(212, 162, 76, 255))
    if boy >= 96:
        halka = max(2, boy//32)
        d.ellipse((halka, halka, boy-halka, boy-halka), outline=(212, 162, 76, 120), width=halka)
    im.putalpha(yuvarlak_maske(boy))
    return im

def onplan(boy):
    """Adaptive icon foreground (108dp tuval, güvenli alan ortada %66)."""
    im = Image.new("RGBA", (boy, boy), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    f = ImageFont.truetype(FONT, int(boy*0.40))
    yazi = "\U00010C45\U00010C07\U00010C3C\U00010C1A"
    kutu = d.textbbox((0, 0), yazi, font=f)
    w = kutu[2]-kutu[0]; h = kutu[3]-kutu[1]
    d.text(((boy-w)/2 - kutu[0], (boy-h)/2 - kutu[1]), yazi, font=f, fill=(212, 162, 76, 255))
    return im

import os
for d_, px in DENS.items():
    klasor = f"app/src/main/res/mipmap-{d_}"
    os.makedirs(klasor, exist_ok=True)
    ikon(px).save(f"{klasor}/ic_launcher.png")
    ikon(px).save(f"{klasor}/ic_launcher_round.png")
    onplan(int(px*108/48)).save(f"{klasor}/ic_launcher_foreground.png")
print("ikonlar üretildi")
