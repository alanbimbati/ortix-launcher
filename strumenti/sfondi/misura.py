"""Contrasto dei testi della Home su ogni sfondo: python misura.py composizioni assets/sfondi/sfondi.json [--scrivi]

Si guarda l'immagine com'è e come la ingrandisce Android. Rapporto WCAG fra il testo e la media di ciò che ha dietro, lettera per lettera; vale il punto peggiore. L'ombra dei testi
chiari non si conta: è un di più. --scrivi mette nel file il velo dell'alfabeto più leggero che arriva a 4,5.
"""
import json, os, sys
import numpy as np
from PIL import Image

W, H, D = 1080, 2340, 2.625  # un telefono da 411 x 891 dp
FASCIA, LARGO_VELO, SFUMA = 52 * D, 2.2, 56 * D
dove, elenco = sys.argv[1], sys.argv[2]
lin = lambda c: np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
lum = lambda c: (lin(np.asarray(c, float) / 255) * [.2126, .7152, .0722]).sum(-1)
def contrasto(testo, alfa, fondo):
    t = np.array(testo) * alfa + fondo * (1 - alfa)
    a, b = lum(t), lum(fondo)
    return (np.maximum(a, b) + .05) / (np.minimum(a, b) + .05)
S = lambda t: np.clip(t, 0, 1) ** 2 * (3 - 2 * np.clip(t, 0, 1))

def velato(im, col, alfa):
    a0, a1 = H * .38 - SFUMA, H * .86 + SFUMA
    x = (np.arange(W) + .5 - (W - LARGO_VELO * FASCIA)) / (LARGO_VELO * FASCIA)
    y = (np.arange(H) + .5 - a0) / (a1 - a0) * 64
    m = S(x / (1 - .8 / LARGO_VELO)) * S(np.minimum(y, 63 - y) / 9)[:, None] * alfa / 255
    return im * (1 - m[..., None]) + np.array(col) * m[..., None]

def griglia(im, x0, x1, y0, y1, lato):
    n = int(lato * D); a = im[int(y0):int(y1), int(x0):int(x1)]
    h, w = a.shape[0] // n, max(a.shape[1] // n, 1); n2 = min(n, a.shape[1])
    return a[:h * n, :w * n2].reshape(h, n, w, n2, 3).mean((1, 3))

def ingrandita(im, luce):
    """Come la mostra Android nella Home: 1,10 volte, dal centro, e quelle chiare scurite del 5%."""
    a = Image.fromarray(im.round().astype(np.uint8)); w, h = W / 1.1, H / 1.1
    return np.asarray(a.resize((W, H), Image.BICUBIC, ((W - w) / 2, (H - h) / 2, (W + w) / 2, (H + h) / 2)), float) * luce

dati = json.load(open(elenco)); peggio = {}
print(f"{'':12}{'orologio':>9}{'nomi':>7}{'notifiche':>10}{'alfabeto':>9}{'senza velo':>11}{'onda':>7}{'velo':>6}")
for s in dati['sfondi']:
    f = os.path.join(dove, s['id'] + '.composto.png')
    if not os.path.exists(f): continue
    im = np.asarray(Image.open(f).convert('RGB').resize((round(H * .45), H), Image.LANCZOS), float)
    im = im[:, -W:] if im.shape[1] >= W else np.pad(im, ((0, 0), (W - im.shape[1], 0), (0, 0)), mode='edge')
    vedute = [im, ingrandita(im, .95 if s['chiaro'] else 1)]
    testo = (22, 24, 30) if s['chiaro'] else (255, 255, 255)
    base = (255, 255, 255) if s['chiaro'] else (0, 0, 0)
    col = [int(s['velo'][i:i + 2], 16) for i in (3, 5, 7)]
    lettere = lambda v: contrasto(testo, 230 / 255, griglia(v, W - FASCIA / 2 - 8 * D, W - FASCIA / 2 + 8 * D, H * .38, H * .86, 16)).min()
    alfa = int(s['velo'][1:3], 16)
    if '--scrivi' in sys.argv:
        alfa = next((a for a in range(0, 256, 5) if min(lettere(velato(k, col, a)) for k in vedute) >= 4.6), 255)
        s['velo'] = '#%02X%02X%02X%02X' % (alfa, *col)
    tutte = []
    for im in vedute:
      v = velato(im, col, alfa)
      tutte.append(dict(
        orologio=contrasto(testo, 1, griglia(im, 24 * D, W * .56, H * .19, H * .33, 24)).min(),
        nomi=contrasto(testo, 1, griglia(im, 24 * D, W * .58, H * .22, H * .92, 16)).min(),
        notifiche=contrasto(testo, 1, griglia(im, 24 * D, W * .58, H * .22, H * .92, 14)).min(),
        alfabeto=lettere(v), nudo=lettere(im),
        # col dito sull'alfabeto si apre l'elenco, che ha il suo velo (105 su 255); l'onda arriva a 112 dp dalla fascia
        onda=contrasto(testo, 1, griglia(v * (1 - 105 / 255) + np.array(base) * 105 / 255, W - FASCIA / 2 - 120 * D, W, H * .36, H * .88, 16)).min()))
    r = {k: min(t[k] for t in tutte) for k in tutte[0]}
    print(f"{s['id']:12}{r['orologio']:9.1f}{r['nomi']:7.1f}{r['notifiche']:10.1f}{r['alfabeto']:9.1f}{r['nudo']:11.1f}{r['onda']:7.1f}{alfa:6}")
if '--scrivi' in sys.argv:
    righe = ',\n'.join('    ' + json.dumps(s, ensure_ascii=False) for s in dati['sfondi'])
    open(elenco, 'w').write('{\n  "come_si_usa": ' + json.dumps(dati['come_si_usa'], ensure_ascii=False) + ',\n  "sfondi": [\n' + righe + '\n  ]\n}\n')
