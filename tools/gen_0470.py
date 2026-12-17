"""0.47.0: walls, ceilings and atmosphere: wallpapers, wainscot, stains, broken ceiling tiles, exposed / acoustic /
coffered ceilings, soffits, office glass, concrete, a warm ceiling panel, wall details (posters, notice board,
extinguisher, exit sign, switch, thermostat, vent, area map, hanging cables) and two traces of people (a coat over an
office chair, a screen saver). Own designs. Run: python3 tools/gen_0470.py"""
import json, os, random, math
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{R}/assets/office_rooms'; D = f'{R}/data/office_rooms'; O = 'office_rooms:'
M = f'{A}/models/block'; T = f'{A}/textures/block'
rnd = random.Random(470)


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1)


def n(a=5): return rnd.randint(-a, a)
def cl(c): return tuple(max(0, min(255, int(v))) for v in c[:3]) + ((int(c[3]) if len(c) > 3 else 255),)
def nz(c, a=4): return tuple(v + n(a) for v in c[:3]) + tuple(c[3:])
def sh(c, k): return tuple(v * k for v in c[:3]) + tuple(c[3:])
def blend(a, b, t): return tuple(a[i] * (1 - t) + b[i] * t for i in range(3))


def tex(name, fn, size=16, frames=1, frametime=8):
    im = Image.new('RGBA', (size, size * frames)); px = im.load()
    for f in range(frames):
        for y in range(size):
            for x in range(size):
                px[x, y + f * size] = cl(fn(x, y, f) if frames > 1 else fn(x, y))
    im.save(f'{T}/{name}.png')
    if frames > 1:
        w(f'{T}/{name}.png.mcmeta', {"animation": {"frametime": frametime}})


# a stain: a soft brown blotch with a darker rim, offset per texture
def stain(c, x, y, cx, cy, r):
    d = math.hypot(x - cx, (y - cy) * 0.8)
    if d < r - 1: return blend(c, (150, 120, 80), 0.32 + 0.1 * (1 - d / r))
    if d < r: return blend(c, (120, 90, 56), 0.45)
    return c


CREAM = (232, 226, 210)
PAPER = {'greyblue': (150, 164, 178), 'mint': (176, 204, 184), 'pinstripe': (214, 200, 168)}
for k, c in PAPER.items():
    def wp(x, y, c=c, k=k):
        base = nz(c, 3)
        if k == 'pinstripe' and x % 4 == 1: base = nz(sh(c, 0.86), 2)
        if k == 'mint' and (x + y * 2) % 11 == 0: base = nz(sh(c, 1.06), 2)            # faint pattern
        if k == 'greyblue' and (x % 8 == 3 and y % 8 in (2, 3)): base = nz(sh(c, 0.9), 2)
        return base
    tex(f'wallpaper_{k}', wp)
    tex(f'wallpaper_{k}_stained', lambda x, y, c=c, k=k: stain(nz(c, 3) if not (k == 'pinstripe' and x % 4 == 1) else nz(sh(c, 0.86), 2), x, y, 8, 11, 5.5)
        if not (y < 4 and x in (11, 12) and rnd.random() < 0.6) else nz(sh(c, 0.7), 2))   # and a peeling corner
def wainscot(x, y):
    if y <= 1: return nz((84, 54, 34), 2)                                             # chair rail
    if y == 2: return nz((60, 38, 24), 2)
    if y == 15: return nz((70, 46, 28), 2)                                            # skirting
    if x in (0, 15) or y in (4, 13): return nz((96, 62, 38), 2)                       # panel frame
    return nz((126, 84, 52), 4) if (x * 2 + y) % 9 else nz((110, 72, 44), 3)
tex('office_wainscot', wainscot)
tex('office_wall_stained', lambda x, y: stain(nz(CREAM, 3), x, y, 6, 9, 6))
tex('office_concrete', lambda x, y: nz((128, 128, 126), 7) if rnd.random() > 0.03 else nz((96, 96, 94), 4))
# ceilings
def tile_edge(x, y, c):
    if x == 0 or y == 0: return nz(sh(c, 0.82), 2)
    return nz(c, 3) if (x * 7 + y * 3) % 13 else nz(sh(c, 0.94), 2)
