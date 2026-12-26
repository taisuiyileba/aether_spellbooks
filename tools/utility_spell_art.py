"""Build the utility & defense spell icons, Aercloud Charm icon, and spell effect textures."""
import argparse
import json
import math
from pathlib import Path

from PIL import Image, ImageColor

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/aether_spellbooks'


def rgb(hex_value):
    return ImageColor.getrgb('#' + hex_value)


def glyph(edge, center, colors, rows):
    """Each character is a 16x16 pixel. Dots render the school vignette backdrop."""
    image = Image.new('RGBA', (16, 16))
    assert len(rows) == 16
    for y, row in enumerate(rows):
        assert len(row) == 16, f'row {y} len={len(row)}: {row}'
        for x, mark in enumerate(row):
            if mark == '.':
                t = min(1.0, math.hypot(x - 7.5, y - 7.5) / 10.0)
                rim = 0.78 if x in (0, 15) or y in (0, 15) else 1.0
                color = tuple(round((a * t + b * (1.0 - t)) * rim) for a, b in zip(rgb(edge), rgb(center)))
            else:
                color = rgb(colors[mark])
            image.putpixel((x, y), color + (255,))
    return image


def item_sprite(colors, rows):
    """16x16 transparent-background item icon from a character grid."""
    image = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    assert len(rows) == 16
    for y, row in enumerate(rows):
        assert len(row) == 16, f'row {y} len={len(row)}: {row}'
        for x, mark in enumerate(row):
            if mark != '.':
                image.putpixel((x, y), rgb(colors[mark]) + (255,))
    return image


SLIDER = dict(
    k='1e2230', d='3e4559', s='656e85', m='949eb5', l='c4cde0', h='e8eef8',
    c='24a9d8', b='5fe0ff', w='eefcff', v='a955e8', p='e09aff',
)
GALE = dict(
    k='163a5f', d='2f6ca1', s='5aa6d9', m='9ad9f8', l='d4f4ff', w='ffffff',
    a='885426', g='ffd262', y='fff3b0',
)
ANCHOR = dict(
    k='2e0e40', d='661c82', m='ab38c9', p='e26ef5', l='f8b4ff', w='fff5ff',
    o='945218', g='f5b83d', y='ffea96',
)
WELLSPRING = dict(
    k='592e10', d='9c5419', a='d98726', g='ffc745', y='ffea8c', w='fffde0',
    t='39a9b8', c='8cf0f2', b='dcfefe',
)
LANTERN = dict(
    k='4f260c', d='8f4c16', a='ce7f22', g='f7be3e', y='ffe885', w='fffde3',
    s='6b502e', m='b08a46',
)
CHARM = dict(
    k='4d3515', d='8a6022', a='c99233', g='f5ca56', y='ffeb99', w='ffffff',
    s='4a7fa3', b='7ec2e8', c='bdeaff', l='e6f9ff',
)

