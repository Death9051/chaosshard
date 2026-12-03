"""Фон ветки квестов «Плоть»: тьма с багрово-фиолетовыми облаками, посередине силуэт Жилодрева,
по стволу и корням бегут светящиеся жилы. 1024x1024, как остальные фоны.

python3 fon_plot.py <путь к quest_bg_flesh.png>
"""
import math
import random
import sys
from PIL import Image, ImageDraw, ImageFilter

OUT = sys.argv[1]
N = 1024
rnd = random.Random(14)
img = Image.new('RGB', (N, N), (6, 3, 8))
# облака
fog = Image.new('RGB', (N, N), (0, 0, 0))
d = ImageDraw.Draw(fog)
for _ in range(26):
    x, y, r = rnd.randint(0, N), rnd.randint(0, N), rnd.randint(80, 240)
    c = rnd.choice(((70, 14, 52), (52, 16, 78), (84, 20, 40), (40, 10, 60)))
    d.ellipse((x - r, y - r, x + r, y + r), fill=c)
fog = fog.filter(ImageFilter.GaussianBlur(70))
img = Image.blend(img, fog, 0.75)
# звёзды-споры
d = ImageDraw.Draw(img)
for _ in range(500):
    x, y = rnd.randint(0, N - 1), rnd.randint(0, N - 1)
    v = rnd.randint(60, 150)
    d.point((x, y), fill=(v, int(v * 0.6), v))
# силуэт дерева и жилы
sil = Image.new('L', (N, N), 0)
veins = Image.new('L', (N, N), 0)
ds, dv = ImageDraw.Draw(sil), ImageDraw.Draw(veins)


def branch(x, y, ang, length, width, depth):
    if depth == 0 or length < 8:
        r = rnd.randint(34, 52)
        ds.ellipse((x - r, y - r * 0.8, x + r, y + r * 0.8), fill=255)      # ком кроны
        dv.ellipse((x - 4, y - 4, x + 4, y + 4), fill=255)
        return
    x2, y2 = x + math.cos(ang) * length, y + math.sin(ang) * length
    ds.line((x, y, x2, y2), fill=255, width=int(width))
    dv.line((x, y, x2, y2), fill=200, width=max(1, int(width / 6)))
    for k in range(2 if depth > 1 else 3):
        branch(x2, y2, ang + rnd.uniform(-0.75, 0.75), length * rnd.uniform(0.62, 0.8), width * 0.66, depth - 1)


ground = 760
ds.rectangle((0, ground, N, N), fill=0)
branch(N / 2, ground, -math.pi / 2, 190, 78, 5)
# корни под землёй
for k in range(7):
    a = math.pi / 2 + rnd.uniform(-1.2, 1.2)
    x, y, w = N / 2, ground, 18
    for s in range(6):
        x2, y2 = x + math.cos(a) * 40, y + math.sin(a) * 26
        dv.line((x, y, x2, y2), fill=230, width=max(1, int(w / 4)))
        x, y, a, w = x2, y2, a + rnd.uniform(-0.5, 0.5), w * 0.8
img.paste((10, 5, 12), mask=sil)
glow = veins.filter(ImageFilter.GaussianBlur(6))
img = Image.composite(Image.new('RGB', (N, N), (200, 90, 240)), img, glow.point(lambda v: int(v * 0.8)))
img = Image.composite(Image.new('RGB', (N, N), (255, 190, 255)), img, veins.point(lambda v: int(v * 0.9)))
# сердцевина у основания
core = Image.new('L', (N, N), 0)
ImageDraw.Draw(core).ellipse((N / 2 - 18, ground - 40, N / 2 + 18, ground - 4), fill=255)
img = Image.composite(Image.new('RGB', (N, N), (240, 150, 255)), img, core.filter(ImageFilter.GaussianBlur(14)))
img.save(OUT)
print('ok')