tex('ceiling_stained', lambda x, y: stain(tile_edge(x, y, CREAM), x, y, 9, 7, 6))
def ceiling_open(x, y):
    if x == 0 or y == 0: return nz(sh(CREAM, 0.82), 2)
    if 3 <= y <= 7: return nz((120, 122, 126), 6) if y not in (3, 7) else nz((80, 82, 86), 2)     # a duct
    if 10 <= y <= 11 and x % 5 != 0: return (30, 30, 30)                                    # cables
    if y == 13 and x < 11: return (140, 40, 30)
    return nz((18, 18, 20), 2)
tex('ceiling_open', ceiling_open)
tex('ceiling_sagging', lambda x, y: blend(tile_edge(x, y, CREAM), (150, 140, 120), max(0, 0.35 - math.hypot(x - 7.5, y - 7.5) / 22)))
def exposed(x, y):
    if 6 <= x <= 9: return nz((70, 72, 76), 3) if x in (6, 9) else nz((90, 92, 96), 3)     # a steel beam
    if y in (12, 13): return nz((150, 110, 60), 4)                                      # a pipe across
    return nz((112, 112, 110), 6)
tex('ceiling_exposed', exposed)
tex('ceiling_acoustic', lambda x, y: nz((70, 74, 80), 3) if x % 8 and y % 8 else nz((50, 52, 56), 2) if not (x % 2 or y % 2) else nz((62, 66, 72), 2))
def coffered(x, y):
    if x in (0, 15) or y in (0, 15): return nz((92, 60, 36), 2)
    if x in (1, 14) or y in (1, 14): return nz((120, 80, 50), 3)
    if x in (2, 13) or y in (2, 13): return nz((72, 46, 28), 2)
    return nz((230, 222, 200), 3)
tex('ceiling_coffered', coffered)
tex('office_soffit', lambda x, y: nz(CREAM, 3) if y not in (14, 15) else nz(sh(CREAM, 0.8), 2))
def glass(x, y, frosted):
    if x in (0, 15) or y in (0, 15): return nz((150, 154, 160), 3)
    if frosted and 5 <= y <= 10: return (230, 234, 236, 205)
    if x + y in (5, 6, 19): return (220, 235, 240, 120)
    return (190, 210, 220, 60)
tex('office_glass', lambda x, y: glass(x, y, False))
tex('office_glass_frosted', lambda x, y: glass(x, y, True))
warm = Image.open(f'{T}/ceiling_light_on.png').convert('RGBA'); wp_ = warm.load()
for x in range(warm.width):
    for y in range(warm.height):
        r, g, b, a = wp_[x, y]
        wp_[x, y] = (min(255, int(r * 1.0)), int(g * 0.9), int(b * 0.68), a)
warm.save(f'{T}/ceiling_light_warm.png')
# wall details
def poster(title_rows, colour):
    def f(x, y):
        if x in (0, 15) or y in (0, 15): return nz((40, 40, 42), 2)                       # frame
        if 2 <= y <= 9: return nz(colour, 6)                                             # a photo: sky / mountain
        if (x, y) in title_rows: return (240, 240, 236)
        return nz((20, 20, 24), 2)
    return f
def title(row, xs): return {(x, row) for x in xs}
tex('poster_teamwork', poster(title(12, range(2, 14, 2)) | title(13, range(3, 13, 3)), (70, 110, 160)))
tex('poster_synergy', poster(title(12, range(3, 13, 2)) | title(13, range(4, 12, 2)), (180, 110, 60)))
tex('poster_safety', lambda x, y: nz((236, 200, 40), 4) if 2 <= y <= 9 and abs(x - 7.5) < (y - 1) * 0.9 and not (x in (7, 8) and y in (4, 5, 6, 8))
    else (30, 30, 30) if 2 <= y <= 9 and abs(x - 7.5) < (y - 1) * 0.9 + 1 and 2 <= y <= 9 else
    (240, 240, 236) if y in (12, 13) and x % 2 == 0 and 2 <= x <= 13 else nz((40, 40, 42), 2) if x in (0, 15) or y in (0, 15) else nz((20, 20, 24), 2))
