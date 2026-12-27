"""I rami Ortix: sfondi disegnati in vettoriale con la foglia dei loghi. python rami.py cartella_rese [nomi]

La foglia è quella del germoglio di ~/Documenti/LeMieApp/loghi-ortix: punta squadrata, nervatura da circuito, puntini
bianchi, contorno scuro. Coordinate in pixel di un telefono da 1440x3200; esce una trasparenza, come dalle rese in 3D.
"""
import math, os, random, re, sys
import cairosvg
import numpy as np

W, H = 1440, 3200
NERO, BIANCO = '#0B0B0C', '#F1FBEA'
VIVO, CORPO, FONDO = ('#A3EC82', '#5BBF45'), ('#8FD86E', '#3E9A2E'), ('#5BBF45', '#2E7D23')

def misto(a, b, t):
    t = min(max(t, 0), 1); f = lambda c: [int(c[i:i + 2], 16) for i in (1, 3, 5)]
    return '#%02X%02X%02X' % tuple(round(x + (y - x) * t) for x, y in zip(f(a), f(b)))


class Tela:
    """Raccoglie i pezzi in ordine; [ombra] = (colore, da x, a x, forza): verso il bordo destro i colori si calmano."""

    def __init__(self, contorno=NERO, tratto=1.0, quieto=('#0F3A1C', .62, 1.0, .75), puntini='#FFFFFF', vena=None, k=1.0, dx=0):
        # si disegna in grande e si stringe verso destra di [k]: a sinistra di 855 (59%) stanno i testi della Home
        self.scala, self.dx, self.h = k, dx, H / k
        self.s, self.d, self.k = [], [], 0
        self.contorno, self.tratto, self.quieto, self.puntini, self.vena = contorno, tratto, quieto, puntini, vena or contorno

    def calma(self, c, x):
        col, a, b, q = self.quieto
        x = (x - W) * self.scala + W + self.dx
        return misto(c, col, q * min(max((x / W - a) / (b - a), 0), 1))

    def sfumato(self, p, q, c1, c2):
        self.k += 1
        self.d.append(f'<linearGradient id="g{self.k}" gradientUnits="userSpaceOnUse" x1="{p[0]:.1f}" y1="{p[1]:.1f}" x2="{q[0]:.1f}" y2="{q[1]:.1f}">'
                      f'<stop offset="0" stop-color="{c1}"/><stop offset="1" stop-color="{c2}"/></linearGradient>')
        return f'url(#g{self.k})'

    def via(self, d, riempi='none', tratto=None, sw=0, a=1.0, punta='round'):
        self.s.append(f'<path d="{d}" fill="{riempi}"' + (f' stroke="{tratto}" stroke-width="{sw:.1f}" stroke-linejoin="round" stroke-linecap="{punta}"' if tratto else '')
                      + (f' opacity="{a:.2f}"' if a < 1 else '') + '/>')

    def tondo(self, x, y, r, col, a=1.0):
        self.s.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{r:.1f}" fill="{col}"' + (f' opacity="{a:.2f}"' if a < 1 else '') + '/>')

    def foglia(self, x, y, ang, lunga, toni=VIVO, piega=0.0, vene=None, lato=1, puntini=True):
        """Dal picciolo (x, y), verso [ang] gradi (0 = destra, 90 = su). [piega] sposta la punta: la foglia si volta."""
        c, s = math.cos(math.radians(ang)), -math.sin(math.radians(ang))
        def q(u, v):  # u lungo la foglia (0..1), v di lato
            v += piega * u * u
            return x + lunga * (u * c + v * lato * s), y + lunga * (u * s - v * lato * c)
        P = lambda u, v: '%.1f,%.1f' % q(u, v)
        # il profilo del logo: due archi che lasciano la punta ad angolo retto
        d = f'M{P(0, 0)} C{P(.20, .37)} {P(.63, .475)} {P(1, 0)} C{P(.63, -.475)} {P(.20, -.37)} {P(0, 0)} Z'
        a, b = q(1, 0), q(0, 0)
        g = self.sfumato(a, b, self.calma(toni[0], a[0]), self.calma(toni[1], b[0]))
        o = lunga * .062 * self.tratto
        self.via(d, g, self.contorno, o * 2)
        self.via(d, g)
        # nervatura: una linea e i rami ad angolo, come le piste
        n = vene or (1 if lunga < 200 else 2 if lunga < 420 else 3)
        w = lunga * .050 * self.tratto * (1 if n == 1 else .78 if n == 2 else .62)
        v = f'M{P(.10, 0)} L{P(.84, 0)}'
        for i in range(n):
            u = .42 + (.0 if n == 1 else (i - (n - 1) / 2) * (.24 if n == 2 else .19)); r = .155 * (1 if n == 1 else 1.12 if i < n - 1 else .8)
            v += f' M{P(u, 0)} L{P(u + r * .86, r)} M{P(u, 0)} L{P(u + r * .86, -r)}'
        self.via(v, 'none', self.vena, w)
        if puntini:
            t = lunga * .042
            self.tondo(*q(.86, 0), t * 1.25, self.puntini)
            self.tondo(*q(.66, .305), t * .8, self.puntini); self.tondo(*q(.66, -.305), t * .8, self.puntini)

    def fusto(self, p, r, toni=('#8FD86E', '#3E9A2E'), contorno=None, luce=True):
        """Un ramo di spessore variabile lungo i punti [p]."""
        self.fusto_sotto(p, r, contorno); self.fusto_sopra(p, r, toni, luce)

    def _sagoma(self, p, r):
        t = np.gradient(p, axis=0); t /= np.linalg.norm(t, axis=1)[:, None]; n = np.c_[-t[:, 1], t[:, 0]]
        a, b = p + n * r[:, None], p - n * r[:, None]
        riga = lambda q: ' L'.join('%.1f,%.1f' % tuple(k) for k in q)
        R0, R1 = r[0], r[-1]
        return f'M{riga(a)} A{R1:.1f},{R1:.1f} 0 0,0 {b[-1][0]:.1f},{b[-1][1]:.1f} L{riga(b[::-1])} A{R0:.1f},{R0:.1f} 0 0,0 {a[0][0]:.1f},{a[0][1]:.1f} Z'

    def fusto_sotto(self, p, r, contorno=None, grosso=0):
        self.via(self._sagoma(p, r), contorno or self.contorno, contorno or self.contorno, 2 * (5 + (grosso or r.max()) * .30) * self.tratto)

    def fusto_sopra(self, p, r, toni=('#8FD86E', '#3E9A2E'), luce=True, da=0.0):
        m, k = p[len(p) // 2], int(da * len(p))  # la sfumatura comincia a [da]: prima è tinta unita
        g = self.sfumato(p[-1], p[k], self.calma(toni[0], p[-1][0]), self.calma(toni[1], p[0][0]))
        self.via(self._sagoma(p, r), g)
        if luce:  # un filo chiaro sul lato della luce, a sinistra
            t = np.gradient(p, axis=0); t /= np.linalg.norm(t, axis=1)[:, None]; n = np.c_[-t[:, 1], t[:, 0]]
            n *= np.sign(-n[:, :1] + 1e-9)
            q = (p + n * r[:, None] * .42)[2:-2]
            self.via('M' + ' L'.join('%.1f,%.1f' % tuple(k) for k in q), 'none', self.calma('#C9EDB2', m[0]), max(r.mean() * .22, 2), .75)

    def svg(self):
        return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}"><defs>{"".join(self.d)}</defs>'
                f'<g transform="translate({W * (1 - self.scala) + self.dx:.2f} 0) scale({self.scala})">{"".join(self.s)}</g></svg>')


