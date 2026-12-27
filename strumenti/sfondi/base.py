"""Mattoni comuni degli sfondi Ortix: foglie, fusti, viticci, luce e resa con Cycles. Tutto nasce da qui: nessuna immagine esterna.

La scena è alta 10 (z da -5 a 5) e larga 4,5 (x da -2,25 a 2,25); la camera guarda verso +y. Il lato destro è x = 2,25.
"""
import math
import random

import bpy
import numpy as np
from mathutils import Matrix, Vector
from PIL import Image, ImageDraw, ImageFilter

ALTA, LARGA = 10.0, 4.5


def pulisci():
    bpy.ops.wm.read_factory_settings(use_empty=True)


# ---- curve ----

def morbida(p, n=12, chiusa=False):
    """Catmull-Rom; un punto (x, y, 1) resta spigoloso."""
    p = [tuple(q) for q in p]
    if chiusa: p = p + [p[0]]
    tratti, ora = [], [p[0]]
    for q in p[1:]:
        ora.append(q)
        if len(q) == 3 and q[2]:
            tratti.append(ora); ora = [q]
    if len(ora) > 1: tratti.append(ora)
    out = []
    for t in tratti:
        a = np.array([q[:2] for q in t], float)
        a = np.vstack([2 * a[0] - a[1], a, 2 * a[-1] - a[-2]])
        for i in range(1, len(a) - 2):
            for s in np.linspace(0, 1, n, endpoint=False): out.append(_cr(a[i - 1], a[i], a[i + 1], a[i + 2], s))
    out.append(np.array(p[-1][:2], float))
    return np.array(out)


def _cr(a, b, c, d, t):
    return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)


def spline(p, n=16):
    """Come sopra, in tre dimensioni."""
    a = np.array(p, float)
    a = np.vstack([2 * a[0] - a[1], a, 2 * a[-1] - a[-2]])
    out = [_cr(a[i - 1], a[i], a[i + 1], a[i + 2], s) for i in range(1, len(a) - 2) for s in np.linspace(0, 1, n, endpoint=False)]
    return np.array(out + [a[-2]])


def lungo(p, t):
    """Punto e direzione alla frazione t della lunghezza."""
    d = np.r_[0, np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))]
    s = np.clip(t, 0, 1) * d[-1]
    i = min(max(np.searchsorted(d, s) - 1, 0), len(p) - 2)
    f = (s - d[i]) / max(d[i + 1] - d[i], 1e-9)
    v = p[min(i + 2, len(p) - 1)] - p[max(i - 1, 0)]
    return p[i] * (1 - f) + p[i + 1] * f, v / np.linalg.norm(v)


def specchio(mezza):
    """Da metà contorno (x >= 0, dal picciolo alla punta) al contorno intero."""
    m = morbida(mezza)
    return np.vstack([m, (m * [-1, 1])[::-1][1:-1]])


def seghetta(c, n, quanto, giu=0.25):
    """Denti lungo il bordo, inclinati verso la punta."""
    d = np.r_[0, np.cumsum(np.linalg.norm(np.diff(c, axis=0), axis=1))]
    s = np.linspace(0, d[-1], n * 14)
    x, y = np.interp(s, d, c[:, 0]), np.interp(s, d, c[:, 1])
    tx, ty = np.gradient(x), np.gradient(y)
    l = np.hypot(tx, ty) + 1e-9
    f = (s / d[-1] * n) % 1
    dente = np.where(f < 1 - giu, f / (1 - giu), (1 - f) / giu)
    return np.c_[x + ty / l * dente * quanto, y - tx / l * dente * quanto]


# ---- foglie ----

