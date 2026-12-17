"""0.46.0 part 1: the natural Neighbourhood: siding, windows, floorboards, night ceiling, fog walls and the home
furniture. All drawn here, own designs. Run: python3 tools/gen_0460.py"""
import json, os, random, math
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{R}/assets/office_rooms'; D = f'{R}/data/office_rooms'; O = 'office_rooms:'
M = f'{A}/models/block'
rnd = random.Random(460)


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1)


def n(a=5): return rnd.randint(-a, a)
def cl(c): return tuple(max(0, min(255, int(v))) for v in c[:3]) + ((int(c[3]) if len(c) > 3 else 255),)
def nz(c, a=4): return tuple(v + n(a) for v in c[:3]) + tuple(c[3:])
def sh(c, k): return tuple(v * k for v in c[:3]) + tuple(c[3:])


def tex(name, fn, size=16):
    im = Image.new('RGBA', (size, size)); px = im.load()
    for y in range(size):
        for x in range(size):
            px[x, y] = cl(fn(x, y))
    im.save(f'{A}/textures/block/{name}.png')


# ---- textures -----------------------------------------------------------------------------------------------------
def night(x, y):
    if rnd.random() < 0.012: return (200, 205, 225) if rnd.random() < 0.5 else (140, 150, 180)
    return nz((14, 16, 28), 2)
