"""Le piante. Ogni funzione costruisce una scena intera e dice com'è il suo fondo."""
import math
import random

import numpy as np
from mathutils import Vector

from base import *

GRADI = math.pi / 180


def pieghe(cavo=0.25, arco=0.3, onda=0.03, f=5, punta=0.0):
    """Lamina piegata lungo la nervatura, arcuata e un po' ondulata, ogni volta diversa."""
    def p(x, y, r):
        c, a = cavo * r.uniform(0.6, 1.4), arco * r.uniform(0.5, 1.5)
        return c * np.abs(x) ** 1.4 - a * y * np.abs(y) * 0.6 - punta * np.clip(y - 0.6, 0, None) ** 2 + onde(x, y, r, onda, f) * (0.3 + np.abs(x) * 2)
    return p


def edera(qualita):
    """Notte: tante foglie piccole, una cascata fitta che sale, luce di luna da sinistra in alto."""
    R = random.Random(11)
    mezza = [(0, 0, 1), (.09, -.09), (.24, -.15), (.43, -.09, 1), (.38, .06), (.40, .13), (.52, .24), (.69, .38, 1), (.50, .43), (.30, .50), (.21, .64), (.12, .84), (0, 1.02, 1)]
    assi = [[(0, 0), (0, .5), (0, .98)], [(0, 0), (.36, .19), (.64, .365)], [(0, 0), (-.36, .19), (-.64, .365)],
            [(0, 0), (.22, -.06), (.40, -.085)], [(0, 0), (-.22, -.06), (-.40, -.085)]]
    vene = [(morbida(a), .020, .006) for a in assi]
    vene += rami(morbida(assi[0]), 6, 46, .26, .007) + rami(morbida(assi[1]), 5, 45, .16, .006) + rami(morbida(assi[2]), 5, 45, .16, .006)
    s = Specie('edera', specchio(mezza), vene)
    neb = ('#0d2a1c', 0.3, 3.2, 0.8)
    m = mat_foglia(s, '#0f3520', '#2f6236', '#b9cf8e', bordo='#5d8a45', luce='#6fae4a', retro='#5f8a55', lucido=.34, passa=.28, coat=.25, nebbia=neb, vena_q=.85)
    giovane = mat_foglia(s, '#3a6f30', '#6f9f48', '#dbe6ae', luce='#b6e060', retro='#86aa66', lucido=.36, passa=.4, coat=.2, nebbia=neb)
    for i in range(8): s.maglia(pieghe(.35, .35, .035), i).materials.append(m)
    gio = [s.maglia(pieghe(.5, .2, .03), 20 + i) for i in range(4)]
    for g in gio: g.materials.append(giovane)
    vecchie = s.maglie[:8]
    legno = mat_fusto('legno', '#2a2117', '#6b5a40', nebbia=neb)
    verde = mat_fusto('verde', '#3c5a28', '#7b8d4a', nebbia=neb)
    vie = []
    forme = [([(1.2, .3, -6), (1.35, .3, -4.4), (1.95, .3, -2.6), (1.75, .2, -.6), (1.15, .15, 1.2), (1.35, .2, 3), (1.9, .3, 4.6), (1.8, .4, 6)], .10, 56, (.50, .98)),
             ([(2.3, 1.6, -6), (2.2, 1.5, -4), (1.6, 1.4, -1.6), (2.2, 1.5, .6), (2.1, 1.5, 2.6), (1.5, 1.6, 4.6), (1.6, 1.6, 6)], .05, 34, (.34, .6)),
             ([(1.2, .1, 1.3), (.85, -.2, 2.0), (.78, -.3, 2.9), (.55, -.3, 3.6), (.18, -.3, 3.95)], .03, 17, (.20, .56))]
    for i, (pt, r, n, mis) in enumerate(forme):
        p = spline(pt, 40)
        p[:, 0] += .03 * np.sin(p[:, 2] * 5 + i); p[:, 1] += .03 * np.cos(p[:, 2] * 4.3)
        vie.append((p, n, mis, i)); tubo(p, r, r * (.3 if i == 2 else .6), legno if i < 2 else verde)
    tubo(attorno(vie[0][0], .10, 7, 1.0), .035, .02, legno)
    for p, n, mis, i in vie:
        for k in range(n):
            t = (k + .5 + .35 * R.uniform(-1, 1)) / n
            q, d = lungo(p, t)
            lato = 1 if k % 2 else -1
            w = R.gauss(0, .45)
            via = Vector((lato * math.cos(w) * .95, -.45 - .35 * R.random(), .3 + math.sin(w) * .5)).normalized()
            L = R.uniform(.25, .7) if i < 2 else R.uniform(.10, .24)
            base = np.array(q) + np.array(via) * L
            punta = Vector((lato * R.uniform(.2, .9), -.35, R.uniform(-1, -.2)))
            nor = Vector((R.gauss(-.3, .5), -1, R.gauss(.5, .45)))
            sc = R.uniform(*mis)
            if i == 2: sc = mis[1] - (mis[1] - mis[0]) * t + R.uniform(-.05, .05)
            g = R.choice(gio) if (i == 2 and t > .45) or R.random() < .09 else R.choice(vecchie)
            tubo(spline([q, (np.array(q) + base) / 2 + [0, -.05, -.06], base], 5), .015, .011, verde, 3)
            oggetto(g, None, verso(base, punta, nor, sc))
    mondo('#5f8f98', '#06120c', .13)
    lampada('AREA', (-7, -7, 8), (1.3, 0, 1.5), 2600, '#dff0ea', 1.6)
    lampada('AREA', (5, 5, 7), (1.4, 0, 1), 1700, '#b4e89a', 2)
    lampada('AREA', (-3, -10, -6), (1.5, 0, -2), 60, '#7fb79a', 5)
    camera((-.4, -22, -1.2), (0, 0, 0), apertura=.12)
    return dict(esposizione=.35)


