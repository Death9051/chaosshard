"""Искрорун-тихоходка: одна текстура 64x64 под ModelTardigrade.
Кожа сизо-фиолетовая в мелких складках и бугорках; голова с глазками и тёмным хоботком;
коготки тёмные; область (40..64, 0..14) почти белая: это светящиеся полосы, их цвет задаёт отрисовка.

python3 iskrorun.py <папка textures/entity>
"""
import random
import sys
from PIL import Image

OUT = sys.argv[1]


def hx(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


rnd = random.Random(7)
SKIN = [hx(c) for c in ('3c2e44', '4a3a52', '56445f', '62506c')]
img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
p = img.load()
for y in range(64):
    for x in range(40):
        lv = rnd.choice((1, 1, 2, 2, 2, 3, 0))
        if y % 3 == 0:
            lv = max(0, lv - 1)          # поперечные складки
        p[x, y] = SKIN[lv] + (255,)
        if rnd.random() < 0.05:
            p[x, y] = hx('7a6888') + (255,)   # бугорки
# лапы
for y in range(16, 40):
    for x in range(40, 52):
        p[x, y] = SKIN[rnd.choice((1, 2, 2, 3))] + (255,)
# коготки
for y in range(16, 18):
    for x in range(52, 60):
        p[x, y] = hx('1a1220') + (255,)
# глазки на морде (передняя грань головы: 4..10 x 4..9)
for (x, y) in ((5, 5), (8, 5)):
    p[x, y] = hx('120a16') + (255,)
    p[x + 1, y] = hx('c06af5') + (255,)
# хоботок: тёмное кольцо рта на торце (22..25 x 2..5)
for y in range(0, 5):
    for x in range(20, 30):
        p[x, y] = SKIN[0] + (255,)
for (x, y) in ((22, 2), (23, 2), (24, 2), (22, 3), (24, 3), (22, 4), (23, 4), (24, 4)):
    p[x, y] = hx('241a2c') + (255,)
p[23, 3] = hx('0a0508') + (255,)
# светящиеся полосы
for y in range(0, 14):
    for x in range(40, 64):
        v = rnd.randint(215, 255)
        p[x, y] = (v, v, v, 255)
img.save(f'{OUT}/spark_sheep.png')
print('ok')
