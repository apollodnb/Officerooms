"""0.46.0 part 3: blocks of the new room types and the caution tape. Own designs. Run: python3 tools/gen_0460c.py"""
import json, os, random, math
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{R}/assets/office_rooms'; D = f'{R}/data/office_rooms'; O = 'office_rooms:'
M = f'{A}/models/block'; T = f'{A}/textures/block'
rnd = random.Random(4603)


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1)


def n(a=5): return rnd.randint(-a, a)
def cl(c): return tuple(max(0, min(255, int(v))) for v in c[:3]) + ((int(c[3]) if len(c) > 3 else 255),)
def nz(c, a=4): return tuple(v + n(a) for v in c[:3]) + tuple(c[3:])
def sh(c, k): return tuple(v * k for v in c[:3]) + tuple(c[3:])


def tex(name, fn, size=16, frames=1):
    im = Image.new('RGBA', (size, size * frames)); px = im.load()
    for f in range(frames):
        for y in range(size):
            for x in range(size):
                px[x, y + f * size] = cl(fn(x, y, f) if frames > 1 else fn(x, y))
    im.save(f'{T}/{name}.png')
    if frames > 1:
        w(f'{T}/{name}.png.mcmeta', {"animation": {"frametime": 5}})


# carpets: low pile with a quiet pattern
CARPETS = {'blue': (52, 72, 120), 'green': (60, 92, 64), 'burgundy': (110, 40, 46), 'teal': (40, 100, 104), 'beige': (176, 160, 128)}
for k, c in CARPETS.items():
    def cp(x, y, c=c):
        if (x % 8 == 3 and y % 8 == 3) or (x % 8 == 7 and y % 8 == 7): return nz(sh(c, 1.25), 3)
        return nz(c, 6) if (x + y) % 3 else nz(sh(c, 0.88), 4)
    tex(f'office_carpet_{k}', cp)
tex('office_riser_top', lambda x, y: nz((84, 86, 92), 5) if (x + y) % 3 else nz((74, 76, 82), 3))
tex('office_riser_side', lambda x, y: nz((150, 112, 70), 4) if y > 2 else nz((60, 60, 64), 2) if y < 1 else nz((200, 180, 60), 4))  # nosing strip
tex('office_stage', lambda x, y: nz((70, 44, 28), 4) if y % 4 else nz((50, 32, 20), 2))
tex('lecture_fabric', lambda x, y: nz((140, 36, 40), 5) if (x + y) % 4 else nz((116, 28, 32), 3))
tex('lecture_frame', lambda x, y: nz((60, 62, 66), 3))
tex('lecture_tablet', lambda x, y: nz((196, 170, 126), 4) if y % 5 else nz((170, 146, 104), 3))
tex('lectern_wood', lambda x, y: nz((120, 80, 48), 4) if (x * 3 + y) % 7 else nz((98, 64, 38), 3))
def lectern_front(x, y):
    if 5 <= x <= 10 and 5 <= y <= 9:                                    # a plain round emblem
        d = math.hypot(x - 7.5, y - 7)
        return (200, 180, 120) if d < 2.6 else nz((120, 80, 48), 3)
    return nz((120, 80, 48), 4) if (x * 3 + y) % 7 else nz((98, 64, 38), 3)
tex('lectern_front', lectern_front)
def secglass(x, y):
    if x in (0, 15) or y in (0, 15): return nz((120, 124, 130), 3)
    if (x + y) % 4 == 0 or (x - y) % 4 == 0: return (150, 156, 160, 150)     # wire mesh
    return (180, 200, 210, 70)
tex('security_glass', secglass)
tex('lab_floor', lambda x, y: nz((226, 228, 226), 3) if rnd.random() > 0.06 else nz((150, 154, 158), 6))
tex('lab_epoxy', lambda x, y: nz((34, 36, 38), 3))
def lab_cab(x, y):
    if x in (0, 7, 8, 15) or y in (0, 15): return nz((170, 172, 174), 2)
    if x in (6, 9) and 5 <= y <= 9: return (80, 80, 84)
    return nz((214, 216, 214), 3)
