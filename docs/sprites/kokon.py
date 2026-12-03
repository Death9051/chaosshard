"""Кокон: хитин обода, пульсирующее ядро внутри и мембрана из чуть мутного стекла в пяти ступенях яркости
(по заполнению сети: 0 — тусклая, 4 — горит). Мембрана дышит: 20 кадров по 3 тика, жилы разгораются.

python3 kokon.py <папка textures/blocks>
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
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(len(a)))


rnd = random.Random(12)
# хитин: тёмные пластины с поперечным стыком и бликом сверху
CH = [hx(c) for c in ('120b12', '1d121d', '2a1b2b', '3a283c', '57405c')]
img = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        lv = 2 + rnd.choice((-1, 0, 0, 0, 1))
        if y in (0, 8):
            lv = 4 if x % 5 != 0 else 3      # блик по верхнему краю пластины
        if y in (7, 15):
            lv = 0                            # стык пластин
        if x % 8 == 0 and y not in (0, 8):
            lv = 1
        img.putpixel((x, y), CH[max(0, min(4, lv))] + (255,))
img.save(f'{OUT}/core_cocoon_chitin.png')

# ядро внутри: светящийся сгусток, пульсирует (20 кадров по 3 тика, но ритм вдвое чаще, чем мембрана)
img = Image.new('RGBA', (16, 16 * FRAMES))
for f in range(FRAMES):
    beat = 0.5 - 0.5 * math.cos(4 * math.pi * f / FRAMES)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 10.6
            k = max(0.0, 1 - d) * (0.55 + 0.45 * beat)
            c = lerp(hx('3a0f52'), hx('d888ff'), min(1, k * 1.1))
            if rnd.random() < 0.05:
                c = lerp(c, hx('ffffff'), 0.3)
            img.putpixel((x, y + f * 16), c + (255,))
img.save(f'{OUT}/core_cocoon_core.png')
with open(f'{OUT}/core_cocoon_core.png.mcmeta', 'w') as fh:
    fh.write(META)

# мембрана: сеть жил по полупрозрачной плёнке
veins = set()
for _ in range(5):
    x, y = rnd.uniform(0, 16), rnd.uniform(0, 16)
    a = rnd.uniform(0, 6.28)
    for _ in range(26):
        veins.add((int(x) % 16, int(y) % 16))
        a += rnd.uniform(-0.6, 0.6)
        x += math.cos(a) * 0.7
        y += math.sin(a) * 0.7
DIM, BRIGHT = hx('8a8296'), hx('e070ff')
VEIN_DIM, VEIN_BRIGHT = hx('5a2068'), hx('ffc8ff')
for lv in range(5):
    k = lv / 4
    img = Image.new('RGBA', (16, 16 * FRAMES))
    for f in range(FRAMES):
        breath = 0.5 - 0.5 * math.cos(2 * math.pi * f / FRAMES)
        glow = k * (0.75 + 0.25 * breath)
        for y in range(16):
            for x in range(16):
                if (x, y) in veins:
                    c = lerp(VEIN_DIM, VEIN_BRIGHT, min(1, 0.15 + glow))
                    a = 60 + int(150 * k)
                else:
                    c = lerp(DIM, BRIGHT, glow * 0.85)
                    a = 20 + int(85 * k) + int(12 * breath * k) + rnd.randint(0, 8)   # мутное стекло, полнее — гуще свет
                img.putpixel((x, y + f * 16), c + (a,))
    img.save(f'{OUT}/core_cocoon_membrane_{lv}.png')
    with open(f'{OUT}/core_cocoon_membrane_{lv}.png.mcmeta', 'w') as fh:
        fh.write(META)
print('ok')
