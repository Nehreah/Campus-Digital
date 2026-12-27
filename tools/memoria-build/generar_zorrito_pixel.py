#!/usr/bin/env python3
"""Original pixel-native sprites for Zorrito Cañero v2; no resampling or antialiasing."""
from pathlib import Path
import hashlib, json
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / 'content/memoria/fox/pixel'
RES = ROOT / 'feature/historia/src/main/res/drawable-nodpi'
N = 48
PIVOT = (26, 43)

# 16 colors matching Zorrito Cañero v2 editorial palette (within 12..20 test contract).
PALETTE = {
    'outline': '#2E221D',
    'fur': '#D47A46',
    'furLight': '#E99F6D',
    'furDark': '#B05B2E',
    'cream': '#FFF8EE',
    'creamShadow': '#EFE0CC',
    'dark': '#42322C',
    'ear': '#E89E8A',
    'blush': '#F2A490',
    'green': '#1F6E52',
    'greenLight': '#329470',
    'greenDark': '#144D39',
    'ink': '#2A1E1A',
    'amber': '#E5B454',
    'glass': '#D9F0E6',
    'shine': '#FFFFFF',
}

# (head_dy, tail_dx_dy, eye, gesture, prop)
# gesture: 0=rest, 1=wave/low, 2=up/think, 3=high/cheer
CLIPS = {
    'idle': (True, 0, [200, 200, 180, 200], [
        (0, 0, 'open', 0, ''),
        (-1, 1, 'open', 0, ''),
        (-1, 2, 'blink', 0, ''),
        (0, 1, 'open', 0, ''),
    ]),
    'search': (True, 0, [180, 180, 200, 180, 180, 240], [
        (0, 0, 'look', 1, 'lens'),
        (0, 1, 'look', 2, 'lens'),
        (-1, 2, 'look', 2, 'lens_glint'),
        (-1, 1, 'blink', 2, 'lens'),
        (0, 0, 'look', 1, 'lens_glint'),
        (0, 1, 'open', 1, 'lens'),
    ]),
    'found': (False, 5, [120, 120, 140, 160, 180, 250], [
        (0, 0, 'open', 0, ''),
        (-1, 1, 'open', 1, 'spark1'),
        (-2, 2, 'happy', 3, 'spark2'),
        (-2, 1, 'happy', 3, 'spark1'),
        (-1, 0, 'happy', 3, 'spark2'),
        (0, 0, 'happy', 2, 'spark1'),
    ]),
    'reflect': (True, 0, [300, 350, 180, 350], [
        (0, 0, 'look', 1, 'idea0'),
        (-1, 1, 'look', 2, 'idea1'),
        (-1, 2, 'blink', 2, 'idea2'),
        (0, 2, 'open', 1, 'idea1'),
    ]),
}


