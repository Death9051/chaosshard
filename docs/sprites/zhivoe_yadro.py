"""Сеть Живого Ядра: Корень, Отросток (бок и верх), Кокон и Жук-переносчик.
Корень, Отросток и Кокон «дышат» как осквернённый кирпич: 20 кадров по 3 тика, прожилки разгораются и гаснут.

python3 zhivoe_yadro.py <папка textures/blocks>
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


GLOW_LO, GLOW_HI = hx('2a0e3c'), hx('c06af5')


def animate(name, color, glow, lo=GLOW_LO, hi=GLOW_HI):
    img = Image.new('RGB', (16, 16 * FRAMES))
    px = img.load()
    for f in range(FRAMES):
        breath = 0.5 - 0.5 * math.cos(2 * math.pi * f / FRAMES)
        for (x, y), c in color.items():
            g = glow.get((x, y), 0)
            if g > 0:
                c = lerp(c, lerp(lo, hi, breath), g * (0.3 + 0.7 * breath))
            px[x, y + f * 16] = c
    img.save(f'{OUT}/{name}.png')
    with open(f'{OUT}/{name}.png.mcmeta', 'w') as fh:
        fh.write(META)


# ---- Корень: сплетённые волокна, вдоль них тлеют жилы
rnd = random.Random(3)
BARK = [hx(c) for c in ('140c12', '1e1219', '2a1a22', '36222c', '442b37')]
color, glow = {}, {}
fibers = [rnd.uniform(0, 6.28) for _ in range(4)]
for y in range(16):
    for x in range(16):
        # волокна вьются по вертикали; между ними тёмные щели
        w = math.sin(x * 1.3 + math.sin(y * 0.6 + fibers[0]) * 1.6)
        level = 2 + int(round(w * 1.4)) + rnd.choice((-1, 0, 0, 1))
        color[x, y] = BARK[max(0, min(4, level))]
        if w < -0.75:
            glow[x, y] = 0.85      # жила в щели между волокнами
animate('core_root', color, glow)

# ---- Отросток: бок — плоть с поднимающимися усиками, верх — светящаяся почка
rnd = random.Random(5)
FLESH = [hx(c) for c in ('1a0f1e', '25142b', '311b39', '3f2449', '4e2e5a')]
color, glow = {}, {}
for y in range(16):
    for x in range(16):
        level = 2 + rnd.choice((-1, 0, 0, 0, 1))
        color[x, y] = FLESH[level]
for start in (2, 7, 12):
    x = start
    for y in range(15, -1, -1):
        color[x, y] = FLESH[4]
        glow[x, y] = 0.6 + 0.4 * (15 - y) / 15     # к верху усик светится сильнее
        if rnd.random() < 0.35:
            x = max(0, min(15, x + rnd.choice((-1, 1))))
animate('core_sprout_side', color, glow)
color, glow = {}, {}
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        level = 2 + rnd.choice((-1, 0, 0, 1))
        color[x, y] = FLESH[level]
        if d < 4.2:
            color[x, y] = FLESH[4]
            glow[x, y] = 1.0 - d / 6
        elif d < 5.2:
            color[x, y] = FLESH[0]
animate('core_sprout_top', color, glow)

# ---- Кокон: бледные нити поверх светящейся сердцевины
rnd = random.Random(9)
SILK = [hx(c) for c in ('5c4b66', '73607f', '8a7697', 'a28eb0')]
CORE = hx('3a1550')
color, glow = {}, {}
for y in range(16):
    for x in range(16):
        # нити обмотки идут наискось в две стороны
        a = (x + y * 2) % 5 == 0
        b = (x * 2 - y) % 6 == 0
        if a or b:
            color[x, y] = SILK[rnd.randint(1, 3)]
            glow[x, y] = 0.15
        else:
            color[x, y] = CORE
            glow[x, y] = 0.9
animate('core_cocoon', color, glow, lo=hx('3a1550'), hi=hx('d58cff'))

# ---- Жук-переносчик: хитин, развёртка под модель (панцирь, грудь, голова, бока, лапы)
CHITIN = [hx(c) for c in ('0f0a14', '1b1224', '2a1c38', '3b2850', '5a3d78')]
SHEEN = hx('8a5cc0')
img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
p = img.load()
# панцирь (0..8, 0..9): шов посередине, блик у верха надкрылий
for y in range(9):
    for x in range(8):
        level = 3 if y < 3 else 2
        if x in (3, 4):
            level = 1 if x == 3 else 2          # шов надкрылий
        if x in (0, 7) or y == 8:
            level = 1
        c = CHITIN[level]
        if y == 1 and x in (1, 6):
            c = SHEEN
        p[x, y] = c + (255,)
# грудь (8..14, 0..3)
for y in range(3):
    for x in range(8, 14):
        p[x, y] = (CHITIN[2] if y < 2 else CHITIN[1]) + (255,)
# голова (8..12, 3..5) и глаза
for y in range(3, 5):
    for x in range(8, 12):
        p[x, y] = CHITIN[1] + (255,)
p[8, 3], p[11, 3] = hx('c06af5') + (255,), hx('c06af5') + (255,)
# бока (0..16, 9..12)
for y in range(9, 12):
    for x in range(16):
        p[x, y] = CHITIN[0 if y == 11 else 1] + (255,)
# лапы (12..16, 12..13)
for x in range(12, 16):
    p[x, 12] = CHITIN[2] + (255,)
img.save(f'{OUT}/carrier_beetle.png')
print('ok')
