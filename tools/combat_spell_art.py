"""Build the combat spell icons, radiant effect textures, and faceted OBJ models."""
import argparse
import json
import math
from pathlib import Path

from PIL import Image, ImageColor

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/aether_spellbooks'
LOADER = 'neoforge' if (ROOT / 'src/main/resources/META-INF/neoforge.mods.toml').exists() else 'forge'


def rgb(hex_value):
    return ImageColor.getrgb('#' + hex_value)


def glyph(edge, center, colors, rows):
    """Each character is a pixel. Only the background is shaded by distance."""
    image = Image.new('RGBA', (16, 16))
    assert len(rows) == 16
    for y, row in enumerate(rows):
        assert len(row) <= 16, row
        for x, mark in enumerate(row.ljust(16, '.')):
            if mark == '.':
                t = min(1, math.hypot(x - 7.5, y - 7.5) / 10)
                rim = 0.78 if x in [0, 15] or y in [0, 15] else 1
                color = tuple(round((a * t + b * (1 - t)) * rim) for a, b in zip(rgb(edge), rgb(center)))
            else:
                color = rgb(colors[mark])
            image.putpixel((x, y), color + (255,))
    return image


BRIAR = dict(k='162832', v='244638', s='356d43', m='5aac50', g='a5dc60', l='e8ff95',
             w='fffbd7', i='ffda8f', t='ee9860', a='b45549', r='723144', p='37202e')
GOLD = dict(k='613318', s='a25920', a='d98929', g='ffc950', y='ffe891', w='fffddc',
            b='f7d560', c='fff7be', v='c47c24', l='fffbe0')
RED = dict(k='360d31', d='741337', r='c91a3e', p='fc3751', o='ff765b',
           h='ffb285', w='fff1ca', s='c04f77', m='ff85ae', b='842d51')

ICONS = {
    'thorn_shard': glyph('10382f', '619249', BRIAR, [
        '................',
        '...g........pwi.',
        '..........pwwip.',
        '.......ppwiiitp.',
        '......pwiittap..',
        '..l..pwitatrap..',
        '.mg.pwtarrpap...',
        '..lggtirap.ap.g.',
        '.vmllgarp..p....',
        '.smlglgsp..g....',
        'vsmlssggmmv..l..',
        '.sgsvvvsmmgms...',
        'mgv..g...vvsmm..',
        'g..gm..l.....v..',
        '..m...s.........',
        '................',
    ]),
    'holy_halo': glyph('55280d', 'c57b24', GOLD, [
        '................',
        '.....y.....w....',
        '...........w....',
        '...a..agyywwwy..',
        '....gywwwywwwyg.',
        '..aywwgask.kkywa',
        '.aywgsk..y...gwa',
        '.ywgk...ywy.aygk',
        'awgk...ywy.aywk.',
        'gwyk...wy.aywg..',
        'ywagk..saywwg..y',
        '.gwyggywwwga....',
        '..ayywyggak.....',
        '...kawaak...a...',
        '.....y..........',
        '................',
    ]),
    'thorn_slash': glyph('132f29', '5b8846', BRIAR, [
        '................',
        '.........w......',
        '....g...wi...il.',
        '.......itp..wia.',
        '...w..ita.pwta..',
        '..wi..iarpttap..',
        '..itppiirittag..',
        '..itrratrraml..w',
        '..partaavmlg..wl',
        '...arprsglg..ilg',
        '....vsglgglgllg.',
        '...vggllgmmggs..',
        '..mllgmsvsss..g.',
        '.lgmsv....v.....',
        'ms....g.........',
        '................',
    ]),
    'crimson_bolt': glyph('340b28', 'ae2445', RED, [
        '................',
        '...........ppoh.',
        '...p.....rpohww.',
        '.......drpowwhp.',
        '......drohwhhpk.',
        '..m..drpwhooprd.',
        '....drpwwooprd..',
        '...drohhopprdk..',
        '...ppwmoprrdk.m.',
        '...rpooprdkk..s.',
        '..rdprrdd..p....',
        '.p.drdkd..rp....',
        '..rdd.sp.pr..p..',
        '.pd..r..d.......',
        'd..p............',
        '................',
    ]),
}