tex('lab_cabinet_front', lab_cab)
tex('lab_steel', lambda x, y: nz((168, 172, 176), 5))
tex('lab_glass', lambda x, y: (190, 220, 210, 110) if 0 < x < 15 and 0 < y < 15 else (120, 140, 140, 200))
def hood_front(x, y):
    if x in (0, 15) or y in (0, 1, 15): return nz((220, 222, 220), 2)
    if y == 13: return nz((60, 60, 64), 2)                                # sash handle
    return (150, 190, 180, 120) if (x + y) % 9 else (210, 230, 225, 150)
tex('fume_hood_sash', hood_front)
def hood_top(x, y):
    if 3 <= y <= 9 and 3 <= x <= 12:
        return (230, 70, 50) if 5 <= y <= 7 and 6 <= x <= 9 else nz((236, 234, 230), 2)   # an airflow warning label
    return nz((222, 224, 222), 3)
tex('fume_hood_top', hood_top)
def eyewash(x, y):
    if 3 <= x <= 12 and 3 <= y <= 12:
        if abs(x - 7.5) + abs(y - 7.5) < 3: return (240, 240, 240)
        return (30, 150, 70)
    return nz((40, 140, 70), 4)
tex('lab_eyewash_sign', eyewash)
tex('lab_flask', lambda x, y: (120, 200, 120, 170) if y > 8 else (200, 230, 230, 120))
# servers: blinking fronts
def rack(x, y, f):
    if x in (0, 15) or y in (0, 15): return nz((40, 40, 44), 2)
    if y % 4 == 0: return nz((24, 24, 26), 2)                             # unit gaps
    if x in (2, 3) and y % 4 == 2:                                        # status lights
        on = (x * 7 + y * 13 + f * 5) % 9 < 5
        return (60, 230, 90) if on else (20, 60, 30)
    if x == 5 and y % 4 == 2:
        return (240, 160, 40) if (y + f) % 4 == 0 else (60, 40, 20)
    if 8 <= x <= 13: return nz((70, 72, 78), 3) if (x + y) % 2 else nz((50, 52, 56), 2)     # vent mesh
    return nz((56, 58, 62), 3)
tex('server_rack_front', rack, frames=4)
tex('server_rack_casing', lambda x, y: nz((44, 46, 50), 3) if x % 15 else nz((30, 30, 34), 2))
def rack_top(x, y):
    if x in (0, 15) or y in (0, 15): return nz((40, 40, 44), 2)
    return nz((30, 30, 34), 2) if (x + y) % 3 == 0 else nz((58, 60, 64), 3)
tex('server_rack_top', rack_top)
def sfloor(x, y):
    if x in (0, 15) or y in (0, 15): return nz((120, 124, 128), 2)
    if x % 3 == 1 and y % 3 == 1: return nz((40, 42, 46), 2)              # perforations
    return nz((190, 194, 196), 4)
tex('server_floor', sfloor)
def cooler(x, y):
    if x in (0, 15) or y in (0, 15): return nz((200, 202, 204), 2)
    if 2 <= y <= 12 and 2 <= x <= 13: return nz((70, 74, 78), 2) if y % 2 else nz((150, 154, 158), 3)   # grille
    return nz((226, 228, 230), 2)
tex('cooling_grille', cooler)
def cooler_top(x, y):
    if x in (0, 15) or y in (0, 15): return nz((200, 202, 204), 2)
    if 3 <= x <= 12 and 3 <= y <= 7: return (20, 30, 40) if not (5 <= x <= 10 and y == 5) else (80, 200, 255)   # a little display: 19.0 C
    if x == 12 and y == 10: return (60, 220, 80)
    return nz((226, 228, 230), 2)
