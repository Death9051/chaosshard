"""Модели Корня, Отростка и стыка Коконов (см. korni.py). python3 korni_modeli.py <папка models>"""
import json
import sys

OUT = sys.argv[1]
SIDES = ('north', 'south', 'east', 'west', 'up', 'down')


def box(frm, to, tex, rot_long=None, uv=None):
    faces = {}
    for s in SIDES:
        f = {'texture': tex}
        if uv:
            f['uv'] = uv
        if rot_long and s in rot_long:
            f['rotation'] = 90
        faces[s] = f
    return {'from': list(frm), 'to': list(to), 'faces': faces}


def knot():
    return [
        box((5, 5, 5), (11, 11, 11), '#knot'),
        dict(box((5.5, 4.5, 5.5), (10.5, 11.5, 10.5), '#knot'), rotation={'angle': 45, 'axis': 'y', 'origin': [8, 8, 8]}),
    ]


def arm(kind):
    # отвод к северной грани (z = 0); остальные стороны дают повороты в blockstate
    cap = ((3, 3, 0), (13, 13, 1.5)) if kind == 'root' else ((4, 4, 0), (12, 12, 2))
    stalk_start = cap[1][2]
    els = [
        box((6.5, 6.5, stalk_start), (9.5, 9.5, 5.5), '#arm', rot_long=('east', 'west')),
        box((5.5, 5.5, stalk_start), (10.5, 10.5, stalk_start + 1), '#arm', rot_long=('east', 'west'), uv=[0, 0, 16, 4]),
        box(cap[0], cap[1], '#cap'),
    ]
    # бока шляпки: кора отвода, узкая полоса
    for s in ('east', 'west', 'up', 'down'):
        els[2]['faces'][s] = {'texture': '#arm', 'uv': [0, 0, 16, 2]}
    els[2]['faces']['south'] = {'texture': '#arm'}
    return els


def swap_xz(e):
    """Отвод с севера на запад/восток для предмета: поворот на 90° вокруг y."""
    (x1, y1, z1), (x2, y2, z2) = e['from'], e['to']
    return dict(e, **{'from': [z1, y1, x1], 'to': [z2, y2, x2]})


def write(name, model):
    with open(f'{OUT}/block/{name}.json', 'w') as fh:
        json.dump(model, fh, indent=1)


for kind in ('root', 'sprout'):
    tex = {'knot': f'chaosshard:blocks/core_{kind}_knot', 'arm': f'chaosshard:blocks/core_{kind}_arm',
           'cap': f'chaosshard:blocks/core_{kind}_cap', 'particle': f'chaosshard:blocks/core_{kind}_knot'}
    write(f'core_{kind}_knot', {'parent': 'block/block', 'textures': tex, 'elements': knot()})
    write(f'core_{kind}_arm', {'parent': 'block/block', 'textures': tex, 'elements': arm(kind)})
    # предмет: узел с отводами вниз и вверх
    down = [dict(e, **{'from': [e['from'][0], e['from'][2], e['from'][1]], 'to': [e['to'][0], e['to'][2], e['to'][1]]}) for e in arm(kind)]
    up = [dict(e, **{'from': [e['from'][0], 16 - e['to'][2], e['from'][1]], 'to': [e['to'][0], 16 - e['from'][2], e['to'][1]]}) for e in arm(kind)]
    for e in down + up:
        f = e['faces']
        # для вертикального отвода длинные стороны — north/south/east/west, торцы — up/down
        e['faces'] = {s: {k: v for k, v in (f['north'] if s in ('up', 'down') else f['east']).items() if k != 'rotation'} for s in SIDES}
    write(f'core_{kind}_item', {'parent': 'block/block', 'display': {
        'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
        'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
        'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.40, 0.40, 0.40]},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.40, 0.40, 0.40]}},
        'textures': tex, 'elements': knot() + down + up})

# стык Коконов: трубка к соседу с хитиновым воротником на границе блоков
dock_tex = {'dock': 'chaosshard:blocks/core_cocoon_dock', 'chitin': 'chaosshard:blocks/core_cocoon_chitin',
            'particle': 'chaosshard:blocks/core_cocoon_chitin'}
write('core_cocoon_dock', {'parent': 'block/block', 'ambientocclusion': False, 'textures': dock_tex, 'elements': [
    box((6, 3.5, 0), (10, 7.5, 3.2), '#dock', rot_long=('up', 'down')),
    box((5.5, 3, 0), (10.5, 8, 0.8), '#chitin', uv=[0, 0, 16, 3]),
]})
write('core_cocoon_dock_up', {'parent': 'block/block', 'ambientocclusion': False, 'textures': dock_tex, 'elements': [
    box((6.2, 10.5, 6.2), (9.8, 16, 9.8), '#dock', rot_long=('north', 'south', 'east', 'west')),
    box((5.5, 15.2, 5.5), (10.5, 16, 10.5), '#chitin', uv=[0, 0, 16, 3]),
]})
print('ok')