ICONS = {
    'slider_charge': glyph('1d1236', '683291', SLIDER, [
        '................',
        '......kkkkkkkk..',
        '.....klhhlhhllk.',
        '..vp.klmmmmmmlk.',
        '.v...kmddddddmk.',
        '...p.kmdbcbbdmk.',
        'vp..pkmdbwwbdmk.',
        '..v..kmdbcbbdmk.',
        '....pkmddddddmk.',
        '.vp..klmmmmmmlk.',
        '.....klssmmsslk.',
        '..v..kddddddddk.',
        '......kkkkkkkk..',
        '................',
        '................',
        '................',
    ]),
    'gale_barrier': glyph('10355e', '4f9ed4', GALE, [
        '................',
        '.........lwwl...',
        '.......lmwllml..',
        '......lmwl..sm..',
        '..g..smwl...sd..',
        '...gy.mwl..lml..',
        '....gywwl.mwl...',
        '..ggyywwlmwl....',
        '....gywwlmwl..l.',
        '...g.smwl.slml..',
        '.....smwl..sd...',
        '......lmwl......',
        '.......lmwll....',
        '.........lwwl...',
        '................',
        '................',
    ]),
    'sky_anchor': glyph('240938', '8a279c', ANCHOR, [
        '................',
        '.......ww.......',
        '......wllw......',
        '.....wlppmw.....',
        '....wlppmmmw....',
        '....wppmmmdd....',
        '.....pmmmdd.....',
        '......pmdd......',
        '.......kd.......',
        '...o........o...',
        '..ogy......ygo..',
        '.ogyy..ww..yygo.',
        '..ogyyyyyyyygo..',
        '...ooggggggoo...',
        '................',
        '................',
    ]),
    'ambrosium_wellspring': glyph('52260c', 'bd7720', WELLSPRING, [
        '................',
        '.......bc.......',
        '......bwwc......',
        '.......ct.......',
        '....c..ww..c....',
        '...cbt.yy.tbc...',
        '....t..gg..t....',
        '......ywwy......',
        '..k..gywwyg..k..',
        '.kdg.gywwyg.gdk.',
        'kdgwyyyyyyyywgdk',
        'kdgwgywwwwygwgdk',
        '.kdgagyyyygagdk.',
        '..kkdggggggdkk..',
        '.....kkkkkk.....',
        '................',
    ]),
    'ambrosium_lantern': glyph('4a220a', 'b8761e', LANTERN, [
        '................',
        '.......ww.......',
        '.......yy.......',
        '......kggk......',
        '...w.kgyygk.w...',
        '....kgywwygk....',
        '..wykgywwygkyw..',
        '....kgywwygk....',
        '....kggyyggk....',
        '...w.kgaagk.w...',
        '......kddk......',
        '.......kk.......',
        '.......yy.......',
        '.......ww.......',
        '................',
        '................',
    ]),
}

AERCLOUD_CHARM = item_sprite(CHARM, [
    '................',
    '......kkkk......',
    '.....kgyygk.....',
    '.kk..kd..dk..kk.',
    'kgyk..kllk..kygk',
    'kgaykllwwllkyagk',
    '.kgaylwwwwlyagk.',
    '.kdaylwccwlyadk.',
    '..kdalwbbwladk..',
    '...kdssbbssdk...',
    '....kdawwadk....',
    '.....kdggdk.....',
    '......kgyk......',
    '.......kk.......',
    '................',
    '................',
])

AMBROSIUM_LANTERN_BLOCK = item_sprite(LANTERN, [
    '................',
    '................',
    '......kggk......',
    '.....kgyygk.....',
    '....kgywwygk....',
    '...kgywwwwygk...',
    '..kgywwwwwwygk..',
    '..kgywwwwwwygk..',
    '..kgywwwwwwygk..',
    '..kgywwyywwygk..',
    '...kgyyyyyygk...',
    '....kggggggk....',
    '.....kgaagk.....',
    '......kddk......',
    '................',
    '................',
])


def slider_shell_texture():
    """32x32 spectral Slider monolith face: carved holystone frame + glowing cyan core eye."""
    size = 32
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            border = min(x, y, size - 1 - x, size - 1 - y)
            cx = abs(x - 15.5)
            cy = abs(y - 15.5)
            # Outer etched monolith border
            if border == 0:
                img.putpixel((x, y), (46, 56, 82, 235))
                continue
            if border == 1:
                img.putpixel((x, y), (145, 168, 210, 220))
                continue
            if border == 2:
                img.putpixel((x, y), (74, 86, 118, 200))
                continue
            # Carved dungeon cross grooves
            groove = (abs(x - 15.5) < 1.2 or abs(y - 15.5) < 1.2) and max(cx, cy) > 7.2
            # Central glowing cyan Slider eye rectangle (10x6)
            if cx <= 5.2 and cy <= 3.2:
                dist = math.hypot(cx / 5.2, cy / 3.2)
                if dist < 0.45:
                    img.putpixel((x, y), (242, 255, 255, 255))
                elif dist < 0.78:
                    img.putpixel((x, y), (92, 224, 255, 250))
                else:
                    img.putpixel((x, y), (32, 148, 218, 245))
            elif cx <= 6.8 and cy <= 4.8:
                img.putpixel((x, y), (38, 46, 72, 235))
            elif groove:
                img.putpixel((x, y), (52, 62, 92, 215))
            else:
                # Subtle faceted carved stone shading + spectral cyan-violet sheen
                shade = 112 + ((x * 5 + y * 3) % 14) - (10 if x + y > 32 else 0)
                img.putpixel((x, y), (shade - 6, shade + 4, min(255, shade + 34), 165))
    return img


