"""I fondi: colori, aloni, fasci di luce, nuvole e l'ombra della pianta. Mappe piccole e morbide: il telefono le ingrandisce
con una curva continua e aggiunge una grana finissima, così le sfumature non fanno gradini.

La mappa è quadrata, alta come la scena (10) e allineata al bordo destro: x da -7,75 a 2,25. Oltre, vale il suo bordo sinistro.
"""
import numpy as np
from PIL import Image, ImageFilter

N = 160
esa = lambda c: np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float)
S = lambda t: np.clip(t, 0, 1) ** 2 * (3 - 2 * np.clip(t, 0, 1))

# cima, mezzo, basso; aloni (x, z, raggio, colore, forza); fasci (x in cima, inclinazione, larghezza, colore, forza); ombra (dx, dz, sfoca, forza)
FONDI = {
    'edera': dict(c=('#1b4a3c', '#0c2a20', '#040e0a'), aloni=[(-.2, 4.8, 4.0, '#4a8875', .46)], ombra=(.35, -.35, .30, .45)),
    'vite': dict(c=('#35501a', '#243a14', '#101b09'), aloni=[(1.7, 1.0, 3.2, '#a88c30', .50), (1.6, .6, 1.7, '#e0bc58', .25)]),
    'glicine': dict(c=('#d3e6c8', '#bcd6ae', '#93b884'), aloni=[(-2.2, 4.0, 4.6, '#f3fae8', .60)], ombra=(.45, -.35, .28, .30)),
    'passiflora': dict(c=('#0e4a46', '#0a3334', '#041618'), aloni=[(1.25, 2.6, 3.0, '#1f8078', .60)]),
    'gelsomino': dict(c=('#c9e2bd', '#aed0a2', '#83b07c'), aloni=[(-2.4, 3.6, 4.8, '#eefae0', .62)], ombra=(.42, -.36, .25, .32)),
    'felce': dict(c=('#34501c', '#223812', '#0c1807'), aloni=[(1.5, 1.9, 2.5, '#94a640', .62), (1.4, 1.9, 1.3, '#dcd67c', .30)]),
    'monstera': dict(c=('#0f4530', '#08261b', '#030f0a'), aloni=[(-1.2, 5.6, 4.0, '#5fa878', .34)],
                     fasci=[(-3.0, .52, .55, '#b8f0b4', .17), (-1.8, .52, .28, '#c8ffc0', .15), (-4.3, .52, .30, '#a8e0ac', .14), (-.6, .52, .42, '#b8f0b4', .15)]),
    'circuito': dict(c=('#0c3a26', '#07231a', '#020c08'), aloni=[(1.8, .6, 2.8, '#148a4a', .42), (1.5, 3.2, 2.2, '#1f9a5a', .25)]),
    'ipomea': dict(c=('#c2dfc8', '#a2cbab', '#74a883'), aloni=[(-2.6, -.6, 4.4, '#f3eed0', .45), (-1.0, 4.8, 3.2, '#e8f8ea', .45)], ombra=(.42, -.36, .27, .34)),
    'gigante': dict(c=('#e4efc0', '#bcd694', '#74a052'), aloni=[(.9, 4.4, 3.6, '#fdfde4', .80)], nubi=[(2.9, .8, '#fbfeec', .60), (-3.9, 1.0, '#d8ecb8', .40)]),
    # i rami Ortix: il nero dei loghi, scaldato di verde, e il loro alone
    'ramo': dict(c=('#173a22', '#112417', '#101513'), aloni=[(.4, 2.6, 4.2, '#4fae3e', .34), (.9, -2.4, 3.0, '#3e9a2e', .16)], ombra=(.30, -.30, .30, .45)),
    'intreccio': dict(c=('#0f1712', '#14301c', '#1d5426'), aloni=[(1.4, -4.2, 4.4, '#5bbf45', .34)], ombra=(.25, -.25, .25, .45)),
    'piste': dict(c=('#18181b', '#141a17', '#0f1411'), aloni=[(1.3, 1.6, 3.4, '#4fd03a', .24), (1.0, -3.0, 2.8, '#3e9a2e', .20)]),
    'colosso': dict(c=('#256a28', '#194d20', '#0f2f18'), aloni=[(.6, 3.2, 4.2, '#6cc552', .28)], ombra=(.45, -.35, .35, .50)),
    'tratto': dict(c=('#0d2114', '#0b1710', '#080c0a'), aloni=[(1.4, .4, 3.6, '#2e7d23', .36)]),
    'carta': dict(c=('#f6faf1', '#ebf4e3', '#d6e9c9'), aloni=[(-2.0, -3.4, 4.0, '#ffffff', .5)]),
    'giorno': dict(c=('#eaf7df', '#d2edc0', '#a9d893'), aloni=[(-2.6, 3.8, 4.6, '#fbfff6', .60)], ombra=(.36, -.30, .24, .26)),
}