def board(x, y):
    if x in (0, 15) or y in (0, 15): return nz((110, 74, 44), 2)
    notes = [((2, 2), (6, 6), (240, 230, 120)), ((8, 3), (13, 7), (236, 236, 230)), ((4, 9), (9, 13), (180, 220, 240)), ((10, 9), (13, 12), (240, 190, 200))]
    for (a, b), (c, d), col in notes:
        if a <= x <= c and b <= y <= d:
            return (200, 40, 40) if (x, y) == (a + 1, b) else nz(col, 3) if (y - b) % 2 or x == a else nz(sh(col, 0.8), 2)
    return nz((176, 132, 90), 6)                                                          # cork
tex('notice_board', board)
def ext(x, y):
    if x in (0, 15) or y in (0, 15): return nz((150, 30, 30), 3)
    if 3 <= x <= 12 and 2 <= y <= 13:
        if 6 <= x <= 9 and 4 <= y <= 12: return nz((200, 40, 36), 4)                       # the extinguisher behind glass
        if y == 3 and 7 <= x <= 8: return (30, 30, 30)
        return (200, 220, 226, 255)
    return nz((176, 36, 34), 4)
tex('extinguisher_cabinet', ext)
def exit_sign(x, y):
    if y < 4 or y > 11: return (0, 0, 0, 0)
    if x in (0, 15) or y in (4, 11): return nz((220, 224, 220), 2)
    if 6 <= y <= 9 and x in (2, 3, 5, 7, 9, 10, 11, 12): return (230, 255, 230)               # EXIT (abstract letters)
    return nz((30, 150, 70), 3)
tex('exit_sign', exit_sign)
tex('light_switch', lambda x, y: (250, 250, 246) if 2 <= x <= 13 and 2 <= y <= 13 and not (6 <= x <= 9 and 5 <= y <= 10) else (210, 210, 206) if 6 <= x <= 9 and 5 <= y <= 10 else (200, 200, 196))
def thermo(x, y):
    if x in (0, 15) or y in (0, 15): return (210, 210, 206)
    if 3 <= x <= 12 and 3 <= y <= 8: return (60, 90, 70) if not (5 <= x <= 10 and y in (5, 6) and x % 2) else (170, 230, 180)   # display: 21
    if y == 11 and x in (5, 10): return (120, 120, 124)
    return nz((236, 236, 232), 2)
tex('thermostat', thermo)
tex('vent_grille', lambda x, y: nz((180, 182, 184), 3) if x in (0, 15) or y in (0, 15) else nz((40, 42, 44), 2) if y % 3 == 0 else nz((150, 152, 156), 4))
def area_map(x, y):
    if x in (0, 15) or y in (0, 15): return nz((60, 60, 64), 2)
    if y < 3: return (200, 40, 40) if x % 2 else (240, 240, 236)                          # "YOU ARE HERE" bar
    if (x, y) in ((7, 9), (8, 9), (7, 10), (8, 10)): return (220, 30, 30)                 # the dot
    if x in (4, 11) or y in (6, 12): return (90, 90, 96)                                    # corridors
    if 4 < x < 11 and 6 < y < 12 and (x + y) % 3 == 0: return (150, 150, 156)              # rooms
    return nz((236, 236, 228), 2)
tex('area_map', area_map)
tex('hanging_cables', lambda x, y: (26, 26, 28) if x in (3, 4, 9, 12) and y < 14 - (x % 3) * 3 else (150, 40, 30) if x == 7 and y < 9 else (0, 0, 0, 0))
# a coat (folded over the back of an office chair) and a screen saver
tex('office_coat', lambda x, y: nz((70, 64, 58), 5) if (x + y) % 5 else nz((56, 50, 46), 3))
def saver(x, y, f):
    if x in (0, 15) or y in (0, 15): return nz((26, 26, 28), 2)
    bx = 2 + abs((f * 2) % 20 - 10) // 1 if f < 10 else 2 + abs((f * 2) % 20 - 10)
    bx = 2 + (f * 3) % 9
    by = 2 + abs((f * 2) % 16 - 8) // 1 % 9
    if bx <= x <= bx + 3 and by <= y <= by + 2: return ((80, 160, 255), (255, 160, 60), (120, 255, 140))[f % 3]
    return (6, 8, 14)