# UV swatches, four texels across:
# 0: briar horn/wine-red, 1: emerald vine/sap,
# 2: blood crystal, 3: dark garnet,
# 4: sunlit sacred gold, 5: pure golden-white radiance.
SWATCHES = [
    '3b2330 733238 ab5043 da7246 f3a264 ffd984 fff2b2 fffce3',
    '102f31 154637 226044 398246 65b44d abda57 e3ff84 fffaca',
    '340e2c 6c1238 ad0b35 e5193a ff3346 ff7670 ffbea0 fff4c7',
    '270f27 4f1237 862047 b93559 e84a68 ff809b ffd0bf fff1db',
    '7a3d0a b66a16 e49a22 ffbe33 ffd75a ffeb8c fff7c4 fffff4',
    'c28b22 e8b538 ffd85e ffeb8f fff6be fffad9 fffef0 ffffff',
]


def atlas():
    image = Image.new('RGBA', (32, 32))
    for row, colors in enumerate(SWATCHES):
        for col, shade in enumerate(colors.split()):
            base = rgb(shade)
            for i in range(4):
                for j in range(4):
                    offset = 8 if i == 0 and j < 3 else -7 if j == 3 else 0
                    image.putpixel((col * 4 + i, row * 4 + j), tuple(max(0, min(255, c + offset)) for c in base) + (255,))
    return image


class Mesh:
    def __init__(self):
        self.lines = ['mtllib combat_spells.mtl', 'usemtl combat', 's off']
        self.vertices = {}
        self.uvs = {}

    def index(self, key, table, prefix):
        if key not in table:
            table[key] = len(table) + 1
            self.lines.append(prefix + ' ' + ' '.join(f'{v:.6f}' for v in key))
        return table[key]

    def face(self, points, row, col):
        corners = []
        for p, (u, v) in zip(points, [(0.3, 0.3), (3.7, 0.3), (3.7, 3.7), (0.3, 3.7)]):
            vi = self.index(tuple(round(c, 6) for c in p), self.vertices, 'v')
            uv = ((4 * col + u) / 32, 1 - (4 * row + v) / 32)
            ti = self.index(uv, self.uvs, 'vt')
            corners.append(f'{vi}/{ti}')
        self.lines.append('f ' + ' '.join(corners))

    def text(self):
        return '\n'.join(self.lines) + '\n'

    def blade(self, name, roll, sections, sides, row):
        """Sweep a faceted blade along +Z. A section gives z, center x/y, radii and face colours."""
        self.lines.append('g ' + name)
        rings = []
        for z, x, y, w, h, _ in sections:
            ring = []
            for i in range(sides):
                a = math.tau * i / sides
                px, py = x + w * math.cos(a), y + h * math.sin(a)
                ring.append((px * math.cos(roll) - py * math.sin(roll), px * math.sin(roll) + py * math.cos(roll), z))
            rings.append(ring)
        for (a, b, section) in zip(rings, rings[1:], sections):
            for i in range(sides):
                j = (i + 1) % sides
                face = [a[i], a[j], b[j], b[i]]
                if a[i] == a[j]:
                    face.pop(0)
                if b[i] == b[j]:
                    face.pop()
                self.face(face, row, int(section[-1][i]))


def thorn():
    """Sleek venomous briar thorn dart: deep emerald stem into a glowing lime-ivory razor tip with dark woody barbs."""
    mesh = Mesh()
    mesh.blade('thorn_tip', 0.12, [
        (-0.34, 0, 0, 0, 0, '010101'),
        (-0.14, 0, 0, 0.068, 0.068, '122121'),
        (0.08, 0, 0, 0.062, 0.062, '345344'),
        (0.26, 0, 0, 0.036, 0.036, '567566'),
        (0.48, 0, 0, 0, 0, ''),
    ], 6, 1)
    for i in range(3):
        a = i * math.tau / 3 + 0.2
        mesh.blade(f'barb_{i}', a, [
            (-0.32, 0, 0.115, 0, 0, '0102'),
            (-0.14, 0, 0.082, 0.034, 0.024, '1210'),
            (0.05, 0, 0.044, 0.020, 0.018, '2312'),
            (0.16, 0, 0.024, 0, 0, ''),
        ], 4, 0)
        mesh.blade(f'spine_{i}', a + 1.05, [
            (-0.08, 0, 0.095, 0, 0, '5645'),
            (0.03, 0, 0.060, 0.022, 0.020, '6756'),
            (0.14, 0, 0.026, 0, 0, ''),
        ], 4, 1)
    return mesh