def gale_barrier_texture():
    """64x64 translucent sky-cyan wind curtain with crisp transparent gaps between wind streams."""
    size = 64
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for y in range(size):
        v = y / (size - 1)
        vert_fade = math.sin(v * math.pi) ** 0.55
        for x in range(size):
            u = x / size  # tileable horizontally
            # Distinct sinuous wind currents with clear negative space between ribbons
            w1 = 0.5 + 0.5 * math.sin((v * 3.0 + 0.24 * math.sin(u * math.tau * 2.0)) * math.tau)
            w2 = 0.5 + 0.5 * math.sin((v * 6.0 - 0.20 * math.cos(u * math.tau * 3.0)) * math.tau)
            ribbon1 = max(0.0, (w1 - 0.52) / 0.48) ** 1.7
            ribbon2 = max(0.0, (w2 - 0.62) / 0.38) ** 2.0 * 0.65
            # Soft sky-blue glass sheen + glowing horizontal top/bottom wind lip
            sheen = 0.14 * vert_fade
            lip = (math.exp(-((v - 0.08) / 0.05) ** 2) + math.exp(-((v - 0.92) / 0.05) ** 2)) * 0.45
            rib = min(1.0, (ribbon1 + ribbon2) * vert_fade)
            intensity = min(1.0, sheen + rib * 0.85 + lip)
            if intensity < 0.04:
                continue
            # Deep sky cerulean in translucent sheen -> bright icy white-cyan along wind ribbon crests
            r = round(58 + 185 * rib + 40 * lip)
            g = round(158 + 92 * rib + 35 * lip)
            b = 255
            a = round(min(220, 48 + 172 * rib + 85 * lip) * (0.25 + 0.75 * vert_fade))
            img.putpixel((x, y), (min(255, r), min(255, g), b, a))
    return img


def runic_ring_texture(primary, core, accent):
    """64x64 luminous ground-circle texture with outer ring, inner sigil, and 8-fold rays."""
    size = 64
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    cx = cy = (size - 1) / 2.0
    max_r = size / 2.0 - 1.0
    pr, pg, pb = rgb(primary)
    cr, cg, cb = rgb(core)
    ar, ag, ab = rgb(accent)
    for y in range(size):
        for x in range(size):
            dx = (x - cx) / max_r
            dy = (y - cy) / max_r
            r = math.hypot(dx, dy)
            if r > 1.0:
                continue
            ang = math.atan2(dy, dx)
            outer = math.exp(-((r - 0.86) / 0.065) ** 2)
            inner = math.exp(-((r - 0.58) / 0.05) ** 2) * 0.78
            ticks = max(0.0, math.cos(8.0 * ang)) ** 4 * math.exp(-((r - 0.72) / 0.10) ** 2) * 0.75
            cardinal = max(0.0, math.cos(4.0 * ang)) ** 8 * (0.55 if 0.20 < r < 0.88 else 0.0)
            glow = math.exp(-(r / 0.45) ** 2) * 0.25
            intensity = min(1.0, outer + inner + ticks + cardinal + glow)
            if intensity < 0.03:
                continue
            if ticks > 0.35 and outer < 0.5:
                rr, gg, bb = ar, ag, ab
            elif intensity > 0.72:
                t = (intensity - 0.72) / 0.28
                rr = round(pr + (cr - pr) * t)
                gg = round(pg + (cg - pg) * t)
                bb = round(pb + (cb - pb) * t)
            else:
                rr, gg, bb = pr, pg, pb
            img.putpixel((x, y), (rr, gg, bb, round(240 * intensity)))
    return img