tex('cooling_panel', cooler_top)
tex('cable_tray', lambda x, y: nz((200, 170, 40), 4) if x in (0, 15) or y % 5 == 0 else nz((30, 30, 32), 2) if (x // 2) % 3 == 0 else nz((40, 60, 120), 3))
# caution tape: a single band (horizontal), the vertical one is rotated in the model
def tape(x, y):
    if y < 5 or y > 10: return (0, 0, 0, 0)
    if y in (5, 10): return nz((200, 170, 20), 3)
    return nz((240, 204, 30), 4) if ((x - y) // 3) % 2 == 0 else nz((22, 22, 24), 2)
tex('caution_tape', tape)
def band(x, y, horiz, lo, hi):
    t = y if horiz else x
    if t < lo or t > hi: return (0, 0, 0, 0)
    if t in (lo, hi): return nz((200, 170, 20), 3)
    s = (x - y) if horiz else (y - x)
    return nz((240, 204, 30), 4) if (s // 3) % 2 == 0 else nz((22, 22, 24), 2)
tex('caution_tape_0', lambda x, y: band(x, y, True, 11, 15))                       # top: band along the bottom edge
tex('caution_tape_1', lambda x, y: band(x, y, False, 0, 4))                        # side: band on the left edge
tex('caution_tape_2', lambda x, y: band(x, y, False, 11, 15))                      # side: band on the right edge
def corner(x, y, left):
    h = band(x, y, True, 11, 15)
    v = band(x, y, False, 0, 4) if left else band(x, y, False, 11, 15)
    if left and x > 4 and y < 11: return (0, 0, 0, 0)
    if not left and x < 11 and y < 11: return (0, 0, 0, 0)
    vis = lambda c: len(c) < 4 or c[3] > 0
    return v if vis(v) else h if vis(h) else (0, 0, 0, 0)
tex('caution_tape_3', lambda x, y: corner(x, y, True))
tex('caution_tape_4', lambda x, y: corner(x, y, False))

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


PIECES = {
    'lecture_seat': {0: [el([2, 5, 3], [14, 7, 14], 'f'), el([2, 7, 13], [14, 15, 15], 'f'), el([1, 0, 4], [2, 9, 14], 'm'), el([14, 0, 4], [15, 9, 14], 'm')],
                     1: [el([2, 5, 3], [14, 7, 14], 'f'), el([2, 7, 13], [14, 15, 15], 'f'), el([1, 0, 4], [2, 9, 14], 'm'), el([14, 0, 4], [15, 11, 14], 'm'),
                         el([12, 11, 2], [16, 11.8, 9], 't')],
                     'tex': {'f': 'lecture_fabric', 'm': 'lecture_frame', 't': 'lecture_tablet'}},
    'office_lectern': {0: [el([3, 0, 4], [13, 2, 13], 'w'), el([4, 2, 5], [12, 13, 12], 'w', north='e'), el([2, 13, 3], [14, 15, 14], 'w'),
                           el([7, 15, 9], [8, 19, 10], 'm'), el([6.5, 19, 7], [8.5, 20, 9], 'm')],
                       'tex': {'w': 'lectern_wood', 'e': 'lectern_front', 'm': 'lecture_frame'}},
    'lab_bench': {0: [el([0, 0, 1], [16, 14, 16], 'c', north='f'), el([0, 14, 0], [16, 16, 16], 'e')],
                  1: [el([0, 0, 1], [16, 14, 16], 'c', north='f'), el([0, 14, 0], [16, 16, 16], 'e'), el([5, 15.9, 4], [11, 16.1, 10], 's'),
                      el([7.5, 16, 11], [8.5, 22, 12], 's'), el([7.5, 21, 8], [8.5, 22, 11], 's')],
                  2: [el([0, 0, 1], [16, 14, 16], 'c', north='f'), el([0, 14, 0], [16, 16, 16], 'e'), el([3, 16, 4], [6, 21, 7], 'g'),
                      el([9, 16, 8], [11, 23, 10], 'g'), el([11, 16, 3], [13, 17, 5], 's'), el([11.5, 17, 3.5], [12.5, 19, 4.5], 's')],
                  'tex': {'c': 'lab_steel', 'f': 'lab_cabinet_front', 'e': 'lab_epoxy', 's': 'lab_steel', 'g': 'lab_flask'}, 'rt': 'minecraft:translucent'},
    'fume_hood': {0: [el([0, 0, 1], [16, 6, 16], 'c', north='f'), el([0, 6, 1], [16, 7, 16], 'e'), el([0, 7, 14], [16, 16, 16], 'c'),
                      el([0, 7, 1], [1, 16, 14], 'c'), el([15, 7, 1], [16, 16, 14], 'c'), el([1, 7, 2], [15, 16, 2.6], 'g')],
                  1: [el([0, 0, 1], [16, 12, 16], 'c', north='t'), el([5, 12, 6], [11, 16, 12], 'c')],
                  'tex': {'c': 'lab_steel', 'f': 'lab_cabinet_front', 'e': 'lab_epoxy', 'g': 'fume_hood_sash', 't': 'fume_hood_top'}, 'rt': 'minecraft:translucent'},
    'lab_eyewash': {0: [el([5, 3, 14], [11, 13, 16], 'p', north='s'), el([6, 11, 10], [10, 12, 14], 'g'), el([5.5, 12, 9.5], [10.5, 13, 14], 'g')],
                    'tex': {'p': 'lab_steel', 's': 'lab_eyewash_sign', 'g': 'lab_steel'}},
    'server_cooling_unit': {0: [el([0, 0, 1], [16, 16, 16], 'c', north='g')], 1: [el([0, 0, 1], [16, 16, 16], 'c', north='p', up='c')],
                            'tex': {'c': 'lab_steel', 'g': 'cooling_grille', 'p': 'cooling_panel'}},
    'cable_tray': {0: [el([0, 12, 4], [16, 13, 12], 't'), el([0, 13, 4], [16, 15, 4.6], 't'), el([0, 13, 11.4], [16, 15, 12], 't'),
                       el([7.5, 15, 7.5], [8.5, 16, 8.5], 'm')],
                   'tex': {'t': 'cable_tray', 'm': 'lecture_frame'}},
    'caution_tape': {k: [{"from": [0, 0, 15.5], "to": [16, 16, 15.5], "faces": {"north": {"texture": f"#t{k}"}, "south": {"texture": f"#t{k}"}}}] for k in range(5)}
                    | {'tex': {f't{k}': f'caution_tape_{k}' for k in range(5)}, 'rt': 'minecraft:cutout'},
}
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

# carpets
for k in CARPETS:
    nm = f'office_carpet_{k}'
    w(f'{M}/{nm}.json', {"parent": "minecraft:block/carpet", "textures": {"wool": O + f"block/{nm}"}})
    w(f'{A}/blockstates/{nm}.json', {"variants": {"": {"model": O + f"block/{nm}"}}})
    w(f'{A}/models/item/{nm}.json', {"parent": O + f"block/{nm}"})
# cubes
for nm, tx in {'office_stage': None, 'lab_floor': None, 'server_floor': None}.items():
    w(f'{M}/{nm}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": O + f"block/{nm}"}})
    w(f'{A}/blockstates/{nm}.json', {"variants": {"": {"model": O + f"block/{nm}"}}})
    w(f'{A}/models/item/{nm}.json', {"parent": O + f"block/{nm}"})
w(f'{M}/security_glass.json', {"parent": "minecraft:block/cube_all", "textures": {"all": O + "block/security_glass"}, "render_type": "minecraft:translucent"})
w(f'{A}/blockstates/security_glass.json', {"variants": {"": {"model": O + "block/security_glass"}}})
w(f'{A}/models/item/security_glass.json', {"parent": O + "block/security_glass"})
w(f'{M}/office_riser.json', {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": O + "block/office_riser_top", "bottom": O + "block/office_riser_top",
                                                                                     "side": O + "block/office_riser_side"}})
w(f'{A}/blockstates/office_riser.json', {"variants": {"": {"model": O + "block/office_riser"}}})
w(f'{A}/models/item/office_riser.json', {"parent": O + "block/office_riser"})


def stairs(name, top, side):
    tx = {"bottom": O + f"block/{top}", "top": O + f"block/{top}", "side": O + f"block/{side}"}
    for suf, par in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
        w(f'{M}/{name}{suf}.json', {"parent": f"minecraft:block/{par}", "textures": tx})
    van = json.load(open('/tmp/vanilla/assets/minecraft/blockstates/oak_stairs.json')) if os.path.exists('/tmp/vanilla/assets/minecraft/blockstates/oak_stairs.json') else json.load(open(f'{A}/blockstates/{name}.json'))
    var = {}
    for k, v in van['variants'].items():
        v = dict(v)
        v['model'] = v['model'].replace('minecraft:block/oak_stairs', O + 'block/' + name)
        var[k] = v
    w(f'{A}/blockstates/{name}.json', {"variants": var})
    w(f'{A}/models/item/{name}.json', {"parent": O + f"block/{name}"})


stairs('office_riser_stairs', 'office_riser_top', 'office_riser_side')
stairs('office_stage_stairs', 'office_stage', 'office_stage')
# server rack: the existing model gets the blinking front; the new top half
sr = json.load(open(f'{M}/server_rack.json'))
sr['textures']['r'] = O + 'block/server_rack_front'
w(f'{M}/server_rack.json', sr)
model('server_rack_top', [el([1, 0, 1], [15, 15, 15], 'c', north='r', up='t')], {'c': 'server_rack_casing', 'r': 'server_rack_front', 't': 'server_rack_top'})
w(f'{A}/blockstates/server_rack_top.json', {"variants": {f"facing={d}": ({"model": O + "block/server_rack_top", "y": r} if r else
                                                                        {"model": O + "block/server_rack_top"}) for d, r in YR.items()}})
w(f'{A}/models/item/server_rack_top.json', {"parent": O + "block/server_rack_top"})

ALL = list(PIECES) + [f'office_carpet_{k}' for k in CARPETS] + ['office_stage', 'lab_floor', 'server_floor', 'security_glass', 'office_riser',
                                                                 'office_riser_stairs', 'office_stage_stairs', 'server_rack_top']
for name in ALL:
    w(f'{D}/loot_tables/blocks/{name}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + name}],
      "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
NAMES = {'lecture_seat': 'Lecture Seat', 'office_lectern': 'Lectern', 'lab_bench': 'Lab Bench', 'fume_hood': 'Fume Hood', 'lab_eyewash': 'Eyewash Station',
         'server_cooling_unit': 'Cooling Unit', 'cable_tray': 'Cable Tray', 'caution_tape': 'Caution Tape', 'office_stage': 'Stage Floor',
         'lab_floor': 'Lab Floor', 'server_floor': 'Raised Server Floor', 'security_glass': 'Security Glass', 'office_riser': 'Riser',
         'office_riser_stairs': 'Riser Steps', 'office_stage_stairs': 'Stage Steps', 'server_rack_top': 'Server Rack (Top)',
         'office_carpet_blue': 'Blue Office Carpet', 'office_carpet_green': 'Green Office Carpet', 'office_carpet_burgundy': 'Burgundy Office Carpet',
         'office_carpet_teal': 'Teal Office Carpet', 'office_carpet_beige': 'Beige Office Carpet'}
L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
lang.update({f'block.office_rooms.{k}': v for k, v in NAMES.items()})
w(L, lang)

# loot of the new rooms
def table(name, entries, rolls=(2, 5)):
    w(f'{D}/loot_tables/chests/{name}.json', {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]},
      "entries": [{"type": "minecraft:item", "name": i, "weight": wt, **({"functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": c}}]} if c > 1 else {})}
                  for i, wt, c in entries]}]})
table('lab', [('minecraft:glass_bottle', 10, 4), ('minecraft:paper', 8, 5), ('minecraft:redstone', 6, 4), ('minecraft:glowstone_dust', 4, 3),
              ('minecraft:potion', 3, 1), ('minecraft:sugar', 5, 3), ('minecraft:slime_ball', 3, 2), ('minecraft:iron_nugget', 6, 6)])
table('server_hall', [('minecraft:redstone', 10, 6), ('minecraft:copper_ingot', 8, 4), ('minecraft:iron_ingot', 5, 3), ('minecraft:comparator', 2, 1),
                      ('minecraft:repeater', 3, 2), ('minecraft:paper', 6, 4), ('minecraft:gold_nugget', 5, 5)])
table('lecture_security', [('minecraft:paper', 10, 6), ('minecraft:book', 6, 2), ('minecraft:bread', 6, 3), ('minecraft:torch', 6, 8),
                           ('minecraft:compass', 2, 1), ('minecraft:clock', 2, 1), ('minecraft:iron_ingot', 4, 3), ('minecraft:map', 3, 1)])
print('room kit blocks:', len(ALL))