def crimson():
    """Sleek vampiric ruby lance with three swept-back garnet fins."""
    mesh = Mesh()
    mesh.blade('heart', 0, [
        (-0.36, 0, 0, 0, 0, '320123'),
        (-0.10, 0, 0, 0.082, 0.082, '542134'),
        (0.10, 0, 0, 0.096, 0.096, '764245'),
        (0.28, 0, 0, 0.058, 0.058, '775356'),
        (0.48, 0, 0, 0, 0, ''),
    ], 6, 2)
    for i in range(3):
        a = i * math.tau / 3
        mesh.blade(f'fin_{i}', a, [
            (-0.42, 0.025, 0.06, 0, 0, '3201'),
            (-0.18, 0.012, 0.145, 0.030, 0.022, '4312'),
            (0.02, -0.008, 0.158, 0.034, 0.028, '6423'),
            (0.22, -0.022, 0.098, 0.020, 0.018, '7534'),
            (0.34, -0.028, 0.045, 0, 0, ''),
        ], 4, 3)
    return mesh


def halo():
    """Razor-thin Golden Order discus: beveled double light-gold rings + 4 swept blade vanes."""
    mesh = Mesh()
    for name, count, profile, row in [
        # Razor outer cutting ring (radius ~0.58, sharp beveled edge)
        ('outer_ring', 36, [
            (0.585, 0.000, 7), (0.555, 0.020, 6), (0.500, 0.024, 5),
            (0.455, 0.008, 4), (0.455, -0.008, 3), (0.500, -0.024, 5), (0.555, -0.020, 6),
        ], 4),
        # Fine concentric inner golden filigree ring
        ('inner_ring', 28, [
            (0.355, 0.000, 6), (0.335, 0.014, 5), (0.312, 0.000, 4), (0.335, -0.014, 5),
        ], 5),
    ]:
        mesh.lines.append('g ' + name)

        def point(i, j):
            radius, y, _ = profile[j]
            a = i * math.tau / count
            return math.sin(a) * radius, y, math.cos(a) * radius

        for i in range(count):
            for j, (_, _, color) in enumerate(profile):
                k = (j + 1) % len(profile)
                shade = min(7, max(2, color + (1 if i % 9 in (0, 1) else 0)))
                mesh.face([point(i, j), point(i + 1, j), point(i + 1, k), point(i, k)], row, shade)

    # Four sleek swept golden-white blade vanes + delicate inner spokes connecting the two rings.
    for n in range(4):
        a = math.pi * 0.5 * n

        def rot(x, y, z):
            return (x * math.cos(a) + z * math.sin(a), y, z * math.cos(a) - x * math.sin(a))

        # Tangentially swept radiant blade vane hugging the outer rim
        mesh.lines.append(f'g vane_{n}')
        p = [
            rot(-0.04, 0.0, 0.53),
            rot(0.16, 0.0, 0.65),
            rot(0.28, 0.0, 0.50),
            rot(0.06, 0.0, 0.48),
        ]
        top = rot(0.11, 0.026, 0.55)
        bot = rot(0.11, -0.026, 0.55)
        for i in range(4):
            j = (i + 1) % 4
            mesh.face([p[i], p[j], top], 5, 7 if i < 2 else 5)
            mesh.face([p[j], p[i], bot], 5, 6 if i < 2 else 4)

        # Crisp cardinal spoke bridging inner ring (0.34) to outer ring (0.48)
        mesh.lines.append(f'g spoke_{n}')
        s = [
            rot(-0.028, 0.0, 0.34),
            rot(0.000, 0.0, 0.49),
            rot(0.028, 0.0, 0.34),
            rot(0.000, 0.0, 0.31),
        ]
        st = rot(0.0, 0.020, 0.41)
        sb = rot(0.0, -0.020, 0.41)
        for i in range(4):
            j = (i + 1) % 4
            mesh.face([s[i], s[j], st], 5, 7)
            mesh.face([s[j], s[i], sb], 5, 6)
    return mesh