def rumore(seme, celle, n=N):
    r = np.random.default_rng(seme).random((celle, celle)).astype(np.float32)
    return np.asarray(Image.fromarray(r).resize((n, n), Image.BICUBIC), float)


def mappa(nome, alfa=None):
    """alfa: la trasparenza della pianta (alta quanto la scena, larga 4,5), per la sua ombra."""
    f = FONDI[nome]
    x = -7.75 + (np.arange(N) + .5) / N * 10
    z = 5 - (np.arange(N) + .5) / N * 10
    X, Z = np.meshgrid(x, z)
    t = (5 - Z)[..., None] / 10
    a, b, c = (esa(k) for k in f['c'])
    m = np.where(t < .5, a + (b - a) * S(t * 2 * .5 + .0) * 2, 0)
    m = a * np.clip(1 - 2 * t, 0, 1) + b * (1 - np.abs(2 * t - 1)) + c * np.clip(2 * t - 1, 0, 1)
    # lo spigolo a metà sparisce
    m = np.dstack([sfoca(m[..., k], N * .10) for k in range(3)])
    for x0, z0, r, col, q in f.get('aloni', []):
        g = np.exp(-((X - x0) ** 2 + ((Z - z0) * .85) ** 2) / (2 * (r * .5) ** 2))[..., None] * q
        m = m * (1 - g) + esa(col) * g
    for x0, inc, w, col, q in f.get('fasci', []):
        d = (X - x0 - (5 - Z) * inc) / (w * (1 + (5 - Z) * .10))
        g = np.exp(-d * d / 2) * q * np.clip(1 - (5 - Z) / 9.5, 0, 1) ** 1.3 * (.8 + .4 * rumore(3, 6))
        m = m * (1 - g[..., None]) + esa(col) * g[..., None]
    for i, (z0, alto, col, q) in enumerate(f.get('nubi', [])):
        r = .55 * rumore(20 + i, 5) + .30 * rumore(30 + i, 10) + .15 * rumore(40 + i, 22)
        g = np.exp(-((Z - z0) / (alto * 1.3)) ** 2) * S((r - .32) / .40) * q
        g = sfoca(g, 1.6)
        m = m * (1 - g[..., None]) + esa(col) * g[..., None]
    if alfa is not None and 'ombra' in f:
        dx, dz, s, q = f['ombra']
        o = np.zeros((N, N))
        w = round(N * .45)
        o[:, N - w:] = np.asarray(Image.fromarray((alfa * 255).astype(np.uint8)).resize((w, N), Image.BOX), float) / 255
        # a destra la pianta continua oltre lo schermo
        k = N // 10; o = np.pad(o, k, mode='edge'); o = sfoca(o, s * N / 10)
        o = np.roll(o, (round(-dz * N / 10), round(dx * N / 10)), (0, 1))[k:-k, k:-k]
        m = m * (1 - o[..., None] * q * (1 - .35 * m / 255))
    return np.clip(m, 0, 255)


def sfoca(a, s):
    k = int(3 * s) + 1
    g = np.exp(-np.arange(-k, k + 1) ** 2 / (2 * s * s)); g /= g.sum()
    a = np.pad(a, k, mode='edge')
    a = np.apply_along_axis(np.convolve, 0, a, g, 'valid')
    return np.apply_along_axis(np.convolve, 1, a, g, 'valid')


def _pesi(n, verso, da=0.0):
    """Curva B cubica: per ogni pixel quattro punti della mappa e i loro pesi. Come in Sfondi.kt."""
    p = da + (np.arange(verso) + .5) / verso * (N - da) if n is None else n
    p = p - .5
    i = np.floor(p).astype(int); f = p - i
    w = np.stack([(1 - f) ** 3 / 6, (3 * f ** 3 - 6 * f ** 2 + 4) / 6, (-3 * f ** 3 + 3 * f ** 2 + 3 * f + 1) / 6, f ** 3 / 6])
    return [np.clip(i + k, 0, N - 1) for k in (-1, 0, 1, 2)], w


def stendi(m, largo, alto, scala=None, fuoco=.5, seme=1):
    """Il fondo grande [largo] x [alto]; la scena è alta scala*alto (di solito quanto lo schermo)."""
    q = (scala or 1.0) * alto  # pixel di tutta la scena
    y0 = (q - alto) * fuoco
    py = (y0 + np.arange(alto) + .5) / q * N
    px = N - (largo - np.arange(largo) - .5) / q * N
    iy, wy = _pesi(py, alto); ix, wx = _pesi(px, largo)
    r = sum(m[iy[k]] * wy[k][:, None, None] for k in range(4))
    r = sum(r[:, ix[k]] * wx[k][None, :, None] for k in range(4))
    g = np.random.default_rng(seme)
    n = (g.random((alto, largo, 1)) + g.random((alto, largo, 1)) - 1) * 1.1
    return np.clip(r + n, 0, 255)