tex('office_screen_saver', saver, frames=12, frametime=10)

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


def facing_states(name, model_name):
    w(f'{A}/blockstates/{name}.json', {"variants": {f"facing={d}": ({"model": O + f"block/{model_name}", "y": r} if r else {"model": O + f"block/{model_name}"})
                                                    for d, r in YR.items()}})
    w(f'{A}/models/item/{name}.json', {"parent": O + f"block/{model_name}"})


DECOR = {
    'poster_teamwork': [el([2, 1, 15], [14, 15, 16], 'f', north='p')],
    'poster_synergy': [el([2, 1, 15], [14, 15, 16], 'f', north='p')],
    'poster_safety': [el([2, 1, 15], [14, 15, 16], 'f', north='p')],
    'notice_board': [el([0, 2, 15], [16, 14, 16], 'f', north='p')],
    'extinguisher_cabinet': [el([3, 0, 12], [13, 14, 16], 'f', north='p')],
    'exit_sign': [el([3, 9, 14], [13, 14, 16], 'f', north='p', south='p', glow=12)],
    'light_switch': [el([6, 5, 15], [10, 11, 16], 'p')],
    'thermostat': [el([5, 5, 15], [11, 11, 16], 'p')],
    'vent_grille': [el([2, 2, 15], [14, 14, 16], 'p')],
    'area_map': [el([1, 2, 15], [15, 14, 16], 'f', north='p')],
    'hanging_cables': [{"from": [2, 0, 8], "to": [14, 16, 8], "faces": {"north": {"texture": "#p"}, "south": {"texture": "#p"}}},
                       {"from": [8, 0, 2], "to": [8, 16, 14], "faces": {"east": {"texture": "#p"}, "west": {"texture": "#p"}}}],
}
FRAMES = {'poster_teamwork': 'vent_grille', 'poster_synergy': 'vent_grille', 'poster_safety': 'vent_grille', 'notice_board': 'notice_board',
          'extinguisher_cabinet': 'extinguisher_cabinet', 'exit_sign': 'exit_sign', 'area_map': 'vent_grille'}
for name, els in DECOR.items():
    tx = {'p': name, 'f': FRAMES.get(name, name)}
    if name.startswith('poster') or name == 'area_map':
        tx['f'] = 'office_concrete'
    model(name, els, tx, rt='minecraft:cutout' if name in ('exit_sign', 'hanging_cables') else None)
    facing_states(name, name)

CUBES = ['wallpaper_greyblue', 'wallpaper_mint', 'wallpaper_pinstripe', 'wallpaper_greyblue_stained', 'wallpaper_mint_stained',
         'wallpaper_pinstripe_stained', 'office_wainscot', 'office_wall_stained', 'office_concrete', 'ceiling_stained', 'ceiling_open',
         'ceiling_sagging', 'ceiling_exposed', 'ceiling_acoustic', 'ceiling_coffered', 'office_soffit']
