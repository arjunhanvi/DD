"""
DDTube motion assets: the star used by the loading indicator, and the extruded
letters of the opening animation.

The letters are the outlines of the word "DDTube" in League Gothic (OFL 1.1), in the
same proportions as the lockup made by make_brand.py. Only these outlines ship, as
artwork; the font file does not.

Run from the repository root:  python tools/make_intro_assets.py
"""
import math
import os
import struct

import numpy as np
from PIL import Image, ImageDraw
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.ttLib import TTFont
from shapely import constrained_delaunay_triangles
from shapely.geometry import Polygon

FONT = os.path.join('tools', 'brand', 'fonts', 'LeagueGothic-Regular.ttf')
RES = os.path.join('smarttubetv', 'src', 'main', 'res')
YELLOW = (255, 204, 0, 255)

# ---------------------------------------------------------------- loading star
SIZE, SS = 192, 4
c = SIZE * SS / 2
outer = c * 0.98
pts = []
for i in range(10):
    r = outer if i % 2 == 0 else outer * 0.382
    a = math.radians(-90 + i * 36)
    pts.append((c + r * math.cos(a), c + r * math.sin(a)))
img = Image.new('RGBA', (SIZE * SS, SIZE * SS), YELLOW[:3] + (0,))
ImageDraw.Draw(img).polygon(pts, fill=YELLOW)
folder = os.path.join(RES, 'drawable-nodpi')
os.makedirs(folder, exist_ok=True)
img.resize((SIZE, SIZE), Image.LANCZOS).save(os.path.join(folder, 'ddtube_star.png'), optimize=True)

# ---------------------------------------------------------------- letters
font = TTFont(FONT)
glyphs, cmap = font.getGlyphSet(), font.getBestCmap()
scale = 0.62 / font['head'].unitsPerEm      # make_brand.lockup(): text size 0.62 of the height
CURVE_STEPS = 10
DEPTH = 0.055                               # half the thickness


def contours(name):
    pen = DecomposingRecordingPen(glyphs)
    glyphs[name].draw(pen)
    out, cur = [], []
    for op, args in pen.value:
        if op == 'moveTo':
            cur = [args[0]]
        elif op == 'lineTo':
            cur.append(args[0])
        elif op == 'qCurveTo':
            off, end = list(args[:-1]), args[-1]
            for k, ctrl in enumerate(off):
                p0 = cur[-1]
                p2 = end if k == len(off) - 1 else ((ctrl[0] + off[k + 1][0]) / 2, (ctrl[1] + off[k + 1][1]) / 2)
                for s in range(1, CURVE_STEPS + 1):
                    t = s / CURVE_STEPS
                    cur.append(tuple((1 - t) ** 2 * p0[j] + 2 * t * (1 - t) * ctrl[j] + t * t * p2[j] for j in (0, 1)))
        elif op == 'curveTo':
            p0, (p1, p2, p3) = cur[-1], args
            for s in range(1, CURVE_STEPS + 1):
                t = s / CURVE_STEPS
                cur.append(tuple((1 - t) ** 3 * p0[j] + 3 * t * (1 - t) ** 2 * p1[j]
                                 + 3 * t * t * (1 - t) * p2[j] + t ** 3 * p3[j] for j in (0, 1)))
        elif op in ('closePath', 'endPath'):
            clean = [p for k, p in enumerate(cur) if p != cur[k - 1]]
            out.append(clean)
    return out


letters, x = [], 0.0
for ch in 'DDTube':
    name = cmap[ord(ch)]
    rings = [[(px * scale + x, py * scale) for px, py in ring] for ring in contours(name)]
    letters.append(rings)
    x += glyphs[name].width * scale
allp = np.array([p for rings in letters for ring in rings for p in ring])
lo, hi = allp.min(0), allp.max(0)
tw, th = hi - lo
total = 0.60 + 0.16 + tw
dx, dy = -total / 2 + 0.60 + 0.16 - lo[0], -th / 2 - lo[1]

data = struct.pack('<h', len(letters))
for rings in letters:
    rings = [[(px + dx, py + dy) for px, py in ring] for ring in rings]
    polys = sorted((Polygon(r) for r in rings), key=lambda p: -p.area)
    shape = polys[0]
    for hole in polys[1:]:
        shape = shape.difference(hole)
    verts = []
    for tri in constrained_delaunay_triangles(shape).geoms:
        p = list(tri.exterior.coords)[:3]
        if (p[1][0] - p[0][0]) * (p[2][1] - p[0][1]) - (p[1][1] - p[0][1]) * (p[2][0] - p[0][0]) < 0:
            p.reverse()
        verts += [(px, py, DEPTH, 0, 0, 1) for px, py in p]
        verts += [(px, py, -DEPTH, 0, 0, -1) for px, py in reversed(p)]
    for ring in [shape.exterior] + list(shape.interiors):
        r = list(ring.coords)[:-1]
        ccw = ring.is_ccw
        solid_left = ccw if ring is shape.exterior else not ccw
        if not solid_left:
            r.reverse()
        for k in range(len(r)):
            a, b = r[k - 1], r[k]
            ex, ey = b[0] - a[0], b[1] - a[1]
            n = math.hypot(ex, ey)
            if n < 1e-9:
                continue
            nx, ny = ey / n, -ex / n
            q = [(a, DEPTH), (a, -DEPTH), (b, -DEPTH), (a, DEPTH), (b, -DEPTH), (b, DEPTH)]
            verts += [(p[0], p[1], z, nx, ny, 0) for p, z in q]
    cx = (shape.bounds[0] + shape.bounds[2]) / 2
    data += struct.pack('<hh', round(cx * 10000), len(verts))
    for v in verts:
        data += struct.pack('<6h', *(round(f * 10000) for f in v))
path = os.path.join(RES, 'raw', 'ddtube_wordmark_mesh.bin')
with open(path, 'wb') as f:
    f.write(data)
print('letters %.3f x %.3f, star x %.4f, %d bytes' % (tw, th, -total / 2 + 0.30, len(data)))
