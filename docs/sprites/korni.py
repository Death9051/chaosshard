"""Корень, Отросток и стык Коконов сети Живого Ядра.

Корень и Отросток теперь не полный блок: узел в центре и отводы к соседям с энергией, на грани блока отвод
кончается шляпкой. У Корня (пьёт энергию) кора тёмная, жилы малиновые, шляпка-присоска. У Отростка (кормит машины)
кора фиолетовая, жилы сиреневые, шляпка-бутон. Стык Коконов: хитиновые кольца и мутная мембрана, по которой бежит свет.
Всё дышит: 20 кадров по 3 тика.

python3 korni.py <папка textures/blocks>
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
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(len(a)))


def ramp(pal, v):
    v = max(0.0, min(0.999, v)) * (len(pal) - 1)
    i = int(v)
    return lerp(pal[i], pal[i + 1], v - i)


KINDS = {
    'root': dict(bark=[hx(c) for c in ('140a0d', '24121a', '361b24', '4c2630', '67363e')],
                 dim=hx('5c0f2c'), glow=hx('ff5c96'), hot=hx('ffd0e0'), seed=31),
    'sprout': dict(bark=[hx(c) for c in ('140c22', '211538', '30204f', '43306c', '5d4590')],
                   dim=hx('3c1a6a'), glow=hx('c98cff'), hot=hx('f4e4ff'), seed=47),
}


def save(img, name):
    img.save(f'{OUT}/{name}.png')
    with open(f'{OUT}/{name}.png.mcmeta', 'w') as fh:
        fh.write(META)


for kind, P in KINDS.items():
    rnd = random.Random(P['seed'])
    noise = [[rnd.random() for _ in range(16)] for _ in range(16)]

    # узел: волокна закручиваются вокруг середины, по ним вспыхивают жилы
    img = Image.new('RGBA', (16, 16 * FRAMES))
    for f in range(FRAMES):
        beat = 0.5 - 0.5 * math.cos(2 * math.pi * f / FRAMES)
        for y in range(16):
            for x in range(16):
                dx, dy = x - 7.5, y - 7.5
                r = math.hypot(dx, dy)
                ang = math.atan2(dy, dx)
                fib = 0.5 + 0.5 * math.sin(ang * 3 + r * 0.9)
                v = 0.15 + 0.55 * fib + 0.25 * noise[y][x]
                c = ramp(P['bark'], v)
                vein = abs(math.sin(ang * 3 + r * 0.9 - 1.4)) < 0.16 and 2 < r < 9
                if vein:
                    wave = 0.5 + 0.5 * math.cos(r * 0.8 - 2 * math.pi * f / FRAMES)
                    c = lerp(P['dim'], P['glow'], 0.25 + 0.75 * wave * (0.6 + 0.4 * beat))
                if r < 1.6:
                    c = lerp(P['glow'], P['hot'], 0.3 + 0.5 * beat)
                elif r < 2.6:
                    c = lerp(c, P['glow'], 0.5 + 0.3 * beat)
                img.putpixel((x, y + f * 16), c + (255,))
    save(img, f'core_{kind}_knot')

    # отвод: волокна вдоль, посередине жила, по ней бежит свет
    img = Image.new('RGBA', (16, 16 * FRAMES))
    for f in range(FRAMES):
        for y in range(16):
            for x in range(16):
                wav = math.sin(y * 0.7 + x * 1.9) * 0.5 + 0.5
                v = 0.2 + 0.45 * wav + 0.3 * noise[y][x]
                if x % 4 == 0:
                    v -= 0.25    # борозды между волокнами
                c = ramp(P['bark'], v)
                if x in (7, 8):
                    pulse = 0.5 + 0.5 * math.cos(2 * math.pi * (y / 8.0 - f / FRAMES * 2))
                    c = lerp(P['dim'], P['glow'], 0.2 + 0.8 * pulse ** 2)
                img.putpixel((x, y + f * 16), c + (255,))
    save(img, f'core_{kind}_arm')

    # шляпка на грани блока
    img = Image.new('RGBA', (16, 16 * FRAMES))
    for f in range(FRAMES):
        beat = 0.5 - 0.5 * math.cos(2 * math.pi * f / FRAMES)
        for y in range(16):
            for x in range(16):
                dx, dy = x - 7.5, y - 7.5
                r = math.hypot(dx, dy)
                ang = math.atan2(dy, dx)
                if kind == 'root':
                    # присоска: хитиновый обод, мясистые губы с бороздами, светящийся зев
                    if r > 6.6:
                        c = ramp(P['bark'], 0.55 + 0.35 * (1 if (x + y) % 5 == 0 else 0) + 0.1 * noise[y][x])
                    elif r > 6.0:
                        c = P['bark'][0]
                    elif r > 3.2:
                        groove = abs(math.sin(ang * 6)) < 0.22
                        c = ramp(P['bark'], 0.35 + 0.4 * (r - 3.2) / 2.8 + 0.15 * noise[y][x] - (0.3 if groove else 0))
                    elif r > 2.4:
                        c = lerp(P['dim'], P['glow'], 0.4 + 0.6 * beat)
                    else:
                        c = lerp(P['bark'][0], P['dim'], 0.6 + 0.4 * beat)
                else:
                    # бутон: пять лепестков с тёмной каймой, в сердцевине свет
                    petal = abs(math.cos(ang * 5 / 2)) ** 1.5
                    edge = 4.2 + 3.6 * petal
                    if r < 2.4:
                        c = lerp(P['glow'], P['hot'], 0.35 + 0.65 * beat)
                    elif r < edge - 0.9:
                        c = ramp(P['bark'], 0.45 + 0.5 * (1 - r / 8) + 0.1 * noise[y][x])
                        if abs(math.sin(ang * 5 / 2)) < 0.12:
                            c = lerp(c, P['glow'], 0.35 * beat + 0.2)   # жилка по лепестку
                    elif r < edge:
                        c = P['bark'][0]
                    else:
                        c = ramp(P['bark'], 0.12 + 0.15 * noise[y][x])
                img.putpixel((x, y + f * 16), c + (255,))
    save(img, f'core_{kind}_cap')

# стык Коконов: два хитиновых кольца и мутная мембрана, по которой бежит свет
rnd = random.Random(5)
CH = [hx(c) for c in ('120b12', '1d121d', '2a1b2b', '3a283c', '57405c')]
img = Image.new('RGBA', (16, 16 * FRAMES))
for f in range(FRAMES):
    for y in range(16):
        for x in range(16):
            ring = x in (0, 1, 14, 15) or x in (7, 8)
            if ring:
                lv = 3 if y % 4 == 0 else 2
                if x in (1, 8, 15):
                    lv -= 1
                c, a = CH[lv], 255
            else:
                pulse = 0.5 + 0.5 * math.cos(2 * math.pi * (x / 16.0 - f / FRAMES))
                c = lerp(hx('8a8296'), hx('e070ff'), 0.25 + 0.6 * pulse)
                a = 90 + int(70 * pulse) + rnd.randint(0, 10)
                if y in (5, 10) and rnd.random() < 0.8:
                    c, a = lerp(hx('5a2068'), hx('ffc8ff'), pulse), 200
            img.putpixel((x, y + f * 16), c + (a,))
save(img, 'core_cocoon_dock')
print('ok')
