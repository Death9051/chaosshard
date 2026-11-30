"""Осквернённая пашня: верх 16x16. Тёмная влажная скверная земля, борозды поперёк, по гребням тусклый фиолетовый отлив.
python3 skverna_pashnya.py <выход.png>
"""
import random
import sys
from PIL import Image

random.seed(5)


def hx(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


# скверная земля (dirt_defiled), только темнее: пашня всегда влажная
SOIL = [hx(c) for c in ('1a121c', '241a28', '2e2232', '3a2b3f', '47354d')]
SHEEN = hx('503066')

img = Image.new('RGB', (16, 16))
p = img.load()
for y in range(16):
    r = y % 4                      # борозда в 4 пикселя: гребень, склон, дно, склон
    for x in range(16):
        # борозды прерываются комьями, как у обычной пашни
        level = {0: 3, 1: 2, 2: 1, 3: 2}[r]
        if r == 2 and (x + y * 3) % 7 in (0, 1):
            level = 2
        # гребни чуть волнистые, а комья земли разные
        if r == 0 and random.random() < 0.25:
            level = 4
        if random.random() < 0.25:
            level += random.choice((-1, 1))
        level = max(0, min(4, level))
        c = SOIL[level]
        if r == 0 and random.random() < 0.12:
            c = SHEEN
        p[x, y] = c
img.save(sys.argv[1])
print('ok')