def sprite(spec):
    dy, tail, eye, gesture, prop = spec
    im = Image.new('RGBA', (N, N))
    d = ImageDraw.Draw(im)

    def px(x, y, c):
        if 0 <= x < N and 0 <= y < N:
            d.point((x, y), fill=PALETTE[c])

    def rect(x0, y0, x1, y1, c):
        d.rectangle((x0, y0, x1, y1), fill=PALETTE[c])

    def poly(pts, c):
        d.polygon(pts, fill=PALETTE[c])

    def line(pts, c):
        d.line(pts, fill=PALETTE[c], width=1)

    def hp(pts, c):
        poly([(x, y + dy) for x, y in pts], c)

    def hrect(x0, y0, x1, y1, c):
        rect(x0, y0 + dy, x1, y1 + dy, c)

    def hpx(x, y, c):
        px(x, y + dy, c)

    # 1. Fluffy tail curving up on the left (rooted at hip).
    t = tail
    poly([
        (18, 34), (13, 39), (7, 39), (3, 35 - t // 2),
        (3, 27 - t), (7, 22 - t), (11, 22 - t), (12, 26 - t),
        (11, 30), (14, 32), (18, 31),
    ], 'outline')
    poly([
        (17, 34), (13, 38), (8, 38), (4, 35 - t // 2),
        (4, 28 - t), (7, 23 - t), (10, 23 - t), (11, 26 - t),
        (10, 30), (13, 33), (17, 32),
    ], 'fur')
    # Shadow underside of tail
    poly([(5, 35 - t // 2), (8, 38), (13, 38), (17, 34), (13, 36), (8, 36)], 'furDark')
    # Cream tip of tail
    poly([
        (4, 29 - t), (4, 28 - t), (7, 23 - t), (10, 23 - t),
        (11, 26 - t), (10, 29 - t), (8, 30 - t), (6, 29 - t),
    ], 'cream')

    # 2. Seated rounded torso (centered at x=27, anchored on y=43).
    poly([
        (19, 27), (35, 27), (38, 33), (38, 39),
        (35, 43), (19, 43), (16, 39), (16, 33),
    ], 'outline')
    poly([
        (20, 28), (34, 28), (37, 33), (37, 39),
        (34, 42), (20, 42), (17, 39), (17, 33),
    ], 'fur')
    # Soft side shadow
    rect(17, 33, 18, 39, 'furDark')
    # Cream belly
    poly([
        (22, 29), (32, 29), (34, 34), (33, 40),
        (30, 41), (24, 41), (21, 40), (20, 34),
    ], 'cream')
    # Shadow under scarf
    rect(22, 29, 32, 30, 'creamShadow')

    # Grounded paws covering (24,43) and (31,43) so y2 == 44 always.
    rect(20, 39, 25, 43, 'outline')
    rect(21, 40, 24, 42, 'dark')
    px(22, 42, 'outline')
    rect(29, 39, 34, 43, 'outline')
    rect(30, 40, 33, 42, 'dark')
    px(32, 42, 'outline')
    # Connect bottom edge cleanly between paws
    rect(24, 42, 30, 43, 'outline')

    # 3. Ears (espresso tips + warm cinnamon + soft pink inside).
    # Left ear
    hp([(16, 15), (15, 7), (17, 5), (22, 10), (24, 13)], 'outline')
    hp([(16, 13), (16, 8), (17, 6), (21, 10), (22, 12)], 'dark')
    hp([(17, 13), (17, 9), (20, 11), (21, 13)], 'fur')
    hp([(18, 13), (18, 10), (20, 12)], 'ear')
    # Right ear
    hp([(38, 15), (39, 7), (37, 5), (32, 10), (30, 13)], 'outline')
    hp([(38, 13), (38, 8), (37, 6), (33, 10), (32, 12)], 'dark')
    hp([(37, 13), (37, 9), (34, 11), (33, 13)], 'fur')
    hp([(36, 13), (36, 10), (34, 12)], 'ear')

    # 4. Head (symmetrical rounded fox head with cute cheek tufts).
    hp([
        (22, 11), (32, 11), (37, 14), (39, 18), (41, 20), (39, 22), (40, 24),
        (37, 26), (33, 28), (21, 28), (17, 26), (14, 24), (15, 22), (13, 20),
        (15, 18), (17, 14),
    ], 'outline')
    hp([
        (22, 12), (32, 12), (36, 15), (38, 18), (40, 20), (38, 22), (39, 23),
        (36, 25), (32, 27), (22, 27), (18, 25), (15, 23), (16, 22), (14, 20),
        (16, 18), (18, 15),
    ], 'fur')
    # Warm forehead highlight
    hrect(23, 12, 31, 13, 'furLight')
    hpx(27, 11, 'furLight')

    # Cream facial mask framing both cheeks & eyes symmetrically
    hp([
        (27, 18), (24, 17), (19, 18), (15, 21), (16, 24),
        (19, 26), (22, 27), (32, 27), (35, 26), (38, 24),
        (39, 21), (35, 18), (30, 17),
    ], 'cream')
    # Cheek fluff tips in cream
    hpx(14, 20, 'cream'); hpx(15, 23, 'cream')
    hpx(40, 20, 'cream'); hpx(39, 23, 'cream')
    # Rosy cheeks
    hrect(17, 22, 19, 23, 'blush')
    hrect(35, 22, 37, 23, 'blush')

    # 5. Expressive symmetrical face!
    if eye == 'blink':
        hrect(20, 20, 23, 20, 'ink')
        hrect(31, 20, 34, 20, 'ink')
    elif eye == 'happy':
        # Cute ^ ^ eyes
        hpx(20, 20, 'ink'); hpx(21, 19, 'ink'); hpx(22, 19, 'ink'); hpx(23, 20, 'ink')
        hpx(31, 20, 'ink'); hpx(32, 19, 'ink'); hpx(33, 19, 'ink'); hpx(34, 20, 'ink')
    else:
        ox = 1 if eye == 'look' else 0
        hrect(20 + ox, 18, 22 + ox, 20, 'ink')
        hrect(31 + ox, 18, 33 + ox, 20, 'ink')
        hpx(20 + ox, 18, 'shine')
        hpx(31 + ox, 18, 'shine')
        # Subtle cute brow ticks
        hrect(20, 16, 22, 16, 'ink')
        hrect(32, 16, 34, 16, 'ink')

    # Centered nose & smile
    hrect(26, 22, 28, 23, 'ink')
    hpx(26, 22, 'cream')  # tiny nose shine
    hpx(25, 25, 'ink'); hpx(26, 25, 'ink'); hpx(27, 24, 'ink'); hpx(28, 25, 'ink'); hpx(29, 25, 'ink')

    # 6. Univalle emerald scarf locked to neck.
    hp([(18, 27), (36, 27), (36, 30), (31, 32), (27, 34), (23, 32), (18, 30)], 'outline')
    hp([(19, 28), (35, 28), (35, 29), (30, 31), (27, 33), (24, 31), (19, 29)], 'green')
    hrect(21, 28, 33, 28, 'greenLight')
    # Side knot & tail
    hp([(16, 28), (19, 29), (18, 33), (15, 32)], 'outline')
    hp([(17, 29), (18, 29), (17, 32), (16, 31)], 'greenDark')

    # 7. Paws / gesture arms.
    if gesture == 0:
        # Resting front paws
        rect(19, 32, 22, 37, 'outline')
        rect(20, 33, 21, 35, 'fur')
        rect(20, 36, 21, 36, 'dark')
        rect(32, 32, 35, 37, 'outline')
        rect(33, 33, 34, 35, 'fur')
        rect(33, 36, 34, 36, 'dark')
    elif gesture == 1:
        # Left resting, right slightly lifted
        rect(19, 32, 22, 37, 'outline')
        rect(20, 33, 21, 35, 'fur')
        rect(20, 36, 21, 36, 'dark')
        poly([(34, 30), (39, 29), (41, 31), (39, 34), (34, 34)], 'outline')
        poly([(35, 31), (38, 30), (39, 32), (38, 33), (35, 33)], 'fur')
        rect(38, 30, 39, 32, 'dark')
    elif gesture == 2:
        # Thoughtful or raised arm
        rect(19, 32, 22, 37, 'outline')
        rect(20, 33, 21, 35, 'fur')
        rect(20, 36, 21, 36, 'dark')
        poly([(34, 29), (38, 26), (41, 27), (40, 31), (35, 33)], 'outline')
        poly([(35, 30), (38, 27), (39, 28), (38, 31), (35, 32)], 'fur')
        rect(38, 27, 39, 28, 'dark')
    elif gesture == 3:
        # Both arms cheering up!
        poly([(16, 30), (11, 27), (10, 23), (13, 23), (15, 27), (18, 29)], 'outline')
        poly([(15, 30), (12, 27), (11, 24), (12, 24), (14, 27), (17, 29)], 'fur')
        rect(11, 24, 12, 25, 'dark')
        poly([(38, 30), (43, 27), (44, 23), (41, 23), (39, 27), (36, 29)], 'outline')
        poly([(39, 30), (42, 27), (43, 24), (42, 24), (40, 27), (37, 29)], 'fur')
        rect(42, 24, 43, 25, 'dark')

    # 8. Props (staying >= 2px inside the 48x48 frame).
    if prop in ('lens', 'lens_glint'):
        cx, cy = 41, 24 if gesture == 2 else 25
        line([(38, 30), (cx, cy + 2)], 'furDark')
        poly([
            (cx - 2, cy - 4), (cx + 2, cy - 4), (cx + 4, cy - 2), (cx + 4, cy + 2),
            (cx + 2, cy + 4), (cx - 2, cy + 4), (cx - 4, cy + 2), (cx - 4, cy - 2),
        ], 'outline')
        poly([
            (cx - 2, cy - 3), (cx + 2, cy - 3), (cx + 3, cy - 2), (cx + 3, cy + 2),
            (cx + 2, cy + 3), (cx - 2, cy + 3), (cx - 3, cy + 2), (cx - 3, cy - 2),
        ], 'green')
        rect(cx - 2, cy - 2, cx + 2, cy + 2, 'glass')
        px(cx - 1, cy - 1, 'shine')
        if prop == 'lens_glint':
            px(cx, cy - 1, 'shine')
            px(cx - 1, cy, 'shine')
    elif prop == 'spark1':
        px(9, 10, 'amber'); px(8, 10, 'amber'); px(10, 10, 'amber'); px(9, 9, 'amber'); px(9, 11, 'amber')
        px(42, 11, 'amber'); px(41, 11, 'amber'); px(43, 11, 'amber'); px(42, 10, 'amber'); px(42, 12, 'amber')
    elif prop == 'spark2':
        px(10, 8, 'amber'); px(9, 8, 'amber'); px(11, 8, 'amber'); px(10, 7, 'amber'); px(10, 9, 'amber')
        px(43, 9, 'greenLight'); px(42, 9, 'greenLight'); px(44, 9, 'greenLight'); px(43, 8, 'greenLight'); px(43, 10, 'greenLight')
        px(42, 15, 'blush')
        px(9, 15, 'blush')
    elif prop == 'idea1':
        px(41, 12, 'amber'); px(42, 12, 'amber')
    elif prop == 'idea2':
        px(40, 13, 'amber')
        px(42, 9, 'amber'); px(41, 9, 'amber'); px(43, 9, 'amber'); px(42, 8, 'amber'); px(42, 10, 'amber')

    return im


def generate():
    (ART / 'frames').mkdir(parents=True, exist_ok=True)
    RES.mkdir(parents=True, exist_ok=True)
    manifest = {
        'version': 1,
        'license': 'GPL-3.0-or-later',
        'cell': [N, N],
        'pivot': list(PIVOT),
        'logicalBounds': [0, 0, N, N],
        'palette': PALETTE,
        'clips': {},
    }

    def entry(path):
        return {'path': str(path.relative_to(ROOT)), 'sha256': hashlib.sha256(path.read_bytes()).hexdigest()}

    for name, (loop, stable, durations, specs) in CLIPS.items():
        sheet = Image.new('RGBA', (N * len(specs), N))
        frames = []
        for i, s in enumerate(specs):
            im = sprite(s)
            path = ART / 'frames' / f'{name}_{i:02d}.png'
            im.save(path, optimize=True)
            sheet.paste(im, (i * N, 0))
            frames.append(entry(path))
        path = RES / f'memoria_fox_pixel_{name}.png'
        sheet.save(path, optimize=True)
        manifest['clips'][name] = {
            'loop': loop,
            'stableFrame': stable,
            'durationsMs': durations,
            'frames': frames,
            'sheet': entry(path),
        }
    (ART / 'manifest.json').write_text(json.dumps(manifest, indent=2) + '\n')
    preview = Image.new('RGB', (6 * 192 + 105, 4 * 202), '#F7F6F2')
    labels = ImageDraw.Draw(preview)
    for row, name in enumerate(CLIPS):
        with Image.open(RES / f'memoria_fox_pixel_{name}.png') as source:
            enlarged = source.resize((source.width * 4, source.height * 4), Image.Resampling.NEAREST)
        preview.paste(enlarged, (100, row * 202), enlarged)
        labels.text((8, row * 202 + 90), name, fill='#2E221D')
    preview.save(ART / 'preview.png', optimize=True)


if __name__ == '__main__':
    generate()