def curva(punti, n=160):
    """Passa dai punti (Catmull-Rom centripeta semplice)."""
    p = np.array(punti, float); p = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]]); o = []
    for i in range(1, len(p) - 2):
        a, b, c, d = p[i - 1:i + 3]
        for t in np.linspace(0, 1, n // (len(p) - 3) + 1)[:-1]:
            o.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return np.array(o + [p[-2]])

def bezier(a, b, c, d, n=26):
    t = np.linspace(0, 1, n)[:, None]; a, b, c, d = (np.array(k, float) for k in (a, b, c, d))
    return (1 - t) ** 3 * a + 3 * (1 - t) ** 2 * t * b + 3 * (1 - t) * t * t * c + t ** 3 * d

def su(p, t):
    """Punto e direzione (gradi) a frazione [t] del ramo."""
    i = min(max(int(t * (len(p) - 1)), 1), len(p) - 2); d = p[i + 1] - p[i - 1]
    return p[i], math.degrees(math.atan2(-d[1], d[0]))

def salita(T, xs, passo, sfasa=0):
    """Il tracciato di un ramo dal fondo alla cima dello schermo, che ondeggia fra le ascisse [xs]."""
    n = int((T.h + 700) // passo) + 1
    return curva([(xs[(i + sfasa) % len(xs)], T.h + 300 - i * passo) for i in range(n)], 60 * n)

def lungo(p, T, passo, da, angoli, misure):
    """Posti regolari lungo il ramo, ogni [passo] in altezza a partire da [da]: (frazione, angolo, misura)."""
    o = []; y = T.h - da; i = 0
    while y > -250:
        o.append((int(np.abs(p[:, 1] - y).argmin()) / (len(p) - 1), angoli[i % len(angoli)], misure[i % len(misure)])); y -= passo; i += 1
    return o

def germoglio(T, x, y, ang, m, toni=VIVO, gambo=.62, apri=48, spessore=.085, piega=.10, vene=None, fase=None):
    """Il germoglio del logo: un gambo che si divide in due foglie. [m] è la lunghezza di una foglia. [fase] 0 = solo il contorno dei gambi, 1 = il resto."""
    c = lambda a, l: (x + math.cos(math.radians(ang + a)) * l, y - math.sin(math.radians(ang + a)) * l)
    r = np.linspace(m * spessore, m * spessore * .62, 26); g = []
    for s in (-1, 1):
        f = c(s * 34, m * gambo)
        g.append((bezier((x, y), c(0, m * gambo * .42), c(s * 12, m * gambo * .72), f), f, s))
    if fase != 1:
        for p, _, _ in g: T.fusto_sotto(p, r)
    if fase == 0: return
    for p, _, _ in g: T.fusto_sopra(p, r, ('#7ACB5C', '#5BAE48'), luce=False, da=.3)
    for p, f, s in g: T.foglia(*f, ang + s * apri, m, toni, piega=-piega, lato=-s, vene=vene)

def tralcio(T, p, r, toni, germogli, foglie, spessore, sottile):
    """Un ramo con i suoi germogli e le sue foglie: prima tutti i contorni e poi i colori, così le giunture nascono dal fusto."""
    T.fusto_sotto(p, r); rametti = []
    for t, a, m in foglie:
        q, _ = su(p, t); v = np.array([math.cos(math.radians(a)), -math.sin(math.radians(a))])
        g = bezier(q, q + v * 45 + [0, 12], q + v * 80 + [0, 6], q + v * 118); w = np.linspace(sottile, sottile * .65, 26)
        rametti.append((g, w, a, m)); T.fusto_sotto(g, w)
    posti = [(*su(p, t)[0], a, m) for t, a, m in germogli]
    for k in posti: germoglio(T, *k, spessore=spessore, fase=0)
    T.fusto_sopra(p, r, toni)
    for g, w, a, m in rametti: T.fusto_sopra(g, w, ('#5BBF45', '#4FA63C'), luce=False)
    for g, w, a, m in rametti: T.foglia(g[-1][0], g[-1][1], a, m, CORPO)
    for k in posti: germoglio(T, *k, spessore=spessore, fase=1)


# ---------- gli sfondi ----------
def ramo():
    """Il ramo: un tralcio solo che sale a S; un germoglio a ogni ansa."""
    T = Tela(k=.70, dx=46)
    p = salita(T, (1290, 1180, 1110, 1190), 430)
    for t, a, m in lungo(p, T, 620, 420, (8, 62, 12, 50), (300, 280, 290, 260)):
        q, d = su(p, t); T.foglia(q[0], q[1], a, m, ('#3E9A2E', '#1F5E1C'), vene=2, puntini=False)
    tralcio(T, p, np.linspace(46, 24, len(p)), ('#8FD86E', '#3E9A2E'), lungo(p, T, 585, 250, (128, 150, 118, 140), (345, 380, 320, 360)), lungo(p, T, 585, 520, (32, 40, 26), (245, 235, 250)), .075, 17)
    return T

def intreccio():
    """Due tralci che si avvolgono; foglie piccole e fitte, ritmo regolare."""
    T = Tela(k=.68, dx=30); cx = lambda y: 1190 + 60 * math.sin(y / 620)
    A, passo = 105, 400
    n = int(T.h // passo) + 2; y = np.arange(n * passo + 200, -201, -10.); fase = y / passo * math.pi
    a = np.c_[[cx(k) for k in y] + A * np.sin(fase), y]; b = np.c_[[cx(k) for k in y] - A * np.sin(fase), y]
    pezzi = []
    R = random.Random(4)
    for k in range(-1, n):
        y0 = k * passo; i = (y <= y0 + passo / 2 + 10) & (y >= y0 - passo / 2 - 10)
        pezzi.append((i, (a, b) if k % 2 else (b, a)))
    fo = []
    for k in range(-1, n):
        yc = k * passo + passo / 2
        for s in (-1, 1): fo.append((cx(yc) + s * A, yc, s))
    for x, yy, s in fo:   # foglie dietro
        T.foglia(x - s * 10, yy + 30, 90 - s * 86, 210 if s < 0 else 170, ('#3E9A2E', '#1C5519'), puntini=False)
    r = np.full(len(y), 24.) + np.linspace(6, -4, len(y))
    toni = (('#A3EC82', '#7ACB5C'), ('#5BBF45', '#3E9A2E'))
    for i, (sotto, sopra) in pezzi:
        for q in (sotto, sopra): T.fusto(q[i], r[i], toni[0] if q is a else toni[1])
    for j, (x, yy, s) in enumerate(fo):
        if s < 0: germoglio(T, x, yy, 138 + R.uniform(-10, 10), 255 + (j % 4) * 20, spessore=.08)
        else: T.foglia(x, yy, 40 + R.uniform(-10, 10), 210, CORPO)
    return T

def piste():
    """Un ramo che è anche un circuito: sale per tratti dritti e angoli a 45 gradi, le foglie in cima alle piste."""
    T = Tela(k=.80, dx=14)
    def via(*pt, r=15, toni=('#8FD86E', '#3E9A2E')):
        # angoli arrotondati
        p = [np.array(k, float) for k in pt]; q = [p[0]]
        for i in range(1, len(p) - 1):
            u, v = p[i - 1] - p[i], p[i + 1] - p[i]; L = min(46, np.linalg.norm(u) / 2, np.linalg.norm(v) / 2); u /= np.linalg.norm(u); v /= np.linalg.norm(v)
            for t in np.linspace(0, 1, 8): q.append((1 - t) ** 2 * (p[i] + u * L) + 2 * t * (1 - t) * p[i] + t * t * (p[i] + v * L))
        return np.array(q + [p[-1]]), r, toni
    tronco = [via((1130, 4200), (1130, 3480), (1230, 3380), (1230, 2760), (1130, 2660), (1130, 1980), (1250, 1860), (1250, 1180), (1140, 1070), (1140, 520), (1240, 420), (1240, -60), r=27),
              via((1212, 4200), (1212, 3515), (1310, 3415), (1310, 2700), (1212, 2600), (1212, 2015), (1332, 1895), (1332, 1145), (1222, 1035), (1222, 555), (1322, 455), (1322, -60), r=17, toni=('#5BBF45', '#2E7D23')),
              via((1290, 4200), (1290, 3550), (1385, 3455), (1385, 2660), (1290, 2565), (1290, 2050), (1405, 1935), (1405, 1110), (1300, 1000), (1300, 590), (1395, 495), (1395, -60), r=11, toni=('#3E9A2E', '#1F5E1C'))]
    rami = [((1130, 3900), (990, 3760), (990, 3690), 400, 119), ((1230, 3010), (1090, 2870), (1050, 2870), 330, 170), ((1130, 2440), (980, 2290), (980, 2210), 430, 118), ((1250, 1760), (1130, 1640), (1090, 1640), 250, 176),
            ((1250, 1500), (1060, 1310), (1060, 1250), 420, 122), ((1140, 930), (1000, 790), (1000, 730), 390, 120), ((1240, 300), (1120, 180), (1120, 120), 300, 125)]
    v = [via(*k[:3], r=15) for k in rami]
    for q, r, t in tronco[::-1]: T.fusto(q, np.full(len(q), float(r)), t)
    for q, r, t in v: T.fusto_sotto(q, np.full(len(q), float(r)))
    q, r, t = tronco[0]; T.fusto_sopra(q, np.full(len(q), float(r)), t)
    for q, r, t in v: T.fusto_sopra(q, np.full(len(q), float(r)), ('#8FD86E', '#5BBF45'), luce=False)
    for a, b, c, m, g in rami:
        T.foglia(c[0], c[1], g, m, VIVO)
        T.tondo(*a, 25, T.contorno); T.tondo(*a, 15, BIANCO)
    for x, yy, s in ((1212, 2300, 11), (1332, 1500, 11), (1222, 800, 11), (1290, 2480, 8), (1405, 1700, 8), (1395, 250, 8), (1322, 120, 10), (1310, 2860, 10)):
        T.tondo(x, yy, s * 2, T.contorno); T.tondo(x, yy, s, T.calma('#C9EDB2', x))
    return T

def colosso():
    """Un germoglio solo, enorme: la foglia del marchio alta un terzo dello schermo."""
    T = Tela(quieto=('#143F1C', .70, 1.0, .80), tratto=.8)
    p = curva([(1390, 3500), (1330, 2800), (1300, 2200), (1310, 1590)], 120)
    T.foglia(1330, 2420, 40, 420, ('#3E9A2E', '#1C5519'), vene=2, puntini=False)
    s = curva([(1310, 1610), (1300, 1470), (1262, 1350), (1212, 1265)], 60); d = curva([(1310, 1610), (1330, 1440), (1390, 1300), (1450, 1220)], 60)
    R, g = np.linspace(74, 54, len(p)), np.linspace(54, 34, len(s))
    for q, r in ((p, R), (s, g), (d, g)): T.fusto_sotto(q, r, grosso=64)
    germoglio(T, 1290, 2420, 128, 330, spessore=.10, fase=0)
    T.fusto_sopra(d, g, ('#6FCB55', '#4FA63C'), luce=False, da=.45); T.fusto_sopra(s, g, ('#8FD86E', '#4FA63C'), luce=False, da=.45); T.fusto_sopra(p, R, ('#4FA63C', '#2E7D23'), luce=False)
    T.foglia(1450, 1230, 62, 860, CORPO, vene=3)
    T.foglia(1217, 1275, 98, 850, VIVO, piega=-.02, vene=3, lato=-1)
    germoglio(T, 1290, 2420, 128, 330, spessore=.10, fase=1)
    return T

def tratto(filo='#8FD86E', sotto='#0E2A17', dentro=('#1B4A26', '#0F2F19'), nodo=BIANCO, xs=(1300, 1180, 1250, 1130, 1220), quieto=('#0F3A1C', .62, 1.0, .75)):
    """Solo linee: il ramo disegnato con un filo di luce, quasi niente. [xs]: come ondeggia."""
    T = Tela(contorno=sotto, tratto=.30, vena=filo, puntini=nodo, quieto=quieto, k=.80, dx=30)
    p = salita(T, xs, 690)
    linea = lambda q, w, c=filo: T.via('M' + ' L'.join('%.1f,%.1f' % tuple(k) for k in q), 'none', c, w)
    def foglia(x, y, a, m, w=7):
        k = len(T.s); T.foglia(x, y, a, m, dentro); T.s[k] = T.s[k].replace(f'stroke="{T.contorno}"', f'stroke="{filo}"')
        T.s[k + 1] = ''
        T.s[k] = re.sub(r'stroke-width="[\d.]+"', f'stroke-width="{w}"', T.s[k]); T.s[k + 2] = re.sub(r'stroke-width="[\d.]+"', f'stroke-width="{w * .75:.1f}"', T.s[k + 2])
    linea(p, 10)
    for t, a, m in sorted(lungo(p, T, 640, 330, (138, 152, 128, 146), (390, 350, 410, 340)) + lungo(p, T, 640, 640, (35, 25, 42), (260, 240, 250))):
        q, d = su(p, t); c = np.array([math.cos(math.radians(a)), -math.sin(math.radians(a))]); f = q + c * m * .34 + [0, -m * .06]
        linea(bezier(q, q + [0, -m * .16], f - c * m * .12, f), 8); foglia(f[0], f[1], a, m)
        T.tondo(q[0], q[1], 15, sotto); T.tondo(q[0], q[1], 9, nodo)
    return T

def carta():
    """Lo stesso filo, in verde scuro su carta chiara."""
    return tratto('#2E7D23', '#EAF6E0', ('#D9F0CB', '#BFE3AB'), '#1C5519', (1150, 1240, 1140, 1280), ('#DDF3CE', .7, 1.0, .4))

def giorno():
    """Il ramo in pieno sole, su verde chiarissimo."""
    T = Tela(contorno='#1C5519', tratto=.62, quieto=('#DDF3CE', .72, 1.0, .72), puntini='#FFFFFF', vena='#2E7D23', k=.70, dx=40)
    p = salita(T, (1130, 1270, 1220, 1110, 1190), 500)
    for t, a, m in lungo(p, T, 640, 380, (20, 150, 30), (300, 270, 290)):
        q, d = su(p, t); T.foglia(q[0], q[1], a, m, ('#C9EDB2', '#A9DB90'), vene=2, puntini=False)
    tralcio(T, p, np.linspace(38, 22, len(p)), ('#8FD86E', '#5BBF45'), lungo(p, T, 610, 200, (138, 126, 146), (340, 370, 330)), lungo(p, T, 610, 500, (38, 28, 42), (230, 220, 240)), .072, 14)
    return T


RAMI = dict(ramo=ramo, intreccio=intreccio, piste=piste, colosso=colosso, tratto=tratto, carta=carta, giorno=giorno)
if __name__ == '__main__':
    for nome in sys.argv[2:] or RAMI:
        f = os.path.join(sys.argv[1], nome + '.png')
        cairosvg.svg2png(bytestring=RAMI[nome]().svg().encode(), write_to=f, output_width=W, output_height=H); print(nome)