def vite(qualita):
    """Tramonto: poche foglie grandi attraversate dal sole, un grappolo, un tralcio nodoso."""
    R = random.Random(5)
    mezza = [(0, 0, 1), (.05, -.10), (.17, -.24), (.36, -.25), (.52, -.10, 1), (.46, .04), (.50, .12), (.66, .22), (.80, .43, 1), (.62, .46), (.42, .50),
             (.36, .56), (.33, .70), (.22, .88), (0, 1.12, 1)]
    c = seghetta(specchio(mezza), 46, .055)
    assi = [[(0, 0), (.01, .5), (0, 1.08)], [(0, 0), (.42, .20), (.76, .42)], [(0, 0), (-.42, .20), (-.76, .42)],
            [(0, 0), (.26, -.10), (.49, -.10)], [(0, 0), (-.26, -.10), (-.49, -.10)]]
    A = [morbida(a) for a in assi]
    vene = [(a, .026, .006) for a in A]
    for a, q, l in zip(A, (7, 6, 6, 4, 4), (.42, .28, .28, .20, .20)):
        r = rami(a, q, 44, l, .010, da=.16); vene += r
        for v in r: vene += rami(np.array(v[0]), 4, 50, l * .26, .004, da=.3)
    s = Specie('vite', c, vene, n=1800)
    neb = ('#3a5a1e', .8, 4.5, .5)
    par = dict(luce='#a4c41e', retro='#8fae55', lucido=.42, passa=.26, coat=.22, rilievo=1.0, vena_q=.75, rete=34, vena_luce=0)
    m = mat_foglia(s, '#23480f', '#527a1e', '#dfe39a', bordo='#a98a2e', bordo_q=.45, nebbia=neb, **par)
    oro = mat_foglia(s, '#7a3f12', '#b0701e', '#efe2a0', bordo='#b4601f', bordo_q=.8, nebbia=neb, **{**par, 'luce': '#d07a14'})
    for i in range(6): s.maglia(pieghe(.55, .55, .085, 4.5), i, 150).materials.append(m)
    gial = [s.maglia(pieghe(.6, .7, .09, 4.5), 30 + i, 150) for i in range(2)]
    for g in gial: g.materials.append(oro)
    verdi = s.maglie[:6]
    legno = mat_fusto('legno', '#3a2616', '#8a6a44', .75, 5, .9, .10)
    ver = mat_fusto('verde', '#6f8f34', '#a8b85a', .45, 4, .15)
    rosso = mat_fusto('rosso', '#8a4a2c', '#b8804a', .45, 4, .15)
    p = spline([(1.95, .4, -6), (1.8, .3, -4), (1.45, .2, -2.2), (1.62, .25, -.4), (1.35, .2, 1.3), (1.6, .2, 3), (1.35, .3, 4.4), (1.5, .3, 6)], 40)
    nodi = [0.12 + i * .083 for i in range(11)]
    t = np.linspace(0, 1, len(p))
    rag = .115 - .06 * t + sum(.035 * np.exp(-((t - n) / .006) ** 2) for n in nodi)
    tubo(p, 0, raggi=rag, mat=legno, tondo=10)
    #       t    lato  gambo  punta(x,z)     normale          scala gialla
    dati = [(.10, 1, .7, (.5, -.8), (-.1, -1, .3), 1.25, 0), (.18, -1, .75, (-.5, -.8), (.9, -1, .5), 1.30, 0), (.27, 1, .6, (.7, -.5), (-.3, -1, .3), 1.05, 0),
            (.35, -1, .85, (-.65, -.6), (-.5, -1, .7), 1.5, 0), (.44, 1, .55, (.6, -.7), (-.4, -1, .2), 1.15, 1), (.52, -1, .5, (-.7, -.5), (.4, -1, .3), .95, 0),
            (.60, 1, .65, (.6, -.6), (-.2, -1, .5), 1.20, 0), (.76, -1, .75, (-.75, -.35), (.8, -1, .7), 1.35, 1), (.80, 1, .5, (.6, -.6), (-.3, -1, .3), 1.05, 0),
            (.90, -1, .55, (-.4, -.9), (.3, -1, .1), 1.05, 0), (.95, 1, .6, (.7, -.4), (-.1, -1, .4), 1.2, 0)]
    for i, (tt, la, L, pu, no, sc, g) in enumerate(dati):
        q, d = lungo(p, tt)
        b = np.array(q) + np.array([la * L * .8, -.35 - .25 * (i % 3), L * .45])
        tubo(spline([q, np.array(q) + [la * L * .35, -.12, L * .32], b], 14), .034, .024, rosso, 5)
        oggetto(gial[i % 2] if g else verdi[i % 6], None, verso(b, (pu[0], -.25, pu[1]), no, sc))
        if i in (1, 5, 8): viticcio(q, (-.9 if la > 0 else .8, -.4, .5), 1.5, 3.5, .16, ver, .020, i, .5)
    # il grappolo
    k = Nodi('acino')
    ru = k.n('TexNoise', Vector=k.n('TexCoord').outputs['Object'], Scale=9.0, Detail=5.0).outputs[0]
    base_ = k.mix(k.n('ObjectInfo').outputs['Random'], lin('#2a1236'), lin('#5b1f4a'))
    pr = k.n('BsdfPrincipled', Base_Color=k.mix(k.mat('MULTIPLY', k.scala(ru, .35, .7), .45), base_, lin('#8d93b8')), Roughness=k.scala(ru, .3, .7, .18, .5))
    pr.inputs['Subsurface Weight'].default_value = .5; pr.inputs['Subsurface Radius'].default_value = (.12, .03, .05)
    acino = k.fine(pr.outputs[0])
    pa = palla(.135, .135, .15); pa.materials.append(acino)
    q, _ = lungo(p, .67)
    cima = np.array(q) + [-.62, -.55, -.05]
    tubo(spline([q, np.array(q) + [-.4, -.35, .12], cima, cima + [0, 0, -1.6]], 14), .03, .014, ver, 5)
    messi = []
    for i in range(1500):
        h = R.random() ** .85
        rr = .47 * math.sin(math.pi * min(1, .20 + h * .78)) ** .8 * R.random() ** .35
        w = R.uniform(0, 6.283)
        c_ = cima + np.array([rr * math.cos(w), rr * .85 * math.sin(w), -.12 - h * 1.65])
        if all(np.linalg.norm(c_ - o) > .225 for o in messi):
            messi.append(c_); oggetto(pa, None, Matrix.Translation(Vector(c_)) @ Matrix.Scale(R.uniform(.85, 1.08), 4))
    mondo('#a9b56a', '#0e1808', .14)
    lampada('AREA', (-4.5, 9, 5), (1.2, 0, .5), 2100, '#ffcf70', 1.6)
    lampada('AREA', (4, 7, -2), (1.5, 0, -2), 600, '#e8e07a', 2)
    lampada('AREA', (-6, -9, 6), (1.3, 0, 1), 1500, '#ffe6bc', 1.5)
    camera((-.6, -20, -.6), (0, 0, 0), apertura=.06)
    return dict(sposta=.46, esposizione=-.15)


def glicine(qualita):
    """Mattino chiaro: tronchi ritorti e grappoli lilla che scendono."""
    R = random.Random(8)
    neb = ('#dfe9da', .9, 4.5, .6)
    pet = specchio([(0, 0, 1), (.16, .08), (.36, .30), (.44, .58), (.32, .86), (.12, .97), (0, .93, 1)])
    st = Specie('stendardo', pet, [(np.array([(0, 0), (0, .8)]), .03, .01)], n=500)
    ala = Specie('ala', specchio([(0, 0, 1), (.10, .12), (.20, .45), (.17, .80), (0, 1, 1)]), [], n=400)
    def ms(n, a, b, l): return mat_petalo(n, a, b, l, .6, .55, nebbia=neb)
    # la forma sta nelle mappe: serve la trasparenza della foglia
    def petalo(sp, a, b, v, l): return mat_foglia(sp, a, b, v, luce=l, retro=b, lucido=.6, passa=.5, rilievo=.2, nebbia=neb, macchia=.35, vena_q=.5)
    mst = petalo(st, '#9a78cc', '#c9b2ea', '#f0ecb0', '#cdb2ff')
    mal = petalo(ala, '#6f4fb0', '#9a7bd0', '#8a68c4', '#a98af0')
    boc = petalo(ala, '#6a4f9e', '#8a74b4', '#8a68c4', '#9a84d0')
    msi = [st.maglia(lambda x, y, r: (x, y * np.cos(y * .45), .22 * y * y + .7 * x * x + onde(x, y, r, .03)), i, 26) for i in range(3)]
    mai = [ala.maglia(lambda x, y, r: -1.6 * x * x + .25 * y * y, i, 18) for i in range(2)]
    for x in msi: x.materials.append(mst)
    for x in mai: x.materials.append(mal)
    bo = ala.maglia(lambda x, y, r: -2.2 * x * x + .5 * y * y, 9, 16); bo.materials.append(boc)
    # foglie: una costa con foglioline a coppie
    s = Specie('fogliolina', specchio([(0, 0, 1), (.14, .06), (.24, .32), (.20, .66), (.08, .90), (0, 1.08, 1)]),
               [(np.array([(0, 0), (0, 1.02)]), .018, .005)] + rami(np.array([(0, 0), (0, 1.02)]), 8, 48, .26, .006), n=900)
    m = mat_foglia(s, '#4a7a34', '#86a856', '#e6efc6', luce='#cfe88a', retro='#b4cc96', lucido=.45, passa=.3, coat=.2, rilievo=.8, nebbia=neb)
    fo = [s.maglia(pieghe(.4, .35, .03), i, 50) for i in range(5)]
    for f in fo: f.materials.append(m)
    legno = mat_fusto('legno', '#6a5c4c', '#b0a08a', .8, 4, 1.0, .10, neb)
    ver = mat_fusto('verde', '#8fa866', '#b6c48a', .5, 4, .1, nebbia=neb)
    asse = spline([(2.1, .7, -6), (1.95, .6, -3.6), (2.1, .6, -1), (1.8, .5, 1.4), (2.0, .4, 3.2), (1.5, .3, 4.4), (.6, .2, 5.1), (-.6, .2, 5.6)], 40)
    for f, r in ((0, .15), (2.2, .11), (4.2, .075)):
        q = attorno(asse, .15, 4.5, f, stretto=lambda t: 1 - .55 * t)
        tubo(q, 0, raggi=np.linspace(r, r * .5, len(q)) * (1 + .12 * np.sin(np.linspace(0, 60, len(q)) + f)), mat=legno, tondo=8)
    def racemo(cima, lung, semi, largo=1.0, quanti=120):
        r = random.Random(semi)
        dr = r.uniform(-.12, .12)
        pa = spline([cima, cima + np.array([dr, -.05, -lung * .4]), cima + np.array([dr * .4, -.08, -lung])], 30)
        tubo(pa, .022, .008, ver, 4)
        for i in range(quanti):
            t = .04 + .96 * (i / quanti) ** .92
            q, _ = lungo(pa, t)
            w = i * 2.39996 + r.uniform(-.2, .2)
            ap = (1 - t) ** .75
            L = largo * (.10 + .30 * ap)
            v = Vector((math.cos(w), math.sin(w), -.15 + .35 * (1 - ap)))
            b = np.array(q) + np.array(v) * L
            tubo(np.array([q, (np.array(q) + b) / 2 + [0, 0, .03], b]), .006, .006, ver, 1)
            fuori = Vector((v.x, v.y - .25, .15))
            sc = largo * (.15 + .25 * ap) * r.uniform(.85, 1.1)
            if ap > .22:
                su = Vector((v.x * .12, v.y * .12, 1))
                oggetto(r.choice(msi), None, verso(b, su, fuori, sc))
                for la in (-1, 1):
                    fianco = Vector((-v.y, v.x, 0)) * la
                    oggetto(r.choice(mai), None, verso(b, fuori + Vector((0, 0, -.55)), fianco + Vector((0, 0, .5)), sc * .62))
            else:
                oggetto(bo, None, verso(b, fuori + Vector((0, 0, -.6)), Vector((-v.y, v.x, .3)), sc * 1.3))
    for c, l, sm, la, n in [((1.18, -.35, 4.55), 4.3, 1, 1.12, 120), ((.38, .5, 4.9), 2.7, 2, .85, 84), ((1.95, -.1, 3.4), 3.6, 3, .95, 96), ((1.55, 1.7, 1.2), 3.2, 4, .85, 76), ((2.2, .2, -.6), 2.9, 6, .85, 74)]:
        racemo(np.array(c), l, sm, la, n)
    def foglia(da, via, lung, coppie, semi):
        r = random.Random(semi)
        v = Vector(via).normalized()
        pa = spline([da, np.array(da) + np.array(v) * lung * .5 + [0, 0, .10 * lung], np.array(da) + np.array(v) * lung + [0, 0, -.12 * lung]], 14)
        tubo(pa, .016, .008, ver, 3)
        for i in range(coppie):
            t = .25 + .7 * i / (coppie - 1)
            q, d = lungo(pa, t); d = Vector(d)
            sc = lung * .30 * math.sin(math.pi * (.3 + .55 * t))
            x = d.cross(Vector((0, -1, .3))).normalized()
            for la in (-1, 1): oggetto(r.choice(fo), None, verso(q, x * la + d * .5 + Vector((0, -.1, -.35)), (r.gauss(0, .2), -1, .6), sc))
        q, d = lungo(pa, 1); oggetto(r.choice(fo), None, verso(q, Vector(d) + Vector((0, 0, -.3)), (0, -1, .5), lung * .3))
    for i, (d, v, l) in enumerate([((1.5, .1, 4.3), (-.9, -.5, .15), 1.5), ((1.95, .2, 2.7), (-.8, -.6, .35), 1.35), ((1.9, .2, 3.6), (.5, -.6, -.2), 1.2), ((2.0, .3, -.4), (-.8, -.7, .3), 1.45),
                                   ((2.05, .3, -2.6), (-.9, -.5, .5), 1.5), ((.7, .1, 4.95), (-.6, -.6, -.35), 1.3), ((2.1, .3, -4.0), (-.6, -.6, -.1), 1.3), ((2.0, .3, -1.6), (.4, -.7, .2), 1.0)]):
        foglia(d, v, l, 6, i)
    mondo('#ffffff', '#a4bc90', .42)
    lampada('AREA', (-6, -6, 8), (1.3, 0, 1), 2300, '#fff2da', 1.8)
    lampada('AREA', (3, 7, 5), (1.3, 0, 1), 1500, '#fff6d8', 2.5)
    camera((-.3, -22, .5), (0, 0, 0), apertura=.10)
    return dict(esposizione=.25, look='AgX - Base Contrast')


