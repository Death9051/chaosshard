"""Желудок (бок голодный и сытый, верх) и Целебный бутон в четырёх ступенях (крестом).
Сытый Желудок «дышит»: 20 кадров по 3 тика, жилы разгораются.

python3 zheludok_buton.py <папка textures/blocks>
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


FLESH = [hx(c) for c in ('2a0f1c', '3a1627', '4c1e33', '5e2840', '74344f')]

# ---- Желудок, бок: мешок в складках, по складкам жилы
rnd = random.Random(41)
color, glow = {}, {}
for y in range(16):
    for x in range(16):
        fold = math.sin(y * 0.9 + math.sin(x * 0.5) * 0.8)
        lv = 2 + int(round(fold * 1.4)) + rnd.choice((-1, 0, 0, 1))
        color[x, y] = FLESH[max(0, min(4, lv))]
        if fold < -0.85:
            glow[x, y] = 0.8
        if x in (0, 15):
            color[x, y] = FLESH[0]
img = Image.new('RGB', (16, 16))
for (x, y), c in color.items():
    img.putpixel((x, y), lerp(c, hx('1a0a12'), 0.35) if glow.get((x, y)) else c)
img.save(f'{OUT}/stomach_side.png')
img = Image.new('RGB', (16, 16 * FRAMES))
for f in range(FRAMES):
    breath = 0.5 - 0.5 * math.cos(2 * math.pi * f / FRAMES)
    for (x, y), c in color.items():
        g = glow.get((x, y), 0)
        if g:
            c = lerp(c, lerp(hx('5a1a3a'), hx('ff8ad0'), breath), g * (0.35 + 0.65 * breath))
        else:
            c = lerp(c, hx('8a3a5c'), 0.15 * breath)
        img.putpixel((x, y + f * 16), c)
img.save(f'{OUT}/stomach_side_fed.png')
with open(f'{OUT}/stomach_side_fed.png.mcmeta', 'w') as fh:
    fh.write(META)

# ---- Желудок, верх: сфинктер — складки сходятся к тёмному отверстию
img = Image.new('RGB', (16, 16))
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        a = math.atan2(y - 7.5, x - 7.5)
        fold = math.sin(a * 7 + d * 0.4)
        lv = 2 + int(round(fold * 1.2)) + rnd.choice((-1, 0, 0, 1))
        c = FLESH[max(0, min(4, lv))]
        if d < 2.2:
            c = hx('120509')
        elif d < 3.2:
            c = FLESH[4]
        img.putpixel((x, y), c)
img.save(f'{OUT}/stomach_top.png')

# ---- Целебный бутон: стебель, листья, бутон раскрывается в цветок со светящейся серединой
PET = [hx(c) for c in ('5a1a4a', '7a2a66', '9c3f86', 'c060a8', 'e690d0')]
STEM = hx('3a2a2e')
LEAF = [hx('2e1a36'), hx('432650')]
GLOW = [hx('ffd0f0'), hx('ff9ce0')]


def bud(stage):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    p = img.load()
    top = 9 - stage * 2          # чем старше, тем выше цветок
    for y in range(top + 1, 16):
        p[8, y] = STEM + (255,)
    for (x, y) in ((6, 13), (7, 13), (5, 12), (6, 12)):
        p[x, y] = LEAF[1] + (255,)
    for (x, y) in ((9, 12), (10, 12), (10, 11), (11, 11)):
        p[x, y] = LEAF[0] + (255,)
    cx, cy = 8, top
    if stage == 0:
        for (x, y) in ((7, cy), (8, cy), (8, cy - 1), (7, cy + 1), (8, cy + 1), (9, cy)):
            p[x, y] = PET[1] + (255,)
        p[8, cy - 2] = PET[2] + (255,)
        return img
    # лепестки — кружки вокруг середины; с каждой ступенью их больше, они крупнее и дальше от центра
    n = (4, 5, 6)[stage - 1]
    pr = (1.0, 1.4, 1.8)[stage - 1]
    dist = (1.4, 2.2, 3.2)[stage - 1]
    for k in range(n):
        a = -math.pi / 2 + k * 2 * math.pi / n + (0.3 if stage == 2 else 0)
        px_, py_ = cx - 0.5 + math.cos(a) * dist, cy - 0.5 + math.sin(a) * dist * 0.85
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - px_, y - py_)
                if d <= pr:
                    lv = 4 if d < pr * 0.35 else 3 if d < pr * 0.7 else 1
                    if p[x, y][3] == 0 or lv > PET.index(p[x, y][:3]) if p[x, y][:3] in PET else True:
                        p[x, y] = PET[lv] + (255,)
    for (x, y) in ((cx, cy), (cx - 1, cy), (cx, cy - 1)):
        p[x, y] = GLOW[0 if stage == 3 else 1] + (255,)
    if stage >= 2:
        p[cx - 1, cy - 1] = GLOW[1] + (255,)
    return img


for s in range(4):
    bud(s).save(f'{OUT}/heal_bud_{s}.png')
print('ok')
