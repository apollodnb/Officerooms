"""0.52.0: Level 11, the Endless City: textures, models, blockstates, item models, lang, loot, dimension, biomes and
advancements. Own designs throughout (no foreign assets). Run: python3 tools/gen_0520.py"""
import json, math, os, random, zipfile
from PIL import Image, ImageDraw, ImageFont

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{R}/assets/office_rooms'; D = f'{R}/data/office_rooms'; O = 'office_rooms:'
T = f'{A}/textures/block'; M = f'{A}/models/block'; IT = f'{A}/textures/item'
rnd = random.Random(11)
YR = {"north": 0, "east": 90, "south": 180, "west": 270}
FONT = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
COND = '/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf'
if not os.path.exists(COND):
    COND = FONT


def n(a):
    return rnd.randint(-a, a)


def cl(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def tex(name, fn, size=16, folder=T):
    im = Image.new('RGBA', (size, size)); px = im.load()
    for y in range(size):
        for x in range(size):
            c = fn(x, y)
            px[x, y] = cl(c if len(c) == 4 else (*c, 255))
    im.save(f'{folder}/{name}.png')
    return im


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1)


def el(frm, to, t, faces=('north', 'south', 'east', 'west', 'up', 'down'), per=None, rot=None, shade=True, uv=None):
    f = {}
    for d in faces:
        f[d] = {"texture": (per or {}).get(d, t)}
        if uv and d in uv:
            f[d]["uv"] = uv[d]
        elif min(frm + to) < 0 or max(frm + to) > 16:                          # outside of the block: size only, never past the sprite
            a, c = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}[d]
            f[d]["uv"] = [0, 0, min(16, abs(to[a] - frm[a])), min(16, abs(to[c] - frm[c]))]
    e = {"from": frm, "to": to, "faces": f}
    if rot:
        e["rotation"] = rot
    if not shade:
        e["shade"] = False
    return e


def b(t):
    return O + "block/" + t


def model(name, textures, elements, render=None):
    textures = {k: (v if ':' in v else b(v)) for k, v in textures.items()}
    textures.setdefault("particle", next(iter(textures.values())))
    o = {"parent": "minecraft:block/block", "textures": textures, "elements": elements}
    if render:
        o["render_type"] = "minecraft:" + render
    w(f'{M}/{name}.json', o)


def states(name, extra=None):
    """extra: list of ("prop=val,...", model). The model front looks north."""
    v = {}
    for d, r in YR.items():
        for e, m in extra or [("", name)]:
            v[f"facing={d}" + ("," + e if e else "")] = {"model": b(m), **({"y": r} if r else {})}
    w(f'{A}/blockstates/{name}.json', {"variants": v})


def item(name, m=None):
    w(f'{A}/models/item/{name}.json', {"parent": b(m or name)})


def cube(name, render=None, t=None):
    o = {"parent": "minecraft:block/cube_all", "textures": {"all": b(t or name)}}
    if render:
        o["render_type"] = "minecraft:" + render
    w(f'{M}/{name}.json', o)
    w(f'{A}/blockstates/{name}.json', {"variants": {"": {"model": b(name)}}})
    item(name)


# =====================================================================================================================
# streets
# =====================================================================================================================
def asphalt(x, y, base=62):
    r = rnd.random()
    if r < 0.06:
        return [base + 15 + n(5)] * 3
    if r < 0.14:
        return [base - 9] * 3
    v = base + n(5)
    return (v, v, v + 2)


def crack(im, col, seed, f=0.6):
    q = random.Random(seed); x = q.uniform(2, 13); px = im.load()
    for y in range(16):
        x += q.uniform(-1.3, 1.3)
        i = int(x) % 16
        px[i, y] = (*col, 255)
    return im


tex('city_asphalt', asphalt); cube('city_asphalt')
im = tex('city_asphalt_worn', lambda x, y: asphalt(x, y, 70 if 3 < x < 12 and 4 < y < 13 else 62))
crack(im, (34, 34, 36), 5); crack(im, (38, 38, 40), 9).save(f'{T}/city_asphalt_worn.png'); cube('city_asphalt_worn')
tex('city_road_line', lambda x, y: (206 + n(10), 168 + n(8), 44 + n(8)) if 1 <= y <= 3 and rnd.random() > 0.1 else asphalt(x, y))
w(f'{M}/city_road_line.json', {"parent": "minecraft:block/cube_top", "textures": {"top": b('city_road_line'), "side": b('city_asphalt')}})
states('city_road_line'); item('city_road_line')
tex('city_crosswalk', lambda x, y: (206 + n(8), 206 + n(8), 202 + n(8)) if rnd.random() > 0.07 else asphalt(x, y)); cube('city_crosswalk')