def passiflora(qualita):
    """Un fiore solo, enorme, nel verde petrolio."""
    R = random.Random(4)
    neb = ('#0b3a38', .5, 4, .8)
    s = Specie('petalo', specchio([(0, 0, 1), (.11, .05), (.20, .35), (.19, .70), (.09, .95), (0, 1, 1)]),
               [(np.array([(x, 0), (x * 1.6, .9)]), .006, .003) for x in (-.09, -.045, 0, .045, .09)], n=700)
    pe = mat_foglia(s, '#e6dcf4', '#fbf8ff', '#cdb8e6', luce='#fdf6ff', retro='#dfeacb', lucido=.5, passa=.35, rilievo=.35, macchia=.7, vena_q=.45, rete=40)
    se = mat_foglia(s, '#cfe0b8', '#eef4e0', '#a8c088', luce='#e8f6c8', retro='#7fa65a', lucido=.5, passa=.3, rilievo=.35, macchia=.7, vena_q=.4, rete=40)
    conca = lambda x, y, r: 1.5 * x * x - .22 * y * y + .10 * y + onde(x, y, r, .012, 6)
    mp = [s.maglia(conca, i, 60) for i in range(5)]
    mseq = [s.maglia(conca, 10 + i, 60) for i in range(5)]
    for x in mp: x.materials.append(pe)
    for x in mseq: x.materials.append(se)
    def corona():
        k = Nodi('corona')
        o = k.n('TexCoord').outputs['Object']
        se_ = k.n('SeparateXYZ', Vector=o)
        d = k.mat('SQRT', k.mat('ADD', k.mat('MULTIPLY', se_.outputs[0], se_.outputs[0]), k.mat('MULTIPLY', se_.outputs[1], se_.outputs[1])))
        c = k.mix(k.scala(d, .24, .30), lin('#2a0a34'), lin('#5a1a6a'))
        c = k.mix(k.scala(d, .36, .40), c, lin('#f4ecff'))
        c = k.mix(k.scala(d, .50, .55), c, lin('#3a3fc4'))
        c = k.mix(k.scala(d, .76, .86), c, lin('#7f9cff'))
        p = k.n('BsdfPrincipled', Base_Color=c, Roughness=.4)
        p.inputs['Subsurface Weight'].default_value = .2; p.inputs['Subsurface Radius'].default_value = (.03, .03, .05)
        return k.fine(p.outputs[0])
    cor = corona()
    ver = mat_fusto('verde', '#2f5a34', '#5f8a4a', .4, 4, .12)
    giallo = mat_fusto('giallo', '#b8c04a', '#e4e07a', .5, 8, .3)
    viola = mat_fusto('viola', '#3a1030', '#6a2050', .4, 8, .2)
    pol = mat_fusto('polline', '#d8b83a', '#f4e08a', .9, 20, .8)
    def fiore(m):
        for i in range(5):
            for g, w0, z, sc in ((mseq, 0, -.05, 1.02), (mp, 36, 0, .98)):
                w = (72 * i + w0) * GRADI
                d = Vector((math.cos(w), math.sin(w), 0))
                oggetto(g[i], None, m @ verso(d * .12 + Vector((0, 0, z)), d, (0, 0, 1), sc))
        r = random.Random(1)
        for n, a, b, z, alz, sp in ((86, .20, .90, .05, .10, .011), (74, .20, .60, .08, .22, .009), (60, .17, .34, .10, .20, .010)):
            pp = []
            for i in range(n):
                w = 2 * math.pi * (i + r.uniform(-.25, .25)) / n
                l = b * r.uniform(.93, 1.05); pie = r.uniform(-.06, .06)
                q = []
                for t in np.linspace(0, 1, 14):
                    rr = a + (l - a) * t
                    ww = w + pie * t * t + .05 * math.sin(t * 9 + i) * t
                    q.append((rr * math.cos(ww), rr * math.sin(ww), z + alz * math.sin(t * 2.4) * (1 - .3 * t) + .02 * math.sin(i * 7 + t * 8) * t))
                pp.append(np.array(q))
            fili(pp, (sp, sp * .45), cor, 2, m)
        def T(p, a, b, mt): o = tubo(np.array(p, float), a, b, mt, 6); o.matrix_world = m
        T([(0, 0, 0), (0, 0, .2), (0, 0, .42)], .07, .055, giallo)
        superficie(lambda u, v: ((.19 * (1 - v) + .02) * np.cos(6.2832 * u), (.19 * (1 - v) + .02) * np.sin(6.2832 * u), .06 + .05 * v), 40, 6, viola, m)
        o = oggetto(palla(.10, .10, .13), giallo, m @ Matrix.Translation((0, 0, .52)))
        an = palla(.055, .15, .035); an.materials.append(pol)
        for i in range(5):
            w = (72 * i + 18) * GRADI
            d = Vector((math.cos(w), math.sin(w), 0))
            T(spline([(0, 0, .42), d * .16 + Vector((0, 0, .45)), d * .30 + Vector((0, 0, .38))], 8), .028, .018, giallo)
            oggetto(an, None, m @ verso(d * .32 + Vector((0, 0, .36)), Vector((-d.y, d.x, 0)), d * .5 + Vector((0, 0, 1)), 1))
        for i in range(3):
            w = (120 * i + 50) * GRADI
            d = Vector((math.cos(w), math.sin(w), 0))
            T(spline([(0, 0, .62), d * .14 + Vector((0, 0, .72)), d * .36 + Vector((0, 0, .66))], 8), .022, .032, viola)
            oggetto(palla(.055, .055, .045), viola, m @ Matrix.Translation(d * .37 + Vector((0, 0, .65))))
    asse = Vector((-.42, -1, .22)).normalized()
    centro = Vector((1.24, -.75, 2.62))
    fiore(verso(centro, (.2, .1, 1), asse, 1.12))
    mezza = [(0, 0, 1), (.10, -.06), (.24, -.04), (.40, .12), (.66, .34), (.80, .60, 1), (.56, .56), (.30, .46), (.24, .56), (.24, .80), (.12, 1.10), (0, 1.26, 1)]
    assi = [[(0, 0), (0, .6), (0, 1.2)], [(0, 0), (.36, .24), (.76, .57)], [(0, 0), (-.36, .24), (-.76, .57)]]
    A = [morbida(a) for a in assi]
    f = Specie('foglia', specchio(mezza), [(a, .022, .006) for a in A] + sum([rami(a, 9, 52, l, .007) for a, l in zip(A, (.26, .20, .20))], []), n=1500)
    m = mat_foglia(f, '#0c3f34', '#1f6a4c', '#8fc49a', bordo='#3f8a66', luce='#4fb87a', retro='#4a8068', lucido=.30, passa=.28, coat=.35, nebbia=neb)
    fo = [f.maglia(pieghe(.35, .5, .04), i, 120) for i in range(6)]
    for x in fo: x.materials.append(m)
    p = spline([(2.3, .6, -6), (2.0, .5, -4.2), (1.45, .3, -2.4), (1.75, .3, -.6), (1.95, .4, 1), (1.7, .4, 2.6), (1.9, .4, 4.2), (1.7, .4, 6)], 40)
    tubo(p, .055, .035, ver, 8)
    q, _ = lungo(p, .66)
    tubo(spline([q, np.array(centro) + [.45, .45, -.75], np.array(centro - asse * .5) + [0, 0, -.18], np.array(centro - asse * .03)], 20), .035, .05, ver, 8)
    for i, (t, la, L, pu, no, sc) in enumerate([(.13, 1, .5, (.3, -1), (-.2, -1, .4), 1.05), (.22, -1, .65, (-.6, -.7), (.2, -1, .5), 1.2), (.31, 1, .5, (.6, -.6), (-.3, -1, .4), .95), (.40, -1, .6, (-.7, -.55), (.3, -1, .6), 1.05),
                                             (.49, 1, .4, (.6, -.7), (-.3, -1, .3), .9), (.57, -1, .5, (-.5, -.85), (.2, -1, .3), .85), (.80, 1, .4, (.6, -.6), (-.4, -1, .4), .95), (.90, -1, .5, (-.7, -.2), (.3, -1, .6), .9)]):
        q, d = lungo(p, t)
        b = np.array(q) + np.array([la * L * .8, -.3, L * .45])
        tubo(spline([q, np.array(q) + [la * L * .35, -.1, L * .3], b], 10), .026, .018, ver, 5)
        oggetto(fo[i % 6], None, verso(b, (pu[0], -.25, pu[1]), no, sc))
        if i in (1, 3, 5): viticcio(q, (-.95, -.35, .35 + .2 * (i % 2)), 1.7, 4.5, .13, ver, .014, i, .55)
    # un bocciolo più in basso
    q, _ = lungo(p, .36)
    c = np.array(q) + [-.75, -.7, .15]
    tubo(spline([q, np.array(q) + [-.4, -.3, .25], c], 12), .025, .035, ver, 6)
    bm = palla(.17, .17, .36); bm.materials.append(se)
    superficie(lambda u, v: (.19 * np.sin(np.pi * np.clip(v, .02, .98)) ** .8 * np.cos(6.2832 * u) * (1 + .10 * np.cos(5 * 6.2832 * u)), .19 * np.sin(np.pi * np.clip(v, .02, .98)) ** .8 * np.sin(6.2832 * u) * (1 + .10 * np.cos(5 * 6.2832 * u)), .85 * v ** 1.1), 60, 24,
               mat_fusto('boccio', '#6f9a5a', '#cfdcae', .45, 3, .15, sotto=.3), verso(c, (.2, -.6, .6), (-.6, -.3, .8), 1) @ Matrix.Rotation(-math.pi / 2, 4, 'X'))
    mondo('#4f8f94', '#061c1c', .30)
    lampada('AREA', (-5, -7, 7), (1.1, 0, 2.3), 900, '#eef6ff', 2.5)
    lampada('AREA', (4.5, 5, 5), (1.4, 0, 1), 1100, '#8fe0c0', 2.5)
    lampada('AREA', (-4, -9, -5), (1.5, 0, -2), 130, '#5fb0a0', 4)
    camera((-.5, -22, .2), (0, 0, 0), apertura=.11)
    return dict(sposta=.12, esposizione=.25)