def holy_halo_disc():
    """64x64 luminous Golden Order discus texture: blazing white-gold rim, inner ring, 4-point sacred geometry."""
    size = 64
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    cx = cy = (size - 1) / 2.0
    max_r = size / 2.0 - 1.0
    for y in range(size):
        for x in range(size):
            dx = (x - cx) / max_r
            dy = (y - cy) / max_r
            r = math.hypot(dx, dy)
            if r > 1.0:
                continue
            ang = math.atan2(dy, dx)

            # Outer razor cutting ring (r ~ 0.80) + soft outer corona
            outer = math.exp(-((r - 0.80) / 0.075) ** 2)
            corona = math.exp(-((r - 0.84) / 0.14) ** 2) * 0.45
            # Inner sacred concentric ring (r ~ 0.50)
            inner = math.exp(-((r - 0.50) / 0.055) ** 2) * 0.85
            # Translucent golden energy band between inner and outer rings
            band = 0.20 * math.exp(-((r - 0.66) / 0.16) ** 2) if 0.46 < r < 0.84 else 0.0
            # Four cardinal sacred rays & subtle rotated diamond intersections (Golden Order motif)
            cross_ang = abs(math.sin(2.0 * ang))
            rays = math.exp(-(cross_ang / 0.09) ** 2) * (0.65 if 0.36 < r < 0.86 else 0.0)
            # Four diagonal crescent highlights along the outer cutting blade
            sweeps = max(0.0, math.cos(4.0 * ang - 0.6)) ** 3 * math.exp(-((r - 0.83) / 0.065) ** 2) * 0.55
            # Tiny golden center star glint
            center_glint = math.exp(-(r / 0.11) ** 2) * 0.45

            intensity = min(1.0, outer + corona + inner + band + rays + sweeps + center_glint)
            if intensity < 0.03:
                continue

            # Color ramp: deep sacred gold -> sunlit gold -> incandescent white-gold core
            if intensity > 0.78:
                t = (intensity - 0.78) / 0.22
                cr = 255
                cg = round(235 + 20 * t)
                cb = round(140 + 108 * t)
            elif intensity > 0.38:
                t = (intensity - 0.38) / 0.40
                cr = 255
                cg = round(182 + 53 * t)
                cb = round(42 + 98 * t)
            else:
                t = intensity / 0.38
                cr = round(220 + 35 * t)
                cg = round(130 + 52 * t)
                cb = round(20 + 22 * t)
            ca = round(255 * min(1.0, intensity * 1.05))
            img.putpixel((x, y), (cr, cg, cb, ca))
    return img


