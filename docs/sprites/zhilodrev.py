"""Жилодрев: Росток (крестом), Сердцевина (бок и торец), ствол (бок и торец) и листва.
Ствол, Сердцевина и листва «дышат» так же, как Ядро и осквернённый кирпич: 20 кадров по 3 тика.

python3 zhilodrev.py <папка textures/blocks>
"""
import math
import random
import sys
from PIL import Image

OUT = sys.argv[1]
FRAMES = 20
META = '{\n  "animation": {\n    "frametime": 3,\n    "interpolate": true\n  }\n}\n'


def hx(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


LO, HI = hx('2a0e3c'), hx('c06af5')
BARK = [hx(c) for c in ('120a10', '1c1018', '281822', '34202d', '42293a')]


def animate(name, color, glow, alpha=None, lo=LO, hi=HI):
    img = Image.new('RGBA', (16, 16 * FRAMES))
    px = img.load()
    for f in range(FRAMES):
        breath = 0.5 - 0.5 * math.cos(2 * math.pi * f / FRAMES)
        for (x, y), c in color.items():
            g = glow.get((x, y), 0)
            if g > 0:
                c = lerp(c, lerp(lo, hi, breath), g * (0.3 + 0.7 * breath))
            a = 255 if alpha is None else alpha.get((x, y), 0)
            px[x, y + f * 16] = c + (a,)
    img.save(f'{OUT}/{name}.png')
    with open(f'{OUT}/{name}.png.mcmeta', 'w') as fh:
        fh.write(META)


# ---- ствол, бок: продольные волокна коры, в бороздах тлеют жилы
rnd = random.Random(21)
color, glow = {}, {}
ph = [rnd.uniform(0, 6.28) for _ in range(3)]
for y in range(16):
    for x in range(16):
        w = math.sin(x * 1.25 + math.sin(y * 0.45 + ph[0]) * 1.2 + ph[1])
        level = 2 + int(round(w * 1.3)) + rnd.choice((-1, 0, 0, 0, 1))
        color[x, y] = BARK[max(0, min(4, level))]
        if w < -0.8:
            glow[x, y] = 0.8
animate('zhilodrev_log_side', color, glow)

# ---- ствол, торец: годовые кольца, сердцевина светится
color, glow = {}, {}
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        ring = int(d * 1.3 + rnd.uniform(-0.3, 0.3)) % 2
        color[x, y] = BARK[3 if ring else 2] if d < 7 else BARK[1]
        if d < 2.2:
            glow[x, y] = 1.0 - d / 3
animate('zhilodrev_log_top', color, glow)

# ---- Сердцевина, бок: кора, а посередине вертикальная щель, в ней бьётся сердце
color, glow = {}, {}
for y in range(16):
    for x in range(16):
        w = math.sin(x * 1.25 + math.sin(y * 0.45 + ph[0]) * 1.2 + ph[1])
        level = 2 + int(round(w * 1.3)) + rnd.choice((-1, 0, 0, 1))
        color[x, y] = BARK[max(0, min(4, level))]
        # щель-веретено
        half = 3.2 * math.sin(math.pi * (y + 0.5) / 16)
        dx = abs(x - 7.5)
        if dx < half:
            color[x, y] = hx('3a1550')
            glow[x, y] = 1.0 - 0.5 * dx / max(half, 0.1)
        elif dx < half + 1:
            color[x, y] = BARK[0]
animate('zhilodrev_heart_side', color, glow, lo=hx('3a1550'), hi=hx('e09aff'))
color, glow = {}, {}
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        ring = int(d * 1.3 + rnd.uniform(-0.3, 0.3)) % 2
        color[x, y] = BARK[3 if ring else 2] if d < 7 else BARK[1]
        if d < 3.5:
            color[x, y] = hx('3a1550')
            glow[x, y] = 1.0 - d / 5
animate('zhilodrev_heart_top', color, glow, lo=hx('3a1550'), hi=hx('e09aff'))

# ---- листва: мясистые листья-пластины, между ними просветы; кончики жилок светятся
rnd = random.Random(33)
FLESH = [hx(c) for c in ('1d0f26', '2a1636', '381f47', '472858', '58326c')]
color, glow, alpha = {}, {}, {}
for y in range(16):
    for x in range(16):
        color[x, y] = FLESH[0]
leaves = [(rnd.uniform(0, 16), rnd.uniform(0, 16), rnd.uniform(0, 6.28), rnd.uniform(2.6, 4.2)) for _ in range(26)]
for (cx, cy, ang, ln) in leaves:
    ca, sa = math.cos(ang), math.sin(ang)
    for y in range(16):
        for x in range(16):
            # с переносом по краям, чтобы листва стыковалась
            for ox in (-16, 0, 16):
                for oy in (-16, 0, 16):
                    u = (x - cx + ox) * ca + (y - cy + oy) * sa
                    v = -(x - cx + ox) * sa + (y - cy + oy) * ca
                    if abs(u) <= ln and abs(v) <= 1.9 * (1 - (u / ln) ** 2) + 0.4:
                        alpha[x, y] = 255
                        lv = 2 + (1 if v < 0 else 0) + rnd.choice((-1, 0, 0, 1))
                        color[x, y] = FLESH[max(0, min(4, lv))]
                        if abs(v) < 0.5:
                            glow[x, y] = 0.35 + 0.5 * max(0.0, u / ln)
animate('zhilodrev_leaves', color, glow, alpha, lo=hx('3a1550'), hi=hx('d58cff'))

# ---- Росток: скрученный стебелёк с двумя листками и светящейся почкой (крестом, без анимации)
img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
p = img.load()
stem = [(8, 15), (8, 14), (7, 13), (7, 12), (8, 11), (8, 10), (9, 9), (9, 8), (8, 7), (8, 6)]
for (x, y) in stem:
    p[x, y] = BARK[3] + (255,)
    p[x + 1, y] = BARK[2] + (255,)
for (x, y) in ((5, 10), (6, 10), (6, 11), (4, 9), (5, 9)):
    p[x, y] = FLESH[3] + (255,)
for (x, y) in ((11, 8), (12, 8), (11, 7), (12, 7), (13, 6)):
    p[x, y] = FLESH[4] + (255,)
for (x, y), c in (((8, 4), 'e09aff'), ((9, 4), 'c06af5'), ((8, 5), 'c06af5'), ((9, 5), '9a4ad6'), ((8, 3), '9a4ad6')):
    p[x, y] = hx(c) + (255,)
img.save(f'{OUT}/zhilodrev_sprout.png')
print('ok')