for c in CUBES:
    w(f'{M}/{c}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": O + f"block/{c}"}})
    w(f'{A}/blockstates/{c}.json', {"variants": {"": {"model": O + f"block/{c}"}}})
    w(f'{A}/models/item/{c}.json', {"parent": O + f"block/{c}"})
for c in ('office_glass', 'office_glass_frosted'):
    w(f'{M}/{c}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": O + f"block/{c}"}, "render_type": "minecraft:translucent"})
    w(f'{A}/blockstates/{c}.json', {"variants": {"": {"model": O + f"block/{c}"}}})
    w(f'{A}/models/item/{c}.json', {"parent": O + f"block/{c}"})
# warm ceiling panel: the same model as the normal panel with the warm light texture
for st in ('on', 'off'):
    m = json.load(open(f'{M}/ceiling_panel_{st}.json'))
    for k, v in list(m['textures'].items()):
        m['textures'][k] = v.replace('block/ceiling_light_on', 'block/ceiling_light_warm')
    w(f'{M}/ceiling_panel_warm_{st}.json', m)
bs = json.load(open(f'{A}/blockstates/ceiling_panel.json'))
for k, v in bs['variants'].items():
    v['model'] = v['model'].replace('block/ceiling_panel_', 'block/ceiling_panel_warm_')
w(f'{A}/blockstates/ceiling_panel_warm.json', bs)
w(f'{A}/models/item/ceiling_panel_warm.json', {"parent": O + "block/ceiling_panel_warm_on"})
# a coat over the office chairs (part 1), a screen saver (computer part 1)
for c in ('black', 'gray', 'brown'):
    m = json.load(open(f'{M}/office_chair_{c}_0.json'))
    m['textures']['k'] = O + 'block/office_coat'
    m['elements'] = m['elements'] + [el([2, 13, 13.5], [14, 22, 15], 'k'), el([2, 9, 15], [14, 22, 15.8], 'k'), el([3, 21, 12.5], [13, 22, 15.8], 'k')]
    w(f'{M}/office_chair_{c}_1.json', m)
    st = json.load(open(f'{A}/blockstates/office_chair_{c}.json'))
    for k, v in st['variants'].items():
        if 'part=1' in k:
            v['model'] = O + f'block/office_chair_{c}_1'
    w(f'{A}/blockstates/office_chair_{c}.json', st)
m = json.load(open(f'{M}/office_computer_0.json'))
m['textures']['s'] = O + 'block/office_screen_saver'
w(f'{M}/office_computer_1.json', m)
st = json.load(open(f'{A}/blockstates/office_computer.json'))
for k, v in st['variants'].items():
    if 'part=1' in k:
        v['model'] = O + 'block/office_computer_1'
w(f'{A}/blockstates/office_computer.json', st)

ALL = list(DECOR) + CUBES + ['office_glass', 'office_glass_frosted', 'ceiling_panel_warm']
for name in ALL:
    w(f'{D}/loot_tables/blocks/{name}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + name}],
      "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
NAMES = {'poster_teamwork': 'Poster: TEAMWORK', 'poster_synergy': 'Poster: SYNERGY', 'poster_safety': 'Poster: SAFETY FIRST',
         'notice_board': 'Notice Board', 'extinguisher_cabinet': 'Fire Extinguisher Cabinet', 'exit_sign': 'Exit Sign', 'light_switch': 'Light Switch',
         'thermostat': 'Thermostat', 'vent_grille': 'Vent Grille', 'area_map': 'Floor Map (You Are Here)', 'hanging_cables': 'Hanging Cables',
         'wallpaper_greyblue': 'Grey-Blue Wallpaper', 'wallpaper_mint': 'Mint Wallpaper', 'wallpaper_pinstripe': 'Pinstripe Wallpaper',
         'wallpaper_greyblue_stained': 'Stained Grey-Blue Wallpaper', 'wallpaper_mint_stained': 'Stained Mint Wallpaper',
         'wallpaper_pinstripe_stained': 'Stained Pinstripe Wallpaper', 'office_wainscot': 'Wainscot', 'office_wall_stained': 'Stained Office Wall',
         'office_concrete': 'Bare Concrete', 'ceiling_stained': 'Stained Ceiling Tile', 'ceiling_open': 'Missing Ceiling Tile',
         'ceiling_sagging': 'Sagging Ceiling Tile', 'ceiling_exposed': 'Exposed Ceiling', 'ceiling_acoustic': 'Acoustic Panel',
         'ceiling_coffered': 'Coffered Ceiling', 'office_soffit': 'Soffit', 'office_glass': 'Office Glass', 'office_glass_frosted': 'Frosted Office Glass',
         'ceiling_panel_warm': 'Warm Ceiling Light'}
L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
lang.update({f'block.office_rooms.{k}': v for k, v in NAMES.items()})
w(L, lang)
print('0.47.0 blocks:', len(ALL))
