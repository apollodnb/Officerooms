"""0.50.0: the M.E.G. base: textures, models, blockstates, item models, lang and loot for its blocks and items.
Own designs throughout (no foreign assets). Run: python3 tools/gen_0500.py"""
import json, math, os, random
from PIL import Image, ImageDraw

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{R}/assets/office_rooms'; D = f'{R}/data/office_rooms'; O = 'office_rooms:'
T = f'{A}/textures/block'; M = f'{A}/models/block'; IT = f'{A}/textures/item'
rnd = random.Random(500)
YR = {"north": 0, "east": 90, "south": 180, "west": 270}


def n(a):
    return rnd.randint(-a, a)


def cl(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def tex(name, fn, size=16, folder=T):
    im = Image.new('RGBA', (size, size)); px = im.load()
    for y in range(size):
        for x in range(size):
            px[x, y] = cl(fn(x, y))
    im.save(f'{folder}/{name}.png')
    return im


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1)


def el(frm, to, t, faces=('north', 'south', 'east', 'west', 'up', 'down'), per=None, rot=None, shade=True):
    """A model element; faces use automatic UVs (taken from the element's position) unless given in per."""
    f = {}
    for d in faces:
        f[d] = {"texture": (per or {}).get(d, t)}
    e = {"from": frm, "to": to, "faces": f}
    if rot:
        e["rotation"] = rot
    if not shade:
        e["shade"] = False
    return e


def model(name, textures, elements, render=None, parent="minecraft:block/block"):
    o = {"parent": parent, "textures": textures, "elements": elements}
    if render:
        o["render_type"] = "minecraft:" + render
    w(f'{M}/{name}.json', o)


def facing_states(name, extra=None, models=None):
    """facing (front looks north in the model) x optional extra property -> model name."""
    v = {}
    for d, r in YR.items():
        if extra is None:
            v[f"facing={d}"] = {"model": O + "block/" + name, **({"y": r} if r else {})}
        else:
            prop, values = extra
            for val in values:
                v[f"facing={d},{prop}={val}"] = {"model": O + "block/" + models(val), **({"y": r} if r else {})}
    w(f'{A}/blockstates/{name}.json', {"variants": v})


def simple(name):
    w(f'{A}/blockstates/{name}.json', {"variants": {"": {"model": O + "block/" + name}}})


def cube(name, t=None, render=None):
    o = {"parent": "minecraft:block/cube_all", "textures": {"all": O + "block/" + (t or name)}}
    if render:
        o["render_type"] = "minecraft:" + render
    w(f'{M}/{name}.json', o)
    simple(name)


ITEMS = []                 # block items whose item model is the block model
FLAT_ITEMS = {}            # block items drawn flat: name -> texture