tex('hood_night_ceiling', night)
tex('hood_fog_wall', lambda x, y: nz((34, 37, 45), 2) if (y % 8) else nz((30, 33, 40), 1))
SIDING = {'white': (222, 222, 214), 'blue': (146, 172, 194), 'sage': (152, 172, 140), 'beige': (208, 192, 160)}
for k, c in SIDING.items():
    def sid(x, y, c=c):
        r = y % 4
        if r == 3: return nz(sh(c, 0.62), 2)                                 # shadow under each board
        if r == 0: return nz(sh(c, 1.06), 3)
        if (x + (y // 4) * 5) % 16 == 0: return nz(sh(c, 0.8), 2)           # board joints
        return nz(c, 4) if rnd.random() > 0.04 else nz(sh(c, 0.85), 3)       # a little weather
    tex(f'home_siding_{k}', sid)
tex('home_trim', lambda x, y: nz((236, 234, 226), 3) if x % 15 else nz((200, 198, 190), 2))
def boards(x, y):
    b = y // 4
    if y % 4 == 3: return nz((86, 56, 34), 2)
    if (x + b * 7) % 16 == 0: return nz((96, 62, 38), 2)
    base = ((156, 108, 66), (146, 100, 60), (164, 114, 70), (150, 104, 64))[b]
    return nz(base, 5) if (x * 3 + y) % 9 else nz(sh(base, 0.9), 3)
tex('home_floorboards', boards)
def window(x, y):
    if x in (0, 15) or y in (0, 15): return nz((232, 230, 222), 3)          # frame
    if x in (7, 8) or y in (7, 8): return nz((226, 224, 216), 3)            # mullions
    if x in (1, 2, 13, 14):                                                   # curtains, folded
        return nz((168, 64, 56), 6) if (x + y // 3) % 2 else nz((140, 50, 44), 4)
    if x + y in (6, 7, 21, 22): return (210, 225, 235, 120)                  # a reflection
    return (120, 150, 170, 80)
tex('home_window', window)
def boarded(x, y):
    if x in (0, 15) or y in (0, 15): return nz((200, 196, 186), 3)
    if 2 <= y <= 5 or 9 <= y <= 12:
        if x in (2, 13) and y in (3, 10): return (60, 60, 64)               # nails
        return nz((124, 92, 60), 6) if x % 5 else nz((104, 76, 50), 3)
    return nz((24, 24, 28), 2)
tex('home_window_boarded', boarded)
def rug(x, y):
    if x in (0, 15) or y in (0, 15): return nz((200, 184, 150), 3)
    if x in (1, 14) or y in (1, 14): return nz((120, 40, 36), 3)
    if (x + y) % 6 == 0 or (x - y) % 6 == 0: return nz((210, 190, 150), 4)
    return nz((150, 52, 44), 5)
tex('home_rug', rug)
# furniture materials
tex('home_fabric_green', lambda x, y: nz((78, 100, 76), 5) if (x + y * 2) % 7 else nz((64, 84, 62), 3))
tex('home_fabric_brown', lambda x, y: nz((132, 88, 56), 5) if (x * 2 + y) % 7 else nz((110, 72, 46), 3))
tex('home_fabric_cushion', lambda x, y: nz((90, 114, 86), 4) if 0 < x < 15 and 0 < y < 15 else nz((60, 80, 58), 2))
tex('home_wood_light', lambda x, y: nz((170, 126, 82), 4) if y % 5 else nz((146, 104, 66), 3))
tex('home_wood_dark', lambda x, y: nz((92, 60, 38), 4) if (y + x // 6) % 5 else nz((74, 48, 30), 3))
tex('home_enamel', lambda x, y: nz((236, 236, 230), 3))
tex('home_steel', lambda x, y: nz((150, 154, 160), 5))
tex('home_iron', lambda x, y: nz((36, 38, 42), 3))
tex('home_paper', lambda x, y: nz((232, 226, 210), 3) if y % 3 else nz((150, 150, 170), 4))
tex('home_quilt', lambda x, y: nz((70, 96, 150), 4) if ((x // 4) + (y // 4)) % 2 else nz((196, 186, 160), 4))
tex('home_linen', lambda x, y: nz((234, 232, 224), 3))
tex('home_shade', lambda x, y: nz((226, 210, 170), 4) if y % 4 else nz((200, 184, 146), 3))
tex('home_shade_lit', lambda x, y: nz((255, 236, 180), 3) if y % 4 else nz((240, 214, 150), 3))
tex('home_glass_lit', lambda x, y: nz((255, 226, 150), 4) if 0 < x < 15 and 0 < y < 15 else nz((40, 40, 44), 2))
tex('home_glass_dark', lambda x, y: (70, 76, 80, 255) if 0 < x < 15 and 0 < y < 15 else nz((40, 40, 44), 2))
def doors(x, y):                                                                 # two cabinet doors
    if x in (0, 15) or y in (0, 15) or x in (7, 8): return nz((84, 54, 34), 2)
    if x in (6, 9) and 6 <= y <= 9: return (200, 190, 150)
    return nz((128, 86, 54), 4) if (x + y) % 5 else nz((112, 74, 46), 3)
tex('home_doors', doors)
def drawers_w(x, y):
    if y in (0, 15) or x in (0, 15) or y == 5: return nz((190, 190, 184), 2)
    if 6 <= x <= 9 and y in (2, 9): return nz((120, 120, 124), 3)
    return nz((228, 228, 222), 3)
tex('home_counter_front', drawers_w)
def oven(x, y):
    if y < 3: return (60, 60, 64) if x not in (3, 6, 9, 12) else (200, 200, 196)   # knobs
    if 3 <= y <= 4 and 3 <= x <= 12: return nz((180, 180, 186), 3)              # handle
    if 6 <= y <= 13 and 3 <= x <= 12: return nz((30, 30, 34), 2) if (x + y) % 7 else (70, 60, 50)
    return nz((224, 224, 220), 3)
tex('home_oven_front', oven)
def stove_top(x, y):
    for cx, cy in ((4, 4), (11, 4), (4, 11), (11, 11)):
        d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
        if 2.2 <= d <= 3.2: return (40, 40, 44)
        if d < 2.2: return (70, 70, 74)
    return nz((230, 230, 226), 2)
tex('home_stove_top', stove_top)
def sink_top(x, y):
    if 3 <= x <= 12 and 2 <= y <= 11: return nz((176, 180, 186), 5) if not (x in (7, 8) and y in (6, 7)) else (50, 50, 54)
    return nz((210, 200, 180), 3)                                                # laminate
tex('home_sink_top', sink_top)
tex('home_countertop', lambda x, y: nz((210, 200, 180), 4))
def fridge_lo(x, y):
    if x in (0, 15) or y in (0, 15): return nz((200, 200, 196), 2)
    if x == 13 and 2 <= y <= 13: return nz((150, 152, 156), 3)
    return nz((238, 238, 232), 2)
tex('home_fridge_lo', fridge_lo)
def fridge_hi(x, y):
    if x in (0, 15) or y == 15 or y == 6: return nz((200, 200, 196), 2)
    if x == 13 and (2 <= y <= 5 or 8 <= y <= 13): return nz((150, 152, 156), 3)
    if (x, y) in ((4, 9), (5, 9), (8, 11)): return (200, 60, 50)                 # magnets
    if (x, y) in ((6, 12), (9, 8)): return (60, 120, 200)
    if 3 <= x <= 6 and 10 <= y <= 13 and (x, y) not in ((3, 10),): return nz((236, 226, 190), 3)   # a note
    return nz((238, 238, 232), 2)
tex('home_fridge_hi', fridge_hi)
def books(x, y):
    if x in (0, 15) or y in (0, 7, 8, 15): return nz((84, 54, 34), 2)
    col = ((140, 40, 40), (40, 70, 120), (50, 100, 60), (170, 140, 60), (90, 60, 110), (200, 190, 170))
    k = (x * 7 + (y // 8) * 3) % 6
    top = 2 + (x * 5 + y // 8) % 3
    if y % 8 < top: return nz((40, 26, 16), 2)
    return nz(col[k], 6)
tex('home_books', books)
def tv_screen(x, y):
    if x in (0, 15) or y in (0, 15): return nz((40, 40, 42), 2)
    if x == 14 or y == 14: return nz((30, 30, 32), 2)
    if 2 <= x <= 5 and 2 <= y <= 4: return (90, 100, 104)                          # a reflection
    return nz((36, 42, 44), 3)
tex('home_tv_screen', tv_screen)
tex('home_tv_body', lambda x, y: nz((86, 80, 72), 3) if (x + y) % 9 else nz((70, 66, 60), 2))
def wardrobe(x, y):
    if x in (0, 15) or x in (7, 8): return nz((70, 46, 28), 2)
    if x in (6, 9) and 4 <= y <= 9: return (200, 180, 120)
    return nz((106, 70, 44), 4) if y % 6 else nz((92, 60, 38), 3)
tex('home_wardrobe_front', wardrobe)
# four pictures (no faces, no real places): a lake, a house, flowers, a family on a hill (silhouettes)
def pic(fn):
    def f(x, y):
        if x in (0, 15) or y in (0, 15): return nz((96, 64, 38), 3)
        if x in (1, 14) or y in (1, 14): return nz((214, 200, 170), 3)
        return fn(x, y)
    return f
tex('home_picture_0', pic(lambda x, y: (150, 190, 220) if y < 7 else (70, 120, 70) if y < 9 else nz((60, 100, 150), 4)))
tex('home_picture_1', pic(lambda x, y: (180, 74, 60) if 5 <= x <= 10 and y == 5 + abs(x - 8) // 2 - 1 or (5 <= x <= 10 and 4 <= y < 6 and abs(x - 7.5) <= 6 - y) else
                          (230, 226, 210) if 5 <= x <= 10 and 6 <= y <= 11 else (110, 160, 90) if y > 10 else (170, 200, 230)))
tex('home_picture_2', pic(lambda x, y: (220, 200, 60) if (x - 5) ** 2 + (y - 6) ** 2 <= 2 else (200, 70, 90) if (x - 10) ** 2 + (y - 8) ** 2 <= 2
                          else (60, 120, 60) if x in (5, 10) and y > 7 else nz((236, 232, 220), 3)))
tex('home_picture_3', pic(lambda x, y: (40, 40, 44) if (x in (5, 6) and 7 <= y <= 11) or (x in (9, 10) and 6 <= y <= 11) or (x == 7 and 9 <= y <= 11)
                          or (x, y) in ((5, 6), (6, 6), (9, 5), (10, 5), (7, 8)) else (150, 170, 120) if y > 11 else (220, 190, 150)))
tex('home_mailbox', lambda x, y: nz((40, 60, 44), 3) if y % 6 else nz((30, 46, 34), 2))
tex('home_flag', lambda x, y: nz((190, 40, 36), 4))
tex('home_bench_slats', lambda x, y: nz((140, 98, 60), 5) if y % 4 else nz((70, 48, 30), 2))
tex('home_toilet_tank', lambda x, y: nz((238, 238, 234), 2) if not (y == 2 and 6 <= x <= 9) else (170, 170, 176))


# ---- models ---------------------------------------------------------------------------------------------------------
FACES = ('north', 'south', 'east', 'west', 'up', 'down')
YR = {"north": 0, "east": 90, "south": 180, "west": 270}


def el(f, t, tx, glow=0, **over):
    e = {"from": f, "to": t, "faces": {k: {"texture": "#" + over.get(k, tx)} for k in FACES}}
    if glow: e["forge_data"] = {"block_light": glow, "sky_light": glow}
    return e


def model(name, elems, texs, rt=None):
    t = {k: (v if ':' in v else O + 'block/' + v) for k, v in texs.items()}; t['particle'] = t[next(iter(texs))]
    m = {"parent": "minecraft:block/block", "textures": t, "elements": elems}
    if rt: m["render_type"] = rt
    w(f'{M}/{name}.json', m)


def legs4(x0, z0, x1, z1, h, t, s=1.5):
    return [el([x0, 0, z0], [x0 + s, h, z0 + s], t), el([x1 - s, 0, z0], [x1, h, z0 + s], t),
            el([x0, 0, z1 - s], [x0 + s, h, z1], t), el([x1 - s, 0, z1 - s], [x1, h, z1], t)]


def sofa(arm_l, arm_r, fab):
    e = [el([0, 2, 2], [16, 6, 16], fab), el([0, 6, 3], [16, 8, 12], 'c'), el([0, 6, 12], [16, 16, 16], fab)]
    if arm_l: e.append(el([0, 6, 2], [2.5, 11, 16], fab))
    if arm_r: e.append(el([13.5, 6, 2], [16, 11, 16], fab))
    e += [el([1, 0, 3], [3, 2, 5], 'f'), el([13, 0, 3], [15, 2, 5], 'f'), el([1, 0, 13], [3, 2, 15], 'f'), el([13, 0, 13], [15, 2, 15], 'f')]
    return e


def counter_body(front):
    return [el([0, 0, 1], [16, 14, 16], 'b', north=front), el([0, 14, 0], [16, 16, 16], 't')]


PIECES = {
    'home_sofa': {0: sofa(True, False, 'g'), 1: sofa(False, False, 'g'), 2: sofa(False, True, 'g'),
                  'tex': {'g': 'home_fabric_green', 'c': 'home_fabric_cushion', 'f': 'home_wood_dark'}},
    'home_armchair': {0: sofa(True, True, 'g'), 'tex': {'g': 'home_fabric_brown', 'c': 'home_fabric_brown', 'f': 'home_wood_dark'}},
    'home_coffee_table': {0: [el([1, 6, 2], [15, 7.5, 14], 'w')] + legs4(1.5, 2.5, 14.5, 13.5, 6, 'w') +
                             [el([4, 7.5, 5], [9, 8, 10], 'p'), el([10, 7.5, 7], [12, 10, 9], 'm')],
                          'tex': {'w': 'home_wood_light', 'p': 'home_paper', 'm': 'home_enamel'}},
    'home_tv_cabinet': {0: [el([0, 0, 3], [16, 10, 16], 'w', north='d')], 'tex': {'w': 'home_wood_dark', 'd': 'home_doors'}},
    'home_crt_tv': {0: [el([2, 0, 3], [14, 11, 13], 'b', north='s'), el([4, 1, 13], [12, 9, 15], 'b'),
                        el([7, 11, 8], [9, 12, 10], 'i'), el([5, 12, 8.5], [5.6, 16, 9.1], 'i'), el([10.4, 12, 8.5], [11, 16, 9.1], 'i')],
                    'tex': {'b': 'home_tv_body', 's': 'home_tv_screen', 'i': 'home_iron'}},
    'home_bookcase': {0: [el([0, 0, 4], [16, 16, 16], 'w', north='k')], 1: [el([0, 0, 4], [16, 15, 16], 'w', north='k'), el([0, 15, 3], [16, 16, 16], 'w')],
                      'tex': {'w': 'home_wood_dark', 'k': 'home_books'}},
    'home_fridge': {0: [el([1, 0, 2], [15, 16, 16], 'e', north='l')], 1: [el([1, 0, 2], [15, 14, 16], 'e', north='h')],
                    'tex': {'e': 'home_enamel', 'l': 'home_fridge_lo', 'h': 'home_fridge_hi'}},
    'home_counter': {0: counter_body('f'),
                     1: [el([0, 0, 1], [16, 14, 16], 'b', north='o'), el([0, 14, 0], [16, 15.5, 16], 'b', up='s')],
                     2: counter_body('f')[:1] + [el([0, 14, 0], [16, 16, 16], 't', up='k'), el([7, 16, 12], [9, 20, 14], 'm'), el([7, 19, 9], [9, 20, 12], 'm')],
                     'tex': {'b': 'home_enamel', 'f': 'home_counter_front', 't': 'home_countertop', 'o': 'home_oven_front', 's': 'home_stove_top',
                             'k': 'home_sink_top', 'm': 'home_steel'}},
    'home_wall_cabinet': {0: [el([0, 2, 8], [16, 14, 16], 'e', north='d')], 'tex': {'e': 'home_enamel', 'd': 'home_doors'}},
    'home_dining_table': {0: [el([0, 12, 0], [16, 13.5, 16], 'w')] + legs4(1, 1, 15, 15, 12, 'w'), 'tex': {'w': 'home_wood_light'}},
    'home_dining_chair': {0: [el([3, 6, 3], [13, 7, 13], 'w'), el([3, 7, 12], [13, 16, 13], 'w')] + legs4(3, 3, 13, 13, 6, 'w', 1.2),
                          'tex': {'w': 'home_wood_light'}},
    'home_floor_lamp': {0: [el([5, 0, 5], [11, 1, 11], 'i'), el([7.5, 1, 7.5], [8.5, 16, 8.5], 'i')],
                        1: [el([7.5, 0, 7.5], [8.5, 8, 8.5], 'i'), el([4, 8, 4], [12, 15, 12], 's', up='i', down='i')],
                        2: [el([7.5, 0, 7.5], [8.5, 8, 8.5], 'i'), el([4, 8, 4], [12, 15, 12], 'l', glow=15, up='i', down='l')],
                        'tex': {'i': 'home_iron', 's': 'home_shade', 'l': 'home_shade_lit'}},
    'home_pendant': {0: [el([7.5, 9, 7.5], [8.5, 16, 8.5], 'i'), el([4, 5, 4], [12, 9, 12], 's'), el([6, 4, 6], [10, 5, 10], 's')],
                     'tex': {'i': 'home_iron', 's': 'home_shade'}},
    'home_bed': {0: [el([0, 2, 0], [16, 7, 16], 'q', up='n'), el([0, 0, 14], [16, 14, 16], 'w'), el([2, 7, 8], [14, 9, 13], 'n'),
                     el([0, 0, 0], [2, 2, 2], 'w'), el([14, 0, 0], [16, 2, 2], 'w')],
                 1: [el([0, 2, 0], [16, 7.5, 16], 'q'), el([0, 0, 0], [16, 6, 1], 'w')],
                 'tex': {'q': 'home_quilt', 'n': 'home_linen', 'w': 'home_wood_dark'}},
    'home_nightstand': {0: [el([2, 0, 2], [14, 10, 14], 'w', north='d'), el([6, 10, 6], [10, 11, 10], 'i'), el([7.5, 11, 7.5], [8.5, 13, 8.5], 'i'),
                            el([5.5, 13, 5.5], [10.5, 16, 10.5], 's')],
                        'tex': {'w': 'home_wood_dark', 'd': 'home_doors', 'i': 'home_iron', 's': 'home_shade'}},
    'home_wardrobe': {0: [el([0, 0, 2], [16, 16, 16], 'w', north='f')], 1: [el([0, 0, 2], [16, 14, 16], 'w', north='f'), el([0, 14, 1], [16, 15.5, 16], 'w')],
                      'tex': {'w': 'home_wood_dark', 'f': 'home_wardrobe_front'}},
    'home_desk': {0: [el([0, 12, 2], [16, 13, 16], 'w'), el([10, 0, 3], [16, 12, 16], 'w', north='d'), el([0, 0, 14], [1.5, 12, 16], 'w'),
                      el([0, 0, 3], [1.5, 12, 4.5], 'w'), el([2, 13, 8], [8, 13.5, 13], 'p'), el([11, 13, 11], [13, 17, 13], 'i'), el([10, 17, 9], [14, 19, 13], 's')],
                  'tex': {'w': 'home_wood_light', 'd': 'home_doors', 'p': 'home_paper', 'i': 'home_iron', 's': 'home_shade'}},
    'home_bathtub': {0: [el([0, 1, 1], [16, 2.5, 16], 'e'), el([0, 2.5, 1], [16, 9, 2.5], 'e'), el([0, 2.5, 14.5], [16, 9, 16], 'e'),
                         el([0, 2.5, 1], [1.5, 9, 16], 'e'), el([1, 0, 2], [3, 1, 4], 'm'), el([1, 0, 13], [3, 1, 15], 'm')],
                     1: [el([0, 1, 1], [16, 2.5, 16], 'e'), el([0, 2.5, 1], [16, 9, 2.5], 'e'), el([0, 2.5, 14.5], [16, 9, 16], 'e'),
                         el([14.5, 2.5, 1], [16, 9, 16], 'e'), el([13, 9, 7], [14.5, 11, 9], 'm'), el([11, 10, 7.5], [13, 11, 8.5], 'm'),
                         el([13, 0, 2], [15, 1, 4], 'm'), el([13, 0, 13], [15, 1, 15], 'm')],
                     'tex': {'e': 'home_enamel', 'm': 'home_steel'}},
    'home_toilet': {0: [el([4.5, 0, 3], [11.5, 6, 11], 'e'), el([3.5, 6, 2], [12.5, 7, 11], 'e'), el([3, 5, 11], [13, 14, 16], 't')],
                    'tex': {'e': 'home_enamel', 't': 'home_toilet_tank'}},
    'home_mailbox': {0: [el([7, 0, 7], [9, 16, 9], 'p')], 1: [el([7, 0, 7], [9, 4, 9], 'p'), el([4, 4, 3], [12, 11, 13], 'b'),
                                                            el([12, 7, 9], [12.6, 13, 10], 'f'), el([12, 12, 10], [12.6, 13, 12], 'f')],
                     'tex': {'p': 'home_wood_dark', 'b': 'home_mailbox', 'f': 'home_flag'}},
    'home_porch_light': {0: [el([6, 4, 15], [10, 12, 16], 'i'), el([7.5, 7, 13], [8.5, 8, 15], 'i'), el([5.5, 3, 10], [10.5, 11, 14], 'g', up='i', down='i'),
                             el([5, 11, 9.5], [11, 12, 14.5], 'i')],
                         1: [el([6, 4, 15], [10, 12, 16], 'i'), el([7.5, 7, 13], [8.5, 8, 15], 'i'), el([5.5, 3, 10], [10.5, 11, 14], 'l', glow=15, up='i', down='i'),
                             el([5, 11, 9.5], [11, 12, 14.5], 'i')],
                         'tex': {'i': 'home_iron', 'g': 'home_glass_dark', 'l': 'home_glass_lit'}},
    'hood_lamp_post': {0: [el([7, 0, 7], [9, 16, 9], 'i'), el([6, 0, 6], [10, 2, 10], 'i')],
                       1: [el([7, 0, 7], [9, 3, 9], 'i'), el([4.5, 3, 4.5], [11.5, 12, 11.5], 'g', up='i', down='i'), el([3.5, 12, 3.5], [12.5, 13.5, 12.5], 'i'),
                           el([6, 13.5, 6], [10, 15, 10], 'i')],
                       2: [el([7, 0, 7], [9, 3, 9], 'i'), el([4.5, 3, 4.5], [11.5, 12, 11.5], 'l', glow=15, up='i', down='i'), el([3.5, 12, 3.5], [12.5, 13.5, 12.5], 'i'),
                           el([6, 13.5, 6], [10, 15, 10], 'i')],
                       'tex': {'i': 'home_iron', 'g': 'home_glass_dark', 'l': 'home_glass_lit'}},
    'hood_bench': {0: [el([0, 6, 3], [16, 7, 12], 's'), el([0, 8, 13], [16, 14, 14], 's'), el([0.5, 0, 3], [2, 6, 12], 'i'), el([0.5, 6, 12], [2, 15, 14], 'i')],
                   1: [el([0, 6, 3], [16, 7, 12], 's'), el([0, 8, 13], [16, 14, 14], 's'), el([14, 0, 3], [15.5, 6, 12], 'i'), el([14, 6, 12], [15.5, 15, 14], 'i')],
                   'tex': {'s': 'home_bench_slats', 'i': 'home_iron'}},
}
pic_ = {'tex': {'w': 'home_wood_dark'}}
for k in range(4):
    pic_[k] = [el([1, 2, 15], [15, 14, 16], 'w', north=f'p{k}')]
    pic_['tex'][f'p{k}'] = f'home_picture_{k}'
PIECES['home_picture'] = pic_

for name, spec in PIECES.items():
    parts = sorted(k for k in spec if isinstance(k, int))
    for k in parts:
        model(f'{name}_{k}', spec[k], spec['tex'], rt=spec.get('rt'))
    var = {}
    for d in YR:
        for k in range(6):
            mk = k if k in parts else parts[0]
            v = {"model": O + f"block/{name}_{mk}"}
            if YR[d]: v["y"] = YR[d]
            var[f"facing={d},part={k}"] = v
    w(f'{A}/blockstates/{name}.json', {"variants": var})
    w(f'{A}/models/item/{name}.json', {"parent": O + f"block/{name}_{parts[0]}"})

CUBES = ['hood_night_ceiling', 'hood_fog_wall', 'home_siding_white', 'home_siding_blue', 'home_siding_sage', 'home_siding_beige', 'home_trim',
         'home_floorboards', 'home_window_boarded']
for c in CUBES:
    w(f'{M}/{c}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": O + f"block/{c}"}})
    w(f'{A}/blockstates/{c}.json', {"variants": {"": {"model": O + f"block/{c}"}}})
    w(f'{A}/models/item/{c}.json', {"parent": O + f"block/{c}"})
w(f'{M}/home_window.json', {"parent": "minecraft:block/cube_all", "textures": {"all": O + "block/home_window"}, "render_type": "minecraft:translucent"})
w(f'{A}/blockstates/home_window.json', {"variants": {"": {"model": O + "block/home_window"}}})
w(f'{A}/models/item/home_window.json', {"parent": O + "block/home_window"})
w(f'{M}/home_rug.json', {"parent": "minecraft:block/carpet", "textures": {"wool": O + "block/home_rug"}})
w(f'{A}/blockstates/home_rug.json', {"variants": {f"facing={d}": {"model": O + "block/home_rug"} for d in YR}})
w(f'{A}/models/item/home_rug.json', {"parent": O + "block/home_rug"})

ALL = list(PIECES) + CUBES + ['home_window', 'home_rug']
for name in ALL:
    w(f'{D}/loot_tables/blocks/{name}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + name}],
      "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

NAMES = {'hood_night_ceiling': 'Night Ceiling', 'hood_fog_wall': 'Fog Wall', 'home_siding_white': 'White Siding', 'home_siding_blue': 'Blue Siding',
         'home_siding_sage': 'Sage Siding', 'home_siding_beige': 'Beige Siding', 'home_trim': 'Corner Trim', 'home_floorboards': 'Floorboards',
         'home_window': 'House Window', 'home_window_boarded': 'Boarded Window', 'home_rug': 'Living Room Rug', 'home_sofa': 'Sofa',
         'home_armchair': 'Armchair', 'home_coffee_table': 'Coffee Table', 'home_tv_cabinet': 'TV Cabinet', 'home_crt_tv': 'Old Television',
         'home_bookcase': 'Bookcase', 'home_fridge': 'Fridge', 'home_counter': 'Kitchen Counter', 'home_wall_cabinet': 'Wall Cabinet',
         'home_dining_table': 'Dining Table', 'home_dining_chair': 'Dining Chair', 'home_floor_lamp': 'Floor Lamp', 'home_pendant': 'Pendant Lamp',
         'home_bed': 'Bed (Decorative)', 'home_nightstand': 'Nightstand', 'home_wardrobe': 'Wardrobe', 'home_desk': 'Writing Desk',
         'home_bathtub': 'Bathtub', 'home_toilet': 'Toilet', 'home_picture': 'Framed Picture', 'home_mailbox': 'Mailbox',
         'home_porch_light': 'Porch Light', 'hood_lamp_post': 'Garden Lamp Post', 'hood_bench': 'Park Bench'}
L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
lang.update({f'block.office_rooms.{k}': v for k, v in NAMES.items()})
w(L, lang)
print('home blocks:', len(ALL))