def manhole(x, y):
    d = math.hypot(x - 7.5, y - 7.5)
    if d > 7.4:
        return asphalt(x, y)
    if d > 6.3:
        return (38, 36, 34)
    if (x, y) in ((7, 3), (8, 12)):
        return (14, 14, 14)
    return (98 + n(5), 90 + n(5), 82 + n(4)) if (x // 2 + y // 2) % 2 else (72 + n(4), 66 + n(4), 60 + n(4))
tex('city_manhole', manhole)
w(f'{M}/city_manhole.json', {"parent": "minecraft:block/cube_top", "textures": {"top": b('city_manhole'), "side": b('city_asphalt')}})
w(f'{A}/blockstates/city_manhole.json', {"variants": {"": {"model": b('city_manhole')}}}); item('city_manhole')


def slab(x, y):
    if x == 15 or y == 15:
        return (128, 127, 122)
    v = 172 + n(5) + (4 if x == 0 or y == 0 else 0) - (12 if rnd.random() < 0.03 else 0)
    return (v, v - 1, v - 6)
tex('city_sidewalk', slab)
cube('city_sidewalk')
# curb: the same slab with a granite edge on the side the block faces
tex('city_curb', lambda x, y: (112, 112, 112) if y == 4 else ((150 + n(9), 150 + n(9), 154 + n(9)) if y < 4 else slab(x, y)))
w(f'{M}/city_curb.json', {"parent": "minecraft:block/cube_top", "textures": {"top": b('city_curb'), "side": b('city_sidewalk')}})
states('city_curb'); item('city_curb')


def paving(x, y):
    o = 4 if (y // 4) % 2 else 0
    if y % 4 == 3 or (x + o) % 8 == 7:
        return (118, 114, 108)
    q = random.Random((((x + o) % 16) // 8) * 31 + y // 4 * 7).randint(-8, 8)
    return (158 + q + n(3), 150 + q + n(3), 140 + q + n(3))
tex('city_paving', paving); cube('city_paving')


def grate(x, y):
    d = math.hypot(x - 7.5, y - 7.5)
    if d < 3.2:
        return (72 + n(8), 54 + n(6), 38 + n(5))
    if x in (0, 15) or y in (0, 15):
        return (52, 52, 54)
    a = int((math.degrees(math.atan2(y - 7.5, x - 7.5)) + 360) / 15)
    return (22, 21, 20) if a % 2 and d < 7.6 else (66 + n(4), 64 + n(4), 62 + n(4))
tex('city_tree_grate', grate); cube('city_tree_grate')

# =====================================================================================================================
# facades
# =====================================================================================================================
def concrete(c, forms=False):
    def f(x, y):
        v = n(4) - (y * 0.5 if y > 10 else 0)
        if forms and (y == 15 or x == 15):
            v -= 26
        if forms and (x, y) in ((3, 3), (11, 3), (3, 11), (11, 11)):
            v -= 34
        return tuple(k + v for k in c)
    return f


def brick(c, m, spread=12):
    def f(x, y):
        row = y // 4; o = 4 if row % 2 else 0
        if y % 4 == 3 or (x + o) % 8 == 7:
            return tuple(k + n(5) for k in m)
        q = random.Random((((x + o) % 16) // 8) * 53 + row * 17 + c[0]).randint(-spread, spread)
        return tuple(k + q + n(4) for k in c)
    return f


tex('city_concrete_light', concrete((196, 188, 170), True)); tex('city_concrete_grey', concrete((142, 142, 138), True))
tex('city_concrete_brown', concrete((126, 108, 90), True))
tex('city_brick_red', brick((138, 66, 50), (150, 140, 128))); tex('city_brick_brown', brick((98, 70, 54), (120, 110, 98)))


def limestone(x, y):
    row = y // 8; o = 8 if row else 0
    if y % 8 == 7 or (x + o) % 16 == 15:
        return (172, 160, 134)
    return (212 + n(4) + (5 if y % 8 == 0 else 0), 200 + n(4), 174 + n(4))
tex('city_limestone', limestone)
tex('city_panel_white', lambda x, y: (150, 152, 152) if x == 15 or y == 15 else (218 + n(2) - (y > 11) * (y - 11), 220 + n(2) - (y > 11) * (y - 11), 218 + n(2) - (y > 11) * (y - 11)))
tex('city_steel', lambda x, y: (84, 88, 92) if x in (0, 15) else (138 + n(3) + (x % 4 == 1) * 6, 144 + n(3), 148 + n(3)))
tex('city_spandrel', lambda x, y: (22, 24, 26) if y in (0, 15) else (44 + n(2) + (y == 1) * 14, 48 + n(2) + (y == 1) * 14, 52 + n(2) + (y == 1) * 14))
tex('city_cornice', lambda x, y: [(232, 222, 198), (222, 212, 188), (140, 130, 110), (212, 200, 176)][min(3, y // 2)] if y < 6 else ((150, 138, 116) if x % 4 == 3 and y < 11 else (206 + n(4), 194 + n(4), 168 + n(4))))
tex('city_roof', lambda x, y: (104, 102, 98) if rnd.random() < 0.25 else ((66, 65, 64) if rnd.random() < 0.3 else (84 + n(5), 83 + n(5), 80 + n(5))))


def shutter(x, y):
    if x in (0, 15):
        return (86, 88, 90)
    k = y % 4
    v = [176, 160, 146, 104][k] + n(3)
    rust = 1 if (x * 7 + y // 4 * 5) % 23 == 0 else 0
    return (v + rust * 10, v - rust * 34, v - rust * 60 + 2)
tex('city_shutter', shutter)
for q in ('concrete_light', 'concrete_grey', 'concrete_brown', 'brick_red', 'brick_brown', 'limestone', 'panel_white', 'steel', 'spandrel', 'cornice', 'roof', 'shutter'):
    cube('city_' + q)


# black mirror: the pale sky as a faint gradient, a frame
def mirror(x, y):
    if x == 0 or y == 0:
        return (58, 62, 64)
    g = max(0, 1 - (x + y) / 22) * 26
    s = 16 if (x - y) % 16 in (5, 6) and y < 12 else 0
    return (12 + g + s, 15 + g + s, 18 + g + s)
tex('city_mirror', mirror); cube('city_mirror')
tex('city_window', lambda x, y: (96, 102, 106, 255) if x in (0, 15) or y in (0, 15) else ((236, 244, 246, 40) if (x + y) % 16 == 5 else (200, 218, 222, 22)))
cube('city_window', 'translucent')


# sealed door: steel frame, black glass, no handle
def sdoor(up):
    def f(x, y):
        if x in (0, 15) or (up and y == 0):
            return (120, 124, 126)
        if x in (1, 14) or (up and y == 1) or (not up and y > 11):
            return (74 + n(2), 77 + n(2), 80 + n(2))
        g = max(0, 1 - (x + y + (0 if up else 14)) / 24) * 24
        return (12 + g, 14 + g, 17 + g)
    return f
tex('city_sealed_door_top', sdoor(True)); tex('city_sealed_door', sdoor(False))
for s_ in ('', '_top'):
    w(f'{M}/city_sealed_door{s_}.json', {"parent": "minecraft:block/orientable", "textures": {"top": b('city_spandrel'), "front": b('city_sealed_door' + s_), "side": b('city_spandrel')}})
states('city_sealed_door', [("upper=false", 'city_sealed_door'), ("upper=true", 'city_sealed_door_top')]); item('city_sealed_door')

# =====================================================================================================================
# small material textures
# =====================================================================================================================
def flat(name, c, v=3, a=255):
    tex(name, lambda x, y: (*[k + n(v) for k in c], a))


flat('city_m_iron', (52, 56, 56)); flat('city_m_green', (38, 74, 56)); flat('city_m_red', (164, 38, 30), 5)
flat('city_m_blue', (32, 60, 116)); flat('city_m_yellow', (214, 168, 36), 5); flat('city_m_alu', (164, 168, 170))
flat('city_m_black', (22, 23, 25), 2); flat('city_m_soil', (62, 46, 34), 7); flat('city_m_pot', (150, 146, 138), 5)
tex('city_m_glow', lambda x, y: (255, 236, 190)); tex('city_m_dull', lambda x, y: (196 + n(3), 194 + n(3), 182 + n(3)))
tex('city_m_glass', lambda x, y: (210, 226, 232, 60 if (x + y) % 12 > 1 else 120))
tex('city_m_wood', lambda x, y: (134 + n(5) + math.sin(x * 0.7) * 5, 94 + n(4), 58 + n(4)) if y % 5 != 4 else (70, 48, 30))
tex('city_m_slots', lambda x, y: (40, 42, 42) if y % 3 == 0 else (150 + n(3), 154 + n(3), 156 + n(3)))
tex('city_m_mesh', lambda x, y: (46, 48, 48, 255) if x % 3 == 0 or y % 3 == 0 else (0, 0, 0, 0))
tex('city_m_flowers', lambda x, y: (0, 0, 0, 0) if rnd.random() < 0.35 else ((196, 188, 186) if rnd.random() < 0.18 else (70 + n(10), 94 + n(10), 60 + n(8))))

# =====================================================================================================================
# street furniture (front = north)
# =====================================================================================================================
def piece(name, textures, els, render=None):
    model(name, textures, els, render); states(name); item(name)


piece('city_lamp_pole', {"i": 'city_m_iron'}, [el([6.75, 0, 6.75], [9.25, 16, 9.25], "#i")])
for nm, g in (('city_lamp_head', 'city_m_dull'), ('city_lamp_head_lit', 'city_m_glow')):
    piece(nm, {"i": 'city_m_iron', "g": g}, [
        el([7, 0, 7], [9, 12, 9], "#i"), el([7.25, 11, -8], [8.75, 12.5, 9], "#i"),
        el([5, 10.5, -16], [11, 13, -7], "#i"), el([5.75, 10, -15.25], [10.25, 10.5, -7.75], "#g", faces=('down', 'north', 'south', 'east', 'west'), shade=False)])
LAMPS = [(214, 40, 30), (240, 176, 32), (60, 206, 110)]
for k in range(3):
    def face(x, y, k=k):
        for q in range(3):
            cy = 2.5 + q * 5
            d = math.hypot(x - 7.5, (y - cy)) if True else 0
            if d < 2.3:
                c = LAMPS[q]
                return c if q == k else tuple(v * 0.22 + 8 for v in c)
        return (26 + n(2), 27 + n(2), 28 + n(2))
    tex(f'city_traffic_light_{k}', face)
    model(f'city_traffic_light_{k}', {"b": 'city_m_black', "f": f'city_traffic_light_{k}', "i": 'city_m_iron'}, [
        el([7, 0, 9], [9, 16, 11], "#i"), el([5, 0, 5], [11, 16, 9], "#b", per={"north": "#f"}),
        *[el([5.5, 15.2 - q * 5, 3], [10.5, 15.8 - q * 5, 5], "#b") for q in range(3)]])
states('city_traffic_light', [(f"lamp={k}", f'city_traffic_light_{k}') for k in range(3)]); item('city_traffic_light', 'city_traffic_light_0')
piece('city_hydrant', {"r": 'city_m_red', "a": 'city_m_alu'}, [
    el([5, 0, 5], [11, 1.5, 11], "#r"), el([5.75, 1.5, 5.75], [10.25, 9, 10.25], "#r"), el([5.25, 9, 5.25], [10.75, 10.5, 10.75], "#r"),
    el([6.5, 10.5, 6.5], [9.5, 12, 9.5], "#r"), el([7.4, 12, 7.4], [8.6, 13, 8.6], "#a"), el([6.5, 5, 4.5], [9.5, 8, 5.75], "#a"),
    el([4.25, 5.5, 7], [5.75, 7.5, 9], "#a"), el([10.25, 5.5, 7], [11.75, 7.5, 9], "#a")])
piece('city_trash_can', {"g": 'city_m_green', "b": 'city_m_black', "s": 'city_m_slots'}, [
    el([3.5, 0, 3.5], [12.5, 11, 12.5], "#g"), el([3, 11, 3], [13, 12, 13], "#b"), el([4, 12, 4], [5, 14, 5], "#b"), el([11, 12, 4], [12, 14, 5], "#b"),
    el([4, 12, 11], [5, 14, 12], "#b"), el([11, 12, 11], [12, 14, 12], "#b"), el([3, 14, 3], [13, 15, 13], "#g"),
    *[el([3.2 + k * 2, 1, 3.2], [4 + k * 2, 10, 12.8], "#b", faces=('north', 'south')) for k in range(5)]])
piece('city_bench', {"w": 'city_m_wood', "i": 'city_m_iron'}, [
    *[el([0, 6.5, 3 + k * 2.6], [16, 7.5, 5.2 + k * 2.6], "#w") for k in range(3)],
    *[el([0, 9 + k * 2.6, 11.6], [16, 11 + k * 2.6, 12.6], "#w") for k in range(2)],
    *[e for x in (1.5, 13) for e in (el([x, 0, 3.5], [x + 1.5, 6.5, 4.75], "#i"), el([x, 0, 11], [x + 1.5, 14, 12], "#i"), el([x, 5.7, 3.5], [x + 1.5, 6.5, 12], "#i"),
                                     el([x, 9.5, 3], [x + 1.5, 10.2, 11.5], "#i"), el([x, 6.5, 3], [x + 1.5, 9.5, 3.8], "#i"))]])
# bus stop: a pole, its upper block carries the flag and a timetable without times
im = Image.new('RGBA', (32, 32), (26, 66, 122, 255)); d = ImageDraw.Draw(im)
d.rectangle([2, 2, 29, 29], outline=(232, 232, 228, 255)); d.rectangle([7, 7, 24, 18], fill=(232, 232, 228, 255)); d.rectangle([9, 9, 22, 13], fill=(26, 66, 122, 255))
d.ellipse([8, 17, 12, 21], fill=(232, 232, 228, 255)); d.ellipse([19, 17, 23, 21], fill=(232, 232, 228, 255))
d.text((16, 26), "11", font=ImageFont.truetype(FONT, 7), fill=(232, 232, 228, 255), anchor='mm'); im.save(f'{T}/city_bus_flag.png')
piece('city_bus_stop', {"i": 'city_m_iron', "f": 'city_bus_flag'}, [el([7.25, 0, 7.25], [8.75, 16, 8.75], "#i")])
model('city_bus_stop_top', {"i": 'city_m_iron', "f": 'city_bus_flag'}, [
    el([7.25, 0, 7.25], [8.75, 16, 8.75], "#i"), el([2, 5, 6.5], [14, 16, 7.2], "#i", per={"north": "#f", "south": "#f"}, uv={"north": [0, 0, 16, 16], "south": [0, 0, 16, 16]})])
piece('city_parking_meter', {"i": 'city_m_iron', "a": 'city_m_alu', "b": 'city_m_black', "r": 'city_m_red'}, [
    el([7.25, 0, 7.25], [8.75, 10, 8.75], "#i"), el([5.5, 10, 6], [10.5, 15, 10], "#a"), el([6.25, 15, 6.5], [9.75, 16, 9.5], "#a"),
    el([6.25, 12.5, 5.8], [9.75, 14.5, 6], "#b"), el([6.5, 12.7, 5.7], [9.5, 13.2, 5.8], "#r"), el([7.5, 10.7, 5.8], [8.5, 11.7, 6], "#b")])
piece('city_ac_unit', {"a": 'city_m_alu', "s": 'city_m_slots', "b": 'city_m_black'}, [
    el([0, 1, 1], [16, 14, 15], "#a", per={"north": "#s", "south": "#s"}), el([1, 0, 2], [3, 1, 14], "#b"), el([13, 0, 2], [15, 1, 14], "#b"),
    el([4, 14, 4], [12, 14.5, 12], "#b")])
tex('city_awning', lambda x, y: ((38, 84, 62) if (x // 4) % 2 else (214, 208, 190)) if y < 14 else ((30, 66, 50) if (x // 4) % 2 else (180, 174, 158)))
piece('city_awning', {"a": 'city_awning', "i": 'city_m_iron'}, [
    el([0, 12.5, 3], [16, 13.5, 18.5], "#a", rot={"origin": [8, 13, 16], "axis": "x", "angle": 22.5}, faces=('up', 'down', 'north', 'east', 'west')),
    el([0, 4, 1.6], [16, 8, 2.1], "#a", uv={"north": [0, 8, 16, 16], "south": [0, 8, 16, 16]})])
piece('city_beacon', {"r": 'city_m_red', "g": 'city_beacon_glow', "i": 'city_m_iron'}, [el([5.5, 0, 5.5], [10.5, 2, 10.5], "#i"),
      el([6, 2, 6], [10, 9, 10], "#g", shade=False), el([5.5, 9, 5.5], [10.5, 10, 10.5], "#i")])
tex('city_beacon_glow', lambda x, y: (255, 60, 44))
piece('city_bollard', {"i": 'city_m_iron', "y": 'city_m_yellow'}, [el([6.25, 0, 6.25], [9.75, 13, 9.75], "#i"), el([6.1, 9, 6.1], [9.9, 11, 9.9], "#y"), el([6.75, 13, 6.75], [9.25, 14, 9.25], "#i")])
im = Image.new('RGBA', (32, 32), (32, 60, 116, 255)); d = ImageDraw.Draw(im)
d.rectangle([4, 3, 27, 8], fill=(14, 20, 34, 255)); d.rectangle([4, 14, 27, 23], fill=(226, 224, 214, 255))
d.text((16, 19), "POST", font=ImageFont.truetype(COND, 8), fill=(32, 60, 116, 255), anchor='mm'); im.save(f'{T}/city_letter_box.png')
piece('city_letter_box', {"b": 'city_m_blue', "f": 'city_letter_box', "i": 'city_m_iron'}, [
    *[el([x, 0, z], [x + 1.5, 3, z + 1.5], "#i") for x in (2.5, 12) for z in (3.5, 11)], el([2, 3, 3], [14, 13, 13], "#b", per={"north": "#f"}, uv={"north": [0, 0, 16, 16]}),
    el([2.5, 13, 3.6], [13.5, 14.5, 12.4], "#b"), el([3.5, 14.5, 4.8], [12.5, 15.5, 11.2], "#b")])
im = Image.new('RGBA', (32, 32), (214, 168, 36, 255)); d = ImageDraw.Draw(im)
d.rectangle([4, 2, 27, 18], fill=(24, 24, 26, 255)); d.rectangle([7, 5, 24, 18], fill=(222, 220, 210, 255)); d.text((16, 9), "NOON", font=ImageFont.truetype(COND, 6), fill=(20, 20, 20, 255), anchor='mm')
[d.line([9, 13 + q * 2, 22, 13 + q * 2], fill=(150, 148, 140, 255)) for q in range(3)]; d.rectangle([12, 22, 19, 24], fill=(40, 40, 42, 255)); im.save(f'{T}/city_news_box.png')
piece('city_news_box', {"y": 'city_m_yellow', "f": 'city_news_box', "i": 'city_m_iron'}, [
    el([7, 0, 7], [9, 4, 9], "#i"), el([4, 0, 5], [12, 0.8, 11], "#i"), el([3, 4, 4], [13, 15, 12], "#y", per={"north": "#f"}, uv={"north": [0, 0, 16, 16]}), el([2.7, 15, 3.7], [13.3, 16, 12.3], "#y")])
piece('city_bike_rack', {"a": 'city_m_alu'}, [e for x in (1, 7.25, 13.5) for e in (el([x, 0, 6], [x + 1.25, 12, 7.25], "#a"), el([x, 0, 9], [x + 1.25, 12, 10.25], "#a"), el([x, 12, 6], [x + 1.25, 13, 10.25], "#a"))]
      + [el([0, 0, 7.5], [16, 0.6, 8.75], "#a")])
piece('city_flower_tub', {"p": 'city_m_pot', "s": 'city_m_soil', "f": 'city_m_flowers'}, [
    el([1, 0, 1], [15, 7, 15], "#p"), el([0.6, 7, 0.6], [15.4, 8.5, 15.4], "#p", per={"up": "#s"}),
    el([1.5, 8.5, 8], [14.5, 15, 8], "#f", faces=('north', 'south'), rot={"origin": [8, 8, 8], "axis": "y", "angle": 45}),
    el([1.5, 8.5, 8], [14.5, 15, 8], "#f", faces=('north', 'south'), rot={"origin": [8, 8, 8], "axis": "y", "angle": -45}),
    el([2, 8.5, 2], [14, 11, 14], "#f", faces=('north', 'south', 'east', 'west', 'up'))], 'cutout')
# phone booth: aluminium frame, glass on three sides, the telephone at the back
PB = {"a": 'city_m_alu', "g": 'city_m_glass', "b": 'city_m_black', "h": 'city_m_blue', "l": 'city_m_glow', "s": 'city_phone_sign', "k": 'city_phone_keys'}
im = Image.new('RGBA', (32, 32), (32, 60, 116, 255)); ImageDraw.Draw(im).text((16, 16), "PHONE", font=ImageFont.truetype(COND, 9), fill=(236, 236, 230, 255), anchor='mm'); im.save(f'{T}/city_phone_sign.png')
tex('city_phone_keys', lambda x, y: (206, 206, 200) if 5 <= x <= 11 and 6 <= y <= 13 and x % 3 != 1 and y % 3 != 2 else (30, 31, 33))
posts = [el([x, 0, z], [x + 1, 16, z + 1], "#a") for x in (0, 15) for z in (1, 15)]
glass = [el([0.3, 1, 2], [0.7, 16, 15], "#g", faces=('east', 'west')), el([15.3, 1, 2], [15.7, 16, 15], "#g", faces=('east', 'west')), el([1, 1, 15.3], [15, 16, 15.7], "#g", faces=('north', 'south'))]
model('city_phone_booth', PB, posts + glass + [el([0, 0, 1], [16, 1, 16], "#a"), el([3, 12, 12], [13, 13, 15], "#a")], 'translucent')
model('city_phone_booth_top', PB, posts + glass + [
    el([4, 1, 12.5], [12, 9, 15], "#b", per={"north": "#k"}, uv={"north": [2, 3, 14, 15]}), el([4.5, 2, 11.7], [6, 8, 12.5], "#b"),
    el([0, 11, 1], [16, 15.5, 16], "#h", per={"north": "#s", "south": "#s", "east": "#s", "west": "#s", "down": "#l"}, uv={k: [0, 4, 16, 12] for k in ("north", "south", "east", "west")}),
    el([0, 15.5, 1], [16, 16, 16], "#a")], 'translucent')
states('city_phone_booth', [("upper=false", 'city_phone_booth'), ("upper=true", 'city_phone_booth_top')]); item('city_phone_booth')
for k in range(2):                                     # part 0 = reader's left = larger x in the model
    o = 14.5 if k == 0 else 0
    model(f'city_dumpster_{k}', {"g": 'city_m_green', "b": 'city_m_black', "i": 'city_m_iron'}, [
        el([0 if k == 0 else 1, 1.5, 2], [15 if k == 0 else 16, 12, 14], "#g"), el([0, 12, 1.5], [16, 13, 14.5], "#b", rot={"origin": [8, 12.5, 14], "axis": "x", "angle": 0}),
        el([o, 5, 1], [o + 1.5, 8, 2], "#i"), *[el([x, 1.5, 1.6], [x + 0.8, 12, 2], "#i") for x in (3, 8, 12.5)], el([2 if k else 12, 0, 3], [4 if k else 14, 1.5, 5], "#b"), el([2 if k else 12, 0, 11], [4 if k else 14, 1.5, 13], "#b")])
states('city_dumpster', [(f"part={k}", f'city_dumpster_{min(k, 1)}') for k in range(3)]); item('city_dumpster', 'city_dumpster_0')
# fire escape: 0 balcony, 1 balcony with an opening and a ladder, 2 ladder only
rail = [el([0, 6, 0], [16, 6.8, 0.8], "#i"), el([0, 12, 0], [16, 13, 1], "#i"), *[el([x, 1, 0.2], [x + 0.6, 12, 0.8], "#i") for x in (0, 4, 8, 12)]]
lad = [el([2, 0, 9], [3, 16, 10], "#i"), el([13, 0, 9], [14, 16, 10], "#i"), *[el([3, 1 + q * 4, 9.2], [13, 1.8 + q * 4, 9.8], "#i") for q in range(4)]]
floor_ = [el([0, 0, 0], [16, 1, 16], "#i", per={"up": "#m", "down": "#m"})]
FE = {"i": 'city_m_iron', "m": 'city_m_mesh'}
model('city_fire_escape_0', FE, floor_ + rail, 'cutout'); model('city_fire_escape_1', FE, floor_ + rail + lad, 'cutout'); model('city_fire_escape_2', FE, lad, 'cutout')
states('city_fire_escape', [(f"part={k}", f'city_fire_escape_{k}') for k in range(3)]); item('city_fire_escape', 'city_fire_escape_1')
# shop signs, three blocks wide; some names are not quite right
SHOPS = [("DELI", (150, 30, 26), (250, 236, 200)), ("COFFEE", (70, 46, 32), (244, 226, 190)), ("BOOKS", (28, 60, 48), (240, 226, 180)), ("LAUNDRY", (226, 230, 232), (36, 84, 150)),
         ("PHARMACY", (240, 240, 236), (24, 128, 74)), ("BAKERY", (214, 178, 120), (92, 44, 24)), ("RECORDS", (28, 28, 32), (232, 92, 150)), ("BARBER", (236, 232, 224), (170, 34, 34)),
         ("STORE", (36, 52, 96), (236, 236, 228)), ("SAME STORE", (36, 52, 96), (236, 236, 228))]
for i, (t, bg, fg) in enumerate(SHOPS):
    im = Image.new('RGBA', (96, 32), (*bg, 255)); d = ImageDraw.Draw(im); d.rectangle([1, 3, 94, 28], outline=tuple((a + b_) // 2 for a, b_ in zip(bg, fg)) + (255,))
    size = 22
    while ImageFont.truetype(COND, size).getlength(t) > 84:
        size -= 1
    d.fontmode = '1'; d.text((48, 16), t, font=ImageFont.truetype(COND, size), fill=(*fg, 255), anchor='mm')
    for k in range(3):
        im.crop((k * 32, 0, k * 32 + 32, 32)).save(f'{T}/city_store_sign_{i}_{k}.png')
        model(f'city_store_sign_{i}_{k}', {"f": f'city_store_sign_{i}_{k}', "i": 'city_m_iron'}, [el([0, 1.5, 13], [16, 14.5, 16], "#i", per={"north": "#f"}, uv={"north": [0, 1.5, 16, 14.5]})])
states('city_store_sign', [(f"name={i},part={k}", f'city_store_sign_{i}_{k}') for i in range(len(SHOPS)) for k in range(3)]); item('city_store_sign', 'city_store_sign_0_1')

# vending machine
im = Image.new('RGBA', (32, 64), (62, 132, 160, 255)); d = ImageDraw.Draw(im)
d.rectangle([3, 3, 28, 11], fill=(236, 240, 238, 255)); d.fontmode = '1'; d.text((16, 7), "WATER", font=ImageFont.truetype(COND, 8), fill=(40, 100, 130, 255), anchor='mm')
d.rectangle([3, 14, 21, 47], fill=(22, 28, 32, 255))
for r_ in range(4):
    d.line([3, 22 + r_ * 8, 21, 22 + r_ * 8], fill=(120, 126, 128, 255))
    for q in range(4):
        d.rectangle([5 + q * 4, 16 + r_ * 8, 6 + q * 4, 21 + r_ * 8], fill=(232, 222, 196, 255) if (q + r_) % 5 else (22, 28, 32, 255))
d.rectangle([24, 18, 27, 26], fill=(20, 24, 26, 255)); d.rectangle([24, 29, 27, 31], fill=(200, 204, 204, 255)); d.rectangle([5, 52, 21, 58], fill=(16, 18, 20, 255))
im.crop((0, 0, 32, 32)).save(f'{T}/city_vending_top.png'); im.crop((0, 32, 32, 64)).save(f'{T}/city_vending.png'); flat('city_vending_side', (52, 112, 138))
for s_ in ('', '_top'):
    model('city_vending_machine' + s_, {"s": 'city_vending_side', "f": 'city_vending' + s_}, [el([0.5, 0, 2], [15.5, 16 if not s_ else 15.5, 16], "#s", per={"north": "#f"}, uv={"north": [0, 0, 16, 16]})])
states('city_vending_machine', [("upper=false", 'city_vending_machine'), ("upper=true", 'city_vending_machine_top')]); item('city_vending_machine')

# green road sign on two posts: "11" and an arrow
for right in (False, True, None):
    im = Image.new('RGBA', (32, 32), (18, 104, 66, 255)); d = ImageDraw.Draw(im); d.rectangle([1, 1, 30, 30], outline=(232, 236, 230, 255)); d.fontmode = '1'
    d.text((16, 9), "11", font=ImageFont.truetype(FONT, 13), fill=(236, 240, 234, 255), anchor='mm')
    if right is None:
        d.line([15, 18, 15, 28], fill=(236, 240, 234, 255), width=2); [d.line([15 - k, 17 + k, 16 + k, 17 + k], fill=(236, 240, 234, 255)) for k in range(6)]
    else:
        d.line([6, 22, 25, 22], fill=(236, 240, 234, 255), width=2); tip = 26 if right else 5; q = -1 if right else 1
        [d.line([tip + q * k, 22 - k, tip + q * k, 23 + k], fill=(236, 240, 234, 255)) for k in range(6)]
    nm = 'city_arrow_sign' + ('_ahead' if right is None else '_right' if right else ''); im.save(f'{T}/{nm}.png')
    model(nm, {"f": nm, "a": 'city_m_alu'}, [el([3, 0, 8], [4, 16, 9], "#a"), el([12, 0, 8], [13, 16, 9], "#a"), el([1, 5, 7.2], [15, 16, 8], "#a", per={"north": "#f"}, uv={"north": [0, 0, 16, 16]})])
states('city_arrow_sign', [("ahead=false,right=false", 'city_arrow_sign'), ("ahead=false,right=true", 'city_arrow_sign_right'), ("ahead=true", 'city_arrow_sign_ahead')]); item('city_arrow_sign')

# =====================================================================================================================
# planted green, roofs
# =====================================================================================================================
tex('city_lawn', lambda x, y: [(98, 116, 74), (112, 130, 84), (84, 102, 66), (128, 134, 92)][rnd.choices(range(4), (5, 4, 3, 1))[0]])
tex('city_lawn_side', lambda x, y: (100 + n(8), 118 + n(8), 76 + n(6)) if y < 3 + (x * 7 % 3) else (92 + n(7), 72 + n(6), 54 + n(5)))
w(f'{M}/city_lawn.json', {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": b('city_lawn'), "bottom": b('city_m_soil'), "side": b('city_lawn_side')}})
w(f'{A}/blockstates/city_lawn.json', {"variants": {"": [{"model": b('city_lawn'), "y": q} for q in (0, 90, 180, 270)]}}); item('city_lawn')
PAT = [(rnd.uniform(0, 16), rnd.uniform(0, 16), rnd.uniform(1.4, 3), k) for k in range(26)]


def bark(x, y):
    c = (150, 148, 128)
    for px, py, r, k in PAT:
        if math.hypot((x - px + 8) % 16 - 8, ((y - py + 8) % 16 - 8) * 0.6) < r:
            c = [(178, 176, 150), (122, 126, 104), (196, 190, 164), (138, 132, 112)][k % 4]
    return tuple(v + n(4) for v in c)
tex('city_plane_trunk', bark)
model('city_plane_trunk', {"b": 'city_plane_trunk'}, [el([3, 0, 3], [13, 16, 13], "#b")])
w(f'{A}/blockstates/city_plane_trunk.json', {"variants": {"": {"model": b('city_plane_trunk')}}}); item('city_plane_trunk')


def leafy(cs, hole):
    def f(x, y):
        if rnd.random() < hole:
            return (0, 0, 0, 0)
        return (*[v + n(8) for v in cs[rnd.randint(0, len(cs) - 1)]], 255)
    return f
tex('city_plane_leaves', leafy([(84, 106, 66), (104, 124, 78), (68, 90, 56), (122, 132, 86)], 0.24)); cube('city_plane_leaves', 'cutout_mipped')
tex('city_ginkgo_leaves', leafy([(206, 176, 72), (222, 194, 92), (184, 150, 60), (164, 150, 78)], 0.26)); cube('city_ginkgo_leaves', 'cutout_mipped')
tex('city_hedge', leafy([(58, 80, 52), (72, 96, 60), (48, 68, 46)], 0.06)); cube('city_hedge', 'cutout_mipped')
jar = zipfile.ZipFile('/root/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')
BS = jar.read('assets/minecraft/blockstates/stone_brick_stairs.json').decode()


def stairs(name, side, top=None):
    for suf, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        w(f'{M}/{name}{suf}.json', {"parent": f"minecraft:block/{parent}", "textures": {"bottom": b(side), "top": b(top or side), "side": b(side)}})
    w(f'{A}/blockstates/{name}.json', json.loads(BS.replace('minecraft:block/stone_brick_stairs', b(name)))); item(name)


tex('city_stair_top', lambda x, y: (196, 170, 60) if y in (1, 14) or x in (1, 14) else (150 + n(4), 150 + n(4), 146 + n(4)))
stairs('city_stairs', 'city_concrete_grey', 'city_stair_top')
tex('city_shingles', lambda x, y: (44, 44, 46) if y % 4 == 3 or (x + (y // 4) * 3) % 6 == 5 else tuple(v + random.Random((x + (y // 4) * 3) // 6 * 13 + y // 4 * 5).randint(-9, 9) + n(3) for v in (82, 80, 80)))
stairs('city_shingle_stairs', 'city_shingles')
tex('city_treads', lambda x, y: (92, 62, 40) if y % 8 == 7 else (142 + n(4) + math.sin(x * 0.5 + y // 8 * 2) * 5, 104 + n(4), 70 + n(3)))
stairs('city_wood_stairs', 'city_treads')
tex('city_water_tank', lambda x, y: (60, 60, 60) if y in (3, 11) else ((74, 52, 36) if x % 4 == 3 else (124 + n(6) - (x // 4 * 7) % 12, 92 + n(5) - (x // 4 * 7) % 12, 66 + n(5))))
cube('city_water_tank')
piece('city_water_tank_roof', {"r": 'city_shingles'}, [el([0, 0, 0], [16, 4, 16], "#r"), el([2, 4, 2], [14, 8, 14], "#r")])

# =====================================================================================================================
# interiors
# =====================================================================================================================
tex('city_inner_wall', lambda x, y: (222 + n(2) - (x % 8 == 0) * 5, 218 + n(2) - (x % 8 == 0) * 5, 206 + n(2)))
tex('city_inner_wall_green', lambda x, y: (176 + n(3) - (6 if (x * 3 + y) % 11 == 0 else 0), 190 + n(3), 168 + n(3)))
tex('city_linoleum', lambda x, y: (150, 142, 124) if x == 15 or y == 15 else ((176 + n(6), 168 + n(6), 146 + n(6)) if (x < 8) == (y < 8) else (190 + n(6), 182 + n(6), 160 + n(6))))
CH = [(118, 96, 82), (150, 150, 146), (92, 98, 96), (190, 160, 130)]
tex('city_terrazzo', lambda x, y: (158, 152, 142) if x == 15 or y == 15 else (CH[rnd.randint(0, 3)] if rnd.random() < 0.13 else (212 + n(3), 206 + n(3), 194 + n(3))))
tex('city_carpet', lambda x, y: (74 + n(5) + ((x + y) % 4 == 0) * 6, 84 + n(5) + ((x + y) % 4 == 0) * 6, 98 + n(5)))
for q in ('inner_wall', 'inner_wall_green', 'linoleum', 'terrazzo', 'carpet'):
    cube('city_' + q)
piece('city_ceiling_lamp', {"a": 'city_m_alu', "g": 'city_m_glow'}, [el([2, 14.5, 2], [14, 16, 14], "#a"), el([3, 14, 3], [13, 14.5, 13], "#g", faces=('down', 'north', 'south', 'east', 'west'), shade=False)])
im = Image.new('RGBA', (32, 32), (172, 176, 178, 255)); d = ImageDraw.Draw(im); d.rectangle([9, 4, 22, 11], fill=(30, 10, 8, 255)); d.fontmode = '1'
d.text((16, 8), "32", font=ImageFont.truetype(FONT, 7), fill=(255, 70, 40, 255), anchor='mm'); d.ellipse([11, 16, 20, 25], fill=(238, 226, 170, 255), outline=(96, 98, 98, 255)); im.save(f'{T}/city_lift_panel.png')
piece('city_lift_panel', {"a": 'city_m_alu', "f": 'city_lift_panel'}, [el([4, 2, 14.5], [12, 14, 16], "#a", per={"north": "#f"}, uv={"north": [4, 0, 12, 14]})])
# passages: 0 white haze, 1-4 darkness
tex('city_haze', lambda x, y: (232 + n(4), 235 + n(4), 234 + n(4), 214)); tex('city_dark', lambda x, y: (6, 6, 8, 236))
for k, t in ((0, 'city_haze'), (1, 'city_dark')):
    w(f'{M}/{t}.json', {"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent", "textures": {"all": b(t)}})
w(f'{A}/blockstates/city_passage.json', {"variants": {f"kind={k}": {"model": b('city_haze' if k == 0 else 'city_dark')} for k in range(5)}}); item('city_passage', 'city_haze')


def cabinet(x, y):
    if x in (0, 15) or y % 8 == 7 or y == 0:
        return (92, 96, 94)
    if y % 8 == 3 and 5 <= x <= 10:
        return (208, 210, 208)
    if y % 8 == 1 and 6 <= x <= 9:
        return (232, 230, 216)
    return (136 + n(3), 142 + n(3), 136 + n(3))
tex('city_filing_cabinet', cabinet); flat('city_filing_side', (126, 132, 126))


def safe(x, y):
    d = math.hypot(x - 7.5, y - 7.5)
    if x in (0, 15) or y in (0, 15):
        return (40, 44, 48)
    if d < 1.6:
        return (206, 208, 206)
    if d < 3.4:
        return (34, 36, 38) if int(math.degrees(math.atan2(y - 7.5, x - 7.5)) / 30) % 2 else (150, 152, 150)
    return (74 + n(3), 82 + n(3), 88 + n(3)) if not (x == 12 and 5 < y < 10) else (190, 192, 190)
tex('city_safe', safe); flat('city_safe_side', (68, 76, 82))
piece('city_filing_cabinet', {"s": 'city_filing_side', "f": 'city_filing_cabinet'}, [el([1, 0, 1], [15, 16, 15], "#s", per={"north": "#f"}, uv={"north": [0, 0, 16, 16]})])
piece('city_safe', {"s": 'city_safe_side', "f": 'city_safe', "a": 'city_m_alu'}, [el([1, 1, 2], [15, 15, 15], "#s", per={"north": "#f"}, uv={"north": [0, 0, 16, 16]}), el([2, 0, 3], [4, 1, 14], "#a"), el([12, 0, 3], [14, 1, 14], "#a")])
# bus stop needs a part property
states('city_bus_stop', [("upper=false", 'city_bus_stop'), ("upper=true", 'city_bus_stop_top')])

# =====================================================================================================================
# the artifact
# =====================================================================================================================
im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = im.load()
for y in range(16):
    for x in range(6, 10):
        if y < 4 or y > 11:
            px[x, y] = cl((92 + n(6), 58 + n(5), 36 + n(4), 255)) if x in (7, 8) else (64, 40, 26, 255)
for y in range(3, 13):
    for x in range(3, 13):
        d = math.hypot(x - 7.5, y - 7.5)
        if d < 4.9:
            px[x, y] = (198, 170, 96, 255) if d > 3.6 else (238, 232, 214, 255)
px[13, 7] = (170, 142, 76, 255)
for q in range(3):
    px[7, 7 - q] = (30, 28, 28, 255)
px[8, 5] = (30, 28, 28, 255); px[8, 6] = (30, 28, 28, 255); px[5, 9] = px[6, 10] = (190, 200, 204, 255)
im.save(f'{IT}/stopped_wristwatch.png')
w(f'{A}/models/item/stopped_wristwatch.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + "item/stopped_wristwatch"}})
p = f'{D}/tags/items/artifacts.json'; t = json.load(open(p))
if O + "stopped_wristwatch" not in t["values"]:
    t["values"].append(O + "stopped_wristwatch"); w(p, t)

# =====================================================================================================================
# lang
# =====================================================================================================================
NAMES = {
    'asphalt': 'Asphalt', 'asphalt_worn': 'Cracked Asphalt', 'road_line': 'Road Marking', 'crosswalk': 'Crosswalk Stripe', 'manhole': 'Manhole Cover', 'sidewalk': 'Sidewalk Slab', 'paving': 'Paving Stones',
    'concrete_light': 'Pale Facade Concrete', 'concrete_grey': 'Grey Facade Concrete', 'concrete_brown': 'Brown Facade Concrete', 'brick_red': 'Red City Brick', 'brick_brown': 'Brown City Brick',
    'limestone': 'City Limestone', 'panel_white': 'White Facade Panel', 'steel': 'Steel Facade', 'spandrel': 'Spandrel Panel', 'cornice': 'Cornice', 'roof': 'Gravel Roof', 'mirror': 'Black Mirror Window',
    'window': 'City Window', 'sealed_door': 'Sealed Door', 'lamp_pole': 'Street Lamp Pole', 'lamp_head': 'Street Lamp', 'lamp_head_lit': 'Street Lamp (Lit)', 'traffic_light': 'Traffic Light', 'hydrant': 'Hydrant',
    'trash_can': 'Street Trash Can', 'bench': 'Street Bench', 'bus_stop': 'Bus Stop', 'parking_meter': 'Parking Meter', 'ac_unit': 'Air Conditioner', 'awning': 'Awning', 'beacon': 'Aviation Light',
    'vending_machine': 'Almond Water Machine', 'arrow_sign': 'Road Sign to 11', 'inner_wall': 'Plaster Wall', 'inner_wall_green': 'Institutional Green Wall', 'linoleum': 'Linoleum', 'terrazzo': 'Lobby Terrazzo',
    'carpet': 'Office Block Carpet', 'ceiling_lamp': 'Flat Ceiling Lamp', 'stairs': 'Concrete Stairs', 'lift_panel': 'Lift Button', 'passage': 'Passage', 'bollard': 'Bollard', 'letter_box': 'Street Letter Box',
    'news_box': 'Newspaper Box', 'bike_rack': 'Bike Rack', 'flower_tub': 'Flower Tub', 'phone_booth': 'Phone Booth', 'dumpster': 'Dumpster', 'fire_escape': 'Fire Escape', 'shutter': 'Rolling Shutter',
    'store_sign': 'Shop Sign', 'curb': 'Curb', 'tree_grate': 'Tree Grate', 'lawn': 'City Lawn', 'plane_trunk': 'Plane Tree Trunk', 'plane_leaves': 'Plane Tree Leaves', 'ginkgo_leaves': 'Ginkgo Leaves', 'hedge': 'Clipped Hedge',
    'shingle_stairs': 'Shingle Roof', 'wood_stairs': 'Wooden House Stairs', 'water_tank': 'Water Tank', 'water_tank_roof': 'Water Tank Roof', 'filing_cabinet': 'Filing Cabinet', 'safe': 'Management Safe'}
L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
lang.update({'block.office_rooms.city_' + k: v for k, v in NAMES.items()})
lang.update({'item.office_rooms.stopped_wristwatch': 'Stopped Wristwatch', 'item.office_rooms.stopped_wristwatch.desc': "From the top of the tallest tower in Level 11. It says twelve, and it is right.",
             'biome.office_rooms.endless_city': 'The Endless City', 'biome.office_rooms.poolrooms_dark': 'The Poolrooms (Dark)',
             'subtitles.office_rooms.city.ambient': 'Wind between the towers', 'subtitles.office_rooms.city.distant': 'Something far away', 'subtitles.office_rooms.city.broken': 'The street falls silent'})
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)

# =====================================================================================================================
# loot, dimension, biomes, advancements
# =====================================================================================================================
SOFT = ('arrow_sign', 'inner_wall', 'inner_wall_green', 'filing_cabinet')
for q in SOFT:
    w(f'{D}/loot_tables/blocks/city_{q}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + "city_" + q}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
tp = f'{R}/data/minecraft/tags/blocks/mineable/pickaxe.json'; tag = json.load(open(tp))
for q in SOFT:
    if O + 'city_' + q not in tag["values"]:
        tag["values"].append(O + 'city_' + q)
w(tp, tag)


def entry(name, weight, lo=1, hi=1):
    e = {"type": "minecraft:item", "name": name, "weight": weight}
    if hi > 1:
        e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
    return e


def chest(name, *pools):
    w(f'{D}/loot_tables/chests/{name}.json', {"type": "minecraft:chest", "pools": list(pools)})


def rolls(lo, hi, *e):
    return {"rolls": {"type": "minecraft:uniform", "min": lo, "max": hi}, "entries": list(e)}


chest('city_vault', {"rolls": 1, "entries": [entry(O + 'stopped_wristwatch', 1)]},
      rolls(4, 6, entry(O + 'office_coin', 4, 6, 16), entry(O + 'almond_water', 3, 2, 4), entry(O + 'bandage', 2, 1, 3), entry(O + 'portable_battery', 2, 1, 3), entry('minecraft:gold_ingot', 2, 2, 5), entry('minecraft:diamond', 1, 1, 2)))
chest('city_home', rolls(1, 4, entry(O + 'almond_water', 3), entry(O + 'office_coin', 3, 1, 5), entry('minecraft:bread', 3, 1, 3), entry(O + 'bandage', 2), entry(O + 'portable_battery', 1), entry('minecraft:book', 2, 1, 2),
                         entry('minecraft:string', 2, 1, 4), entry('minecraft:leather', 1, 1, 3), entry('minecraft:clock', 1)))
chest('city_shop', rolls(3, 6, entry(O + 'almond_water', 3, 1, 2), entry('minecraft:apple', 3, 1, 4), entry('minecraft:bread', 3, 1, 4), entry('minecraft:cookie', 3, 2, 8), entry('minecraft:honey_bottle', 1), entry(O + 'office_coin', 3, 2, 8),
                         entry('minecraft:torch', 2, 2, 8), entry(O + 'glowstick', 2, 1, 4), entry(O + 'chalk', 1, 1, 4)))
w(f'{D}/dimension_type/level_11.json', {
    "ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False, "ambient_light": 0.06, "fixed_time": 6000,
    "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0, "piglin_safe": False, "bed_works": False, "respawn_anchor_works": False, "has_raids": False,
    "min_y": 0, "height": 320, "logical_height": 320, "infiniburn": "#minecraft:infiniburn_overworld", "effects": O + "level_11"})
w(f'{D}/dimension/level_11.json', {"type": O + "level_11", "generator": {"type": O + "level_11", "biome_source": {"type": "minecraft:fixed", "biome": O + "endless_city"}}})
w(f'{D}/worldgen/biome/endless_city.json', {
    "has_precipitation": False, "temperature": 0.6, "downfall": 0.0,
    "effects": {"fog_color": 0xD4D9D9, "sky_color": 0xD4D9D9, "water_color": 0x6E8C8C, "water_fog_color": 0x8FA6A6, "grass_color": 0x7A8A5A, "foliage_color": 0x74845A, "ambient_sound": O + "city.ambient"},
    "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})
w(f'{D}/worldgen/biome/poolrooms_dark.json', json.load(open(f'{D}/worldgen/biome/poolrooms_dark.json')))
for a in ('discover_level_11', 'level_11_exit', 'level_11_top', 'level_11_broken'):
    w(f'{D}/advancements/milestones/{a}.json', {"criteria": {"done": {"trigger": "minecraft:impossible"}}})
print('0.52.0 assets ok:', len(NAMES), 'blocks')
