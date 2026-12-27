"""Dalle rese alle risorse dell'app: python componi.py cartella_rese uscita [--app]   (senza --app solo le composizioni)"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image
import fondi

rese, dove = sys.argv[1], sys.argv[2]
app = '--app' in sys.argv
soli = [a for a in sys.argv[3:] if a[0] != '-']
for nome in soli or fondi.FONDI:
    f = os.path.join(rese, nome + '.png')
    if not os.path.exists(f): continue
    p = Image.open(f).convert('RGBA')
    if nome == 'circuito':
        # le luci si allargano un po' nell'aria
        a = np.asarray(p, float) / 255; rgb = a[..., :3] * a[..., 3:]
        forte = rgb * np.clip((rgb[..., 1:2] - .62) / .3, 0, 1)
        al = np.zeros_like(rgb)
        w, h = p.width // 4, p.height // 4
        gira = lambda x, t: np.asarray(Image.fromarray(x.astype(np.float32)).resize(t, Image.BICUBIC), float)
        for r, q in ((.0035, .55), (.012, .55), (.035, .45)):
            al += q * np.dstack([gira(fondi.sfoca(gira(forte[..., k], (w, h)), h * r), p.size) for k in range(3)])
        al = np.clip(al, 0, None)
        al *= [.55, 1.0, .6]
        rgb = 1 - (1 - np.clip(rgb, 0, 1)) * (1 - np.clip(al, 0, 1))
        A = np.maximum(a[..., 3], np.clip(al.max(2) * 1.15, 0, 1)); A = np.maximum(A, rgb.max(2))
        p = Image.fromarray((np.dstack([np.where(A[..., None] > 0, rgb / np.maximum(A[..., None], 1e-4), 0), A]) * 255).round().clip(0, 255).astype(np.uint8), 'RGBA')
    if nome == 'gigante':
        # la cima si perde nelle nuvole
        t = (np.arange(p.height) + .5)[:, None] / p.height
        v = np.asarray(Image.fromarray(fondi.rumore(5, 9).astype(np.float32)).resize(p.size, Image.BICUBIC), float) - .5
        a = np.asarray(p).copy(); a[..., 3] = (a[..., 3] * fondi.S((t + v * .10 - .10) / .20)).round(); p = Image.fromarray(a, 'RGBA')
    alfa = np.asarray(p.getchannel('A'), float) / 255
    m = fondi.mappa(nome, alfa)
    im = Image.fromarray(fondi.stendi(m, p.width, p.height).round().astype(np.uint8)).convert('RGBA')
    im.alpha_composite(p); im.convert('RGB').save(os.path.join(dove, nome + '.composto.png'))
    if app:
        Image.fromarray(m.round().astype(np.uint8)).save(os.path.join(dove, nome + '.png'), optimize=True)
        p.save(os.path.join(dove, nome + '.webp'), quality=92, alpha_quality=92, method=6, exact=False)
        print(nome, os.path.getsize(os.path.join(dove, nome + '.webp')) // 1024, 'KB')