def gelsomino(qualita):
    """Quasi bianco: fusti sottilissimi e stelle, tanta aria."""
    R = random.Random(9)
    neb = ('#e8f1e2', .8, 4, .5)
    s = Specie('petalog', specchio([(0, 0, 1), (.07, .10), (.25, .42), (.29, .68), (.16, .93), (0, 1.02, 1)]), [(np.array([(0, 0), (0, .95)]), .012, .004)], n=600)
    bi = mat_foglia(s, '#f4f3ea', '#ffffff', '#e9ecd6', luce='#fffdf2', retro='#f3dfe6', lucido=.55, passa=.35, rilievo=.2, macchia=.8, vena_q=.4, rete=40, nebbia=neb)
    pet = [s.maglia(lambda x, y, r: .9 * x * x - .28 * y * y + .10 * y + onde(x, y, r, .015, 5), i, 34) for i in range(5)]
    for x in pet: x.materials.append(bi)
    l = Specie('foglg', specchio([(0, 0, 1), (.12, .08), (.21, .34), (.17, .64), (.05, .90), (0, 1.12, 1)]),
               [(np.array([(0, 0), (0, 1.05)]), .018, .005)] + rami(np.array([(0, 0), (0, 1.05)]), 6, 40, .28, .006), n=900)
    fv = mat_foglia(l, '#1c4f2c', '#457c3e', '#d2e2ae', bordo='#94b878', luce='#a4d070', retro='#9dbf8c', lucido=.36, passa=.25, coat=.3, rilievo=.9, nebbia=neb)
    fo = [l.maglia(pieghe(.8, .55, .03), i, 50) for i in range(6)]
    for x in fo: x.materials.append(fv)
    ver = mat_fusto('verde', '#5f8a4a', '#93a868', .5, 4, .15, nebbia=neb)
    ros = mat_fusto('rosa', '#e6b8c6', '#f6e6ea', .5, 3, .1, sotto=.3, nebbia=neb)
    gial = mat_fusto('gialli', '#d8c85a', '#efe6a0', .6, 9, .2)
    tb = Specie; col = []
    def fiore(c, asse, sc, gira, aperto=1.0):
        m = verso(c, Vector((.3, .2, 1)), asse, sc, 0)
        o = tubo(np.array([(0, 0, -.62), (0, 0, -.3), (0, 0, 0)], float), .035, .055, ros, 6); o.matrix_world = m
        for i in range(5):
            w = (72 * i + gira) * GRADI
            d = Vector((math.cos(w), math.sin(w), .0 + (1 - aperto) * 1.2))
            oggetto(pet[i], None, m @ verso(Vector((d.x, d.y, 0)) * .03, d, Vector((0, 0, 1)) + Vector((-d.y, d.x, 0)) * .22, .82))
        oggetto(palla(.045, n=14), gial, m @ Matrix.Translation((0, 0, .02)))
    def grosso(v):
        # la punta si chiude tonda: aperta mostrava l'interno buio
        return (.02 + .055 * np.sin(np.pi * v) * (v > .4) + .02 * (1 - v)) * np.sqrt(1 - np.clip((v - .86) / .14, 0, 1) ** 2)
    boc = maglia_di(lambda u, v: (grosso(v) * np.cos(6.2832 * u + 4 * v), grosso(v) * np.sin(6.2832 * u + 4 * v), v * .8), 18, 60)
    boc.materials.append(ros)
    a = spline([(1.75, .3, -6), (1.6, .2, -4), (1.35, .1, -2.2), (1.6, .1, -.4), (1.85, .2, 1.4), (1.5, .1, 3), (1.3, .1, 4.3), (1.6, .2, 6)], 40)
    b = attorno(a, .11, 6.5, .5); c_ = attorno(a, .10, 6.5, 3.6)
    lib = spline([(1.62, .1, 1.9), (1.2, -.2, 2.6), (.72, -.3, 3.1), (.42, -.3, 3.05), (.22, -.3, 2.72)], 20)
    lib2 = spline([(1.42, .1, -2.6), (1.0, -.2, -2.2), (.72, -.3, -1.75), (.62, -.3, -1.3)], 20)
    tubo(b, .036, .022, ver, 6); tubo(c_, .028, .018, ver, 6); tubo(lib, .018, .008, ver, 5); tubo(lib2, .018, .008, ver, 5)
    def foglia(q, via, L, coppie):
        v = Vector(via).normalized()
        pa = spline([q, np.array(q) + np.array(v) * L * .5 + [0, 0, .08 * L], np.array(q) + np.array(v) * L + [0, 0, -.10 * L]], 10)
        tubo(pa, .012, .007, ver, 3)
        for i in range(coppie):
            t = .35 + .5 * i / max(coppie - 1, 1); g, d = lungo(pa, t); d = Vector(d)
            x = d.cross(Vector((0, -1, .2))).normalized()
            for la in (-1, 1): oggetto(R.choice(fo), None, verso(g, x * la + d * .7 + Vector((0, -.15, -.15)), (R.gauss(0, .3), -1, .5), L * .36 * R.uniform(.85, 1.1)))
        g, d = lungo(pa, 1); oggetto(R.choice(fo), None, verso(g, Vector(d) + Vector((0, -.1, -.15)), (R.gauss(0, .3), -1, .5), L * .52))
    n = 15
    for i in range(n):
        t = .06 + .90 * i / (n - 1); q, d = lungo(b, t)
        for la in (-1, 1):
            if R.random() < .16: continue
            foglia(q, (la * R.uniform(.7, 1), -.45, R.uniform(-.1, .6)), R.uniform(.75, 1.15), R.choice((2, 2, 3)))
    for li in (lib, lib2):
        for i, t in enumerate((.35, .6, .82, 1.0)):
            q, d = lungo(li, t); foglia(q, Vector(d) * .8 + Vector((0, -.3, .5 if i % 2 else -.5)), .62 - .3 * t, 1 if t > .8 else 2)
    # mazzetti di fiori
    for q, k, sc in [((1.0, -.55, 1.55), 6, .62), ((1.75, -.5, 3.35), 5, .56), ((.95, -.5, -1.05), 5, .58), ((1.95, -.45, -.1), 4, .42), ((1.35, -.6, -3.55), 6, .62), ((.62, -.6, 2.55), 3, .40), ((1.9, -.4, 4.6), 3, .42)]:
        da, _ = min((lungo(a, t) for t in np.linspace(0, 1, 60)), key=lambda w: np.linalg.norm(w[0] - np.array(q) + [0, 0, .6]))
        nodo = (np.array(da) + np.array(q)) / 2
        tubo(spline([da, nodo, np.array(q) + [0, .25, -.1]], 10), .016, .012, ver, 4)
        for i in range(k):
            w = 6.283 * i / k + R.uniform(-.3, .3); rr = sc * (1.05 if i else 0)
            c = np.array(q) + [rr * math.cos(w), R.uniform(-.15, .15), rr * math.sin(w)]
            asse = Vector((math.cos(w) * .55 - .15, -1, math.sin(w) * .5 + .2))
            pi = np.array(c) - np.array(asse.normalized()) * .6 * sc
            tubo(spline([np.array(q) + [0, .25, -.1], (pi + np.array(q)) / 2 + [0, .15, 0], pi], 8), .009, .010, ver, 3)
            if i == k - 1 or R.random() < .12: oggetto(boc, None, verso(pi, (0, 0, 1), asse, sc * 1.25))
            else: fiore(c, asse, sc, R.uniform(0, 72), R.uniform(.8, 1))
    mondo('#f4fbff', '#a8c49c', .45)
    lampada('AREA', (-6, -6, 7), (1.3, 0, 1), 2600, '#fff4e0', 1.5)
    lampada('AREA', (3, 7, 5), (1.3, 0, 0), 1400, '#fffbe0', 2.5)
    camera((-.3, -22, 0), (0, 0, 0), apertura=.10)
    return dict(esposizione=.5, look='AgX - Medium High Contrast')