class Specie:
    """Contorno e nervature diventano tre mappe: dove c'è foglia, nervature e bordo."""

    def __init__(self, nome, contorno, vene, buchi=(), lato=None, n=1400, spessore=1.0):
        self.nome = nome
        c = np.array(contorno)
        mi, ma = c.min(0), c.max(0)
        self.lato = lato or max(ma - mi) * 1.06
        self.zero = (mi + ma) / 2 - self.lato / 2
        g = n * 2
        px = lambda p: [tuple(q) for q in (np.array(p) - self.zero) / self.lato * g]
        forma = Image.new('L', (g, g)); d = ImageDraw.Draw(forma)
        d.polygon(px(c), fill=255)
        for b in buchi: d.polygon(px(b), fill=0)
        forma = forma.resize((n, n), Image.LANCZOS)
        ven = Image.new('L', (g, g)); d = ImageDraw.Draw(ven)
        for v in vene:
            p = np.array(px(v[0])); w0, w1 = v[1] * g / self.lato * spessore, v[2] * g / self.lato * spessore
            for i in range(len(p) - 1):
                w = w0 + (w1 - w0) * i / max(len(p) - 2, 1)
                d.line([tuple(p[i]), tuple(p[i + 1])], fill=255, width=max(1, round(w)))
                r = w / 2
                if r > 1: d.ellipse([p[i + 1][0] - r, p[i + 1][1] - r, p[i + 1][0] + r, p[i + 1][1] + r], fill=255)
        ven = ven.resize((n, n), Image.LANCZOS)
        A = lambda im: np.asarray(im, np.float32) / 255
        fine = A(ven.filter(ImageFilter.GaussianBlur(n / 900)))
        largo = A(ven.filter(ImageFilter.GaussianBlur(n / 70)))
        cuscino = 1 - largo / max(largo.max(), 1e-6)
        bordo = 1 - np.clip((A(forma.filter(ImageFilter.GaussianBlur(n / 130))) - 0.5) * 2, 0, 1)
        self.forma = A(forma)
        self.mappe = np.dstack([fine, cuscino, bordo, self.forma])
        self.maglie = []

    def immagine(self):
        n = self.forma.shape[0]
        im = bpy.data.images.new(self.nome, n, n, alpha=True, float_buffer=True, is_data=True)
        im.alpha_mode = 'CHANNEL_PACKED'
        im.pixels.foreach_set(self.mappe.astype(np.float32).ravel())  # riga 0 = y minima, come in Blender
        im.pack()
        return im

    def maglia(self, piega, seme, griglia=110):
        """Una lamina curvata da [piega](x, y, rnd) -> z o (x, y, z); si tengono solo le caselle dove c'è foglia."""
        g = griglia
        t = np.linspace(0, 1, g + 1)
        u, v = np.meshgrid(t, t)
        x, y = u * self.lato + self.zero[0], v * self.lato + self.zero[1]
        r = piega(x, y, random.Random(seme))
        X, Y, Z = r if isinstance(r, tuple) else (x, y, r)
        n = self.forma.shape[0]
        k = np.clip((t * n).astype(int), 0, n - 1)
        if not hasattr(self, 'largo'):
            self.largo = np.asarray(Image.fromarray((self.forma * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(n / g)), np.float32)
        ok = self.largo[np.ix_(k, k)] > 1.5
        ok = ok[:-1, :-1] | ok[1:, :-1] | ok[:-1, 1:] | ok[1:, 1:]
        i, j = np.nonzero(ok)
        a = i * (g + 1) + j
        facce = np.c_[a, a + 1, a + g + 2, a + g + 1]
        usati, nuovi = np.unique(facce, return_inverse=True)
        vert = np.c_[X.ravel(), Y.ravel(), Z.ravel()][usati]
        m = bpy.data.meshes.new(f'{self.nome}{seme}')
        m.from_pydata(vert.tolist(), [], nuovi.reshape(-1, 4).tolist())
        uv = m.uv_layers.new(name='UV')
        idx = np.empty(len(m.loops), int); m.loops.foreach_get('vertex_index', idx)
        uv.data.foreach_set('uv', np.c_[u.ravel(), v.ravel()][usati][idx].astype(np.float32).ravel())
        m.shade_smooth()
        self.maglie.append(m)
        return m


def rami(asse, quanti, angolo, lungh, w, da=0.12, a=0.95, curva=0.25, forma=None):
    """Nervature secondarie ai due lati di un asse, che si piegano verso la punta."""
    out = []
    asse = np.array(asse)
    for i in range(quanti):
        t = da + (a - da) * i / max(quanti - 1, 1)
        for s in (1, -1):
            p, d = lungo(asse, min(t + (0.02 if s > 0 else 0), 1))
            L = lungh * (forma(t) if forma else math.sin(math.pi * min(1, 0.18 + t * 0.8)))
            ang = math.atan2(d[1], d[0]) + s * math.radians(angolo)
            q = [p]
            for k in range(10):
                ang -= s * curva / 10
                q.append(q[-1] + np.array([math.cos(ang), math.sin(ang)]) * L / 10)
            out.append((q, w, w * 0.25))
    return out


def onde(x, y, r, q=0.03, f=5):
    a, b, c, d = (r.uniform(0, 6.3) for _ in range(4))
    return q * (np.sin(f * x + a) * np.cos(f * 0.8 * y + b) + 0.5 * np.sin(f * 2.1 * y + c + 2 * x) * np.cos(f * 1.9 * x + d))


# ---- materiali ----

def lin(h, a=1):
    h = h.lstrip('#')
    f = lambda c: c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
    return tuple(f(int(h[i:i + 2], 16) / 255) for i in (0, 2, 4)) + (a,)


class Nodi:
    def __init__(self, nome):
        self.m = bpy.data.materials.new(nome)
        self.m.use_nodes = True
        self.t = self.m.node_tree
        self.t.nodes.clear()

    def n(self, tipo, _p=None, **ing):
        x = self.t.nodes.new('ShaderNode' + tipo)
        for k, v in (_p or {}).items(): setattr(x, k, v)
        for k, v in ing.items(): self.metti(x.inputs[k.replace('_', ' ')], v)
        return x

    def metti(self, s, v):
        if isinstance(v, bpy.types.NodeSocket): self.t.links.new(v, s)
        else: s.default_value = v

    def mix(self, f, a, b):
        x = self.t.nodes.new('ShaderNodeMix'); x.data_type = 'RGBA'
        for i, v in ((0, f), (6, a), (7, b)): self.metti(x.inputs[i], v)
        return x.outputs[2]

    def mat(self, op, a, b=0.5, c=0.5, serra=False):
        x = self.t.nodes.new('ShaderNodeMath'); x.operation = op; x.use_clamp = serra
        for i, v in enumerate((a, b, c)): self.metti(x.inputs[i], v)
        return x.outputs[0]

    def scala(self, v, a, b, c=0.0, d=1.0):
        x = self.n('MapRange', Value=v); x.interpolation_type = 'SMOOTHSTEP'
        for k, w in zip(('From Min', 'From Max', 'To Min', 'To Max'), (a, b, c, d)): x.inputs[k].default_value = w
        return x.outputs[0]

    def misto(self, f, a, b):
        x = self.t.nodes.new('ShaderNodeMixShader')
        for i, v in enumerate((f, a, b)): self.metti(x.inputs[i], v)
        return x.outputs[0]

    def lontano(self, col):
        """La nebbia: un colore, oppure (None) trasparenza, che lascia vedere il fondo."""
        return (self.n('Emission', Color=lin(col)) if col else self.n('BsdfTransparent')).outputs[0]

    def fine(self, s, nebbia=None):
        """nebbia: (colore, vicino, lontano, massimo) lungo la profondità."""
        if nebbia:
            col, a, b, q = nebbia
            z = self.n('SeparateXYZ', Vector=self.n('NewGeometry').outputs['Position']).outputs['Y']
            f = self.scala(z, a, b, 0, q)
            # solo ciò che vede la camera sbiadisce: la luce non cambia
            f = self.mat('MULTIPLY', f, self.n('LightPath').outputs['Is Camera Ray'])
            s = self.misto(f, s, self.lontano(col))
        self.t.links.new(s, self.n('OutputMaterial').inputs['Surface'])
        return self.m


def mat_foglia(specie, scuro, chiaro, vena, bordo=None, luce=None, retro=None, lucido=0.42, passa=0.45, rilievo=0.5, rete=26,
               nebbia=None, coat=0.0, macchia=0.5, bordo_q=0.6, vena_q=0.8, vena_luce=0.0):
    k = Nodi('mat_' + specie.nome)
    uv = k.n('UVMap').outputs[0]
    tex = k.n('TexImage', {'image': specie.immagine(), 'extension': 'CLIP'}, Vector=uv)
    sep = k.n('SeparateColor', Color=tex.outputs['Color'])
    ven, cus, bor, alfa = sep.outputs[0], sep.outputs[1], sep.outputs[2], tex.outputs['Alpha']
    caso = k.n('ObjectInfo').outputs['Random']
    pos = k.n('TexCoord').outputs['Object']
    rum = k.n('TexNoise', {'noise_dimensions': '4D'}, Vector=pos, Scale=3.0, Detail=6.0, Roughness=0.6, W=k.mat('MULTIPLY', caso, 50.0)).outputs[0]
    f = k.mat('ADD', k.mat('MULTIPLY', k.scala(rum, 0.3, 0.7), macchia), k.mat('MULTIPLY', caso, 1 - macchia), serra=True)
    col = k.mix(f, lin(scuro), lin(chiaro))
    col = k.mix(k.mat('MULTIPLY', k.scala(cus, 0.35, 1), 0.35), col, k.mix(0.5, col, lin(scuro)))
    col = k.mix(k.mat('MULTIPLY', ven, vena_q), col, lin(vena))
    if bordo: col = k.mix(k.mat('MULTIPLY', k.scala(bor, 0.15, 1), bordo_q), col, lin(bordo))
    dietro = k.n('NewGeometry').outputs['Backfacing']
    if retro: col = k.mix(k.mat('MULTIPLY', dietro, 0.75), col, k.mix(k.mat('MULTIPLY', ven, 0.7), lin(retro), lin(vena)))
    vor = k.n('TexVoronoi', {'feature': 'DISTANCE_TO_EDGE'}, Vector=uv, Scale=rete * 1.9, Randomness=1.0).outputs['Distance']
    alto = k.mat('ADD', k.mat('MULTIPLY', cus, 1.0), k.mat('MULTIPLY', k.scala(vor, 0, 0.14), 0.022))
    alto = k.mat('SUBTRACT', alto, k.mat('MULTIPLY', ven, 0.35))
    alto = k.mat('ADD', alto, k.mat('MULTIPLY', k.n('TexNoise', Vector=pos, Scale=38.0, Detail=3.0).outputs[0], 0.05))
    urto = k.n('Bump', Height=alto, Strength=rilievo, Distance=0.05).outputs[0]
    ruv = k.scala(rum, 0.2, 0.8, lucido - 0.1, lucido + 0.12)
    p = k.n('BsdfPrincipled', Base_Color=col, Roughness=ruv, Normal=urto)
    p.inputs['Specular IOR Level'].default_value = 0.5
    p.inputs['Coat Weight'].default_value = coat
    p.inputs['Coat Roughness'].default_value = 0.22
    lum = k.mix(k.mat('MULTIPLY', ven, 0.75), lin(luce or chiaro), lin(vena if vena_luce else scuro))
    lum = k.mix(k.mat('MULTIPLY', k.scala(vor, 0.09, 0.0), 0.12), lum, lin(scuro))
    tr = k.n('BsdfTranslucent', Color=lum, Normal=urto)
    s = k.misto(passa, p.outputs[0], tr.outputs[0])
    s = k.misto(k.scala(alfa, 0.42, 0.58), k.n('BsdfTransparent').outputs[0], s)
    m = k.fine(s) if not nebbia else None
    if nebbia:
        # la nebbia non deve riempire la parte trasparente
        k2 = s.node
        col_n, a, b, q = nebbia
        z = k.n('SeparateXYZ', Vector=k.n('NewGeometry').outputs['Position']).outputs['Y']
        fn = k.mat('MULTIPLY', k.scala(z, a, b, 0, q), k.n('LightPath').outputs['Is Camera Ray'])
        dentro = k.misto(fn, k2.inputs[2].links[0].from_socket, k.lontano(col_n))
        k.metti(k2.inputs[2], dentro)
        m = k.fine(s)
    return m


def mat_fusto(nome, a, b, ruvido=0.6, scala=6.0, rilievo=0.4, allunga=0.18, nebbia=None, sotto=0.0):
    k = Nodi(nome)
    uv = k.n('TexCoord').outputs['UV']
    mp = k.n('Mapping', Vector=k.n('TexCoord').outputs['Object']); mp.inputs['Scale'].default_value = (1, 1, allunga)
    r = k.n('TexNoise', Vector=mp.outputs[0], Scale=scala * 3, Detail=8.0, Roughness=0.65).outputs[0]
    col = k.mix(k.scala(r, 0.32, 0.68), lin(a), lin(b))
    p = k.n('BsdfPrincipled', Base_Color=col, Roughness=ruvido, Normal=k.n('Bump', Height=r, Strength=rilievo, Distance=0.05).outputs[0])
    if sotto:
        p.inputs['Subsurface Weight'].default_value = sotto
        p.inputs['Subsurface Radius'].default_value = (0.08, 0.12, 0.03)
    return k.fine(p.outputs[0], nebbia)


def mat_petalo(nome, dentro, fuori, luce, ruvido=0.55, passa=0.5, vena=None, nebbia=None, asse='Y', da=0.0, a=1.0):
    """Sfuma lungo il petalo: [dentro] alla base, [fuori] in punta."""
    k = Nodi(nome)
    o = k.n('SeparateXYZ', Vector=k.n('TexCoord').outputs['Object'])
    f = k.scala(o.outputs[asse], da, a)
    col = k.mix(f, lin(dentro), lin(fuori))
    st = k.n('TexNoise', Vector=k.n('Mapping', Vector=k.n('TexCoord').outputs['Object'], Scale=(26, 2, 2)).outputs[0], Scale=1.6, Detail=4.0).outputs[0]
    if vena: col = k.mix(k.mat('MULTIPLY', k.scala(st, 0.5, 0.75), 0.6), col, lin(vena))
    u = k.n('Bump', Height=st, Strength=0.25, Distance=0.03).outputs[0]
    p = k.n('BsdfPrincipled', Base_Color=col, Roughness=ruvido, Normal=u)
    t = k.n('BsdfTranslucent', Color=k.mix(f, k.mix(0.5, lin(dentro), lin(luce)), lin(luce)), Normal=u)
    return k.fine(k.misto(passa, p.outputs[0], t.outputs[0]), nebbia)


def mat_luce(nome, col, forza):
    k = Nodi(nome)
    return k.fine(k.n('Emission', Color=lin(col), Strength=float(forza)).outputs[0])


# ---- oggetti ----

def oggetto(dati, mat=None, matrice=None, nome='o'):
    if mat and not dati.materials: dati.materials.append(mat)
    o = bpy.data.objects.new(nome, dati)
    if matrice is not None: o.matrix_world = matrice
    bpy.context.scene.collection.objects.link(o)
    return o


def verso(dove, punta, normale, scala=1.0, gira=0.0):
    """La foglia nasce in [dove], punta verso [punta] e mostra la faccia verso [normale]."""
    d = Vector(punta).normalized(); n = Vector(normale)
    n = (n - d * n.dot(d)).normalized()
    if gira: n = Matrix.Rotation(gira, 3, d) @ n
    x = d.cross(n)
    m = Matrix((x, d, n)).transposed().to_4x4()
    return Matrix.Translation(Vector(dove)) @ m @ Matrix.Scale(scala, 4)


def tubo(p, r0, r1=None, mat=None, tondo=6, raggi=None):
    """Un fusto che segue i punti, con raggio da r0 a r1 oppure dato punto per punto."""
    c = bpy.data.curves.new('tubo', 'CURVE'); c.dimensions = '3D'
    c.bevel_depth = 1.0; c.bevel_resolution = tondo; c.use_fill_caps = True
    s = c.splines.new('POLY'); s.points.add(len(p) - 1)
    r = raggi if raggi is not None else np.linspace(r0, r0 if r1 is None else r1, len(p))
    s.points.foreach_set('co', np.c_[p, np.ones(len(p))].astype(np.float32).ravel())
    s.points.foreach_set('radius', np.array(r, np.float32))
    s.use_smooth = True
    return oggetto(c, mat)


def fili(percorsi, raggio, mat=None, tondo=2, matrice=None):
    """Tanti fili in un oggetto solo; [raggio] è un numero o una coppia base-punta."""
    c = bpy.data.curves.new('fili', 'CURVE'); c.dimensions = '3D'
    c.bevel_depth = 1.0; c.bevel_resolution = tondo; c.use_fill_caps = True
    r0, r1 = raggio if isinstance(raggio, tuple) else (raggio, raggio)
    for p in percorsi:
        s = c.splines.new('POLY'); s.points.add(len(p) - 1)
        s.points.foreach_set('co', np.c_[p, np.ones(len(p))].astype(np.float32).ravel())
        s.points.foreach_set('radius', np.linspace(r0, r1, len(p)).astype(np.float32))
        s.use_smooth = True
    return oggetto(c, mat, matrice)


def superficie(f, nu, nv, mat=None, matrice=None, nome='sup'):
    """Superficie parametrica f(u, v) -> xyz con u, v in [0, 1]; f lavora su matrici."""
    m = maglia_di(f, nu, nv, nome)
    return oggetto(m, mat, matrice)


def maglia_di(f, nu, nv, nome='sup'):
    u, v = np.meshgrid(np.linspace(0, 1, nu + 1), np.linspace(0, 1, nv + 1))
    X, Y, Z = f(u, v)
    i, j = np.meshgrid(np.arange(nv), np.arange(nu), indexing='ij')
    a = (i * (nu + 1) + j).ravel()
    m = bpy.data.meshes.new(nome)
    m.from_pydata(np.c_[X.ravel(), Y.ravel(), Z.ravel()].tolist(), [], np.c_[a, a + 1, a + nu + 2, a + nu + 1].tolist())
    uv = m.uv_layers.new(name='UV')
    idx = np.empty(len(m.loops), int); m.loops.foreach_get('vertex_index', idx)
    uv.data.foreach_set('uv', np.c_[u.ravel(), v.ravel()][idx].astype(np.float32).ravel())
    m.shade_smooth()
    return m


def palla(rx, ry=None, rz=None, n=32):
    ry, rz = ry or rx, rz or rx
    return maglia_di(lambda u, v: (rx * np.sin(np.pi * v) * np.cos(2 * np.pi * u), ry * np.sin(np.pi * v) * np.sin(2 * np.pi * u), -rz * np.cos(np.pi * v)), n, n // 2, 'palla')


def attorno(p, raggio, giri, fase=0.0, da=0.0, a=1.0, n=400, stretto=None):
    """Una spirale che si avvolge attorno a un altro fusto."""
    out = []
    for i in range(n):
        t = da + (a - da) * i / (n - 1)
        q, d = lungo(p, t)
        d = Vector(d); x = d.cross(Vector((0, 1, 0))).normalized(); y = d.cross(x)
        w = fase + giri * 2 * math.pi * t
        r = raggio * (stretto(t) if stretto else 1)
        out.append(np.array(Vector(q) + (x * math.cos(w) + y * math.sin(w)) * r))
    return np.array(out)


def viticcio(da, verso_, lung, giri, r, mat, spesso=0.018, seme=0, piano=0.5):
    """Prima dritto, poi una molla che si stringe."""
    R = random.Random(seme)
    d = Vector(verso_).normalized()
    x = d.cross(Vector((R.uniform(-.3, .3), 1, R.uniform(-.3, .3)))).normalized(); y = d.cross(x)
    p = []
    for i in range(260):
        t = i / 259
        q = Vector(da) + d * lung * (t if t < piano else piano + (t - piano) * 0.75) + x * 0.16 * lung * math.sin(t * 3) + Vector((0, 0, -0.12 * lung * t * t))
        s = max(0, (t - piano * 0.75) / (1 - piano * 0.75))
        w = giri * 2 * math.pi * s ** 1.15
        rr = r * min(1, s * 5) * (1 - 0.55 * s)
        p.append(np.array(q + x * (math.cos(w) - 1) * rr + y * math.sin(w) * rr))
    return tubo(np.array(p), spesso, spesso * 0.45, mat, 4)


# ---- luce e resa ----

def lampada(tipo, dove, verso_, forza, col='#ffffff', lato=2.0, lato2=None):
    l = bpy.data.lights.new('l', tipo); l.energy = forza; l.color = lin(col)[:3]
    if tipo == 'AREA':
        l.size = lato
        if lato2: l.shape = 'RECTANGLE'; l.size_y = lato2
    if tipo == 'SUN': l.angle = math.radians(lato)
    if tipo == 'SPOT': l.spot_size = math.radians(lato); l.spot_blend = 0.8; l.shadow_soft_size = 0.3
    o = bpy.data.objects.new('l', l); o.location = dove
    o.rotation_euler = (Vector(verso_) - Vector(dove)).to_track_quat('-Z', 'Y').to_euler()
    bpy.context.scene.collection.objects.link(o)
    o.visible_camera = False
    return o


def mondo(sopra, sotto, forza=1.0):
    w = bpy.data.worlds.new('m'); bpy.context.scene.world = w
    w.use_nodes = True
    t = w.node_tree; t.nodes.clear()
    g = t.nodes.new('ShaderNodeTexCoord'); s = t.nodes.new('ShaderNodeSeparateXYZ'); t.links.new(g.outputs['Generated'], s.inputs[0])
    r = t.nodes.new('ShaderNodeMapRange'); r.inputs[1].default_value = -0.7; r.inputs[2].default_value = 0.8; t.links.new(s.outputs[2], r.inputs[0])
    m = t.nodes.new('ShaderNodeMix'); m.data_type = 'RGBA'; t.links.new(r.outputs[0], m.inputs[0])
    m.inputs[6].default_value = lin(sotto); m.inputs[7].default_value = lin(sopra)
    b = t.nodes.new('ShaderNodeBackground'); b.inputs[1].default_value = forza; t.links.new(m.outputs[2], b.inputs[0])
    o = t.nodes.new('ShaderNodeOutputWorld'); t.links.new(b.outputs[0], o.inputs[0])


def camera(dove=(0, -24, 0), guarda=(0, 0, 0), fuoco=None, apertura=0.0, alta=ALTA):
    """Una focale tale che a y = 0 si vedano [alta] unità in altezza."""
    c = bpy.data.cameras.new('c'); o = bpy.data.objects.new('c', c)
    o.location = dove
    o.rotation_euler = (Vector(guarda) - Vector(dove)).to_track_quat('-Z', 'Y').to_euler()
    c.sensor_fit = 'VERTICAL'; c.sensor_height = 36
    c.lens = 36 * (Vector(guarda) - Vector(dove)).length / alta
    if apertura:
        c.dof.use_dof = True
        c.dof.focus_distance = fuoco if fuoco else (Vector(guarda) - Vector(dove)).length
        c.dof.aperture_fstop = c.lens / 1000 / (2 * apertura)  # apertura = raggio della lente in unità di scena
    bpy.context.scene.collection.objects.link(o)
    bpy.context.scene.camera = o
    return o


def rendi(file, alto=800, campioni=32, fili=2, esposizione=0.0, look='AgX - Medium High Contrast', vista='AgX', ritaglio=None, sposta=0.0):
    """sposta: quanto va a destra tutta la scena, per lasciare libero lo spazio dei nomi."""
    s = bpy.context.scene
    s.render.engine = 'CYCLES'
    s.cycles.device = 'CPU'
    s.cycles.samples = campioni; s.cycles.use_adaptive_sampling = True; s.cycles.adaptive_threshold = 0.02
    s.cycles.use_denoising = True; s.cycles.denoiser = 'OPENIMAGEDENOISE'
    s.cycles.max_bounces = 8; s.cycles.transparent_max_bounces = 24
    s.cycles.transmission_bounces = 6; s.cycles.diffuse_bounces = 3; s.cycles.glossy_bounces = 2
    s.cycles.sample_clamp_indirect = 6
    s.cycles.caustics_reflective = s.cycles.caustics_refractive = False
    s.render.threads_mode = 'FIXED'; s.render.threads = fili
    s.render.film_transparent = True
    s.render.resolution_x, s.render.resolution_y = round(alto * LARGA / ALTA), alto
    s.render.image_settings.file_format = 'PNG'; s.render.image_settings.color_mode = 'RGBA'; s.render.image_settings.color_depth = '16'
    s.view_settings.view_transform = vista
    s.camera.data.shift_x = -sposta / ALTA
    if vista == 'AgX': s.view_settings.look = look
    s.view_settings.exposure = esposizione
    if ritaglio:  # x0, x1, y0, y1 da 0 a 1, per guardare da vicino
        s.render.use_border = s.render.use_crop_to_border = True
        s.render.border_min_x, s.render.border_max_x, s.render.border_min_y, s.render.border_max_y = ritaglio
    s.render.filepath = file
    bpy.ops.render.render(write_still=True)
