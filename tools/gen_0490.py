"""0.49.0: escalator plate/step, glass balustrade. Own designs."""
import json, os, random, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_pool_assets import stairs_states
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{R}/assets/office_rooms'; D = f'{R}/data/office_rooms'; O = 'office_rooms:'
T = f'{A}/textures/block'; M = f'{A}/models/block'
rnd = random.Random(490)
def n(a): return rnd.randint(-a, a)
def tex(name, fn):
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = tuple(max(0, min(255, int(v))) for v in fn(x, y))
    im.save(f'{T}/{name}.png')
def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1)
# step tread: fine grooves running along the direction of travel, yellow edge at the front
tex('escalator_plate', lambda x, y: ((206, 170, 40, 255) if y >= 14 else ((92, 94, 98, 255) if x % 2 == 0 else (150, 152, 158, 255))) if True else 0)
tex('escalator_plate_side', lambda x, y: (168 + n(3), 172 + n(3), 178 + n(3), 255) if y not in (0, 15) else (120, 122, 126, 255))
# balustrade: pale glass with a frame line low down, black rubber handrail at the top
def bal(x, y):
    if y <= 2: return (28, 28, 30, 255)
    if y == 3: return (150, 156, 160, 255)
    return (214, 232, 238, 80 + n(4))
tex('escalator_balustrade', bal)
w(f'{M}/escalator_plate.json', {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": O + "block/escalator_plate", "bottom": O + "block/escalator_plate_side", "side": O + "block/escalator_plate_side"}})
w(f'{A}/blockstates/escalator_plate.json', {"variants": {"": {"model": O + "block/escalator_plate"}}})
tx = {"bottom": O + "block/escalator_plate_side", "top": O + "block/escalator_plate", "side": O + "block/escalator_plate_side"}
for suf, par in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
    w(f'{M}/escalator_step{suf}.json', {"parent": f"minecraft:block/{par}", "textures": tx})
w(f'{A}/blockstates/escalator_step.json', stairs_states("escalator_step", O + "block/escalator_step"))
F = {k: {"texture": "#g", "uv": [0, 0, 16, 16]} for k in ('north', 'south')}
E = {k: {"texture": "#g", "uv": [7, 0, 9, 16]} for k in ('east', 'west')}
TOP = {k: {"texture": "#g", "uv": [0, 0, 16, 2]} for k in ('up', 'down')}
w(f'{M}/escalator_balustrade.json', {"parent": "minecraft:block/block", "render_type": "minecraft:translucent",
  "textures": {"g": O + "block/escalator_balustrade", "particle": O + "block/escalator_balustrade"},
  "elements": [{"from": [0, 0, 7], "to": [16, 16, 9], "faces": {**F, **E, **TOP}}]})
w(f'{A}/blockstates/escalator_balustrade.json', {"variants": {"axis=x": {"model": O + "block/escalator_balustrade"}, "axis=z": {"model": O + "block/escalator_balustrade", "y": 90}}})
for nm in ('escalator_plate', 'escalator_step', 'escalator_balustrade'):
    w(f'{A}/models/item/{nm}.json', {"parent": O + "block/" + nm})
    w(f'{D}/loot_tables/blocks/{nm}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + nm}],
      "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
lang.update({'block.office_rooms.escalator_plate': 'Escalator Plate', 'block.office_rooms.escalator_step': 'Escalator Step', 'block.office_rooms.escalator_balustrade': 'Escalator Balustrade'})
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
print('ok')

# --- Wayfinder: a beige plastic case with a pale green round display, the needle drawn in 32 directions ---
import math
IT = f'{A}/textures/item'
def wayfinder(k):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = im.load()
    for y in range(16):
        for x in range(16):
            if 1 <= x <= 14 and 1 <= y <= 14 and not ((x in (1, 14)) and (y in (1, 14))):
                edge = x in (1, 14) or y in (1, 14)
                px[x, y] = (150, 140, 116, 255) if edge else (206, 196, 168, 255)
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 5.2:
                px[x, y] = (176, 214, 186, 255) if d <= 4.6 else (60, 66, 62, 255)
    a = k / 32 * 2 * math.pi
    for i in range(1, 9):
        r = i * 0.5
        x = 7.5 + math.sin(a) * r; y = 7.5 - math.cos(a) * r
        px[int(round(x - 0.5)), int(round(y - 0.5))] = (176, 40, 34, 255) if i > 4 else (40, 46, 44, 255)
    px[7, 7] = (30, 34, 32, 255)
    im.save(f'{IT}/wayfinder_{k:02d}.png')
for k in range(32):
    wayfinder(k)
    w(f'{A}/models/item/wayfinder_{k:02d}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + f"item/wayfinder_{k:02d}"}})
ov = [{"predicate": {"angle": 0.0}, "model": O + "item/wayfinder_16"}]
for j in range(1, 33):
    ov.append({"predicate": {"angle": (2 * j - 1) / 64}, "model": O + f"item/wayfinder_{(16 + j) % 32:02d}"})
w(f'{A}/models/item/wayfinder.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + "item/wayfinder_16"}, "overrides": ov})
lang = json.load(open(L)); lang['item.office_rooms.wayfinder'] = 'Wayfinder'
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
# found in the chests of server halls
st = json.load(open(f'{D}/loot_tables/chests/server_hall.json'))
ents = st['pools'][0]['entries']
if not any(e.get('name') == O + 'wayfinder' for e in ents):
    ents.append({"type": "minecraft:item", "name": O + "wayfinder", "weight": 4})
w(f'{D}/loot_tables/chests/server_hall.json', st)
print('wayfinder ok')

# --- wall marks: marker tallies, an arrow, a crossed warning, dried blood (transparent overlays on the wall) ---
def overlay(name, pts):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = im.load()
    for (x, y), c in pts.items():
        if 0 <= x < 16 and 0 <= y < 16:
            px[x, y] = c
    im.save(f'{T}/{name}.png')
def line(pts, a, b, c, w=1):
    (x0, y0), (x1, y1) = a, b
    n = max(abs(x1 - x0), abs(y1 - y0), 1)
    for i in range(n + 1):
        x = round(x0 + (x1 - x0) * i / n); y = round(y0 + (y1 - y0) * i / n)
        for dx in range(w):
            pts[(x + dx, y)] = c
INK = lambda: (30 + n(4), 28 + n(4), 30 + n(4), 215 + n(25))
BLOOD = lambda a=200: (92 + n(8), 18 + n(4), 16 + n(4), a + n(20))
p = {}
for gx in (1, 9):
    k = 4 if gx == 1 else 3
    for i in range(k):
        line(p, (gx + 1 + i * 2, 4 + n(1) // 2), (gx + 1 + i * 2, 11), INK())
    if gx == 1:
        line(p, (gx, 11), (gx + 8, 4), INK())
overlay('scrawl_tally', p)
p = {}
line(p, (2, 8), (12, 8), INK(), 1); line(p, (2, 9), (11, 9), INK())
line(p, (12, 8), (9, 5), INK()); line(p, (12, 9), (9, 12), INK())
overlay('scrawl_arrow', p)
p = {}
line(p, (3, 3), (12, 12), INK(), 2); line(p, (12, 3), (3, 12), INK(), 2)
line(p, (2, 14), (13, 14), INK())
overlay('scrawl_warning', p)
p = {}
for y in range(8, 13):
    for x in range(5, 11):
        if (x - 7.5) ** 2 / 9 + (y - 10) ** 2 / 6 <= 1:
            p[(x, y)] = BLOOD(190)
for fx, top in ((5, 5), (7, 3), (9, 4), (10, 6)):
    line(p, (fx, top), (fx, 8), BLOOD(170))
line(p, (3, 9), (5, 11), BLOOD(160))
overlay('blood_hand', p)
p = {}
for y in range(1, 16):
    a = max(40, 200 - y * 10)
    for x in range(6, 10 - (y > 9)):
        if rnd.random() < 0.85:
            p[(x, y)] = BLOOD(a)
for dx in (6, 8):
    line(p, (dx, 12), (dx, 15), BLOOD(110))
overlay('blood_streak', p)
YR = {"north": 0, "east": 90, "south": 180, "west": 270}
for nm in ('scrawl_tally', 'scrawl_arrow', 'scrawl_warning', 'blood_hand', 'blood_streak'):
    w(f'{M}/{nm}.json', {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"t": O + "block/" + nm, "particle": O + "block/" + nm},
      "elements": [{"from": [0, 0, 15.8], "to": [16, 16, 16], "faces": {"north": {"texture": "#t", "uv": [0, 0, 16, 16]}}}]})
    w(f'{A}/blockstates/{nm}.json', {"variants": {f"facing={d}": ({"model": O + f"block/{nm}", "y": r} if r else {"model": O + f"block/{nm}"}) for d, r in YR.items()}})
    w(f'{A}/models/item/{nm}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + "block/" + nm}})
lang = json.load(open(L))
lang.update({'block.office_rooms.scrawl_tally': 'Tally Marks', 'block.office_rooms.scrawl_arrow': 'Scrawled Arrow', 'block.office_rooms.scrawl_warning': 'Scrawled Warning',
             'block.office_rooms.blood_hand': 'Dried Handprint', 'block.office_rooms.blood_streak': 'Dried Streak'})
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
print('marks ok')