def felce(qualita):
    """Un solo germoglio arrotolato, gigantesco, controluce."""
    R = random.Random(3)
    k = Nodi('rachide')
    o = k.n('TexCoord').outputs['Object']
    ru = k.n('TexNoise', Vector=o, Scale=7.0, Detail=8.0).outputs[0]
    p_ = k.n('BsdfPrincipled', Base_Color=k.mix(k.scala(ru, .25, .8), lin('#5a8a28'), lin('#8ab444')), Roughness=.5, Normal=k.n('Bump', Height=ru, Strength=.35, Distance=.04).outputs[0])
    p_.inputs['Subsurface Weight'].default_value = .35; p_.inputs['Subsurface Radius'].default_value = (.12, .2, .04)
    ver = k.fine(p_.outputs[0])
    k = Nodi('pelo')
    pelo = k.fine(k.misto(.55, k.n('BsdfPrincipled', Base_Color=lin('#a8803e'), Roughness=.5).outputs[0], k.n('BsdfTranslucent', Color=lin('#e8c070')).outputs[0]))
    lm = Specie('pinnula', specchio([(0, 0, 1), (.16, .05), (.20, .3), (.15, .7), (0, 1, 1)]), [(np.array([(0, 0), (0, .9)]), .03, .008)] + rami(np.array([(0, 0), (0, .9)]), 5, 45, .2, .012), n=500)
    ml = mat_foglia(lm, '#3f7a1e', '#86b63e', '#cfe08a', luce='#c0e84a', retro='#88b050', lucido=.45, passa=.5, rete=20)
    pi = [lm.maglia(lambda x, y, r: -1.2 * x * x - .55 * y * y + onde(x, y, r, .02), i, 24) for i in range(4)]
    for x in pi: x.materials.append(ml)
    def crosier(gambo, centro, R0, giri, r0, r1, semi, peli, verso_=1):
        r = random.Random(semi)
        c = np.array(centro, float)
        th = np.linspace(0, giri * 2 * math.pi, 420)
        ra = R0 * np.exp(-th / (giri * 2 * math.pi) * 1.95)
        # parte dal lato destro, sale, gira verso sinistra e si chiude
        sp = np.c_[c[0] + ra * np.cos(th * verso_), c[1] - .05 * th, c[2] + ra * np.sin(th)]
        g = spline(gambo + [sp[0] - [0.03, 0, .8], sp[0]], 40)
        pa = np.vstack([g[:-1], sp])
        d = np.r_[0, np.cumsum(np.linalg.norm(np.diff(pa, axis=0), axis=1))]; t = d / d[-1]
        rag = r0 + (r1 - r0) * t ** 1.25
        tubo(pa, 0, raggi=rag, mat=ver, tondo=10)
        ini = len(g) - 1
        # pinne arrotolate, a coppie verso l'interno della spirale
        n = 46
        for i in range(n):
            f = i / (n - 1)
            j = int(ini - 26 + f * (len(pa) - ini + 20)); j = min(max(j, 1), len(pa) - 2)
            q = pa[j]; tg = Vector(pa[j + 1] - pa[j - 1]).normalized()
            dentro = Vector((c - q)); dentro.y = 0
            dentro = (dentro - tg * dentro.dot(tg)).normalized()
            L = (.46 * (1 - f) ** .8 + .07) * R0 / 1.15
            for la in (-1, 1):
                w = np.linspace(0, 2.1 * 2 * math.pi, 60); rr = L * .5 * np.exp(-w / 13.2 * 1.7)
                sid = Vector((0, 1, 0)) * la
                ax = (dentro * .75 + tg * .45 + sid * .5).normalized(); ay = (tg * .9 - dentro * .3).normalized()
                b0 = Vector(q) + sid * rag[j] * .75 + dentro * rag[j] * .5
                cc = b0 + ax * L * .75
                tr = np.array([np.array(cc + (-ax * math.cos(a_) + ay * math.sin(a_)) * r_ + sid * .02 * a_) for a_, r_ in zip(w, rr)])
                tr = np.vstack([np.linspace(np.array(b0), tr[0], 8)[:-1], tr])
                tubo(tr, L * .085, L * .03, ver, 4)
                for z in range(2, len(tr) - 6, 3):
                    dd = Vector(tr[z + 1] - tr[z - 1]).normalized(); nn = Vector(tr[z] - np.array(cc))
                    nn = nn.normalized() if nn.length > 1e-6 else ax
                    for lb in (-1, 1): oggetto(r.choice(pi), None, verso(tr[z], sid * lb * .8 + nn * .6 + dd * .5, nn - sid * lb * .3, L * .24 * (1 - .5 * z / len(tr))))
        pp = []
        for _ in range(peli):
            j = int(r.random() ** .8 * (len(pa) - 2)) + 1
            tg = Vector(pa[j + 1] - pa[j - 1]).normalized()
            v = Vector((r.gauss(0, 1), r.gauss(0, 1), r.gauss(0, 1))); v = (v - tg * v.dot(tg)).normalized()
            b0 = Vector(pa[j]) + v * rag[j] * .97
            l_ = r.uniform(.07, .24) * (1.1 - .5 * t[j]) * R0 / 1.15; cu = Vector((r.gauss(0, .5), r.gauss(0, .5), r.gauss(-.3, .5)))
            pp.append(np.array([b0 + v * l_ * s_ + (tg * .5 + cu) * l_ * s_ * s_ * .8 for s_ in np.linspace(0, 1, 6)]))
        fili(pp, (.006, .0015), pelo, 1)
    crosier([(1.25, .2, -6.2), (1.35, .1, -4.2), (1.82, 0, -1.8)], (.83, -.1, 1.9), 1.18, 2.7, .215, .055, 1, 7000)
    crosier([(2.5, 2.2, -6.5), (2.35, 2.1, -5)], (1.62, 2.2, -2.75), .62, 2.4, .12, .035, 2, 1500)
    mondo('#8fae6a', '#0c1a08', .22)
    lampada('AREA', (-4, 8, 6), (.9, 0, 1.6), 2600, '#fff0b8', 2)
    lampada('AREA', (5.5, 5, 0), (1.5, 0, 0), 1100, '#d6f08a', 2.5)
    lampada('AREA', (-6, -9, 4), (.9, 0, 1), 330, '#d8f0c8', 4)
    camera((-.5, -20, -.3), (0, 0, 0), apertura=.12)
    return dict(sposta=.28, esposizione=.2)


