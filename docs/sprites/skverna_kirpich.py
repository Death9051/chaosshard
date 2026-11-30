"""Осквернённый кирпич (Defiled Lands) в виде обычной кладки, которая «дышит»: в швах между кирпичами
тлеют фиолетовые прожилки, разгораются и гаснут (20 кадров по 3 тика = 3 секунды на вдох).
Кладка как у обычного каменного кирпича, без рамки по краю: ряды по 8 пикселей, кирпич во всю ширину блока,
через ряд со сдвигом на половину — стена из таких блоков идёт сплошной.

Рисует три текстуры: обычный, треснутый и замшелый кирпич, и .mcmeta к каждой.
python3 skverna_kirpich.py <папка textures/blocks/decoration>
"""
import math
import random
import sys
from PIL import Image

OUT = sys.argv[1]
FRAMES = 20
N = 16


def hx(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


STONE = [hx(c) for c in ('140c1a', '1b1222', '22172a', '2a1d33', '33243d')]   # тень → блик
MORTAR = hx('0b0710')
GLOW_LO, GLOW_HI = hx('1e0b2b'), hx('9a4ad6')
MOSS = [hx(c) for c in ('2d2c25', '383a2c', '404234', '4c4f3c')]


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def layout():
    """Для каждого пикселя: шов или кирпич, и где он внутри кирпича."""
    cells = {}
    for y in range(N):
        row = y // 8
        ry = y % 8
        shift = 8 if row % 2 else 0
        for x in range(N):
            rx = (x + shift) % 16
            mortar = ry == 7 or rx == 15
            brick = (row, ((x + shift) // 16) % 2)
            cells[x, y] = (mortar, rx, ry, brick)
    return cells


def base(seed, cracked=False, mossy=False):
    """Неподвижная часть: камень с фаской, швы, где тлеет (сила свечения на пиксель), трещины, мох."""
    rnd = random.Random(seed)
    cells = layout()
    tone = {}
    for (x, y), (mortar, rx, ry, brick) in cells.items():
        if brick not in tone:
            tone[brick] = rnd.choice((-1, 0, 0, 1))
    color, glow = {}, {}
    # прожилки: где в шву свечение сильнее; гладкая волна, чтобы были «жилы», а не горошек
    phase = rnd.random() * 6.28
    for (x, y), (mortar, rx, ry, brick) in cells.items():
        if mortar:
            color[x, y] = MORTAR
            w = 0.78 + 0.22 * math.sin(x * 0.7 + y * 0.5 + phase)
            glow[x, y] = max(0.5, min(1.0, w + rnd.uniform(-0.08, 0.08)))
            continue
        level = 2 + tone[brick]
        if ry == 0 or rx == 0:
            level += 1            # верхний и левый край кирпича светлее
        if ry == 6 or rx == 14:
            level -= 1            # нижний и правый темнее
        if rnd.random() < 0.22:
            level += rnd.choice((-1, 1))
        color[x, y] = STONE[max(0, min(4, level))]
        # у самого шва камень чуть подсвечен изнутри
        near = ry == 6 or rx == 14
        glow[x, y] = 0.07 if near else 0.0
    if cracked:
        for start in ((3, 1), (11, 2), (6, 9), (12, 11)):
            x, y = start
            for _ in range(rnd.randint(3, 5)):
                if not cells[x % N, y % N][0]:
                    color[x % N, y % N] = MORTAR
                    glow[x % N, y % N] = 0.7
                x += rnd.choice((0, 1, 1))
                y += rnd.choice((0, 1))
    if mossy:
        for (x, y), (mortar, rx, ry, brick) in cells.items():
            # мох селится в швах и на нижних краях кирпичей, гуще снизу блока
            p = (0.55 if mortar else 0.2 if ry >= 5 else 0.05) * (0.6 + y / 24)
            if rnd.random() < p:
                color[x, y] = MOSS[rnd.randint(0, 3)]
                glow[x, y] = 0.0
    return color, glow


def frames(color, glow):
    img = Image.new('RGB', (N, N * FRAMES))
    px = img.load()
    for f in range(FRAMES):
        breath = 0.5 - 0.5 * math.cos(2 * math.pi * f / FRAMES)     # вдох: 0 → 1 → 0
        for (x, y), c in color.items():
            g = glow[x, y]
            if g > 0:
                hot = lerp(GLOW_LO, GLOW_HI, breath * g)
                c = lerp(c, hot, min(1.0, g * (0.35 + 0.65 * breath)) if c == MORTAR else g * breath)
            px[x, y + f * N] = c
    return img


META = '{\n  "animation": {\n    "frametime": 3,\n    "interpolate": true\n  }\n}\n'

for name, kw in (('stone_bricks_defiled', {}), ('stone_bricks_defiled_cracked', {'cracked': True}),
                 ('stone_bricks_defiled_mossy', {'mossy': True})):
    c, g = base(11, **kw)
    frames(c, g).save(f'{OUT}/{name}.png')
    with open(f'{OUT}/{name}.png.mcmeta', 'w') as fh:
        fh.write(META)
print('ok')