def export(check):
    files = {f'textures/gui/spell_icons/{name}.png': icon for name, icon in ICONS.items()}
    files['textures/item/aercloud_charm.png'] = AERCLOUD_CHARM
    files['textures/block/ambrosium_lantern.png'] = AMBROSIUM_LANTERN_BLOCK
    files['textures/entity/slider_shell.png'] = slider_shell_texture()
    files['textures/entity/gale_barrier.png'] = gale_barrier_texture()
    files['textures/entity/sky_anchor_ring.png'] = runic_ring_texture('d458f2', 'fff2ff', 'ffd966')
    files['textures/entity/ambrosium_wellspring.png'] = runic_ring_texture('f5be3d', 'fffde6', '7df0f5')

    files['models/item/aercloud_charm.json'] = json.dumps({
        'parent': 'minecraft:item/generated',
        'textures': {'layer0': 'aether_spellbooks:item/aercloud_charm'},
    }, indent=2) + '\n'
    files['blockstates/ambrosium_lantern.json'] = json.dumps({
        'variants': {'': {'model': 'aether_spellbooks:block/ambrosium_lantern'}},
    }, indent=2) + '\n'
    files['models/block/ambrosium_lantern.json'] = json.dumps({
        'parent': 'minecraft:block/block',
        'render_type': 'minecraft:cutout',
        'textures': {
            'all': 'aether_spellbooks:block/ambrosium_lantern',
            'particle': 'aether_spellbooks:block/ambrosium_lantern',
        },
        'elements': [
            {
                'from': [5.5, 5.5, 5.5],
                'to': [10.5, 10.5, 10.5],
                'shade': False,
                'faces': {
                    d: {'uv': [3, 3, 13, 13], 'texture': '#all'}
                    for d in ('north', 'east', 'south', 'west', 'up', 'down')
                },
            }
        ],
    }, indent=2) + '\n'

    for name, data in files.items():
        path = ASSETS / name
        path.parent.mkdir(parents=True, exist_ok=True)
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
        all_icons = list(ICONS.values()) + [AERCLOUD_CHARM, AMBROSIUM_LANTERN_BLOCK]
        preview = Image.new('RGBA', (16 * len(all_icons), 16), (26, 28, 36, 255))
        for i, image in enumerate(all_icons):
            preview.alpha_composite(image, (16 * i, 0))
        out = ROOT / 'build/art_preview/utility_glyphs.png'
        out.parent.mkdir(exist_ok=True, parents=True)
        preview.resize((16 * len(all_icons) * 8, 16 * 8), Image.Resampling.NEAREST).save(out)

        fx_board = Image.new('RGBA', (64 * 4, 64), (20, 22, 30, 255))
        fx_list = [
            files['textures/entity/slider_shell.png'].resize((64, 64), Image.Resampling.NEAREST),
            files['textures/entity/gale_barrier.png'],
            files['textures/entity/sky_anchor_ring.png'],
            files['textures/entity/ambrosium_wellspring.png'],
        ]
        for i, fx in enumerate(fx_list):
            fx_board.alpha_composite(fx, (64 * i, 0))
        fx_board.resize((64 * 4 * 2, 128), Image.Resampling.NEAREST).save(ROOT / 'build/art_preview/utility_effects.png')

    print(f'{len(files)} utility spell assets {"verified" if check else "written"}')


if __name__ == '__main__':
    cli = argparse.ArgumentParser()
    cli.add_argument('--check', action='store_true')
    export(cli.parse_args().check)