def thorn_arc():
    """128x64 razor venomous briar slash wave: blazing serrated edge, braided dark-briar spine, high-speed sweeping wind ribbons."""
    w, h = 128, 64
    texture = Image.new('RGBA', (w, h), (0, 0, 0, 0))

    def clamp01(val):
        return 0.0 if val < 0.0 else 1.0 if val > 1.0 else val

    def smoothstep(edge0, edge1, val):
        t = clamp01((val - edge0) / (edge1 - edge0))
        return t * t * (3.0 - 2.0 * t)

    def mix_rgb(c0, c1, t):
        t = clamp01(t)
        return (
            c0[0] + (c1[0] - c0[0]) * t,
            c0[1] + (c1[1] - c0[1]) * t,
            c0[2] + (c1[2] - c0[2]) * t,
        )

    c_white = (255.0, 255.0, 236.0)
    c_lime_hot = (224.0, 255.0, 122.0)
    c_lime = (130.0, 236.0, 68.0)
    c_emerald = (38.0, 178.0, 86.0)
    c_forest = (20.0, 94.0, 56.0)
    c_deep = (10.0, 40.0, 32.0)
    c_thorn_wine = (118.0, 34.0, 56.0)
    c_thorn_warm = (232.0, 134.0, 88.0)

    # Organic outer briar-thorn fin silhouettes sweeping smoothly backward off the main razor rim.
    outer_teeth = [
        (0.30, 0.075, 0.052),
        (0.47, 0.085, 0.062),
        (0.64, 0.078, 0.058),
        (0.79, 0.088, 0.064),
        (0.90, 0.058, 0.040),
    ]

    for x in range(w):
        # u = 0 is the trailing wispy tail, u = 1 is the razor leading blade tip.
        u = (x + 0.5) / w
        tail_env = smoothstep(0.0, 0.24, u)
        tip_env = smoothstep(1.0, 0.91, u)
        u_env = tail_env * tip_env
        lead = smoothstep(0.10, 0.86, u)

        # Crescent tip converges sharply toward the outer edge as u -> 1.
        tip_pull = 1.0 - 0.58 * smoothstep(0.74, 1.0, u)

        # Smooth, unbroken main cutting edge contour (no vertical discontinuity).
        edge_y = 0.085 + 0.022 * (1.0 - lead) + 0.005 * math.sin(u * 19.0 + 0.4)

        # Independent swept thorn fins protruding outward above edge_y (never perturbing the main blade's v_rel).
        fin_height = 0.0
        fin_peak = 0.0
        for tu, tw, th in outer_teeth:
            # Asymmetrical rose-thorn curve: rises smoothly on the leading side (dt < 0), sweeps gracefully backward (dt > 0).
            dt = (tu - u) / tw
            if -0.28 < dt < 1.0:
                if dt < 0.0:
                    prof = smoothstep(-0.28, 0.0, dt) ** 1.3
                else:
                    prof = (1.0 - dt) ** 2.1
                if prof * th > fin_height:
                    fin_height = prof * th
                    fin_peak = prof

        # Two slender braided dark-emerald vine strands hugging just inside the glowing edge.
        vine_a = (0.23 + 0.046 * math.sin(u * 13.5 + 0.2) + 0.011 * math.sin(u * 31.0)) * tip_pull
        vine_b = (0.31 - 0.042 * math.sin(u * 13.5 + 1.8) + 0.009 * math.cos(u * 27.0)) * tip_pull

        # Sweeping translucent speed-ribbons fanning smoothly across the blade wake.
        ribbon1_v = (0.39 + 0.042 * math.sin(u * 8.5 - 0.3) + 0.08 * (1.0 - lead)) * tip_pull
        ribbon2_v = (0.56 + 0.056 * math.sin(u * 11.0 + 1.3) + 0.10 * (1.0 - lead)) * tip_pull
        ribbon3_v = (0.74 + 0.048 * math.cos(u * 9.5 - 0.8) + 0.07 * (1.0 - lead)) * tip_pull

        for y in range(h):
            v = (y + 0.5) / h
            v_rel = v - edge_y

            # 0. Swept outer briar-thorn fin protruding outward above the smooth blade rim.
            fin_mask = 0.0
            if fin_height > 0.004 and v < edge_y + 0.035:
                v_above = edge_y - v
                if v_above >= -0.025 and v_above <= fin_height + 0.015:
                    fin_mask = smoothstep(fin_height + 0.012, fin_height * 0.15, v_above) * smoothstep(-0.025, 0.012, v_above)

            if v_rel < -0.025 and fin_mask < 0.02:
                continue

            outer_clip = smoothstep(-0.018, 0.015, v_rel)
            v_scaled = max(0.0, v_rel) / max(0.32, tip_pull)

            # 1. Razor blazing outer edge + bright venom rim halo (strictly smooth along the arc).
            rim_core = math.exp(-((v_rel - 0.026) / 0.030) ** 2) * (0.74 + 0.38 * lead) * outer_clip
            rim_halo = math.exp(-((v_rel - 0.095) / 0.110) ** 2) * (0.56 + 0.36 * lead) * outer_clip

            # 2. Silky high-speed swept emerald body with sheared airflow streaks.
            u_shear = u + v * 0.22
            flow1 = 0.5 + 0.5 * math.sin(v * 30.0 + math.sin(u_shear * 10.0) * 1.9 + u_shear * 7.5)
            flow2 = 0.5 + 0.5 * math.sin(v * 52.0 - u_shear * 14.0 + math.cos(u * 16.0) * 1.3)
            body_depth = math.exp(-max(0.0, v_scaled - 0.04) * (1.75 + 0.90 * (1.0 - lead)))
            inner_fade = smoothstep(0.98, 0.60, v)
            body = body_depth * inner_fade * (0.36 + 0.64 * (flow1 ** 1.3) * (0.55 + 0.45 * flow2)) * outer_clip

            # 3. Sleek glowing speed ribbons tearing back into the trailing wake.
            r1 = math.exp(-((v - ribbon1_v) / 0.036) ** 2) * (0.60 + 0.40 * flow1) * smoothstep(0.03, 0.22, u)
            r2 = math.exp(-((v - ribbon2_v) / 0.042) ** 2) * (0.50 + 0.50 * flow2) * smoothstep(0.02, 0.28, u) * smoothstep(0.96, 0.64, u)
            r3 = math.exp(-((v - ribbon3_v) / 0.046) ** 2) * (0.45 + 0.55 * flow1) * smoothstep(0.06, 0.38, u) * smoothstep(0.86, 0.50, u)
            ribbons = clamp01(r1 * 0.85 + r2 * 0.68 + r3 * 0.46) * inner_fade * outer_clip

            # 4. High-contrast dark-briar vine core riding inside the bright blade (gives unmistakable thorn-whip depth).
            da = abs(v - vine_a)
            db = abs(v - vine_b)
            vine_env = smoothstep(0.06, 0.24, u) * smoothstep(0.96, 0.80, u)
            vine_a_m = math.exp(-(da / 0.034) ** 2) * vine_env
            vine_b_m = math.exp(-(db / 0.028) ** 2) * vine_env * 0.94
            vine_mask = clamp01(max(vine_a_m, vine_b_m)) * outer_clip

            alpha = (
                rim_core * 0.98
                + rim_halo * 0.56
                + body * 0.60
                + ribbons * 0.68
                + vine_mask * 0.86
                + fin_mask * 0.92
            )
            alpha *= u_env
            alpha = clamp01(alpha)
            if alpha < 0.025:
                continue

            col = mix_rgb(c_deep, c_forest, clamp01(body * 1.25))
            col = mix_rgb(col, c_emerald, clamp01(body * 0.85 + ribbons * 0.90))
            col = mix_rgb(col, c_lime, clamp01(r1 * 0.68 + r2 * 0.42))

            if vine_mask > 0.05:
                col = mix_rgb(col, c_deep, clamp01(vine_mask * 0.90))
                ridge = math.exp(-(min(da, db) / 0.011) ** 2)
                col = mix_rgb(col, c_lime, ridge * vine_mask * 0.42)

            col = mix_rgb(col, c_lime, clamp01(rim_halo * 0.72))
            col = mix_rgb(col, c_lime_hot, clamp01(rim_core * 0.96))
            col = mix_rgb(col, c_white, clamp01((rim_core - 0.30) * 1.65))

            if fin_mask > 0.05:
                # Outer thorn fins glow warm coral-ivory at the razor tip, blending into lime-gold at the rim.
                tip_blend = smoothstep(0.0, max(0.01, fin_height), edge_y - v)
                fin_col = mix_rgb(c_lime_hot, mix_rgb(c_thorn_warm, c_white, 0.55 + 0.35 * fin_peak), tip_blend)
                col = mix_rgb(col, fin_col, clamp01(fin_mask * (0.55 + 0.45 * tip_blend)))

            texture.putpixel((x, y), (round(col[0]), round(col[1]), round(col[2]), round(alpha * 255)))
    return texture


