"""Искрорун: шкура (развёртка под ModelSheep2) и руно (под ModelSheep1), 64x32.
Шкура тёмная, с фиолетовыми глазами; руно в завитках, по нему бегут светлые прожилки (их яркость меняет отрисовка).

python3 iskrorun.py <папка textures/entity>
"""
import random
import sys
from PIL import Image

OUT = sys.argv[1]


def hx(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


rnd = random.Random(7)
SKIN = [hx(c) for c in ('1a1220', '231829', '2d1f34')]
img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
p = img.load()


def box(u, v, w, h, d, pal):
    # развёртка коробки: верх/низ (d×w), бока (d×h, w×h, d×h, w×h)
    for y in range(v, v + d + h):
        for x in range(u, u + 2 * d + 2 * w):
            if y < v + d and not (u + d <= x < u + d + 2 * w):
                continue
            p[x, y] = rnd.choice(pal) + (255,)


box(0, 0, 6, 6, 8, SKIN)          # голова
box(28, 8, 8, 16, 6, SKIN)        # тело
box(0, 16, 4, 12, 4, SKIN)        # ноги
# морда: глаза и нос на передней грани головы (u+d=8, v+d=8, 6×6)
for (x, y) in ((8, 10), (13, 10)):
    p[x, y] = hx('c06af5') + (255,)
    p[x, y + 1] = hx('8a3fc0') + (255,)
for (x, y) in ((10, 13), (11, 13)):
    p[x, y] = hx('0d0810') + (255,)
img.save(f'{OUT}/spark_sheep.png')

# руно: светлое (его красит и подсвечивает отрисовка), завитки темнее, прожилки ярче
FUR = [hx(c) for c in ('b9a6c8', 'c9b6d8', 'd8c8e6')]
img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
p = img.load()


def fur(u, v, w, h, d):
    for y in range(v, v + d + h):
        for x in range(u, u + 2 * d + 2 * w):
            if y < v + d and not (u + d <= x < u + d + 2 * w):
                continue
            c = rnd.choice(FUR)
            if (x * 3 + y * 5) % 7 == 0:
                c = hx('8a7898')            # завиток
            if (x + y * 2) % 11 == 0 or (x * 2 - y) % 13 == 0:
                c = hx('ffffff')            # прожилка
            p[x, y] = c + (255,)


fur(0, 0, 6, 6, 6)
fur(28, 8, 8, 16, 6)
fur(0, 16, 4, 6, 4)
img.save(f'{OUT}/spark_sheep_fur.png')
print('ok')

# наросты: 32x32, слева сверху кость/хитин, слева снизу светящиеся гнойники
BONE = [hx(c) for c in ('b8a898', 'cbbca9', 'ddd0bf', '9c8a7a')]
GLOW = [hx(c) for c in ('e6a0ff', 'f2c8ff', 'c06af5')]
img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
p = img.load()
for y in range(16):
    for x in range(32):
        p[x, y] = rnd.choice(BONE) + (255,)
for y in range(16, 32):
    for x in range(32):
        p[x, y] = rnd.choice(GLOW) + (255,)
img.save(f'{OUT}/spark_sheep_growth.png')
print('ok')