# =====================================================================================================================
# architecture
# =====================================================================================================================
# graphite wall panels: brushed, a reveal along the top and left edge
tex('meg_wall', lambda x, y: (40, 42, 46, 255) if x == 0 or y == 0 else (60 + n(2) + (3 if y % 4 == 1 else 0), 63 + n(2), 68 + n(2), 255))
# white matte panels with a fine shadow gap
tex('meg_panel', lambda x, y: (176, 178, 180, 255) if y == 15 else ((205, 207, 208, 255) if x == 0 else (232 + n(2), 233 + n(2), 233 + n(1), 255)))
# walnut slats on black felt
def slats(x, y):
    if x % 4 == 3:
        return (66, 42, 28, 255)
    g = math.sin((y * 0.5 + (x // 4) * 7) * 0.9) * 5
    return (98 + g + n(3), 64 + g * 0.6 + n(2), 40 + n(2), 255)
tex('meg_panel_wood', slats)
# black terrazzo with white and gold chips, a fine joint on two edges
def terrazzo(x, y):
    if x == 15 or y == 15:
        return (16, 16, 18, 255)
    r = rnd.random()
    if r < 0.025:
        return (150 + n(20), 150 + n(20), 148 + n(20), 255)
    if r < 0.032:
        return (160, 130, 76, 255)
    return (34 + n(2), 35 + n(2), 38 + n(2), 255)
tex('meg_floor', terrazzo)
# pale oak planks, 4 px wide, staggered ends
def oak(x, y):
    row = y // 4
    if y % 4 == 3:
        return (150, 120, 84, 255)
    if (x + row * 5) % 16 == 0:
        return (156, 126, 90, 255)
    g = math.sin(x * 0.7 + row * 3) * 4
    return (204 + g + n(3), 174 + g + n(3), 132 + n(3), 255)
tex('meg_floor_wood', oak)
tex('meg_floor_tile', lambda x, y: (170, 172, 172, 255) if x == 15 or y == 15 else (214 + n(3), 216 + n(3), 214 + n(2), 255))
# sand coloured wool, a woven grid
tex('meg_rug', lambda x, y: (196 + n(4) - (8 if (x + y) % 4 == 0 else 0), 182 + n(4) - (8 if (x + y) % 4 == 0 else 0), 156 + n(3), 255))
tex('meg_ceiling', lambda x, y: (206, 208, 210, 255) if (x % 4 == 1 and y % 4 == 1) else (238 + n(1), 239 + n(1), 240, 255))
tex('meg_light', lambda x, y: (196, 198, 200, 255) if x in (0, 15) or y in (0, 15) else (250, 252, 255, 255))
tex('meg_light_warm', lambda x, y: (190, 182, 170, 255) if x in (0, 15) or y in (0, 15) else (255, 244, 222, 255))
# glass: faint blue-grey tint, a soft reflection band
tex('meg_glass', lambda x, y: (222, 236, 242, 40))
# black marble with pale veins
VEINS = set()
for vx0, vy0, slope in ((-2, 3, 0.55), (4, -1, 0.9), (-4, 10, 0.35)):
    for t in range(40):
        x = vx0 + t * 0.6
        y = vy0 + t * 0.6 * slope + math.sin(t * 0.7) * 0.8
        VEINS.add((int(x) % 16, int(y) % 16))
def marble(x, y):
    if (x, y) in VEINS:
        return (150 + n(15), 148 + n(15), 144 + n(15), 255)
    return (22 + n(3), 22 + n(3), 24 + n(3), 255)
tex('meg_fireplace_surround', marble)
# living wall: ferns, moss, a few white flowers
def leaves(x, y):
    r = rnd.random()
    if r < 0.03:
        return (236, 236, 226, 255)
    base = [(46, 96, 44), (66, 122, 52), (34, 74, 36), (88, 140, 60)][rnd.randint(0, 3)]
    return (*[c + n(6) for c in base], 255)
tex('meg_living_wall', leaves)
# travertine rim
tex('meg_stone_rim', lambda x, y: (210 + n(4) - (14 if (y * 3 + x // 5) % 7 == 0 else 0), 196 + n(4), 168 + n(4), 255))
for nm in ('meg_wall', 'meg_panel', 'meg_panel_wood', 'meg_floor', 'meg_floor_wood', 'meg_floor_tile', 'meg_rug', 'meg_ceiling',
           'meg_light', 'meg_light_warm', 'meg_fireplace_surround', 'meg_living_wall'):
    cube(nm)
    ITEMS.append(nm)
cube('meg_glass', render='translucent')
ITEMS.append('meg_glass')
# bookshelf: walnut frame, books in muted colours, here and there a brass object
def books(x, y):
    if x in (0, 15) or y in (0, 7, 8, 15):
        return (84, 54, 34, 255)
    shelf = y // 8
    col = (x * 7 + shelf * 13) % 11
    if (shelf == 0 and 10 <= x <= 12) or (shelf == 1 and 3 <= x <= 4 and y >= 12):
        return (190, 156, 84, 255) if y % 8 >= 4 else (0, 0, 0, 0) if False else (60, 46, 34, 255)
    top = 1 + (col % 3)
    if y % 8 < top:
        return (52, 36, 26, 255)
    pal = [(120, 40, 36), (36, 58, 92), (196, 186, 160), (52, 80, 58), (30, 30, 32), (150, 110, 60), (98, 98, 104)]
    c = pal[col % len(pal)]
    return (*[v + (10 if x % 2 else 0) for v in c], 255)
tex('meg_bookshelf', books)
tex('meg_bookshelf_side', lambda x, y: (84 + n(3), 54 + n(2), 34 + n(2), 255))
w(f'{M}/meg_bookshelf.json', {"parent": "minecraft:block/cube_column", "textures": {"end": O + "block/meg_bookshelf_side", "side": O + "block/meg_bookshelf"}})
simple('meg_bookshelf')
ITEMS.append('meg_bookshelf')

# =====================================================================================================================
# small textures used by many models
# =====================================================================================================================
tex('meg_steel', lambda x, y: (176 + n(3) + (6 if y % 3 == 0 else 0), 180 + n(3), 184 + n(3), 255))
tex('meg_black', lambda x, y: (22 + n(2), 23 + n(2), 26 + n(2), 255))
tex('meg_brass', lambda x, y: (196 + n(5) + (12 if (x + y) % 6 == 0 else 0), 160 + n(4), 92 + n(4), 255))
tex('meg_white', lambda x, y: (238 + n(2), 239 + n(2), 238 + n(2), 255))
tex('meg_walnut', lambda x, y: (96 + n(3) + int(math.sin(y * 0.8 + x * 0.2) * 6), 62 + n(2), 40 + n(2), 255))
tex('meg_oak', lambda x, y: (206 + n(3) + int(math.sin(x * 0.9) * 4), 176 + n(3), 134 + n(3), 255))
tex('meg_leather', lambda x, y: (34 + n(3), 32 + n(3), 34 + n(3), 255))
tex('meg_linen', lambda x, y: (240 + n(3), 232 + n(3), 214 + n(3), 255))
tex('meg_cushion', lambda x, y: (124 + n(3), 126 + n(3), 130 + n(3), 255))
tex('meg_concrete', lambda x, y: (150 + n(6), 150 + n(6), 148 + n(6), 255))
tex('meg_soil', lambda x, y: (54 + n(6), 40 + n(5), 30 + n(4), 255))
tex('meg_glow_cyan', lambda x, y: (120, 236, 255, 255))
tex('meg_glow_warm', lambda x, y: (255, 226, 170, 255))
tex('meg_glass_pane', lambda x, y: (226, 240, 246, 70 if 0 < x < 15 and 0 < y < 15 else 150))
tex('meg_foliage', lambda x, y: (0, 0, 0, 0) if rnd.random() < 0.28 else (*[c + n(10) for c in ((60, 112, 52) if rnd.random() < 0.6 else (86, 140, 66))], 255))
tex('meg_teak', lambda x, y: (150 + n(4) + int(math.sin(x * 1.3) * 6), 98 + n(3), 58 + n(3), 255))

# =====================================================================================================================
# security
# =====================================================================================================================
# scanner pillar: black with a cyan light slot down the front
model('meg_scanner', {"b": O + "block/meg_black", "g": O + "block/meg_glow_cyan", "s": O + "block/meg_steel", "particle": O + "block/meg_black"}, [
    el([5, 0, 5], [11, 16, 11], "#b"),
    el([7, 1, 4.6], [9, 15, 5], "#g", faces=('north',), shade=False),
    el([4.8, 0, 4.8], [11.2, 1, 11.2], "#s"),
])
facing_states('meg_scanner'); ITEMS.append('meg_scanner')

# card reader: black glass slab, a slot for the card and a light bar (blue, green, red)
for st, col in ((0, (70, 150, 255)), (1, (80, 255, 130)), (2, (255, 70, 60))):
    tex(f'meg_led_{st}', lambda x, y, c=col: (*c, 255))
    model(f'meg_reader_{st}', {"b": O + "block/meg_black", "s": O + "block/meg_steel", "l": O + f"block/meg_led_{st}", "particle": O + "block/meg_black"}, [
        el([5, 3, 14], [11, 13, 16], "#b"),
        el([6, 11, 13.6], [10, 11.6, 14], "#l", faces=('north',), shade=False),
        el([6.5, 5, 13.7], [9.5, 9, 14], "#s", faces=('north', 'east', 'west', 'up', 'down')),
        el([7, 5.5, 13.6], [9, 8.5, 13.7], "#b", faces=('north',)),
    ])
facing_states('meg_reader', ('status', (0, 1, 2)), lambda v: f'meg_reader_{v}')
w(f'{A}/models/item/meg_reader.json', {"parent": O + "block/meg_reader_0"})

# dome camera on a wall arm
model('meg_camera', {"w": O + "block/meg_white", "b": O + "block/meg_black", "g": O + "block/meg_led_2", "particle": O + "block/meg_white"}, [
    el([6, 8, 13], [10, 12, 16], "#w"),
    el([7, 9, 7], [9, 11, 13], "#w"),
    el([5, 6, 4], [11, 12, 8], "#w"),
    el([6, 7, 3.6], [10, 11, 4], "#b", faces=('north',)),
    el([9, 11, 3.5], [9.6, 11.6, 4], "#g", faces=('north',), shade=False),
])
facing_states('meg_camera'); ITEMS.append('meg_camera')

# the emblem: M.E.G. in gold on a navy plaque
logo = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); lp = logo.load()
for y in range(2, 14):
    for x in range(16):
        lp[x, y] = (24, 36, 70, 255) if 2 < y < 13 else (184, 148, 82, 255)
GLYPH = {'M': ["10001", "11011", "10101", "10001", "10001"], 'E': ["111", "100", "110", "100", "111"], 'G': ["0111", "1000", "1011", "1001", "0110"]}
cx = 1
for ch in "MEG":
    if ch == '.':
        lp[cx, 9] = (230, 196, 120, 255); cx += 2; continue
    g = GLYPH[ch]
    for gy, row in enumerate(g):
        for gx, b in enumerate(row):
            if b == '1':
                lp[cx + gx, 5 + gy] = (230, 196, 120, 255)
    cx += len(g[0]) + 1
logo.save(f'{T}/meg_logo.png')
model('meg_logo', {"l": O + "block/meg_logo", "b": O + "block/meg_brass", "particle": O + "block/meg_logo"}, [
    el([0, 2, 15], [16, 14, 16], "#b", faces=('south', 'east', 'west', 'up', 'down')),
    {"from": [0, 2, 14.9], "to": [16, 14, 15], "shade": False, "faces": {"north": {"texture": "#l", "uv": [0, 2, 16, 14]}}},
], render='cutout')
facing_states('meg_logo'); ITEMS.append('meg_logo')

# glass door with a black frame
def door_tex(top):
    def f(x, y):
        if x <= 1 or x >= 14 or (top and y <= 1) or (not top and y >= 14):
            return (28, 30, 34, 255)
        if not top and y == 6 and 3 <= x <= 12:
            return (184, 148, 82, 255)                      # brass push bar
        return (226, 240, 246, 70)
    return f
tex('meg_door_top', door_tex(True)); tex('meg_door_bottom', door_tex(False))
door_models = {}
for half, hv in (('bottom', 'lower'), ('top', 'upper')):
    for hinge in ('left', 'right'):
        for op in ('', '_open'):
            nm = f'meg_door_{half}_{hinge}{op}'
            w(f'{M}/{nm}.json', {"parent": f"minecraft:block/door_{half}_{hinge}{op}", "render_type": "minecraft:translucent",
                                  "textures": {"bottom": O + "block/meg_door_bottom", "top": O + "block/meg_door_top"}})
import zipfile
jar = zipfile.ZipFile('/root/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')
iron = json.loads(jar.read('assets/minecraft/blockstates/iron_door.json'))
for k, v in iron['variants'].items():
    v['model'] = v['model'].replace('minecraft:block/iron_door_', O + 'block/meg_door_')
w(f'{A}/blockstates/meg_door.json', iron)
FLAT_ITEMS['meg_door'] = None
im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); ip = im.load()
for y in range(16):
    for x in range(4, 12):
        ip[x, y] = (28, 30, 34, 255) if x in (4, 11) or y in (0, 15) else ((184, 148, 82, 255) if y == 10 else (210, 230, 238, 140))
im.save(f'{IT}/meg_door.png')

# elevator doors: brushed steel, centre seam, a black frame, a small window strip at eye height
EL = Image.new('RGBA', (32, 48)); ep = EL.load()
for y in range(48):
    for x in range(32):
        if x <= 1 or x >= 30 or y <= 1:
            c = (24, 24, 28)
        elif x in (15, 16):
            c = (60, 62, 66) if x == 15 else (210, 212, 216)
        elif 26 <= y <= 27:
            c = (184, 148, 82)
        else:
            c = (170 + (8 if y % 2 else 0) + n(2), 174 + n(2), 180 + n(2))
        ep[x, y] = (*c, 255)
for part in range(6):
    row, col = part // 2, part % 2
    tile = EL.crop((col * 16, 32 - row * 16, col * 16 + 16, 48 - row * 16))
    tile.save(f'{T}/meg_elevator_door_{part}.png')
    model(f'meg_elevator_door_{part}', {"d": O + f"block/meg_elevator_door_{part}", "f": O + "block/meg_wall", "particle": O + "block/meg_steel"}, [
        el([0, 0, 0], [16, 16, 16], "#f", faces=('south', 'east', 'west', 'up', 'down')),
        {"from": [0, 0, 0], "to": [16, 16, 0.01], "faces": {"north": {"texture": "#d", "uv": [0, 0, 16, 16]}}},
    ])
facing_states('meg_elevator_door', ('part', range(6)), lambda v: f'meg_elevator_door_{v}')
w(f'{A}/models/item/meg_elevator_door.json', {"parent": O + "block/meg_elevator_door_2"})

# elevator call panel: steel plate, a black display, one glowing button
tex('meg_panel_face', lambda x, y: (20, 22, 26, 255) if 2 <= y <= 4 else ((255, 200, 120, 255) if 5 <= y <= 7 and 6 <= x <= 9 else (176 + n(2), 180, 184, 255)))
model('meg_elevator_panel', {"s": O + "block/meg_steel", "f": O + "block/meg_panel_face", "particle": O + "block/meg_steel"}, [
    el([5, 3, 15], [11, 13, 16], "#s", faces=('south', 'east', 'west', 'up', 'down')),
    {"from": [5, 3, 14.9], "to": [11, 13, 15], "faces": {"north": {"texture": "#f", "uv": [5, 3, 11, 13]}}},
])
facing_states('meg_elevator_panel'); ITEMS.append('meg_elevator_panel')

# =====================================================================================================================
# reception and lounge
# =====================================================================================================================
# reception desk: white body, a light oak top that overhangs at the front, a warm light strip in the toe kick
model('meg_reception_counter', {"w": O + "block/meg_white", "o": O + "block/meg_oak", "l": O + "block/meg_glow_warm", "b": O + "block/meg_black",
                                "particle": O + "block/meg_white"}, [
    el([0, 1, 2], [16, 14, 16], "#w"),
    el([0, 0, 3], [16, 1, 16], "#b"),
    el([0, 0.4, 2.6], [16, 1, 3], "#l", faces=('north',), shade=False),
    el([0, 14, 0], [16, 16, 16], "#o"),
    el([0, 7, 1.6], [16, 8, 2], "#o", faces=('north', 'up', 'down')),
])
facing_states('meg_reception_counter'); ITEMS.append('meg_reception_counter')

model('meg_water_spout', {"s": O + "block/meg_steel", "particle": O + "block/meg_steel"}, [
    el([4, 10, 12], [12, 11, 16], "#s"),
    el([4, 11, 15], [12, 12, 16], "#s"),
])
facing_states('meg_water_spout'); ITEMS.append('meg_water_spout')

# fireplace: a black glass box, a bed of white stones and a flame band (animated)
FR = Image.new('RGBA', (16, 64)); fp = FR.load()
for k in range(4):
    for y in range(16):
        for x in range(16):
            h = 6 + 3 * math.sin(x * 0.9 + k * 1.7) + 2 * math.sin(x * 2.3 - k)
            yy = 15 - y
            if yy < 2:
                c = (230, 226, 216, 255)
            elif yy < h:
                t = (yy - 2) / max(1, h - 2)
                c = (255, int(220 - 130 * t), int(120 - 100 * t), 255)
            else:
                c = (12, 10, 10, 255)
            fp[x, k * 16 + y] = cl(c)
FR.save(f'{T}/meg_fire.png')
json.dump({"animation": {"frametime": 3, "interpolate": True}}, open(f'{T}/meg_fire.png.mcmeta', 'w'))
for part in range(3):
    els = [el([0, 0, 4], [16, 16, 16], "#m", faces=('south', 'up', 'down', 'east', 'west')),
           {"from": [0, 2, 4.5], "to": [16, 9, 4.5], "shade": False, "faces": {"north": {"texture": "#f", "uv": [0, 7, 16, 16]}}},
           el([0, 2, 4], [16, 9, 4.2], "#g", faces=('north',))]
    if part == 0:
        els.append(el([15, 1, 3.5], [16, 10, 4.5], "#b"))
    if part == 2:
        els.append(el([0, 1, 3.5], [1, 10, 4.5], "#b"))
    els += [el([0, 1, 3.5], [16, 2, 4.5], "#b"), el([0, 9, 3.5], [16, 10, 4.5], "#b"), el([0, 10, 4], [16, 16, 4.1], "#m", faces=('north',))]
    model(f'meg_fireplace_{part}', {"m": O + "block/meg_fireplace_surround", "f": O + "block/meg_fire", "g": O + "block/meg_glass_pane",
                                    "b": O + "block/meg_black", "particle": O + "block/meg_fireplace_surround"}, els, render='translucent')
facing_states('meg_fireplace', ('part', range(3)), lambda v: f'meg_fireplace_{v}')
w(f'{A}/models/item/meg_fireplace.json', {"parent": O + "block/meg_fireplace_1"})

# dog bed: a grey felt bowl with a soft cushion
model('meg_dog_bed', {"c": O + "block/meg_cushion", "l": O + "block/meg_linen", "particle": O + "block/meg_cushion"}, [
    el([1, 0, 1], [15, 4, 3], "#c"), el([1, 0, 13], [15, 5, 15], "#c"), el([1, 0, 3], [3, 4, 13], "#c"), el([13, 0, 3], [15, 4, 13], "#c"),
    el([3, 0, 3], [13, 2.5, 13], "#l"),
])
facing_states('meg_dog_bed'); ITEMS.append('meg_dog_bed')

# floor lamp: brass stem, linen drum shade (glowing underside)
model('meg_floor_lamp', {"b": O + "block/meg_brass", "l": O + "block/meg_linen", "k": O + "block/meg_black", "g": O + "block/meg_glow_warm",
                         "particle": O + "block/meg_brass"}, [
    el([5, 0, 5], [11, 1, 11], "#k"),
    el([7.5, 1, 7.5], [8.5, 12, 8.5], "#b"),
    el([4, 11, 4], [12, 16, 12], "#l", faces=('north', 'south', 'east', 'west')),
    el([4.5, 11.2, 4.5], [11.5, 11.3, 11.5], "#g", faces=('down',), shade=False),
], render='cutout')
facing_states('meg_floor_lamp'); ITEMS.append('meg_floor_lamp')

# planter: concrete cube pot with an olive tree (trunk and a crown of cut-out leaves)
model('meg_planter', {"p": O + "block/meg_concrete", "s": O + "block/meg_soil", "t": O + "block/meg_walnut", "f": O + "block/meg_foliage",
                      "particle": O + "block/meg_concrete"}, [
    el([3, 0, 3], [13, 7, 13], "#p"),
    el([4, 6.5, 4], [12, 6.6, 12], "#s", faces=('up',)),
    el([7.5, 6.6, 7.5], [8.5, 11, 8.5], "#t"),
    el([3.5, 10, 3.5], [12.5, 16, 12.5], "#f"),
    el([5, 11, 5], [11, 15.5, 11], "#f"),
], render='cutout')
facing_states('meg_planter'); ITEMS.append('meg_planter')

# pendant lamp: a brass dome on a cord
model('meg_pendant_lamp', {"b": O + "block/meg_brass", "k": O + "block/meg_black", "g": O + "block/meg_glow_warm", "particle": O + "block/meg_brass"}, [
    el([7.5, 8, 7.5], [8.5, 16, 8.5], "#k"),
    el([6, 7, 6], [10, 8, 10], "#b"),
    el([4, 3, 4], [12, 7, 12], "#b"),
    el([3, 2, 3], [13, 3, 13], "#b", faces=('north', 'south', 'east', 'west', 'up')),
    el([4, 2.1, 4], [12, 2.2, 12], "#g", faces=('down',), shade=False),
])
facing_states('meg_pendant_lamp'); ITEMS.append('meg_pendant_lamp')

# =====================================================================================================================
# kitchen and conference
# =====================================================================================================================
model('meg_coffee_machine', {"s": O + "block/meg_steel", "k": O + "block/meg_black", "b": O + "block/meg_brass", "r": O + "block/meg_led_2",
                             "particle": O + "block/meg_steel"}, [
    el([3, 0, 6], [13, 12, 14], "#s"),
    el([3, 12, 6], [13, 13, 14], "#k"),
    el([4, 0, 3], [12, 1, 6], "#k"),
    el([5, 7, 4], [7, 8, 6], "#k"), el([9, 7, 4], [11, 8, 6], "#k"),
    el([5, 5, 5], [7, 7, 6], "#s"), el([9, 5, 5], [11, 7, 6], "#s"),
    el([4, 9, 5.8], [12, 11, 6], "#k", faces=('north',)),
    el([11, 10, 5.7], [11.6, 10.6, 5.8], "#r", faces=('north',), shade=False),
    el([12, 6, 8], [13.5, 12, 9], "#b"),
    el([5, 1, 4], [7, 2.5, 5.5], "#w"), el([9, 1, 4], [11, 2.5, 5.5], "#w"),
])
w(f'{M}/meg_coffee_machine.json', {**json.load(open(f'{M}/meg_coffee_machine.json')),
                                     "textures": {"s": O + "block/meg_steel", "k": O + "block/meg_black", "b": O + "block/meg_brass",
                                                  "r": O + "block/meg_led_2", "w": O + "block/meg_white", "particle": O + "block/meg_steel"}})
facing_states('meg_coffee_machine'); ITEMS.append('meg_coffee_machine')

# conference table: a long walnut top with a brass inlay down the middle, black slab legs at the ends
for part in range(3):
    els = [el([0, 12, 0], [16, 14, 16], "#t"), el([0, 14, 7.5], [16, 14.05, 8.5], "#b", faces=('up',))]
    if part == 0:
        els.append(el([2, 0, 3], [4, 12, 13], "#k"))
    elif part == 2:
        els.append(el([12, 0, 3], [14, 12, 13], "#k"))
    else:
        els += [el([5, 13.9, 6], [11, 14.1, 10], "#k", faces=('up',))]
    model(f'meg_conference_table_{part}', {"t": O + "block/meg_walnut", "b": O + "block/meg_brass", "k": O + "block/meg_black",
                                           "particle": O + "block/meg_walnut"}, els)
facing_states('meg_conference_table', ('part', range(3)), lambda v: f'meg_conference_table_{v}')
w(f'{A}/models/item/meg_conference_table.json', {"parent": O + "block/meg_conference_table_0"})

# executive chair: black leather seat and high back on a five-star chrome base
model('meg_chair', {"l": O + "block/meg_leather", "s": O + "block/meg_steel", "particle": O + "block/meg_leather"}, [
    el([3, 5, 3], [13, 8, 13], "#l"),
    el([3.5, 8, 11], [12.5, 18, 13], "#l"),
    el([2.5, 8, 4], [3.5, 10, 11], "#s"), el([12.5, 8, 4], [13.5, 10, 11], "#s"),
    el([7.5, 1, 7.5], [8.5, 5, 8.5], "#s"),
    el([2, 0, 7.5], [14, 1, 8.5], "#s"), el([7.5, 0, 2], [8.5, 1, 14], "#s"),
])
facing_states('meg_chair'); ITEMS.append('meg_chair')

# map wall: a survey map of the Office Rooms, 6 x 2 tiles, pins and red thread
MW = Image.new('RGBA', (96, 32), (226, 214, 186, 255)); md = ImageDraw.Draw(MW); mp = MW.load()
for y in range(32):
    for x in range(96):
        if x % 8 == 0 or y % 8 == 0:
            mp[x, y] = (204, 192, 166, 255)
mr = random.Random(77)
for _ in range(40):
    x0 = mr.randint(2, 88); y0 = mr.randint(2, 26); x1 = x0 + mr.randint(3, 10); y1 = y0 + mr.randint(2, 6)
    md.rectangle([x0, y0, min(94, x1), min(30, y1)], outline=(110, 104, 92, 255))
for (x, y), c in zip([(10, 8), (30, 22), (52, 6), (70, 20), (86, 10), (44, 26), (18, 24), (62, 12), (78, 26), (90, 4)],
                     [(200, 40, 40)] * 10):
    pass
pins = [(10, 8), (30, 22), (52, 6), (70, 20), (86, 10), (44, 26), (18, 24), (62, 12), (78, 26), (90, 4)]
for a, b in zip(pins, pins[1:]):
    md.line([a, b], fill=(170, 30, 34, 255))
for (x, y) in pins:
    md.rectangle([x - 1, y - 1, x, y], fill=(220, 40, 40, 255))
md.rectangle([0, 0, 95, 31], outline=(60, 44, 30, 255))
for t in range(12):
    row, col = t // 6, t % 6
    MW.crop((col * 16, 16 - row * 16, col * 16 + 16, 32 - row * 16)).save(f'{T}/meg_map_{t}.png')
    model(f'meg_map_wall_{t}', {"m": O + f"block/meg_map_{t}", "w": O + "block/meg_walnut", "particle": O + "block/meg_walnut"}, [
        el([0, 0, 15], [16, 16, 16], "#w", faces=('south', 'east', 'west', 'up', 'down')),
        {"from": [0, 0, 14.95], "to": [16, 16, 15], "faces": {"north": {"texture": "#m", "uv": [0, 0, 16, 16]}}},
    ])
facing_states('meg_map_wall', ('tile', range(12)), lambda v: f'meg_map_wall_{v}')
w(f'{A}/models/item/meg_map_wall.json', {"parent": O + "block/meg_map_wall_2"})

# vitrine: white plinth with a brass band, a glass hood, a small light in the lid
model('meg_vitrine', {"w": O + "block/meg_white", "b": O + "block/meg_brass", "g": O + "block/meg_glass_pane", "l": O + "block/meg_glow_warm",
                      "particle": O + "block/meg_white"}, [
    el([2, 0, 2], [14, 9, 14], "#w"),
    el([1.9, 8, 1.9], [14.1, 9, 14.1], "#b", faces=('north', 'south', 'east', 'west')),
    el([3, 9, 3], [13, 16, 13], "#g"),
    el([5, 15.8, 5], [11, 15.9, 11], "#l", faces=('down',), shade=False),
], render='translucent')
w(f'{A}/blockstates/meg_vitrine.json', {"variants": {f"facing={d}": {"model": O + "block/meg_vitrine", **({"y": r} if r else {})} for d, r in YR.items()}})
ITEMS.append('meg_vitrine')

# checklist: a frosted glass board on stand-offs with ten ruled lines and tick boxes
def board(x, y):
    if x in (0, 15) or y in (0, 15):
        return (176, 180, 184, 255)
    if 1 <= x <= 14 and 2 <= y <= 13 and y % 1 == 0:
        if x == 2 and y % 1 == 0 and y in range(2, 14):
            return (40, 120, 60, 255) if y % 3 else (180, 40, 40, 255)
        if 4 <= x <= 12 and y % 1 == 0 and (y + x) % 7 != 0:
            return (70, 72, 80, 255)
    return (240, 244, 246, 255)
tex('meg_checklist', board)
model('meg_checklist', {"c": O + "block/meg_checklist", "s": O + "block/meg_steel", "particle": O + "block/meg_checklist"}, [
    el([0, 1, 14.5], [16, 15, 15], "#s", faces=('south', 'east', 'west', 'up', 'down')),
    {"from": [0, 1, 14.45], "to": [16, 15, 14.5], "faces": {"north": {"texture": "#c", "uv": [0, 1, 16, 15]}}},
    el([1, 13, 15], [2, 14, 16], "#s"), el([14, 13, 15], [15, 14, 16], "#s"), el([1, 2, 15], [2, 3, 16], "#s"), el([14, 2, 15], [15, 3, 16], "#s"),
])
facing_states('meg_checklist'); ITEMS.append('meg_checklist')

# =====================================================================================================================
# rest wing and offices
# =====================================================================================================================
# sleep pod: a white shell over the head end with a reading light; the foot end is an open mattress
def bed_states(name):
    v = {}
    for d, r in YR.items():
        for part in ('head', 'foot'):
            for occ in ('true', 'false'):
                v[f"facing={d},occupied={occ},part={part}"] = {"model": O + f"block/{name}_{part}", **({"y": r} if r else {})}
    w(f'{A}/blockstates/{name}.json', {"variants": v})
model('meg_sleep_pod_head', {"w": O + "block/meg_white", "l": O + "block/meg_linen", "g": O + "block/meg_glow_warm", "particle": O + "block/meg_white"}, [
    el([0, 0, 0], [16, 4, 16], "#w"),
    el([1, 4, 1], [15, 7, 16], "#l"),
    el([3, 7, 2], [13, 9, 6], "#l"),
    el([0, 4, 0], [16, 16, 1], "#w"), el([0, 4, 1], [1, 16, 16], "#w"), el([15, 4, 1], [16, 16, 16], "#w"),
    el([0, 15, 1], [16, 16, 16], "#w"),
    el([4, 14.8, 3], [12, 15, 4], "#g", faces=('down',), shade=False),
])
model('meg_sleep_pod_foot', {"w": O + "block/meg_white", "l": O + "block/meg_linen", "c": O + "block/meg_cushion", "particle": O + "block/meg_white"}, [
    el([0, 0, 0], [16, 4, 16], "#w"),
    el([1, 4, 0], [15, 7, 15], "#l"),
    el([1, 7, 6], [15, 7.5, 15], "#c"),
    el([0, 4, 0], [1, 8, 16], "#w"), el([15, 4, 0], [16, 8, 16], "#w"), el([0, 4, 15], [16, 8, 16], "#w"),
])
bed_states('meg_sleep_pod')
w(f'{A}/models/item/meg_sleep_pod.json', {"parent": O + "block/meg_sleep_pod_head"})

# executive bed: walnut frame, a tall upholstered headboard, grey throw at the foot
model('meg_executive_bed_head', {"t": O + "block/meg_walnut", "l": O + "block/meg_linen", "c": O + "block/meg_cushion", "particle": O + "block/meg_walnut"}, [
    el([0, 0, 0], [16, 3, 16], "#t"),
    el([0, 3, 1], [16, 8, 16], "#l"),
    el([2, 8, 2], [14, 10, 6], "#l"),
    el([0, 0, 0], [16, 18, 1.5], "#c"),
    el([-0, 18, 0], [16, 19, 1.5], "#t"),
])
model('meg_executive_bed_foot', {"t": O + "block/meg_walnut", "l": O + "block/meg_linen", "c": O + "block/meg_cushion", "particle": O + "block/meg_walnut"}, [
    el([0, 0, 0], [16, 3, 16], "#t"),
    el([0, 3, 0], [16, 8, 15], "#l"),
    el([0, 7, 6], [16, 8.5, 15], "#c"),
    el([0, 0, 15], [16, 6, 16], "#t"),
])
bed_states('meg_executive_bed')
w(f'{A}/models/item/meg_executive_bed.json', {"parent": O + "block/meg_executive_bed_head"})

# rain shower: a square steel rose flush under the ceiling, nozzles underneath
tex('meg_shower_rose', lambda x, y: (40, 44, 48, 255) if (x % 3 == 1 and y % 3 == 1) else (186 + n(3), 190, 194, 255))
model('meg_rain_shower', {"s": O + "block/meg_steel", "r": O + "block/meg_shower_rose", "particle": O + "block/meg_steel"}, [
    el([3, 14, 3], [13, 16, 13], "#s", per={"down": "#r"}),
])
simple('meg_rain_shower'); ITEMS.append('meg_rain_shower')

# slatted teak bench on black legs
els = [el([0, 0, 4], [1, 5, 12], "#k"), el([15, 0, 4], [16, 5, 12], "#k")]
for z in (3, 5.5, 8, 10.5):
    els.append(el([0, 5, z], [16, 7, z + 2], "#t"))
model('meg_slat_bench', {"t": O + "block/meg_teak", "k": O + "block/meg_black", "particle": O + "block/meg_teak"}, els)
facing_states('meg_slat_bench'); ITEMS.append('meg_slat_bench')

# simple cube-ish blocks with a front: the stone rim
model('meg_stone_rim', {"r": O + "block/meg_stone_rim", "particle": O + "block/meg_stone_rim"}, [el([0, 0, 0], [16, 8, 16], "#r")])
facing_states('meg_stone_rim'); ITEMS.append('meg_stone_rim')

# =====================================================================================================================
# items
# =====================================================================================================================
def item_png(name, pts_fn):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); p = im.load()
    pts_fn(p)
    im.save(f'{IT}/{name}.png')
    w(f'{A}/models/item/{name}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + "item/" + name}})
def keycard(p):
    for y in range(4, 13):
        for x in range(1, 15):
            if (x in (1, 14) and y in (4, 12)):
                continue
            p[x, y] = (20, 22, 26, 255)
    for x in range(2, 14):
        p[x, 5] = (184, 148, 82, 255)
    for y in range(7, 11):
        for x in range(3, 6):
            p[x, y] = (214, 180, 96, 255) if (x + y) % 2 else (176, 140, 70, 255)   # chip
    for x in range(8, 13):
        p[x, 8] = (230, 196, 120, 255)
    p[8, 10] = p[10, 10] = p[12, 10] = (230, 196, 120, 255)
item_png('meg_keycard', keycard)
def espresso(p):
    for y in range(6, 13):
        for x in range(4, 11):
            p[x, y] = (242, 242, 238, 255)
    for x in range(5, 10):
        p[x, 6] = (70, 40, 22, 255); p[x, 7] = (190, 140, 90, 255)
    for y in range(8, 11):
        p[11, y] = (242, 242, 238, 255)
    p[12, 9] = (242, 242, 238, 255)
    for x in range(2, 14):
        p[x, 13] = (210, 210, 206, 255)
    p[6, 3] = p[7, 2] = p[8, 4] = (230, 230, 230, 140)
item_png('meg_espresso', espresso)
def sandwich(p):
    for y in range(3, 14):
        for x in range(3 + (13 - y) // 3, 14):
            band = (y - 3) % 5
            c = (226, 190, 130) if band in (0, 4) else ((86, 150, 60) if band == 1 else ((200, 70, 60) if band == 2 else (240, 220, 160)))
            p[x, y] = (*c, 255)
    p[9, 2] = (160, 120, 70, 255); p[9, 1] = (200, 40, 40, 255)
item_png('meg_club_sandwich', sandwich)

for nm in ITEMS:
    w(f'{A}/models/item/{nm}.json', {"parent": O + "block/" + nm})
w(f'{A}/models/item/meg_door.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + "item/meg_door"}})

# =====================================================================================================================
# lang, loot
# =====================================================================================================================
L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
names = {
    'meg_wall': 'M.E.G. Wall Panel', 'meg_panel': 'White Wall Panel', 'meg_panel_wood': 'Walnut Slat Panel', 'meg_floor': 'Black Terrazzo',
    'meg_floor_wood': 'Oak Parquet', 'meg_floor_tile': 'Spa Tile', 'meg_rug': 'Wool Carpet', 'meg_ceiling': 'Acoustic Ceiling',
    'meg_light': 'Ceiling Light Panel', 'meg_light_warm': 'Warm Ceiling Light', 'meg_glass': 'Panorama Glass',
    'meg_fireplace_surround': 'Black Marble', 'meg_living_wall': 'Living Wall', 'meg_scanner': 'Security Scanner', 'meg_stone_rim': 'Travertine Rim',
    'meg_door': 'Security Glass Door', 'meg_reader': 'Card Reader', 'meg_camera': 'Dome Camera', 'meg_logo': 'M.E.G. Emblem',
    'meg_elevator_door': 'Executive Elevator Door', 'meg_elevator_panel': 'Executive Elevator Panel', 'meg_reception_counter': 'Reception Desk',
    'meg_water_spout': 'Water Spout', 'meg_fireplace': 'Gas Fireplace', 'meg_dog_bed': 'Dog Bed', 'meg_floor_lamp': 'Floor Lamp',
    'meg_planter': 'Olive Tree Planter', 'meg_pendant_lamp': 'Brass Pendant Lamp', 'meg_coffee_machine': 'Espresso Machine',
    'meg_conference_table': 'Conference Table', 'meg_chair': 'Executive Chair', 'meg_map_wall': 'Survey Map', 'meg_vitrine': 'Vitrine',
    'meg_checklist': 'Survey Board', 'meg_sleep_pod': 'Sleep Pod', 'meg_executive_bed': 'Executive Bed', 'meg_rain_shower': 'Rain Shower',
    'meg_bookshelf': 'Walnut Bookshelf', 'meg_slat_bench': 'Slatted Bench'}
for k, v in names.items():
    lang[f'block.office_rooms.{k}'] = v
lang.update({'item.office_rooms.meg_keycard': 'M.E.G. Keycard', 'item.office_rooms.meg_espresso': 'Double Espresso',
             'item.office_rooms.meg_club_sandwich': 'Club Sandwich', 'entity.office_rooms.meg_dog': 'Biscuit',
             'entity.office_rooms.meg_quartermaster': 'M.E.G. Quartermaster',
             'subtitles.office_rooms.meg.fireplace': 'Fire crackles', 'subtitles.office_rooms.meg.fountain': 'Water splashes',
             'subtitles.office_rooms.meg.shower': 'Shower runs', 'subtitles.office_rooms.meg.card_ok': 'Card reader beeps',
             'subtitles.office_rooms.meg.card_deny': 'Card reader refuses', 'subtitles.office_rooms.meg.coffee': 'Espresso machine hisses',
             'subtitles.office_rooms.meg.lift': 'Elevator chimes'})
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
# loot: furniture drops itself; the fixed architecture (unbreakable) has none
for nm in ('meg_reception_counter', 'meg_dog_bed', 'meg_floor_lamp', 'meg_planter', 'meg_pendant_lamp', 'meg_coffee_machine', 'meg_conference_table',
           'meg_chair', 'meg_bookshelf', 'meg_slat_bench'):
    w(f'{D}/loot_tables/blocks/{nm}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + nm}],
                                                                                    "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for nm in ('meg_sleep_pod', 'meg_executive_bed'):
    w(f'{D}/loot_tables/blocks/{nm}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + nm,
        "conditions": [{"condition": "minecraft:block_state_property", "block": O + nm, "properties": {"part": "head"}}]}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
print('0.50.0 assets ok')
