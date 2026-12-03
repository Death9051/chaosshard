"""Кровосток: бок — тёмная кладка с потёками крови из швов, верх — решётка-сток над кровью, которая чуть колышется
(20 кадров по 3 тика), низ — кладка.

python3 krovostok.py <папка textures/blocks>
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


rnd = random.Random(31)
BRICK = [hx(c) for c in ('1c1014', '26161b', '311c22', '3d242b')]
MORTAR = hx('0e080a')
BLOOD = [hx(c) for c in ('4a0610', '6e0a18', '941424', 'b8263a')]


def bricks():
    px = {}
    for y in range(16):
        for x in range(16):
            row = y // 4
            shift = 4 if row % 2 else 0
            mortar = y % 4 == 3 or (x + shift) % 8 == 7
            px[x, y] = MORTAR if mortar else rnd.choice(BRICK)
    return px


side = bricks()
for x0 in (2, 9, 13):
    length = rnd.randint(4, 10)
    for y in range(length):
        side[x0, y] = BLOOD[2] if y < length - 2 else BLOOD[1]
    side[x0, length] = BLOOD[3]
img = Image.new('RGB', (16, 16))
for (x, y), c in side.items():
    img.putpixel((x, y), c)
img.save(f'{OUT}/blood_drain_side.png')
bottom = bricks()
img = Image.new('RGB', (16, 16))
for (x, y), c in bottom.items():
    img.putpixel((x, y), c)
img.save(f'{OUT}/blood_drain_bottom.png')
# верх: рамка из кладки, внутри решётка, под ней кровь с бликом, который ходит по кругу
img = Image.new('RGB', (16, 16 * FRAMES))
for f in range(FRAMES):
    t = 2 * math.pi * f / FRAMES
    for y in range(16):
        for x in range(16):
            if x < 2 or y < 2 or x > 13 or y > 13:
                c = BRICK[1] if (x + y) % 3 else BRICK[2]
                if x in (0, 15) or y in (0, 15):
                    c = BRICK[0]
            elif x % 3 == 2 or y % 3 == 2:
                c = hx('3a3036') if (x + y) % 2 else hx('4a3e44')   # решётка
            else:
                w = 0.5 + 0.5 * math.sin(x * 0.9 + y * 0.6 + t)
                c = BLOOD[1] if w < 0.4 else BLOOD[2] if w < 0.85 else BLOOD[3]
            img.putpixel((x, y + f * 16), c)
img.save(f'{OUT}/blood_drain_top.png')
with open(f'{OUT}/blood_drain_top.png.mcmeta', 'w') as fh:
    fh.write(META)
print('ok')