def export(check):
    files = {f'textures/gui/spell_icons/{name}.png': icon for name, icon in ICONS.items()}
    files['textures/block/combat_spells.png'] = atlas()
    files['textures/entity/thorn_arc.png'] = thorn_arc()
    files['textures/entity/holy_halo_disc.png'] = holy_halo_disc()
    files['models/effect/combat_spells.mtl'] = 'newmtl combat\nKd 1.0 1.0 1.0\nmap_Kd aether_spellbooks:block/combat_spells\n'
    for name, mesh in [('thorn_shard', thorn()), ('holy_halo', halo()), ('crimson_bolt', crimson())]:
        files[f'models/effect/{name}.obj'] = mesh.text()
        files[f'models/effect/{name}.json'] = json.dumps({
            'loader': LOADER + ':obj', 'model': f'aether_spellbooks:models/effect/{name}.obj',
            'flip_v': True, 'automatic_culling': False, 'shade_quads': False,
            'textures': {'particle': 'aether_spellbooks:block/combat_spells'},
        }, indent=2) + '\n'

    for name, data in files.items():
        path = ASSETS / name
        if isinstance(data, str):
            if check:
                assert path.read_text(encoding='utf-8') == data, path
            else:
                path.write_text(data, encoding='utf-8', newline='\n')
        elif check:
            with Image.open(path) as actual:
                assert (data.mode, data.size, data.tobytes()) == (actual.mode, actual.size, actual.tobytes()), path
        else:
            data.save(path)
    if not check:
        preview = Image.new('RGB', (16 * len(ICONS), 16))
        for i, image in enumerate(ICONS.values()):
            preview.paste(image, (16 * i, 0))
        out = ROOT / 'build/art_preview/combat_glyphs.png'
        out.parent.mkdir(exist_ok=True, parents=True)
        preview.resize((768, 192), Image.Resampling.NEAREST).save(out)
    print(f'{LOADER} {len(files)} combat spell assets {"verified" if check else "written"}')


if __name__ == '__main__':
    cli = argparse.ArgumentParser()
    cli.add_argument('--check', action='store_true')
    export(cli.parse_args().check)
