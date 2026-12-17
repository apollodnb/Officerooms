"""Office Rooms 0.45.0: the Skinstealer (GeckoLib model, animations, texture) and the assets of Lights Out
(blocks, the factory sign, items). Run: python3 tools/gen_0450.py
Everything is drawn here; no foreign assets."""
import json, math, os, random
from PIL import Image, ImageDraw, ImageFont
from geo_lib import Geo, flesh, bone_mat, void, solid, keys, wave, snaps, ramp, R

SIDES = (('r', -1), ('l', 1))


# =================================================================================================
# THE SKINSTEALER: tall, starved and grey under the stolen skin. No eyes; the head is a long, smooth
# skull that splits open vertically into two jaws lined with teeth. Arms down to the knees, three hooked
# claws per hand, legs that bend backwards. Scraps of the last victim's skin (and shirt) still hang off it.
# =================================================================================================
def skinstealer():
    g = Geo('skinstealer', seed=4545)
    SK = flesh((132, 128, 116), vein=(96, 70, 74), bruise=(104, 96, 104), wet=0.02)
    RAW = flesh((150, 70, 72), vein=(96, 26, 32), bruise=(110, 40, 52), wet=0.05)
    HUMAN = flesh((198, 150, 114), vein=(170, 110, 96), bruise=(176, 128, 104), wet=0.0)
    SHIRT = solid((32, 150, 160))
    JEANS = solid((58, 62, 128))
    BN = bone_mat((214, 206, 182))
    TOOTH = bone_mat((236, 230, 208))
    MOUTH = void((40, 10, 14), 6)

    def stitched(g, r):
        u, v, w, h = r
        for i in range(w):
            if i % 2 == 0:
                g.px(u + i, v, (60, 30, 28))
                g.px(u + i, v + h - 1, (60, 30, 28))
        for j in range(h):
            if j % 3 == 1:
                g.px(u, v + j, (120, 40, 40))

    def ribs(g, r):
        u, v, w, h = r
        for j in range(2, h - 2, 3):
            for i in range(1, w - 1):
                g.px(u + i, v + j, (100, 96, 86))
        for j in range(h):
            g.px(u + w // 2, v + j, (112, 106, 96))

    def blank_face(g, r):
        u, v, w, h = r
        for j in range(h):                                    # the seam where it opens
            g.px(u + w // 2, v + j, (70, 22, 26))
            g.px(u + w // 2 - 1, v + j, (110, 92, 88))
        for i in range(w):                                    # faint brow, no eyes
            g.px(u + i, v + h // 3, (118, 112, 102))

    g.bone('root', None, [0, 0, 0])
    g.bone('pelvis', 'root', [0, 21, 0])
    g.cube('pelvis', [-3, 19, -1.5], [6, 3, 3], SK)
    g.cube('pelvis', [-3.2, 18.6, -1.7], [3.2, 3.4, 3.4], JEANS)            # a scrap of jeans still stuck to the hip
    for side, s in SIDES:
        t, sh, ft = 'thigh_' + side, 'shin_' + side, 'foot_' + side
        g.bone(t, 'pelvis', [s * 2, 20, 0], [-14, 0, 0])
        g.cube(t, [s * 2 - 1, 11, -1], [2, 9, 2], SK)
        g.cube(t, [s * 2 - 1.2, 10.4, -1.2], [2.4, 1.4, 2.4], BN)             # knobbly knee
        g.bone(sh, t, [s * 2, 11, 0], [30, 0, 0])                               # bends backwards
        g.cube(sh, [s * 2 - 0.7, 2, -0.7], [1.4, 9, 1.4], SK)
        g.bone(ft, sh, [s * 2, 2, 0], [-16, 0, 0])
        g.cube(ft, [s * 2 - 0.9, 0, -3.5], [1.8, 1.2, 4.2], SK)
        for k in range(3):
            g.cube(ft, [s * 2 - 0.9 + k * 0.65, 0, -4.6], [0.4, 0.6, 1.2], BN)
    g.bone('spine', 'pelvis', [0, 21, 0], [10, 0, 0])
    g.cube('spine', [-2.2, 21, -1.2], [4.4, 4, 2.4], SK)                    # wasp waist
    g.cube('spine', [-4, 25, -2.2], [8, 8, 4.4], SK, face=ribs)              # ribcage
    for k in range(9):                                                       # vertebrae through the back
        g.cube('spine', [-0.5, 21.5 + k * 1.3, 2.1], [1.0, 0.8, 0.8], BN)
    g.cube('spine', [-5.2, 31.5, -1.8], [10.4, 2.2, 3.6], SK)                # bony shoulders
    # stolen skin hanging from the shoulders and the back: tan with stitched edges, a torn bit of shirt
    g.cube('spine', [-4.6, 24.5, 2.3], [4.2, 8, 0.35], HUMAN, face=stitched, rot=[-8, 0, 6], pivot=[-2.5, 32.5, 2.3])
    g.cube('spine', [0.8, 23, 2.4], [3.6, 9.5, 0.35], HUMAN, face=stitched, rot=[-5, 0, -9], pivot=[2.6, 32.5, 2.4])
    g.cube('spine', [1.2, 26, -2.6], [3.0, 6.5, 0.3], SHIRT, rot=[10, 0, -6], pivot=[2.7, 32.5, -2.6])
    g.cube('spine', [-4.2, 28, -2.6], [2.0, 4.5, 0.3], HUMAN, rot=[6, 0, 10], pivot=[-3.2, 32.5, -2.6])
    for k in range(5):                                                       # loose strips
        x0 = -4 + k * 1.9
        ln = 3 + (k * 7 % 5)
        g.cube('spine', [x0, 25 - ln, 2.5], [0.5, ln, 0.25], HUMAN if k % 2 else RAW,
               rot=[-4, 0, (k - 2) * 6], pivot=[x0 + 0.25, 25, 2.5])
    def stolen_face(g, r):                                                   # the last victim's face, hanging off it
        u, v, w, h = r
        for cx in (w // 4, 3 * w // 4 - 1):
            for a in range(2):
                for b in range(2):
                    g.px(u + cx + a - 1, v + h // 3 + b, (30, 12, 12))          # empty eye holes
        for i in range(w // 4, 3 * w // 4):
            g.px(u + i, v + 2 * h // 3, (60, 20, 22))                              # slack mouth
            g.px(u + i, v + 2 * h // 3 + 1, (90, 40, 40))
        for i in range(w):
            g.px(u + i, v, (40, 26, 18))                                           # a strip of hair along the top
            g.px(u + i, v + 1, (52, 34, 24))

    g.bone('skin_face', 'spine', [0, 31, -2.6], [14, 0, 6])
    g.cube('skin_face', [-1.8, 26.2, -2.9], [3.6, 4.8, 0.3], HUMAN, face=stolen_face)
    g.cube('skin_face', [-1.4, 24.6, -2.85], [0.5, 1.6, 0.25], HUMAN)          # torn edge
    g.cube('skin_face', [0.9, 25.1, -2.85], [0.5, 1.1, 0.25], RAW)
    g.bone('neck', 'spine', [0, 33, -0.4], [18, 0, 0])
    for k in range(3):
        g.cube('neck', [-0.8, 33 + k * 1.1, -1.0], [1.6, 0.9, 1.6], BN)
    g.bone('head', 'neck', [0, 36.4, -0.6])
    for side, s in SIDES:                                                    # the two halves of the head = the jaws
        jb = 'jaw_' + side
        g.bone(jb, 'head', [0, 45.6, 0.6])                                    # hinged at the crown: the halves open at the bottom
        x0 = -2.4 if s < 0 else 0
        g.cube(jb, [x0, 36.2, -3.6], [2.4, 9.5, 4.2], SK, face=blank_face)
        g.cube(jb, [x0 + (0.35 if s < 0 else 0.05), 36.6, -3.2], [2.0, 8.6, 3.4], MOUTH, inflate=-0.05)
        for k in range(7):                                                   # teeth along the inner edge
            g.cube(jb, [-0.45 if s < 0 else 0.05, 36.9 + k * 1.2, -3.75], [0.4, 0.9, 0.5], TOOTH,
                   rot=[0, 0, -s * 20], pivot=[0, 37.3 + k * 1.2, -3.5])
        g.cube(jb, [x0 + (0.2 if s < 0 else 0), 45.4, -3.0], [2.2, 0.8, 3.2], HUMAN)  # a patch of scalp it kept
    for side, s in SIDES:
        a, f, h = 'arm_' + side, 'forearm_' + side, 'hand_' + side
        g.bone(a, 'spine', [s * 5, 32.5, 0], [6, 0, -s * 4])
        g.cube(a, [s * 5 - 0.9, 21, -0.9], [1.8, 11.5, 1.8], SK)
        g.cube(a, [s * 5 - 1.1, 20.4, -1.1], [2.2, 1.4, 2.2], BN)             # elbow
        if s < 0:
            g.cube(a, [s * 5 - 1.15, 24, -1.15], [2.3, 5, 2.3], SHIRT, rot=[0, 0, 4], pivot=[s * 5, 29, 0])   # torn sleeve
        g.bone(f, a, [s * 5, 21, 0], [-14, 0, 0])
        g.cube(f, [s * 5 - 0.7, 9, -0.7], [1.4, 12, 1.4], SK)
        g.bone(h, f, [s * 5, 9, 0])
        g.cube(h, [s * 5 - 1.0, 7.4, -1.0], [2.0, 1.8, 2.0], SK)
        for k in range(3):                                                   # three long hooked claws
            dz = -0.8 + k * 0.8
            g.line(h, (s * 5, 7.6, dz), (s * 5, 2.2, dz - 1.2), 0.35, BN)

    A = {}
    L = 4.0
    A["idle"] = {"loop": True, "animation_length": L, "bones": {
        "spine": {"rotation": wave(L, [3, 0, 0], 0, base=(10, 0, 0))},
        "head": {"rotation": snaps(L, [(0.9, 0.3, [0, 0, 34]), (2.6, 0.15, [-20, 24, 0])], dur=0.04)},
        "jaw_r": {"rotation": snaps(L, [(1.8, 0.2, [0, 0, -26])], rest=(0, 0, -11), dur=0.06)},
        "jaw_l": {"rotation": snaps(L, [(1.8, 0.2, [0, 0, 26])], rest=(0, 0, 11), dur=0.06)},
        "skin_face": {"rotation": wave(L, [6, 0, 4], 0.3)},
        "hand_r": {"rotation": wave(L, 8, 0.4)}, "hand_l": {"rotation": wave(L, 8, 2.1)}}}

    def stride(L, a, lean, jaw=0):
        return {"thigh_r": {"rotation": wave(L, a, 0, base=(-14, 0, 0))}, "thigh_l": {"rotation": wave(L, -a, 0, base=(-14, 0, 0))},
                "shin_r": {"rotation": wave(L, a * 0.6, 1.3)}, "shin_l": {"rotation": wave(L, -a * 0.6, 1.3)},
                "arm_r": {"rotation": wave(L, -a * 0.7, 0, base=(-lean * 0.5, 0, 0))},
                "arm_l": {"rotation": wave(L, a * 0.7, 0, base=(-lean * 0.5, 0, 0))},
                "spine": {"rotation": keys([(0, [lean, 0, 0]), (L, [lean, 0, 0])])},
                "neck": {"rotation": keys([(0, [-lean * 0.6, 0, 0]), (L, [-lean * 0.6, 0, 0])])},
                "jaw_r": {"rotation": keys([(0, [0, 0, -jaw - 10]), (L, [0, 0, -jaw - 10])])},
                "jaw_l": {"rotation": keys([(0, [0, 0, jaw + 10]), (L, [0, 0, jaw + 10])])},
                "skin_face": {"rotation": wave(L, [14, 0, 8], 0.8)},
                "head": {"rotation": snaps(L, [(L * 0.3, L * 0.15, [0, 0, 26])], dur=0.04)},
                "pelvis": {"position": wave(L, [0, 0.7, 0], 0, n=12)}}
    A["walk"] = {"loop": True, "animation_length": 1.3, "bones": stride(1.3, 24, 14)}
    A["run"] = {"loop": True, "animation_length": 0.6, "bones": stride(0.6, 40, 42, jaw=14)}
    A["attack"] = {"loop": False, "animation_length": 0.5, "bones": {
        "arm_r": {"rotation": ramp([(0, [0, 0, 0]), (0.1, [-150, 0, -20]), (0.25, [40, 0, 10]), (0.5, [0, 0, 0])])},
        "jaw_r": {"rotation": ramp([(0, [0, 0, 0]), (0.1, [0, 0, -38]), (0.35, [0, 0, -38]), (0.5, [0, 0, 0])])},
        "jaw_l": {"rotation": ramp([(0, [0, 0, 0]), (0.1, [0, 0, 38]), (0.35, [0, 0, 38]), (0.5, [0, 0, 0])])},
        "spine": {"rotation": ramp([(0, [0, 0, 0]), (0.15, [18, 0, 0]), (0.5, [0, 0, 0])])}}}
    # rises out of the torn skin: starts folded down, straightens up, the head splits open wide
    A["reveal"] = {"loop": False, "animation_length": 1.0, "bones": {
        "pelvis": {"position": ramp([(0, [0, -9, 0]), (0.35, [0, -2, 0]), (0.55, [0, 0.6, 0]), (1.0, [0, 0, 0])])},
        "spine": {"rotation": ramp([(0, [70, 0, 0]), (0.4, [30, 0, 8]), (0.6, [-10, 0, 0]), (1.0, [10, 0, 0])])},
        "neck": {"rotation": ramp([(0, [-40, 0, 0]), (0.5, [-40, 0, 0]), (0.55, [10, 0, 30]), (1.0, [18, 0, 0])])},
        "jaw_r": {"rotation": ramp([(0, [0, 0, 0]), (0.5, [0, 0, 0]), (0.6, [0, 0, -55]), (0.9, [0, 0, -55]), (1.0, [0, 0, 0])])},
        "jaw_l": {"rotation": ramp([(0, [0, 0, 0]), (0.5, [0, 0, 0]), (0.6, [0, 0, 55]), (0.9, [0, 0, 55]), (1.0, [0, 0, 0])])},
        "arm_r": {"rotation": ramp([(0, [-40, 0, 0]), (0.5, [-10, 0, -60]), (0.9, [-10, 0, -60]), (1.0, [0, 0, 0])])},
        "arm_l": {"rotation": ramp([(0, [-40, 0, 0]), (0.5, [-10, 0, 60]), (0.9, [-10, 0, 60]), (1.0, [0, 0, 0])])},
        "thigh_r": {"rotation": ramp([(0, [-70, 0, 0]), (0.45, [-14, 0, 0]), (1.0, [0, 0, 0])])},
        "thigh_l": {"rotation": ramp([(0, [-70, 0, 0]), (0.45, [-14, 0, 0]), (1.0, [0, 0, 0])])},
        "shin_r": {"rotation": ramp([(0, [90, 0, 0]), (0.45, [10, 0, 0]), (1.0, [0, 0, 0])])},
        "shin_l": {"rotation": ramp([(0, [90, 0, 0]), (0.45, [10, 0, 0]), (1.0, [0, 0, 0])])}}}
    for anim in A.values():                                                  # hinged at the crown: open = the lower ends apart
        for bn in ('jaw_r', 'jaw_l'):
            if bn in anim['bones']:
                for ch in anim['bones'][bn].values():
                    for k in ch:
                        ch[k][2] = -ch[k][2]
    return g.save(A)


# =================================================================================================
# LIGHTS OUT: blocks, the works sign, two items, loot, recipes, world data, lang, sounds.json
# =================================================================================================
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{RES}/assets/office_rooms'; D = f'{RES}/data/office_rooms'; O = 'office_rooms:'; M = f'{A}/models/block'
rnd = random.Random(450)
FONT = '/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf'
FACES = ('north', 'south', 'east', 'west', 'up', 'down')
YR = {"north": 0, "east": 90, "south": 180, "west": 270}


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1)


def cl(c): return tuple(max(0, min(255, int(v))) for v in c[:3]) + ((int(c[3]) if len(c) > 3 else 255),)
def nz(c, a=4): return tuple(v + rnd.randint(-a, a) for v in c[:3]) + tuple(c[3:])


def tex(name, fn, size=16, folder='block'):
    os.makedirs(f'{A}/textures/{folder}', exist_ok=True)
    im = Image.new('RGBA', (size, size)); px = im.load()
    for y in range(size):
        for x in range(size):
            px[x, y] = cl(fn(x, y))
    im.save(f'{A}/textures/{folder}/{name}.png')


def el(f, t, tx, glow=0, uv=None, **over):
    e = {"from": f, "to": t, "faces": {k: {"texture": "#" + over.get(k, tx)} for k in FACES}}
    if uv:
        e["faces"]["north"]["uv"] = uv
    if glow: e["forge_data"] = {"block_light": glow, "sky_light": glow}
    return e


def model(name, elems, texs, rt=None, parent="minecraft:block/block"):
    t = {k: (v if ':' in v else O + 'block/' + v) for k, v in texs.items()}; t['particle'] = t[next(iter(texs))]
    m = {"parent": parent, "textures": t}
    if elems is not None: m["elements"] = elems
    if rt: m["render_type"] = rt
    w(f'{M}/{name}.json', m)


def item_model(name, model_name=None):
    w(f'{A}/models/item/{name}.json', {"parent": O + "block/" + (model_name or name)})


def facing_state(name):
    w(f'{A}/blockstates/{name}.json', {"variants": {f"facing={d}": {"model": O + "block/" + name, "y": YR[d]} for d in YR}})


def lights_out_assets():
    # floodlight (lit / off) and the caged walkway light
    def flood(lit):
        def f(x, y):
            if x in (0, 15) or y in (0, 15):
                return (70, 72, 76)
            if x in (1, 14) or y in (1, 14):
                return (40, 42, 46)
            if (x - 2) % 4 == 3 or (y - 2) % 4 == 3:
                return (120, 120, 112) if lit else (60, 60, 58)
            return nz((255, 250, 226), 3) if lit else nz((92, 94, 90), 4)
        return f
    tex('lights_out_floodlight', flood(True))
    tex('lights_out_floodlight_off', flood(False))
    tex('lights_out_floodlight_side', lambda x, y: (40, 42, 46) if x in (0, 15) or y in (0, 15) else nz((86, 88, 92), 5) if (x + y) % 5 else (60, 62, 66))
    model('lights_out_floodlight', [el([0, 0, 0], [16, 16, 16], 's', glow=15, down='a', north='a', south='a', east='a', west='a')],
          {'s': 'lights_out_floodlight_side', 'a': 'lights_out_floodlight'})
    model('lights_out_floodlight_off', [el([0, 0, 0], [16, 16, 16], 's', down='a', north='a', south='a', east='a', west='a')],
          {'s': 'lights_out_floodlight_side', 'a': 'lights_out_floodlight_off'})
    w(f'{A}/blockstates/lights_out_floodlight.json', {"variants": {"lit=true": {"model": O + "block/lights_out_floodlight"},
                                                                  "lit=false": {"model": O + "block/lights_out_floodlight_off"}}})
    item_model('lights_out_floodlight')
    tex('lights_out_cage_light', lambda x, y: (52, 50, 44) if x % 5 == 0 or y % 5 == 0 else nz((255, 214, 120), 4))
    model('lights_out_cage_light', [el([0, 0, 0], [16, 16, 16], 'a', glow=12)], {'a': 'lights_out_cage_light'})
    w(f'{A}/blockstates/lights_out_cage_light.json', {"variants": {"": {"model": O + "block/lights_out_cage_light"}}})
    item_model('lights_out_cage_light')

    # the works sign: one 256 x 128 picture, cut into 4 x 2 tiles of 64 px
    S = 64
    img = Image.new('RGBA', (4 * S, 2 * S), (226, 220, 198, 255))
    d = ImageDraw.Draw(img)
    for y in range(2 * S):                                       # enamel with grime towards the bottom
        for x in range(4 * S):
            c = img.getpixel((x, y))
            k = rnd.randint(-6, 6) - (y // 16)
            img.putpixel((x, y), cl((c[0] + k, c[1] + k, c[2] + k - 2)))
    d.rectangle([0, 0, 4 * S - 1, 2 * S - 1], outline=(30, 28, 26), width=3)
    d.rectangle([3, 3, 4 * S - 4, 27], fill=(170, 26, 24))
    f_head = ImageFont.truetype(FONT, 17)
    f_body = ImageFont.truetype(FONT, 13)
    def centre(text, y, font, fill):
        wdt = d.textlength(text, font=font)
        d.text(((4 * S - wdt) / 2, y), text, font=font, fill=fill)
    centre('NOTICE TO ALL WORKERS', 5, f_head, (246, 240, 226))
    lines = ['LISTEN TO THE LOUDSPEAKERS.', 'GO  -  WAIT  -  STOP', 'STOP MEANS LIGHTS OUT.', 'WHOEVER MOVES WILL BE FOUND.',
             'HOLD NOTHING THAT SHINES.']
    for i, t in enumerate(lines):
        centre(t, 32 + i * 18, f_body, (24, 22, 20) if i != 3 else (150, 20, 18))
    for _ in range(26):                                          # rust spots and chips
        x, y = rnd.randrange(4 * S), rnd.randrange(2 * S)
        r = rnd.randint(1, 3)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(120 + rnd.randint(-20, 20), 70, 40))
    for (x, y) in ((8, 8), (4 * S - 9, 8), (8, 2 * S - 9), (4 * S - 9, 2 * S - 9)):
        d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=(90, 90, 88), outline=(40, 40, 40))
    os.makedirs(f'{A}/textures/block', exist_ok=True)
    for k in range(8):
        tile = img.crop(((k % 4) * S, (k // 4) * S, (k % 4) * S + S, (k // 4) * S + S))
        tile.save(f'{A}/textures/block/lights_out_sign_{k}.png')
    tex('lights_out_sign_back', lambda x, y: nz((70, 66, 60), 5) if 0 < x < 15 and 0 < y < 15 else (40, 38, 34))
    variants = {}
    for k in range(8):
        model(f'lights_out_sign_{k}', [el([0, 0, 14], [16, 16, 16], 'b', north='f')], {'f': f'lights_out_sign_{k}', 'b': 'lights_out_sign_back'})
        for dname, yr in YR.items():
            variants[f"facing={dname},part={k}"] = {"model": O + f"block/lights_out_sign_{k}", "y": yr}
    w(f'{A}/blockstates/lights_out_sign.json', {"variants": variants})
    w(f'{A}/models/item/lights_out_sign.json', {"parent": O + "block/lights_out_sign_0"})

    # loudspeaker horn, console with microphone, switchboard
    tex('lights_out_metal', lambda x, y: nz((104, 106, 104), 6) if (x * 3 + y) % 9 else (80, 82, 80))
    tex('lights_out_horn_mouth', lambda x, y: (20, 20, 22) if 2 < x < 13 and 2 < y < 13 else nz((120, 122, 118), 5))
    model('lights_out_horn', [el([5, 5, 10], [11, 11, 16], 'm'),                                   # driver
                              el([4, 4, 5], [12, 12, 10], 'm'),
                              el([3, 2, 0], [13, 14, 5], 'm', north='h')], {'m': 'lights_out_metal', 'h': 'lights_out_horn_mouth'})
    facing_state('lights_out_horn'); item_model('lights_out_horn')

    def console_top(x, y):
        if y < 6 and x % 3 == 1:
            return [(220, 40, 30), (240, 200, 40), (60, 200, 70), (220, 220, 220)][(x // 3) % 4]
        if 8 <= y <= 12 and 2 <= x <= 13:
            return (30, 34, 30) if (x + y) % 2 else (48, 60, 48)
        return nz((96, 98, 96), 4)
    tex('lights_out_console_top', console_top)
    model('lights_out_console', [el([0, 0, 2], [16, 12, 16], 'm', up='t'),
                                 el([7.5, 12, 10], [8.5, 15, 11], 'm'),
                                 el([7, 15, 8], [9, 16, 11], 'k')], {'m': 'lights_out_metal', 't': 'lights_out_console_top', 'k': 'minecraft:block/black_concrete'})
    facing_state('lights_out_console'); item_model('lights_out_console')

    def board(x, y):
        if y % 5 == 2 and x % 4 == 1:
            return (230, 230, 220)
        if y % 5 == 3 and x % 4 == 1:
            return (180, 30, 26) if (x + y) % 3 == 0 else (40, 160, 60)
        return nz((70, 76, 82), 4)
    tex('lights_out_switchboard', board)
    model('lights_out_switchboard', [el([0, 0, 10], [16, 16, 16], 'm', north='b')], {'m': 'lights_out_metal', 'b': 'lights_out_switchboard'})
    facing_state('lights_out_switchboard'); item_model('lights_out_switchboard')

    names = ['lights_out_floodlight', 'lights_out_cage_light', 'lights_out_sign', 'lights_out_horn', 'lights_out_console', 'lights_out_switchboard']
    for nme in names:
        w(f'{D}/loot_tables/blocks/{nme}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + nme}],
          "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

    # items: the tenth artifact and the key blank
    def handle(x, y):
        if 9 <= x <= 13 and 2 <= y <= 13 and not (x == 9 and y in (2, 13)):
            return nz((196, 34, 30), 8) if (y % 3) else (150, 22, 20)               # rubber grip
        if 4 <= x <= 8 and 6 <= y <= 9:
            return nz((150, 152, 150), 6)                                          # steel bar
        if 1 <= x <= 3 and 4 <= y <= 11:
            return nz((110, 112, 112), 6) if y not in (4, 11) else (70, 70, 70)    # contact plate
        return (0, 0, 0, 0)
    tex('main_breaker_handle', handle, folder='item')

    def blank(x, y):
        dd = (x - 4) ** 2 + (y - 4) ** 2
        if 4 <= dd <= 12:
            return nz((200, 164, 70), 8)
        if 6 <= x <= 13 and 6 <= y <= 8 and x - y >= -1 and x - y <= 7:
            return nz((186, 150, 62), 6)
        if 8 <= y <= 9 and x in (11, 13):
            return (150, 120, 50)
        return (0, 0, 0, 0)
    tex('key_blank', blank, folder='item')
    for it in ('main_breaker_handle', 'key_blank'):
        w(f'{A}/models/item/{it}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + "item/" + it}})
    w(f'{A}/models/item/skinstealer_spawn_egg.json', {"parent": "minecraft:item/template_spawn_egg"})

    # loot
    def it(name, weight, lo=1, hi=1):
        e = {"type": "minecraft:item", "name": name if ':' in name else O + name, "weight": weight}
        if hi > 1: e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
        return e
    def table(name, rolls, entries, fixed=()):
        pools = [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + f}]} for f in fixed]
        if entries:
            pools.append({"rolls": {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}, "entries": entries})
        w(f'{D}/loot_tables/chests/{name}.json', {"type": "minecraft:chest", "pools": pools})
    table('lights_out_vault', (2, 4), [it('office_coin', 4, 4, 12), it('minecraft:gold_ingot', 3, 1, 4), it('research_file', 3, 1, 2),
          it('minecraft:diamond', 1), it('portable_battery', 2)], fixed=('main_breaker_handle', 'level_3_access_card'))
    table('lights_out_supplies', (3, 6), [it('bandage', 4, 1, 3), it('almond_water', 4, 1, 2), it('portable_battery', 3), it('emergency_flare', 2, 1, 2),
          it('minecraft:cooked_beef', 3, 1, 3), it('minecraft:iron_ingot', 3, 1, 4), it('electronic_component', 2, 1, 2)])
    table('lights_out_office', (2, 5), [it('minecraft:paper', 4, 2, 6), it('research_file', 3), it('office_coin', 4, 2, 6), it('level_1_access_card', 2),
          it('level_2_access_card', 1), it('minecraft:clock', 1), it('minecraft:compass', 1), it('electronic_component', 2, 1, 2)])
    table('lights_out_crate', (2, 5), [it('minecraft:iron_ingot', 4, 1, 4), it('minecraft:copper_ingot', 4, 2, 8), it('minecraft:redstone', 3, 2, 8),
          it('electronic_component', 3, 1, 2), it('minecraft:chain', 2, 1, 4), it('minecraft:lantern', 1), it('portable_battery', 2), it('office_coin', 2, 1, 5),
          it('level_2_access_card', 1)])

    # tag of things that shine (besides any block item that emits light)
    w(f'{D}/tags/items/lights_out_light.json', {"replace": False, "values": [
        O + "glowstick", O + "emergency_flare", O + "industrial_flashlight", "minecraft:lava_bucket", "minecraft:glow_berries",
        "minecraft:glowstone_dust", "minecraft:blaze_rod", "minecraft:blaze_powder", "minecraft:fire_charge", "minecraft:flint_and_steel",
        "minecraft:spectral_arrow", "minecraft:glow_ink_sac", "minecraft:magma_cream"]})

    # recipes: ten artifacts = blank (five) + key (blank and five)
    w(f'{D}/recipes/key_blank.json', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": O + a} for a in (
        "chlorine_pearl", "faded_photograph", "thread_of_the_maze", "room_key_000", "humming_fuse")], "result": {"item": O + "key_blank"}})
    w(f'{D}/recipes/underside_key.json', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": O + a} for a in (
        "key_blank", "party_smile_badge", "ticket_stub", "you_are_here_pin", "captains_compass", "main_breaker_handle")], "result": {"item": O + "underside_key"}})

    # world data: /locate marker, milestones, content version 4
    w(f'{D}/worldgen/structure/lights_out.json', {"type": "office_rooms:megastructure", "kind": "lights_out", "biomes": "#office_rooms:has_structure/megastructure",
      "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "none"})
    w(f'{D}/worldgen/structure_set/lights_out.json', {"structures": [{"structure": "office_rooms:lights_out", "weight": 1}], "placement": {"type": "office_rooms:region_centre"}})
    for m in ('discover_lights_out', 'lights_out_survived'):
        w(f'{D}/advancements/milestones/{m}.json', {"criteria": {"done": {"trigger": "minecraft:impossible"}}})
    dim = f'{D}/dimension/office_rooms.json'; dj = json.load(open(dim))
    dj['generator']['settings']['content_version'] = 4
    w(dim, dj)

    # lang
    L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
    lang.update({
        'block.office_rooms.lights_out_floodlight': 'Yard Floodlight', 'block.office_rooms.lights_out_cage_light': 'Caged Walkway Light',
        'block.office_rooms.lights_out_sign': 'Works Notice', 'block.office_rooms.lights_out_horn': 'Loudspeaker Horn',
        'block.office_rooms.lights_out_console': 'Loudspeaker Console', 'block.office_rooms.lights_out_switchboard': 'Lighting Switchboard',
        'item.office_rooms.main_breaker_handle': 'Main Breaker Handle',
        'item.office_rooms.main_breaker_handle.desc': 'From the wages office at Lights Out. Whoever pulled it last never pushed it back up.',
        'item.office_rooms.key_blank': 'Key Blank',
        'item.office_rooms.key_blank.desc': 'Five of the ten things, melted into one. It still needs the other five.',
        'entity.office_rooms.skinstealer': 'The Skinstealer', 'item.office_rooms.skinstealer_spawn_egg': 'Skinstealer Spawn Egg',
        'subtitles.office_rooms.skinstealer.reveal': 'Skin tears open', 'subtitles.office_rooms.skinstealer.hunt_loop': 'Skinstealer hunts',
        'subtitles.office_rooms.skinstealer.ambient': 'Skinstealer clicks', 'subtitles.office_rooms.skinstealer.hurt': 'Skinstealer hurts',
        'subtitles.office_rooms.skinstealer.death': 'Skinstealer dies',
        'subtitles.office_rooms.lights_out.go': 'Loudspeaker: GO', 'subtitles.office_rooms.lights_out.wait': 'Loudspeaker: WAIT',
        'subtitles.office_rooms.lights_out.stop': 'Loudspeaker: STOP', 'subtitles.office_rooms.lights_out.switch': 'The main breaker clunks'})
    w(L, lang)

    # sounds.json (audio: tools/gen_sounds_0450.py)
    S_ = f'{A}/sounds.json'; snd = json.load(open(S_))
    def ev(key, sub, files, cat='hostile', dist=None, stream=False):
        ss = []
        for f in files:
            e = {"name": O + f}
            if dist: e["attenuation_distance"] = dist
            if stream: e["stream"] = True
            ss.append(e)
        snd[key] = {"category": cat, "subtitle": "subtitles.office_rooms." + sub, "sounds": ss}
    ev('entity.skinstealer.reveal', 'skinstealer.reveal', ['entity/skinstealer/reveal'], dist=32)
    ev('entity.skinstealer.hunt_loop', 'skinstealer.hunt_loop', ['entity/skinstealer/hunt_loop'], dist=24)
    ev('entity.skinstealer.ambient', 'skinstealer.ambient', ['entity/skinstealer/ambient1', 'entity/skinstealer/ambient2'], dist=16)
    ev('entity.skinstealer.hurt', 'skinstealer.hurt', ['entity/skinstealer/hurt1', 'entity/skinstealer/hurt2'])
    ev('entity.skinstealer.death', 'skinstealer.death', ['entity/skinstealer/death'])
    ev('ambient.lights_out.go', 'lights_out.go', ['ambient/lights_out/go'], cat='ambient')
    ev('ambient.lights_out.wait', 'lights_out.wait', ['ambient/lights_out/wait'], cat='ambient')
    ev('ambient.lights_out.stop', 'lights_out.stop', ['ambient/lights_out/stop'], cat='ambient')
    ev('ambient.lights_out.switch', 'lights_out.switch', ['ambient/lights_out/switch'], cat='blocks')
    w(S_, snd)


if __name__ == '__main__':
    g = skinstealer()
    gm = os.path.join(R, 'textures/entity/skinstealer_glowmask.png')
    if not os.path.exists(gm):                                   # the shared renderer always draws a glow layer
        Image.new('RGBA', (256, 256), (0, 0, 0, 0)).save(gm)
    print('%-16s bones %3d  cubes %3d  texture rows used %d/%d' % (g.name, len(g.bones), sum(len(b['cubes']) for b in g.bones), g.sy + g.sh, g.H))
    lights_out_assets()
    print('lights out assets written')