def monstera(qualita):
    """Giungla: lame enormi e bucate, un fascio di luce dall'alto."""
    R = random.Random(2)
    mezza = [(0, 0, 1), (.10, -.10), (.28, -.17), (.52, -.10), (.70, .14), (.74, .44), (.64, .76), (.42, 1.06), (.18, 1.27), (0, 1.40, 1)]
    c = specchio(mezza)
    asse = np.array([(0, 0), (.01, .5), (0, 1.0), (0, 1.36)])
    lat, buchi = [], []
    for la in (-1, 1):
        lato_ = []
        for i, (y, w, l) in enumerate([(.015, 128, .55), (.03, 100, .80), (.13, 80, .92), (.28, 68, .92), (.45, 60, .84), (.63, 53, .70), (.82, 46, .52), (1.0, 38, .36)]):
            y += .03 * (la > 0); q = [np.array([0., y])]; a_ = math.radians(90 - la * w)
            for k in range(14):
                a_ += la * math.radians(26) / 14; q.append(q[-1] + np.array([math.cos(a_), math.sin(a_)]) * l / 14)
            lato_.append(np.array(q)); lat.append((q, .017, .005))
        for i in range(1, 7):
            me = (lato_[i] + lato_[i + 1]) / 2
            fine_ = me[-1] + (me[-1] - me[-2]) * 6; me = np.vstack([me, fine_])
            k0 = [6, 5, 7, 5, 6, 7][i - 1]; tag = me[k0:]
            dd = np.gradient(tag, axis=0); no = np.c_[-dd[:, 1], dd[:, 0]] / (np.linalg.norm(dd, axis=1)[:, None] + 1e-9)
            w = np.interp(np.arange(len(tag)), [0, .8, 2.5, len(tag) - 1], [.003, .026, .020, .050])[:, None]
            buchi.append(np.vstack([tag + no * w, (tag - no * w)[::-1]]))
            if i in ((2, 4, 5) if la > 0 else (1, 3, 4)):
                t = me[3]; d_ = me[4] - me[2]; d_ = d_ / np.linalg.norm(d_); n_ = np.array([-d_[1], d_[0]])
                buchi.append(np.array([t + d_ * .062 * math.cos(x) + n_ * .021 * math.sin(x) for x in np.linspace(0, 6.283, 28)]))
    s = Specie('monstera', c, [(asse, .036, .010)] + lat + sum([rami(np.array(v[0]), 5, 48, .12, .004, da=.2) for v in lat], []), buchi, n=2000)
    neb = ('#0a2f20', .6, 4.5, .85)
    par = dict(bordo='#2f7a4a', luce='#4fa84a', retro='#3f7a50', lucido=.27, passa=.30, coat=.45, rilievo=.55, rete=40, nebbia=neb, vena_q=.7)
    m = mat_foglia(s, '#06291c', '#124a30', '#6fae7e', **par)
    fo = [s.maglia(lambda x, y, r: -.22 * x * x + .10 * np.abs(x) - r.uniform(.12, .3) * (y - .2) ** 2 + onde(x, y, r, .03, 3) * (.3 + np.abs(x)), i, 190) for i in range(5)]
    for x in fo: x.materials.append(m)
    ver = mat_fusto('verde', '#1f4a26', '#4a7a3a', .4, 3, .2)
    rad = mat_fusto('radici', '#4a3a26', '#8a7450', .8, 5, .7)
    p = spline([(2.0, .6, -6), (1.9, .5, -3.5), (1.75, .5, -1), (1.95, .5, 1.5), (1.75, .5, 3.6), (1.9, .5, 6)], 40)
    t = np.linspace(0, 1, len(p)); tubo(p, 0, raggi=.15 + .035 * np.maximum(0, np.sin(t * 70)) ** 6, mat=ver, tondo=10)
    for i in range(6):
        q, _ = lungo(p, .12 + .14 * i); la = -1 if i % 2 else 1
        tubo(spline([q, np.array(q) + [la * .25, -.2, -.3], np.array(q) + [la * .3 + R.uniform(-.1, .1), -.25, -1.6], np.array(q) + [la * .2, -.2, -3.2 - R.random()]], 14), .028, .016, rad, 5)
    for i, (tt, b, pu, no, sc) in enumerate([(.86, (1.12, -.6, 4.25), (-.32, -.35, -.85), (.25, -1, .55), 1.75), (.66, (2.05, -.5, 2.45), (.25, -.3, -.9), (-.55, -1, .35), 1.5), (.52, (1.12, -1.0, 1.05), (-.42, -.35, -.85), (.15, -1, .6), 1.95),
                                          (.30, (2.0, -.6, -.85), (.35, -.3, -.8), (-.5, -1, .4), 1.55), (.20, (1.18, -1.1, -2.35), (-.55, -.3, -.75), (.3, -1, .45), 1.75), (.60, (1.35, 2.2, 3.1), (-.6, .1, -.5), (.2, -1, .3), 1.5), (.2, (1.2, 2.4, -1.2), (-.7, .1, -.5), (.1, -1, .5), 1.5)]):
        q, _ = lungo(p, tt)
        b = np.array(b)
        tubo(spline([q, (np.array(q) + b) / 2 + [0, -.1, .35], b + [0, .04, .12], b], 16), .062, .036, ver, 7)
        oggetto(fo[i % 5], None, verso(b, pu, no, sc))
    mondo('#5f9f7a', '#04140c', .22)
    lampada('SPOT', (-4.5, -4, 10), (1.2, 0, .6), 7500, '#f0ffdc', 30)
    lampada('AREA', (3.5, 7, 6), (1.4, 0, 1), 1100, '#c8f09a', 2)
    lampada('AREA', (-6, -8, -3), (1.4, 0, -1), 130, '#6fc0a0', 4)
    camera((-.8, -19, -3.0), (0, 0, 0), apertura=.10)
    return dict(sposta=.46, esposizione=.3)


