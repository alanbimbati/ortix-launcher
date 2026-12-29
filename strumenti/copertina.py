"""Copertina 1280x720 per il canale: copertina.py schermata.png logo.png uscita.png versione "frase" etichetta...

Serve Pillow (c'è nell'ambiente degli sfondi, vedi docs/MANUTENZIONE.md) e il carattere Montserrat.
"""
import glob
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

schermata, logo, uscita, versione, frase, *etichette = sys.argv[1:]
VERDE, FONDO, CHIARO = (143, 216, 110), (24, 24, 27), (236, 239, 234)


def carattere(peso, misura):
    for base in (os.path.expanduser("~/.local/share/fonts"), "/usr/share/fonts"):
        trovati = glob.glob(f"{base}/**/Montserrat-{peso}.ttf", recursive=True)
        if trovati:
            return ImageFont.truetype(trovati[0], misura)
    raise SystemExit("Manca il carattere Montserrat")


im = Image.new("RGB", (1280, 720), FONDO)
alone = Image.new("L", (1280, 720), 0)
ImageDraw.Draw(alone).ellipse((700, 60, 1500, 660), fill=60)
im.paste(Image.new("RGB", im.size, (60, 80, 40)), mask=alone.filter(ImageFilter.GaussianBlur(160)))
d = ImageDraw.Draw(im)

im.paste(Image.open(logo).convert("RGBA").resize((132, 132), Image.LANCZOS), (72, 112), Image.open(logo).convert("RGBA").resize((132, 132), Image.LANCZOS))
d.text((72, 290), "Ortix Launcher", font=carattere("ExtraBold", 68), fill=VERDE)

# la frase va a capo da sola entro la colonna di sinistra
f = carattere("Bold", 27)
righe, riga = [], ""
for parola in frase.split():
    prova = (riga + " " + parola).strip()
    if d.textlength(prova, font=f) > 560 and riga:
        righe.append(riga)
        riga = parola
    else:
        riga = prova
righe.append(riga)
y = 380
for r in righe:
    d.text((72, y), r, font=f, fill=CHIARO)
    y += 37

x, y = 72, max(y + 22, 490)
f = carattere("Bold", 17)
for e in etichette:
    larga = int(d.textlength(e, font=f)) + 34
    d.rounded_rectangle((x, y, x + larga, y + 38), 19, fill=(38, 60, 32))
    d.text((x + 17, y + 8), e, font=f, fill=VERDE)
    x += larga + 10

d.text((72, 666), f"LE MIE APP · ANDROID · V{versione}".replace("", "\u200a").strip(), font=carattere("Bold", 17), fill=(150, 150, 150))

# il telefono, con la schermata vera
s = Image.open(schermata).convert("RGB")
alto = 582
largo = round(s.width * alto / s.height)
s = s.resize((largo, alto), Image.LANCZOS)
x0, y0 = 830 - largo // 2 - 9, 52
d.rounded_rectangle((x0, y0, x0 + largo + 18, y0 + alto + 18), 34, fill=(8, 8, 8))
maschera = Image.new("L", s.size, 0)
ImageDraw.Draw(maschera).rounded_rectangle((0, 0, largo, alto), 26, fill=255)
im.paste(s, (x0 + 9, y0 + 9), maschera)
im.save(uscita, optimize=True)