def circuito(qualita):
    """La pianta digitale: un fascio di piste che sale, foglie di vetro con nervature accese, nodi d'oro."""
    R = random.Random(7)
    cont = specchio([(0, 0, 1), (.16, .10), (.36, .34), (.42, .60), (.30, .88), (.10, 1.10), (0, 1.22, 1)])
    # nervature a 45 gradi, con un nodo in punta
    vene, punti = [(np.array([(0, 0), (0, 1.08)]), .012, .008)], []
    for i, (y, l) in enumerate([(.08, .17), (.17, .24), (.27, .30), (.37, .33), (.47, .33), (.57, .30), (.67, .25), (.77, .19), (.87, .12)]):
        for la in (-1, 1):
            y0 = y + (.05 if la > 0 else 0); a = l * .55
            q = np.array([(0, y0), (la * a, y0 + a), (la * a, y0 + a + (l * .55 if i % 2 else 0)), ]) if i % 2 else np.array([(0, y0), (la * a, y0 + a), (la * (a + l * .45), y0 + a)])
            vene.append((q, .0065, .0065)); punti.append(q[-1])
            if l > .2 and i % 2:
                m_ = (q[0] + q[1]) / 2; e = m_ + [la * l * .30, l * .10]; vene.append((np.array([m_, m_ + [la * l * .22, 0], e]), .0045, .0045)); punti.append(e)
    for q in punti: vene.append((np.array([q - [.0001, 0], q]), .022, .022))
    s = Specie('chip', cont, vene, n=1600)
    k = Nodi('vetro')
    uv = k.n('UVMap').outputs[0]
    tex = k.n('TexImage', {'image': s.immagine(), 'extension': 'CLIP'}, Vector=uv)
    sep = k.n('SeparateColor', Color=tex.outputs['Color'])
    ven, bor, al = sep.outputs[0], sep.outputs[2], tex.outputs['Alpha']
    y = k.n('SeparateXYZ', Vector=k.n('TexCoord').outputs['Object']).outputs[1]
    corpo = k.mix(k.scala(y, 0, 1.2), lin('#04200f'), lin('#0c4420'))
    corpo = k.mix(k.mat('MULTIPLY', k.scala(k.n('TexVoronoi', {'feature': 'DISTANCE_TO_EDGE', 'distance': 'CHEBYCHEV'}, Vector=uv, Scale=22.0, Randomness=.35).outputs[0], .05, 0), .35), corpo, lin('#1a6a34'))
    p = k.n('BsdfPrincipled', Base_Color=corpo, Roughness=.18); p.inputs['Coat Weight'].default_value = .6; p.inputs['Coat Roughness'].default_value = .05
    tr = k.n('BsdfTranslucent', Color=lin('#1f8038'))
    ve = k.misto(.22, p.outputs[0], tr.outputs[0])
    ve = k.misto(.22, ve, k.n('BsdfTransparent', Color=lin('#a8f0b0')).outputs[0])
    acc = k.n('Emission', Color=k.mix(k.scala(y, .1, 1.15), lin('#b8ff7a'), lin('#12c25a')), Strength=k.scala(y, 0.0, 1.2, 2.2, .55))
    ve = k.misto(k.scala(ven, .25, .6), ve, acc.outputs[0])
    ve = k.misto(k.mat('MULTIPLY', k.scala(bor, .35, 1), .8), ve, k.n('Emission', Color=lin('#5fd86a'), Strength=.35).outputs[0])
    vetro = k.fine(k.misto(k.scala(al, .42, .58), k.n('BsdfTransparent').outputs[0], ve))
    fo = [s.maglia(pieghe(.75, .65, .03), i, 90) for i in range(4)]
    for x in fo: x.materials.append(vetro)
    def metallo(n, a, r):
        q = Nodi(n); z = q.n('BsdfPrincipled', Base_Color=lin(a), Roughness=r, Metallic=1.0); return q.fine(z.outputs[0])
    oro = metallo('oro', '#d8b25a', .22)
    gom = mat_fusto('guaina', '#0c2a18', '#14472a', .35, 3, .05)
    luce = mat_luce('luce', '#5dff5a', 1.8)
    # il fascio: cavi intrecciati attorno a un'anima
    asse = spline([(1.95, .3, -6), (1.85, .3, -4), (1.40, .2, -2.2), (1.55, .2, -.4), (1.85, .3, 1.4), (1.55, .2, 3), (1.35, .2, 4.4), (1.6, .3, 6)], 40)
    vie = [attorno(asse, .15, 2.6, j * 2 * math.pi / 7, n=700) for j in range(7)]
    tubo(asse, .11, None, gom, 8)
    for j, v in enumerate(vie):
        tubo(v, (.013 if j in (2, 5) else .050), None, luce if j in (2, 5) else (oro if j == 3 else gom), 6)
    def nodo(c, r):
        c = Vector(c)
        o = superficie(lambda u, v: ((r + r * .22 * np.cos(6.2832 * v)) * np.cos(6.2832 * u), r * .30 * np.sin(6.2832 * v), (r + r * .22 * np.cos(6.2832 * v)) * np.sin(6.2832 * u)), 48, 14, oro, Matrix.Translation(c))
        oggetto(palla(r * .55, r * .3, r * .55), luce, Matrix.Translation(c))
    for i, (z, la, L, sc, g) in enumerate([(-4.2, -1, .55, 1.0, 38), (-3.1, 1, .4, .85, 40), (-1.9, -1, .62, 1.25, 35), (-1.0, 1, .5, .95, 42), (.35, -1, .7, 1.15, 40), (1.2, 1, .3, .8, 35), (2.65, -1, .55, 1.4, 36), (3.1, 1, .55, 1.0, 40), (4.3, -1, .5, .95, 45)]):
        v = asse
        q = v[np.argmin(np.abs(v[:, 2] - z))]
        q = q + [la * .12, -.18, 0]
        pp = np.array([q, q + [la * L * .5, -.12, L * .5], q + [la * L * .85, -.18, L * .5]])
        pr = [pp[0]]
        for f in np.linspace(0, 1, 8): pr.append((1 - f) ** 2 * (pp[1] * .8 + pp[0] * .2) + 2 * f * (1 - f) * pp[1] + f * f * (pp[1] * .6 + pp[2] * .4))
        pr.append(pp[2]); tubo(np.array(pr), .032, None, oro if i % 3 == 0 else gom, 6)
        nodo(q + [la * .12, -.22, 0], .080); nodo(pp[2], .062)
        a = math.radians(g)
        oggetto(fo[i % 4], None, verso(pp[2] + [la * .05, 0, .02], (la * math.cos(a), -.18, math.sin(a)), (-la * R.uniform(-.7, .9), -1, R.uniform(.1, .9)), sc * 1.12))
    # satelliti: piste sottili che si staccano e finiscono nel vuoto
    for i, (z, la, x1, z1) in enumerate([(-2.5, -1, .45, 1.0), (1.9, -1, .75, .9), (3.7, -1, .5, .5), (-.4, -1, .38, .5)]):
        v = asse; q = v[np.argmin(np.abs(v[:, 2] - z))]
        a_ = q + [la * x1, .15, x1]; b_ = a_ + [0, 0, z1]
        tubo(np.array([q, a_, b_]), .014, None, luce if i % 2 else oro, 4); nodo(b_, .045)
    mondo('#4f8f6a', '#04120a', .16)
    lampada('AREA', (-6, -6, 7), (1.3, 0, 1), 1300, '#e0fff0', 1.4)
    lampada('AREA', (4, 6, 5), (1.4, 0, 0), 1100, '#7af0b0', 3)
    lampada('AREA', (-5, 5, -6), (1.4, 0, -2), 500, '#5fd0ff', 3)
    camera((-1.2, -21, -.8), (0, 0, 0), apertura=.07)
    return dict(sposta=.58, esposizione=.2)


def ipomea(qualita):
    """Alba: trombe azzurre che si aprono, foglie a cuore, luce lattiginosa."""
    R = random.Random(6)
    neb = ('#cfe3d2', .9, 4, .5)
    s = Specie('cuore', specchio([(0, 0, 1), (.06, -.12), (.22, -.24), (.43, -.16), (.52, .10), (.42, .42), (.20, .76), (0, 1.05, 1)]),
               [(np.array([(0, 0), (0, 1.0)]), .020, .005)] + [(morbida(a), .013, .004) for a in ([(0, 0), (.22, .02), (.44, .02)], [(0, 0), (-.22, .02), (-.44, .02)], [(0, 0), (.16, -.12), (.26, -.19)], [(0, 0), (-.16, -.12), (-.26, -.19)])]
               + rami(np.array([(0, .1), (0, 1.0)]), 7, 48, .40, .009), n=1400)
    m = mat_foglia(s, '#154a2c', '#37733c', '#cfe4b4', bordo='#86b47a', luce='#9fdc7a', retro='#90b88c', lucido=.46, passa=.24, coat=.3, rilievo=1.1, nebbia=neb)
    fo = [s.maglia(pieghe(.75, .65, .06), i, 100) for i in range(6)]
    for x in fo: x.materials.append(m)
    k = Nodi('tromba')
    u = k.n('SeparateXYZ', Vector=k.n('UVMap').outputs[0])
    v_ = u.outputs[1]
    st = k.mat('ABSOLUTE', k.mat('SUBTRACT', k.mat('FRACT', k.mat('MULTIPLY', u.outputs[0], 5.0)), .5))
    col = k.mix(k.scala(v_, .30, .62), lin('#fdf6cf'), lin('#f4f6ff'))
    col = k.mix(k.scala(v_, .52, .80), col, lin('#2f62e0'))
    col = k.mix(k.scala(v_, .80, 1), col, lin('#2a44c0'))
    col = k.mix(k.mat('MULTIPLY', k.scala(st, .10, .02), k.scala(v_, .5, .7, 0, .5)), col, lin('#c9b6f0'))
    ra = k.n('TexNoise', Vector=k.n('Mapping', Vector=k.n('UVMap').outputs[0], Scale=(120, 2, 1)).outputs[0], Scale=1.0, Detail=3.0).outputs[0]
    bu = k.n('Bump', Height=ra, Strength=.18, Distance=.03).outputs[0]
    pr = k.n('BsdfPrincipled', Base_Color=col, Roughness=.55, Normal=bu)
    tromba = k.fine(k.misto(.38, pr.outputs[0], k.n('BsdfTranslucent', Color=k.mix(.4, col, lin('#e4ecff')), Normal=bu).outputs[0]))
    def forma(u, v, se=0.0):
        w = 6.2832 * u
        r = .055 + .10 * v + .80 * np.clip(v - .35, 0, None) ** 2.1 * 1.55
        z = 1.05 * v - .55 * np.clip(v - .72, 0, None) ** 1.6
        lob = np.clip(v - .5, 0, None) * 2
        r = r * (1 + .055 * lob * np.cos(5 * w)) + .012 * lob * np.sin(17 * w + se)
        z = z + .06 * lob * np.cos(5 * w) + .025 * lob * np.sin(8 * w + se)
        return r * np.cos(w), r * np.sin(w), z
    tr = [maglia_di(lambda u, v, q=q: forma(u, v, q), 180, 60) for q in (0., 2., 4.)]
    for x in tr: x.materials.append(tromba)
    boc = maglia_di(lambda u, v: ((.02 + .10 * np.sin(np.pi * v ** .8) ** 1.2) * (1 + .15 * np.cos(5 * 6.2832 * u)) * np.cos(6.2832 * u + 5 * v), (.02 + .10 * np.sin(np.pi * v ** .8) ** 1.2) * (1 + .15 * np.cos(5 * 6.2832 * u)) * np.sin(6.2832 * u + 5 * v), 1.0 * v), 60, 40)
    boc.materials.append(mat_petalo('boccio', '#dfe8c8', '#6a6fd0', '#a8b0ff', asse='Z', da=.1, a=.8, nebbia=neb))
    ver = mat_fusto('verde', '#5a8a4e', '#8fae72', .5, 4, .15, nebbia=neb)
    gia = mat_fusto('gialli', '#efe6b0', '#fffbe0', .6, 9, .2)
    p = spline([(1.95, .4, -6), (1.8, .3, -4), (1.5, .2, -2), (1.75, .2, 0), (1.55, .2, 1.8), (1.8, .3, 3.6), (1.6, .3, 6)], 40)
    canna = spline([(1.9, .35, -6), (1.72, .3, 0), (1.72, .3, 6)], 60)
    a = attorno(canna, .13, 5.5, 0); b = attorno(canna, .13, 5.5, 2.6)
    tubo(a, .040, .026, ver, 6); tubo(b, .032, .020, ver, 6)
    for i, (z, c, asse, sc, q) in enumerate([(2.3, (.98, -.9, 2.75), (-.45, -1, .30), 1.02, 0), (-.7, (1.05, -.8, -.75), (-.55, -1, .10), .88, 1), (3.9, (1.75, -.5, 4.2), (.15, -1, .35), .72, 2), (-3.3, (1.55, -.7, -3.35), (-.1, -1, .4), .92, 0)]):
        asse = Vector(asse).normalized(); b0 = Vector(c) - asse * 1.0 * sc
        g = canna[np.argmin(np.abs(canna[:, 2] - z + .4))]
        tubo(spline([g, (np.array(g) + np.array(b0)) / 2 + [0, 0, -.1], np.array(b0 - asse * .1), np.array(b0)], 12), .022, .05 * sc, ver, 6)
        mt = verso(b0, (.1, 0, 1), asse, sc, 0) @ Matrix.Rotation(i * .7, 4, 'Z')
        oggetto(tr[q], None, mt)
        for j in range(5):
            w = j * 1.2566; o = tubo(np.array([(0, 0, .1), (.03 * math.cos(w), .03 * math.sin(w), .5), (.045 * math.cos(w), .045 * math.sin(w), .66 + .04 * j / 5)]), .009, .007, gia, 3); o.matrix_world = mt
            oggetto(palla(.018, .018, .04, 10), gia, mt @ Matrix.Translation((.045 * math.cos(w), .045 * math.sin(w), .69 + .04 * j / 5)))
    for z, c, asse, sc in [(1.0, (.78, -.6, 1.15), (-.5, -.4, .9), .85), (-2.2, (1.0, -.5, -1.95), (-.35, -.4, .9), .8), (4.0, (1.1, -.4, 4.1), (-.4, -.3, 1), .7)]:
        g = canna[np.argmin(np.abs(canna[:, 2] - z + .3))]
        tubo(spline([g, (np.array(g) + np.array(c)) / 2 + [0, -.1, -.1], c], 10), .018, .03, ver, 5)
        oggetto(boc, None, verso(c, (0, -1, .3), asse, sc))
    for i, (z, la, L, pu, no, sc) in enumerate([(-4.6, -1, .6, (-.4, -.9), (.2, -1, .5), 1.05), (-3.9, 1, .4, (.6, -.7), (-.3, -1, .4), .9), (-2.6, 1, .4, (.4, -.9), (-.3, -1, .3), 1.0), (-1.5, -1, .5, (-.7, -.6), (.3, -1, .5), .95), (-.2, 1, .4, (.6, -.7), (-.4, -1, .4), .95),
                                             (.5, -1, .55, (-.6, -.75), (.2, -1, .6), 1.1), (1.6, 1, .4, (.4, -.9), (-.3, -1, .4), .95), (2.0, -1, .4, (-.2, -1), (.1, -1, .4), .9), (3.3, 1, .4, (.6, -.7), (-.4, -1, .3), .85), (3.6, -1, .55, (-.8, -.4), (.3, -1, .6), .95), (4.7, -1, .5, (-.6, -.7), (.3, -1, .4), .85)]):
        q = canna[np.argmin(np.abs(canna[:, 2] - z))] + np.array([la * .1, -.05, 0])
        bb = q + np.array([la * L * .85, -.35 - .2 * (i % 2), L * .4])
        tubo(spline([q, q + [la * L * .35, -.12, L * .3], bb], 10), .022, .015, ver, 5)
        oggetto(fo[i % 6], None, verso(bb, (pu[0], -.25, pu[1]), no, sc))
    viticcio(canna[62], (-.8, -.4, .8), 1.7, 3, .12, ver, .014, 1, .6)
    mondo('#e8f6ff', '#84a88c', .36)
    lampada('AREA', (-6, -6, 7), (1.2, 0, 1), 2300, '#ffe9d0', 1.5)
    lampada('AREA', (3, 7, 5), (1.3, 0, 1), 1700, '#fff0cc', 2)
    camera((-.4, -22, .3), (0, 0, 0), apertura=.10)
    return dict(esposizione=.2, look='AgX - Medium High Contrast')


def gigante(qualita):
    """Dal basso: due fusti colossali che si avvitano e spariscono nella luce, foglie piccole come uccelli."""
    R = random.Random(12)
    neb = ('#e6f0bc', 2.5, 24, .80)
    s = Specie('fagiolo', specchio([(0, 0, 1), (.10, -.05), (.34, .05), (.46, .30), (.38, .62), (.18, .92), (0, 1.12, 1)]),
               [(np.array([(0, 0), (0, 1.06)]), .02, .005)] + rami(np.array([(0, 0), (0, 1.06)]), 7, 46, .42, .009), n=1200)
    m = mat_foglia(s, '#2a6426', '#5f9a3a', '#c2d88e', bordo='#7fae52', luce='#b4e05a', retro='#7fae62', lucido=.4, passa=.35, coat=.2, rilievo=.8, nebbia=neb)
    fo = [s.maglia(pieghe(.4, .45, .05), i, 60) for i in range(6)]
    for x in fo: x.materials.append(m)
    sc_ = mat_fusto('scorza', '#2f5a22', '#86a84e', .6, 2.2, 1.0, .12, neb)
    sc2 = mat_fusto('scorza2', '#3f6a2a', '#9ab85e', .6, 2.6, 1.0, .12, neb)
    asse = np.array([(1.55 + .25 * math.sin(h * .30), h * .82, -5.2 + h * 1.0) for h in np.linspace(-2.5, 34, 500)])
    for f, r, mt in ((0, .46, sc_), (3.14, .38, sc2), (1.5, .13, sc2)):
        q = attorno(asse, .42 if r > .2 else .82, 7.5, f, n=1400, stretto=lambda t: 1 - .45 * t)
        tubo(q, 0, raggi=np.linspace(r, r * .55, len(q)) * (1 + .05 * np.sin(np.linspace(0, 160, len(q)))), mat=mt, tondo=12)
        n = 58 if r > .2 else 40
        for i in range(n):
            t = (.02 + .97 * i / n)
            g, d = lungo(q, t); w = R.uniform(0, 6.283)
            v = Vector((math.cos(w), -.75 * abs(math.sin(w)), .45)).normalized()
            L = R.uniform(.7, 1.3); b = np.array(g) + np.array(v) * L
            tubo(spline([g, (np.array(g) + b) / 2 + [0, 0, .08], b], 6), .028, .018, sc2, 4)
            sz = R.uniform(.45, .85)
            for la in (-1, 0, 1):
                pu = Vector((v.x * .7 + la * .8 * -v.y, -.3 + la * .5 * v.x, -.45 - .2 * R.random()))
                oggetto(R.choice(fo), None, verso(b, pu, (R.gauss(-.1, .3), -.8, .8), sz * (1 if la == 0 else .85)))
    mondo('#f0fbff', '#5f8a48', .32)
    lampada('SUN', (-6, 10, 20), (1, 6, 0), 6.5, '#fff0c0', 1.5)
    lampada('SUN', (-8, -10, 8), (1, 6, 0), 3.0, '#fff6e0', 4)
    camera((-.55, -10.5, -5.4), (0, 4.5, 2.0), apertura=.02, alta=11.5)
    return dict(sposta=.18, esposizione=.1, look='AgX - Medium High Contrast')


PIANTE = {f.__name__: f for f in (edera, vite, glicine, passiflora, gelsomino, felce, monstera, circuito, ipomea, gigante)}
