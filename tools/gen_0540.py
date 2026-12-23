"""0.54.0: the grand hotel: dark wood, damask wallpaper, brass, a chandelier, furniture, boilers. Own designs throughout
(no foreign assets). Run: python3 tools/gen_0540.py (uses the helpers of gen_0520.py)"""
import os
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'gen_0520.py')).read().split('# ====')[0])
rnd = random.Random(1540)
SERIF = '/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf'
FULL = [0, 0, 16, 16]
G = 'grand_'
NAMES = {}


def cube_g(name, label, **k):
    cube(G + name, **k); NAMES[name] = label


def piece(name, label, textures, els, render=None):
    model(G + name, textures, els, render); states(G + name); item(G + name); NAMES[name] = label


def flat(name, c, v=3, a=255):
    tex(name, lambda x, y: (*[k + n(v) for k in c], a))


def grain(c, x, y, k=1.0, vertical=True):
    a, b_ = (x, y) if vertical else (y, x)
    g = math.sin(a * 1.9 + math.sin(b_ * 0.35 + a) * 1.2) * 5 * k + n(2)
    return tuple(v + g for v in c)


DARK, MID, LIGHT = (82, 48, 29), (112, 68, 40), (150, 96, 58)
# =====================================================================================================================
# walls, floors
# =====================================================================================================================
def wainscot(x, y):
    """Raised panel between stiles, a moulded rail on top and a skirting board."""
    if y < 2:
        return tuple(v + 12 for v in grain(LIGHT, x, y, 0.6, False))
    if y == 2:
        return (40, 22, 14)
    if y > 12:
        return grain(DARK, x, y, 0.6, False) if y > 13 else (38, 21, 13)
    if x in (0, 15):
        return (40, 22, 14)
    if x in (1, 14) or y in (3, 12):
        return grain(MID, x, y)
    if x == 2 or y == 4:
        return (44, 25, 15)
    if x == 13 or y == 11:
        return tuple(v + 6 for v in LIGHT)
    return grain((124, 76, 46), x, y)


PAL = {'green': ((62, 88, 60), (88, 118, 78), (146, 154, 94)), 'red': ((126, 36, 34), (156, 56, 48), (198, 140, 78)), 'ochre': ((176, 132, 62), (200, 158, 84), (230, 196, 120))}


def damask(size, cols):
    """An own ornament: a pointed leaf on a stem between two curls, mirrored, in a half drop."""
    base, tone, gold = cols
    im = Image.new('RGBA', (size, size)); px = im.load(); c = size // 2
    for y in range(size):
        for x in range(size):
            best = base
            for ox, oy in ((c, c), (0, 0), (size, 0), (0, size), (size, size)):
                dx, dy = abs(x + 0.5 - ox), y + 0.5 - oy
                k = size / 32
                leaf = dx < (4.6 * k) * max(0, 1 - abs(dy + 2 * k) / (9.5 * k)) ** 0.7
                vein = dx < 0.9 * k and -8 * k < dy < 11 * k
                curl = abs(math.hypot(dx - 6.2 * k, dy - 5 * k) - 3.2 * k) < 0.85 * k and not (dx < 6 * k and dy < 4 * k)
                dot = math.hypot(dx - 8.5 * k, dy + 6 * k) < 1.2 * k
                if vein or dot:
                    best = gold
                elif leaf or curl:
                    best = tone
            v = n(2) - (2 if x % 2 else 0)
            px[x, y] = cl((*[q + v for q in best], 255))
    return im


for i, w_ in enumerate(PAL):
    col = PAL[w_]
    tex(f'grand_wainscot_{w_}', wainscot); cube_g(f'wainscot_{w_}', f'Hotel Wainscot ({w_.title()} Wing)')
    damask(32, col).save(f'{T}/grand_wallpaper_{w_}.png'); cube_g(f'wallpaper_{w_}', f'{w_.title()} Damask Wallpaper')

    def carpet(x, y, col=col):
        a, b_ = (x + 0.5) % 16 - 8, (y + 0.5) % 16 - 8
        q = abs(a) + abs(b_)
        if 5.4 < q < 7:
            return tuple(v * 0.9 + n(4) for v in col[2])
        if q < 2.2:
            return tuple(v * 0.95 + n(4) for v in col[2])
        if q < 5.4:
            return tuple(v * 0.8 + n(4) for v in col[1])
        return tuple(v * 0.72 + n(4) for v in col[0])
    tex(f'grand_carpet_{w_}', carpet)

tex('grand_ceiling', lambda x, y: (128, 116, 92) if x in (0, 15) or y in (0, 15) else ((178, 166, 138) if x in (1, 14) or y in (1, 14) else (164 + n(3), 152 + n(3), 124 + n(3)))); cube_g('ceiling', 'Coffered Hotel Ceiling')
tex('grand_plaster', lambda x, y: (150 + n(5), 138 + n(5), 114 + n(5))); cube_g('plaster', 'Old Plaster')
tex('grand_panel', lambda x, y: (40, 23, 14) if x % 8 == 0 else (tuple(v + 8 for v in grain(MID, x, y)) if x % 8 == 1 else grain((104, 63, 38), x, y))); cube_g('panel', 'Dark Wood Panelling')
tex('grand_beam', lambda x, y: (38, 21, 13) if y in (0, 15) else (tuple(v + 10 for v in grain(LIGHT, x, y, .7, False)) if y in (1, 14) else ((52, 30, 18) if (x % 8 in (3, 4) and 5 <= y <= 10 and (x + y) % 2) else grain(MID, x, y, .8, False)))); cube_g('beam', 'Carved Beam')


def floor(name, label, top, side='grand_beam'):
    """What lies on a floor is the ceiling of the storey below."""
    w(f'{M}/{G}{name}.json', {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": b(top), "bottom": b('grand_ceiling'), "side": b(side)}})
    w(f'{A}/blockstates/{G}{name}.json', {"variants": {"": {"model": b(G + name)}}}); item(G + name); NAMES[name] = label


for w_ in PAL:
    floor(f'carpet_{w_}', f'Hotel Carpet ({w_.title()} Wing)', f'grand_carpet_{w_}')
tex('grand_runner', lambda x, y: (134 + n(5), 24 + n(4), 26 + n(4)) if (x + y) % 5 else (120 + n(4), 20 + n(3), 22 + n(3))); floor('runner', 'Red Carpet', 'grand_runner')


def parquet(x, y):
    q = (x // 8 + y // 8) % 2
    a, b_ = (x % 8, y) if q else (y % 8, x)
    if a % 4 == 3 or (b_ % 8) == 7:
        return (74, 44, 26)
    return grain((126, 80, 48), a + (x // 8) * 3 + (y // 8) * 5, b_)
tex('grand_parquet', parquet); floor('parquet', 'Hotel Parquet', 'grand_parquet')
tex('grand_tile_black', lambda x, y: (26 + n(2) + (10 if (x * 2 + y + int(3 * math.sin(y))) % 29 == 0 else 0), 26 + n(2), 28 + n(2))); floor('tile_black', 'Black Lobby Tile', 'grand_tile_black')
tex('grand_tile_white', lambda x, y: (212 + n(3) - (18 if (x + 2 * y + int(3 * math.sin(x))) % 31 == 0 else 0), 206 + n(3), 190 + n(3))); floor('tile_white', 'White Lobby Tile', 'grand_tile_white')
floor('gallery_edge', 'Gallery Edge', 'grand_parquet')
for nm, c in (('ceiling_lamp', (255, 224, 158)), ('ceiling_lamp_off', (142, 130, 108))):
    def lamp(x, y, c=c):
        d = math.hypot(x - 7.5, y - 7.5)
        if d < 4.6:
            return tuple(v - d * 3 for v in c)
        if d < 5.8:
            return (150 + n(5), 112 + n(5), 52 + n(4))
        return (128, 116, 92) if x in (0, 15) or y in (0, 15) else (164 + n(3), 152 + n(3), 124 + n(3))
    tex(G + nm, lamp)
    w(f'{M}/{G}{nm}.json', {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": b('grand_plaster'), "bottom": b(G + nm), "side": b('grand_plaster')}})
    w(f'{A}/blockstates/{G}{nm}.json', {"variants": {"": {"model": b(G + nm)}}}); item(G + nm); NAMES[nm] = 'Hotel Ceiling Lamp' + (' (Off)' if 'off' in nm else '')

# =====================================================================================================================
# materials
# =====================================================================================================================
tex('grand_m_wood', lambda x, y: grain(MID, x, y)); tex('grand_m_dark', lambda x, y: grain(DARK, x, y)); tex('grand_m_light', lambda x, y: grain((128, 82, 50), x, y, 1, False))
tex('grand_m_brass', lambda x, y: (178 + n(6) + (22 if (x + y) % 7 == 0 else 0), 136 + n(6), 62 + n(5))); flat('grand_m_red', (124, 26, 28), 5); flat('grand_m_green', (40, 74, 50), 5)
flat('grand_m_cloth', (228, 222, 206), 3); flat('grand_m_sheet', (222, 214, 194), 3); flat('grand_m_marble', (206, 198, 180), 5)
tex('grand_m_flame', lambda x, y: (255, 226, 150)); tex('grand_m_shade', lambda x, y: (236 - y * 2, 196 - y * 2, 128 - y)); tex('grand_m_shade_off', lambda x, y: (154 + n(3), 134 + n(3), 100 + n(3)))
tex('grand_m_crystal', lambda x, y: (240, 244, 250, 190) if (x + y) % 3 else (255, 236, 196, 235)); flat('grand_m_candle', (236, 226, 200), 3); flat('grand_m_porcelain', (76, 96, 128), 5)
tex('grand_m_rose', lambda x, y: (0, 0, 0, 0) if rnd.random() < .4 else ((150, 40, 44) if rnd.random() < .3 else (62 + n(8), 82 + n(8), 50 + n(6)))); flat('grand_m_leather', (108, 66, 36), 5); flat('grand_m_leather2', (62, 58, 48), 4)
flat('grand_m_iron', (44, 44, 46), 4); tex('grand_m_glass', lambda x, y: (150 + (x + y) * 2, 160 + (x + y) * 2, 158 + (x + y) * 2) if (x - y) % 11 else (226, 232, 228))
WD = {"w": 'grand_m_wood', "d": 'grand_m_dark', "l": 'grand_m_light', "b": 'grand_m_brass'}

# =====================================================================================================================
# building parts
# =====================================================================================================================
for nm, t, sh in (('sconce', 'grand_m_shade', False), ('sconce_off', 'grand_m_shade_off', True)):
    piece(nm, 'Brass Wall Lamp' + ('' if sh is False else ' (Off)'), {"b": 'grand_m_brass', "s": t}, [
        el([6, 3, 15], [10, 11, 16], "#b"), el([7.3, 4.5, 11.5], [8.7, 5.5, 15], "#b"), el([7.3, 5.5, 11.5], [8.7, 8, 12.9], "#b"), el([4.8, 8, 9.2], [11.2, 13.5, 15], "#s", shade=sh)])
piece('column', 'Wooden Column', WD, [el([3, 0, 3], [13, 16, 13], "#w"), *[el([x, 0, 2.4], [x + 1.4, 16, 13.6], "#d", faces=('north', 'south')) for x in (4, 7.3, 10.6)], *[el([2.4, 0, z], [13.6, 16, z + 1.4], "#d", faces=('east', 'west')) for z in (4, 7.3, 10.6)]])
piece('column_base', 'Column Base', WD, [el([0, 0, 0], [16, 5, 16], "#d"), el([1, 5, 1], [15, 8, 15], "#l"), el([2, 8, 2], [14, 10, 14], "#d"), el([3, 10, 3], [13, 16, 13], "#w")])
piece('column_cap', 'Column Capital', WD, [el([3, 0, 3], [13, 6, 13], "#w"), el([2, 6, 2], [14, 8, 14], "#b"), el([1, 8, 1], [15, 12, 15], "#l"), el([0, 12, 0], [16, 16, 16], "#d")])
piece('railing', 'Gallery Balustrade', WD, [el([0, 14, 0], [16, 16, 3], "#l"), el([0, 0, .3], [16, 2, 2.7], "#d"), *[e for x in (1, 5, 9, 13) for e in (el([x, 2, .8], [x + 2, 14, 2.2], "#w"), el([x - .4, 6, .5], [x + 2.4, 9, 2.5], "#w"))]])
tex('grand_stair_top', lambda x, y: (150, 104, 48) if x in (3, 12) else ((118 + n(5), 26 + n(4), 28 + n(4)) if 3 < x < 12 else grain(MID, x, y)))
jar = zipfile.ZipFile('/root/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')
BS = jar.read('assets/minecraft/blockstates/stone_brick_stairs.json').decode()
for suf, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
    w(f'{M}/grand_stairs{suf}.json', {"parent": f"minecraft:block/{parent}", "textures": {"bottom": b('grand_panel'), "top": b('grand_parquet'), "side": b('grand_m_wood')}})
w(f'{A}/blockstates/grand_stairs.json', json.loads(BS.replace('minecraft:block/stone_brick_stairs', b('grand_stairs')))); item('grand_stairs'); NAMES['stairs'] = 'Hotel Stairs'

CR = {"b": 'grand_m_brass', "c": 'grand_m_crystal', "f": 'grand_m_flame', "k": 'grand_m_candle'}
piece('chandelier_rod', 'Chandelier Chain', CR, [el([7, y, 6.2], [9, y + 3, 9.8], "#b") for y in (0, 8)] + [el([6.2, y, 7], [9.8, y + 3, 9], "#b") for y in (4, 12)], 'translucent')
piece('chandelier_hub', 'Chandelier Hub', CR, [el([5, 2, 5], [11, 13, 11], "#b"), el([3, 5, 3], [13, 8, 13], "#b"), el([6, -4, 6], [10, 2, 10], "#c", shade=False), el([7, 13, 7], [9, 16, 9], "#b"), el([4, -1, 7.5], [12, 5, 8.5], "#c", shade=False), el([7.5, -1, 4], [8.5, 5, 12], "#c", shade=False)], 'translucent')
piece('chandelier_arm', 'Chandelier Arm', CR, [el([7, 6, 0], [9, 8, 16], "#b"), el([7.5, 2, 6], [8.5, 6, 10], "#c", shade=False)], 'translucent')
piece('chandelier_candles', 'Chandelier Candles', CR, [el([1, 5, 7], [15, 7, 9], "#b"), el([7, 5, 1], [9, 7, 15], "#b"), el([5.5, 7, 5.5], [10.5, 8, 10.5], "#b"), el([7, 8, 7], [9, 12, 9], "#k"), el([7.4, 12, 7.4], [8.6, 14.2, 8.6], "#f", shade=False),
      *[el([x, 0, z], [x + 1, 5, z + 1], "#c", shade=False) for x, z in ((2, 7.5), (13, 7.5), (7.5, 2), (7.5, 13))], el([7, -3, 7], [9, 5, 9], "#c", shade=False)], 'translucent')

# =====================================================================================================================
# doors, numbers, signs
# =====================================================================================================================
def door_tex(up, locked):
    def f(x, y):
        if x in (0, 15) or (up and y == 0) or (not up and y == 15):
            return (38, 21, 13)
        if locked and up and 9 <= y <= 14 and 5 <= x <= 10:
            return (236, 226, 200) if not (y in (11, 13) and 6 <= x <= 9) else (150, 40, 36)
        k = [(2, 6), (9, 13)]
        for a, c in k:
            for t, u in ((2, 7), (9, 14)):
                if a <= x <= c and t <= y <= u:
                    if x == a or y == t:
                        return (42, 24, 15)
                    if x == c or y == u:
                        return (122, 76, 46)
                    return grain((88, 52, 31), x, y)
        if not up and 1 <= y <= 3 and x in (13, 14):
            return (196, 152, 74)
        return grain(MID, x, y)
    return f
DV = json.loads(jar.read('assets/minecraft/blockstates/dark_oak_door.json').decode())
for nm, lk in (('door', False), ('door_locked', True)):
    tex(f'grand_{nm}_top', door_tex(True, lk)); tex(f'grand_{nm}_bottom', door_tex(False, lk))
    for half in ('bottom', 'top'):
        for h_ in ('left', 'left_open', 'right', 'right_open'):
            w(f'{M}/grand_{nm}_{half}_{h_}.json', {"parent": f"minecraft:block/door_{half}_{h_}", "textures": {"bottom": b(f'grand_{nm}_bottom'), "top": b(f'grand_{nm}_top')}})
    w(f'{A}/blockstates/grand_{nm}.json', json.loads(json.dumps(DV).replace('minecraft:block/dark_oak_door', b('grand_' + nm))))
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); im.paste(Image.open(f'{T}/grand_{nm}_top.png'), (8, 0)); im.paste(Image.open(f'{T}/grand_{nm}_bottom.png'), (8, 16)); im.save(f'{IT}/grand_{nm}.png')
    w(f'{A}/models/item/grand_{nm}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + f"item/grand_{nm}"}}); NAMES[nm] = 'Hotel Door' if not lk else 'Locked Hotel Door'
model('grand_number_plate', {"b": 'grand_m_brass', "d": 'grand_m_dark'}, [el([2, 4, 15.3], [14, 11, 16], "#d"), el([2.5, 4.5, 15.1], [13.5, 10.5, 15.4], "#b")])
for k in range(10):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im); d.fontmode = '1'
    d.text((8, 8), str(k), font=ImageFont.truetype(SERIF, 15), fill=(44, 26, 14, 255), anchor='mm'); im.save(f'{T}/grand_digit_{k}.png')
    for p_ in range(3):                                # position 0 = hundreds = reader's left = larger x
        x1 = 13 - p_ * 3.4
        model(f'grand_digit_{k}_{p_}', {"n": f'grand_digit_{k}'}, [el([x1 - 3.2, 5, 15.05], [x1, 10, 15.1], "#n", faces=('north',), uv={"north": [2, 1, 14, 15]})], 'cutout')
mp = []
for d_, r_ in YR.items():
    y_ = {"y": r_} if r_ else {}
    mp.append({"when": {"facing": d_}, "apply": {"model": b('grand_number_plate'), **y_}})
    for p_, (prop, cnt) in enumerate((("hundreds", 9), ("tens", 10), ("ones", 10))):
        for k in range(cnt):
            mp.append({"when": {"facing": d_, prop: str(k)}, "apply": {"model": b(f'grand_digit_{k}_{p_}'), **y_}})
w(f'{A}/blockstates/grand_number.json', {"multipart": mp}); item('grand_number', 'grand_number_plate'); NAMES['number'] = 'Brass Room Number'
TEXTS = ["LOBBY", "DINING ROOM", "STAIRS"] + [f"ROOMS {l}{a}-{l}{e}" for l in range(1, 9) for a, e in (('01', '49'), ('50', '99'))]
sv = []
for t, s_ in enumerate(TEXTS):
    for right in (False, True):
        im = Image.new('RGBA', (64, 32), (176, 134, 62, 255)); d = ImageDraw.Draw(im)
        for yy in range(32):
            d.line([0, yy, 63, yy], fill=(176 + (yy % 3) * 4, 134 + (yy % 3) * 3, 62, 255))
        d.rectangle([1, 1, 62, 30], outline=(96, 62, 26, 255)); d.fontmode = '1'; ink = (46, 28, 14, 255)
        parts = s_.split(' ') if len(s_) > 7 else [s_]
        for i, q in enumerate(parts):
            size = 13
            while ImageFont.truetype(SERIF, size).getlength(q) > 42:
                size -= 1
            d.text(((25 if right else 39), 16 + (i - (len(parts) - 1) / 2) * 13), q, font=ImageFont.truetype(SERIF, size), fill=ink, anchor='mm')
        tip, k_ = (59, -1) if right else (4, 1)
        [d.line([tip + k_ * k, 16 - k, tip + k_ * k, 16 + k], fill=ink) for k in range(6)]; d.rectangle([tip + k_ * 6 - 2, 15, tip + k_ * 6 + 3, 17], fill=ink)
        nm = f'grand_sign_{t}_{"r" if right else "l"}'; im.save(f'{T}/{nm}.png')
        model(nm, {"f": nm, "d": 'grand_m_dark'}, [el([0, 4, 15.2], [16, 12, 16], "#d", per={"north": "#f"}, uv={"north": FULL})])
        sv.append((f"right={'true' if right else 'false'},text={t}", nm))
states('grand_sign', sv); item('grand_sign', 'grand_sign_0_l'); NAMES['sign'] = 'Brass Signpost'

# =====================================================================================================================
# furniture (front = north)
# =====================================================================================================================
tex('grand_counter_front', lambda x, y: (40, 23, 14) if x in (0, 15) or y in (3, 14) else (tuple(v + 8 for v in LIGHT) if x in (1, 14) or y in (4, 13) else (grain((92, 55, 33), x, y) if 3 <= x <= 12 and 6 <= y <= 11 else grain(MID, x, y))))
piece('counter', 'Reception Counter', {**WD, "f": 'grand_counter_front', "m": 'grand_m_marble'}, [el([0, 0, 2], [16, 14, 15], "#w", per={"north": "#f"}), el([0, 14, 0], [16, 16, 16], "#m")])
for gap in (0, 1):
    im = Image.new('RGBA', (32, 32), (*DARK, 255)); d = ImageDraw.Draw(im)
    for r_ in range(4):
        for c_ in range(4):
            x, y = c_ * 8, r_ * 8
            d.rectangle([x, y, x + 7, y + 7], fill=(92, 56, 34, 255)); d.rectangle([x + 1, y + 1, x + 6, y + 6], fill=(24, 14, 9, 255))
            if not (gap and r_ == 1 and c_ == 2) and rnd.random() < 0.86:
                d.line([x + 3, y + 1, x + 3, y + 4], fill=(206, 162, 78, 255)); d.rectangle([x + 2, y + 4, x + 4, y + 6], fill=(150, 40, 36, 255) if rnd.random() < .5 else (196, 152, 74, 255))
            elif rnd.random() < .5:
                d.line([x + 2, y + 6, x + 5, y + 4], fill=(226, 216, 190, 255))
    im.save(f'{T}/grand_key_rack_{gap}.png')
    w(f'{M}/grand_key_rack_{gap}.json', {"parent": "minecraft:block/orientable", "textures": {"front": b(f'grand_key_rack_{gap}'), "side": b('grand_panel'), "top": b('grand_panel')}})
states('grand_key_rack', [(f"gap={'true' if g_ else 'false'}", f'grand_key_rack_{g_}') for g_ in (0, 1)]); item('grand_key_rack', 'grand_key_rack_0'); NAMES['key_rack'] = 'Key Pigeonholes'
im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(im); d.rectangle([0, 0, 31, 31], fill=(*MID, 255)); d.ellipse([4, 4, 27, 27], fill=(232, 222, 196, 255), outline=(178, 136, 62, 255), width=2)
for k in range(12):
    a = math.radians(k * 30); d.point([15.5 + 9 * math.sin(a), 15.5 - 9 * math.cos(a)], fill=(40, 26, 16, 255))
d.line([15, 16, 15, 8], fill=(24, 16, 12, 255), width=2); d.line([15, 16, 21, 19], fill=(24, 16, 12, 255)); im.save(f'{T}/grand_clock_face.png')
CK = {**WD, "f": 'grand_clock_face', "g": 'grand_m_glass'}
model('grand_clock', CK, [el([3, 0, 5], [13, 4, 16], "#d"), el([4, 4, 6], [12, 16, 16], "#w"), el([5.5, 5, 5.7], [10.5, 16, 6], "#d"), el([7.6, 6, 5.5], [8.4, 16, 5.7], "#b"), el([6.4, 6, 5.4], [9.6, 9, 5.7], "#b")])
model('grand_clock_top', CK, [el([4, 0, 6], [12, 3, 16], "#w"), el([7.6, 0, 5.5], [8.4, 3, 5.7], "#b"), el([3, 3, 5], [13, 13, 16], "#w", per={"north": "#f"}, uv={"north": FULL}), el([2.5, 13, 4.5], [13.5, 14.5, 16], "#d"), el([6, 14.5, 6], [10, 16, 15], "#l")])
states('grand_clock', [("upper=false", 'grand_clock'), ("upper=true", 'grand_clock_top')]); item('grand_clock', 'grand_clock_top'); NAMES['clock'] = 'Grandfather Clock'
for c_ in ('red', 'green'):
    piece('armchair_' + c_, c_.title() + ' Wing Chair', {**WD, "c": 'grand_m_' + c_}, [
        *[el([x, 0, z], [x + 1.6, 3, z + 1.6], "#d") for x in (1.6, 12.8) for z in (2, 12.6)], el([1.5, 3, 2], [14.5, 6, 14.5], "#c"), el([3.4, 6, 2.2], [12.6, 8, 12], "#c"),
        el([1.2, 6, 2.5], [3.6, 11, 14], "#c"), el([12.4, 6, 2.5], [14.8, 11, 14], "#c"), el([2, 6, 11.6], [14, 16, 14.8], "#c"), el([1.2, 11, 9.5], [3.4, 15.4, 14.4], "#c"), el([12.6, 11, 9.5], [14.8, 15.4, 14.4], "#c"), el([1, 10.6, 2.2], [3.8, 11.3, 3], "#d"), el([12.2, 10.6, 2.2], [15, 11.3, 3], "#d")])
piece('side_table', 'Side Table with a Vase', {**WD, "p": 'grand_m_porcelain', "r": 'grand_m_rose'}, [
    el([7, 0, 7], [9, 8, 9], "#w"), el([4.5, 0, 7.3], [11.5, 1, 8.7], "#d"), el([7.3, 0, 4.5], [8.7, 1, 11.5], "#d"), el([2.5, 8, 2.5], [13.5, 9, 13.5], "#l"), el([6.3, 9, 6.3], [9.7, 12.5, 9.7], "#p"), el([6.9, 12.5, 6.9], [9.1, 13.5, 9.1], "#p"),
    el([3.5, 12, 8], [12.5, 21, 8], "#r", faces=('north', 'south'), rot={"origin": [8, 8, 8], "axis": "y", "angle": 45}, uv={"north": FULL, "south": FULL}), el([3.5, 12, 8], [12.5, 21, 8], "#r", faces=('north', 'south'), rot={"origin": [8, 8, 8], "axis": "y", "angle": -45}, uv={"north": FULL, "south": FULL})], 'cutout')
# eight gloomy paintings, own motifs
def paint(k):
    im = Image.new('RGB', (48, 48)); px = im.load(); q = random.Random(900 + k)
    sky = [((30, 34, 40), (92, 84, 66)), ((26, 22, 20), (56, 42, 32)), ((20, 26, 30), (70, 80, 78)), ((40, 26, 22), (104, 60, 40)), ((22, 24, 24), (48, 50, 44)), ((30, 28, 34), (84, 76, 86)), ((18, 20, 18), (54, 58, 40)), ((34, 30, 26), (90, 74, 50))][k]
    for y in range(48):
        for x in range(48):
            t = y / 47; px[x, y] = cl([a + (c - a) * t + q.randint(-3, 3) for a, c in zip(*sky)])
    d = ImageDraw.Draw(im)
    if k == 0:                                          # a house on a hill, one window lit
        d.polygon([(0, 48), (0, 38), (20, 28), (48, 40), (48, 48)], fill=(24, 26, 20)); d.rectangle([17, 17, 29, 29], fill=(16, 15, 15)); d.polygon([(15, 18), (23, 9), (31, 18)], fill=(12, 11, 11)); d.rectangle([24, 21, 26, 24], fill=(226, 176, 80))
    elif k == 1:                                        # a gentleman without a face
        d.ellipse([16, 8, 32, 28], fill=(176, 146, 116)); d.pieslice([15, 5, 33, 26], 180, 360, fill=(34, 24, 18)); d.polygon([(6, 48), (12, 32), (24, 27), (36, 32), (42, 48)], fill=(20, 18, 18)); d.polygon([(20, 29), (24, 42), (28, 29)], fill=(200, 190, 170))
    elif k == 2:                                        # the sea at night with a small boat
        [d.line([0, y, 47, y + q.randint(-1, 1)], fill=(28 + (y % 4) * 6, 40 + (y % 4) * 5, 44)) for y in range(26, 48)]; d.ellipse([33, 6, 40, 13], fill=(196, 190, 160)); d.polygon([(14, 30), (26, 30), (23, 34), (17, 34)], fill=(10, 9, 9)); d.polygon([(20, 29), (20, 16), (27, 28)], fill=(120, 110, 90))
    elif k == 3:                                        # dead stag
        d.ellipse([12, 26, 38, 40], fill=(66, 42, 28)); d.ellipse([6, 24, 16, 33], fill=(74, 48, 32)); [d.line([8, 25, 4 + j * 3, 10 + (j % 2) * 4], fill=(172, 150, 116)) for j in range(4)]; d.line([34, 38, 44, 45], fill=(56, 36, 24), width=2)
    elif k == 4:                                        # a long corridor
        for j in range(6):
            m = j * 4; d.rectangle([m, m, 47 - m, 47 - m], outline=(70 - j * 8, 56 - j * 7, 40 - j * 5))
        d.line([0, 47, 20, 27], fill=(60, 48, 34)); d.line([47, 47, 27, 27], fill=(60, 48, 34)); d.rectangle([22, 21, 25, 27], fill=(8, 7, 7))
    elif k == 5:                                        # a lady in white, turned away
        d.polygon([(14, 48), (20, 24), (28, 24), (36, 48)], fill=(186, 178, 166)); d.ellipse([18, 9, 30, 26], fill=(40, 28, 22)); d.line([24, 12, 24, 30], fill=(56, 40, 30), width=5)
    elif k == 6:                                        # a forest
        [d.rectangle([x, 0, x + q.randint(1, 3), 48], fill=(q.randint(8, 22),) * 3) for x in range(2, 48, 5)]; d.rectangle([0, 40, 48, 48], fill=(16, 18, 12)); d.ellipse([22, 28, 23, 29], fill=(210, 200, 120)); d.ellipse([26, 28, 27, 29], fill=(210, 200, 120))
    else:                                               # still life: skull-less, a candle, an empty chair
        d.rectangle([0, 34, 48, 48], fill=(46, 30, 20)); d.rectangle([10, 20, 13, 34], fill=(214, 204, 176)); d.ellipse([9, 13, 14, 20], fill=(240, 190, 90)); d.rectangle([28, 16, 30, 40], fill=(26, 17, 12)); d.rectangle([28, 28, 40, 30], fill=(26, 17, 12)); d.rectangle([38, 30, 40, 42], fill=(26, 17, 12))
    out = Image.new('RGBA', (64, 64), (0, 0, 0, 255)); od = ImageDraw.Draw(out)
    for m, c in enumerate(((96, 66, 26), (190, 146, 66), (214, 172, 90), (160, 118, 50), (120, 84, 34), (70, 46, 20), (36, 24, 12), (24, 16, 8))):
        od.rectangle([m, m, 63 - m, 63 - m], outline=(*c, 255))
    out.paste(im, (8, 8)); return out
for k in range(8):
    paint(k).save(f'{T}/grand_painting_{k}.png')
    model(f'grand_painting_{k}', {"f": f'grand_painting_{k}', "b": 'grand_m_brass'}, [el([1, 0.5, 14.8], [15, 15.5, 16], "#b", per={"north": "#f"}, uv={"north": FULL})])
states('grand_painting', [(f"motif={k}", f'grand_painting_{k}') for k in range(8)]); item('grand_painting', 'grand_painting_0'); NAMES['painting'] = 'Gloomy Painting'
oct_ = lambda y0, y1, r_, t: [el([8 - r_, y0, 8 - r_ * .41], [8 + r_, y1, 8 + r_ * .41], t), el([8 - r_ * .41, y0, 8 - r_], [8 + r_ * .41, y1, 8 + r_], t), el([8 - r_ * .74, y0, 8 - r_ * .74], [8 + r_ * .74, y1, 8 + r_ * .74], t)]
piece('round_table', 'Round Table with a White Cloth', {"c": 'grand_m_cloth', "d": 'grand_m_dark', "p": 'grand_m_marble', "b": 'grand_m_brass'}, oct_(13.6, 14.4, 11, "#c") + oct_(5, 13.6, 10.7, "#c") + [el([6.5, 0, 6.5], [9.5, 5, 9.5], "#d"), el([3, 0, 7], [13, 1, 9], "#d"), el([7, 0, 3], [9, 1, 13], "#d"),
      *[el([x, 14.4, z], [x + 4, 14.8, z + 4], "#p") for x, z in ((6, -1.5), (6, 13.5), (-1.5, 6), (13.5, 6))]])
piece('dining_chair', 'Red Dining Chair', {**WD, "c": 'grand_m_red'}, [*[el([x, 0, z], [x + 1.4, 7, z + 1.4], "#d") for x in (3, 11.6) for z in (3, 11.6)], el([2.6, 7, 2.6], [13.4, 9, 13.4], "#c"), el([3, 9, 11.8], [4.4, 18, 13], "#d"), el([11.6, 9, 11.8], [13, 18, 13], "#d"), el([4.4, 10, 12], [11.6, 17, 12.8], "#c"), el([3, 17, 11.8], [13, 18.4, 13], "#d")])
drawer = lambda x, y: (40, 23, 14) if x in (0, 15) or y % 5 == 0 else ((200, 156, 76) if y % 5 in (2, 3) and x in (4, 11) else grain((92, 55, 33), x, y, 1, False))
tex('grand_drawers', drawer)
piece('sideboard', 'Sideboard', {**WD, "f": 'grand_drawers', "m": 'grand_m_marble'}, [el([0.5, 2, 4], [15.5, 14, 16], "#w", per={"north": "#f"}), el([0, 14, 3.5], [16, 15, 16], "#m"), *[el([x, 0, z], [x + 1.5, 2, z + 1.5], "#d") for x in (1, 13.5) for z in (4.5, 14)]])
piece('candelabra', 'Candelabra', CR, [el([6, 0, 6], [10, 1, 10], "#b"), el([7.5, 1, 7.5], [8.5, 8, 8.5], "#b"), el([4, 6, 7.5], [12, 7, 8.5], "#b"), *[e for x, y in ((4, 7), (7.4, 8), (10.8, 7)) for e in (el([x, y, 7.4], [x + 1.2, y + 3.5, 8.6], "#k"), el([x + .3, y + 3.5, 7.7], [x + .9, y + 5, 8.3], "#f", shade=False))]], 'translucent')
BD = {**WD, "s": 'grand_m_sheet', "c": 'grand_m_red', "p": 'grand_m_cloth'}
for k in range(4):                                     # the bed's front (north in the model) is its foot end; 0/2 = smaller local u
    left = k in (0, 2)                                 # local u grows along "side"
    edge = [13.6, 16] if not left else [0, 2.4]
    lo, hi = (2, 16) if left else (0, 14)
    if k < 2:
        e = [el([0, 0, 14], [16, 18, 16], "#d"), el([1.5 if left else 0, 6, 13.4], [16 if left else 14.5, 16, 14], "#w"), el([lo - (1 if left else 0), 3, 0], [hi + (0 if left else 1), 6, 14], "#w"), el([lo, 6, 0], [hi, 9.5, 14], "#s"), el([lo + 1.5, 9.5, 7.5], [hi - 1.5, 11.8, 13.4], "#p"), el([lo - .4 if left else lo, 9.5, 0], [hi if left else hi + .4, 10.2, 6], "#c")]
        e.append(el([0, 18, 13.8] if left else [13, 18, 13.8], [3, 20, 16] if left else [16, 20, 16], "#l"))
    else:
        e = [el([lo - (1 if left else 0), 3, 1.5], [hi + (0 if left else 1), 6, 16], "#w"), el([lo, 6, 1.5], [hi, 9.5, 16], "#s"), el([lo - .4 if left else lo, 5, 1.2], [hi if left else hi + .4, 10.2, 16], "#c"), el([0, 0, 0], [16, 11, 1.5], "#d"), el([0 if left else 13, 11, 0], [3 if left else 16, 13, 1.6], "#l")]
    model(f'grand_bed_{k}', BD, e)
states('grand_bed', [(f"part={k}", f'grand_bed_{k}') for k in range(4)]); item('grand_bed', 'grand_bed_0'); NAMES['bed'] = 'Hotel Double Bed'
for lit in (0, 1):
    model(f'grand_nightstand_{lit}', {**WD, "f": 'grand_drawers', "s": 'grand_m_shade' if lit else 'grand_m_shade_off'}, [
        el([2, 1, 5], [14, 8, 16], "#w", per={"north": "#f"}), el([1.5, 8, 4.5], [14.5, 9, 16], "#l"), *[el([x, 0, z], [x + 1.4, 1, z + 1.4], "#d") for x in (2.2, 12.4) for z in (5.2, 14.4)], el([6.5, 9, 9], [9.5, 9.8, 12], "#b"), el([7.4, 9.8, 9.9], [8.6, 12, 11.1], "#b"), el([5, 11.6, 7.5], [11, 16.5, 13.5], "#s", shade=not lit)])
states('grand_nightstand', [("lit=false", 'grand_nightstand_0'), ("lit=true", 'grand_nightstand_1')]); item('grand_nightstand', 'grand_nightstand_1'); NAMES['nightstand'] = 'Nightstand with a Lamp'
def ward(up):
    return lambda x, y: (38, 21, 13) if x in (0, 7, 8, 15) or (up and y == 0) or (not up and y == 15) else ((200, 156, 76) if x in (6, 9) and ((up and y > 13) or (not up and y < 2)) else ((44, 25, 15) if x in (2, 10) or y == (3 if up else 12) else grain((90, 54, 32), x, y)))
for s_, u in (('', False), ('_top', True)):
    tex('grand_wardrobe' + s_, ward(u)); model('grand_wardrobe' + s_, {**WD, "f": 'grand_wardrobe' + s_}, [el([0, 0, 4], [16, 16 if not u else 15, 16], "#w", per={"north": "#f"}, uv={"north": FULL})] + ([el([-.5, 15, 3.4], [16.5, 16.6, 16], "#l")] if u else []))
states('grand_wardrobe', [("upper=false", 'grand_wardrobe'), ("upper=true", 'grand_wardrobe_top')]); item('grand_wardrobe'); NAMES['wardrobe'] = 'Hotel Wardrobe'
piece('dresser', 'Hotel Dresser', {**WD, "f": 'grand_drawers'}, [el([.5, 1, 5], [15.5, 14.5, 16], "#w", per={"north": "#f"}), el([0, 14.5, 4.4], [16, 16, 16], "#l"), *[el([x, 0, z], [x + 1.6, 1, z + 1.6], "#d") for x in (.8, 13.6) for z in (5.4, 14.2)]])
piece('desk', 'Writing Desk', {**WD, "f": 'grand_drawers', "g": 'grand_m_green'}, [*[el([x, 0, z], [x + 1.6, 11, z + 1.6], "#d") for x in (.6, 13.8) for z in (3, 14)], el([.4, 11, 2.8], [15.6, 13.6, 15.8], "#w"), el([0, 13.6, 2.2], [16, 15, 16], "#l"), el([3, 15, 4], [13, 15.1, 11], "#g")])
piece('stool', 'Red Stool', {**WD, "c": 'grand_m_red'}, [*[el([x, 0, z], [x + 1.4, 6, z + 1.4], "#d") for x in (3.6, 11) for z in (3.6, 11)], el([3, 6, 3], [13, 9, 13], "#c")])
piece('mirror', 'Gilded Mirror', {"b": 'grand_m_brass', "g": 'grand_m_glass'}, [el([2, 0, 15], [14, 16, 16], "#b"), el([3.3, 1.3, 14.8], [12.7, 14.7, 15], "#g"), el([5, 16, 15], [11, 17.6, 16], "#b")])
piece('linen_stack', 'Stack of Linen', {"s": 'grand_m_sheet', "c": 'grand_m_cloth', "r": 'grand_m_red'}, [el([1.5, y, 2 + (y % 3) * .4], [14.5, y + 2.6, 14 - (y % 2) * .6], "#s" if i % 2 else "#c") for i, y in enumerate((0, 2.8, 5.6, 8.4, 11.2))] + [el([1.4, 11.2, 7], [14.6, 14, 9], "#r")])
LG = {"l": 'grand_m_leather', "k": 'grand_m_leather2', "b": 'grand_m_brass'}
piece('suitcases', 'Suitcases', LG, [el([1.5, 0, 4], [14.5, 6, 12], "#l"), el([3, 6, 4.6], [13, 11, 11.4], "#k"), *[el([x, 0, 3.8], [x + 1, 6.1, 12.2], "#b") for x in (3.4, 11.6)], el([6, 2.5, 3.4], [10, 3.4, 4], "#k"), el([6.4, 8, 4.2], [9.6, 8.8, 4.6], "#l")])
piece('trunk', 'Travel Trunk', {**LG, "w": 'grand_m_wood'}, [el([1, 0, 2], [15, 9, 14], "#l"), el([.8, 9, 1.8], [15.2, 13, 14.2], "#l"), *[el([x, 0, 1.6], [x + 1.4, 13.2, 14.4], "#w") for x in (2.4, 12.2)], el([.6, 8.6, 1.6], [15.4, 9.4, 14.4], "#b"), el([7, 6.6, 1.2], [9, 10, 2], "#b"), el([.6, 0, 1.6], [15.4, 1, 14.4], "#w")])

# =====================================================================================================================
# bath, cellar, boilers
# =====================================================================================================================
def tiles(c, g, s):
    def f(x, y):
        if x % s == s - 1 or y % s == s - 1:
            return tuple(v + n(3) for v in g)
        q = random.Random((x // s) * 31 + (y // s) * 7 + s).randint(-5, 5)
        return tuple(v + q + n(2) + (8 if x % s == 0 and y % s == 0 else 0) for v in c)
    return f
tex('grand_bath_tile', tiles((168, 196, 170), (120, 140, 122), 4)); cube_g('bath_tile', 'Pale Green Bathroom Tile')
tex('grand_bath_floor', lambda x, y: tiles((176, 200, 176), (112, 130, 114), 4)(x, y) if (x // 4 + y // 4) % 2 else tiles((214, 214, 200), (112, 130, 114), 4)(x, y)); floor('bath_floor', 'Bathroom Floor', 'grand_bath_floor')


def brick(x, y):
    o = 4 if (y // 4) % 2 else 0
    if y % 4 == 3 or (x + o) % 8 == 7:
        return (74 + n(5), 68 + n(5), 60 + n(5))
    q = random.Random((((x + o) % 16) // 8) * 17 + y // 4 * 5).randint(-12, 10)
    return (112 + q + n(4), 72 + q + n(4), 54 + q + n(3))
tex('grand_cellar_brick', brick); cube_g('cellar_brick', 'Cellar Brick')
tex('grand_cellar_floor', lambda x, y: (62 + n(4), 60 + n(4), 56 + n(4)) if x == 15 or y == 15 else (96 + n(6), 93 + n(6), 87 + n(6))); cube_g('cellar_floor', 'Cellar Stone')
tex('grand_boiler_floor', lambda x, y: (40, 40, 42) if (x + y) % 4 == 0 or (x - y) % 4 == 0 else (74 + n(4), 72 + n(4), 70 + n(4))); cube_g('boiler_floor', 'Boiler Room Plating')
tex('grand_boiler', lambda x, y: (92, 74, 60) if x in (1, 14) and y % 4 == 1 else ((28, 28, 30) if x in (0, 15) else (56 + n(4) + (y == 7) * 8, 54 + n(4), 54 + n(4)) if rnd.random() > .06 else (104, 62, 38))); cube_g('boiler', 'Boiler Plate')
tex('grand_boiler_cap', lambda x, y: (96, 78, 62) if (x in (1, 14) and y % 4 == 1) or (y in (1, 14) and x % 4 == 1) else ((30, 30, 32) if x in (0, 15) or y in (0, 15) else (64 + n(4), 60 + n(4), 58 + n(4)))); cube_g('boiler_cap', 'Boiler End Plate')
tex('grand_boiler_door', lambda x, y: (28, 26, 26) if x in (0, 15) or y in (0, 15) else ((255, 150 - y * 4 + n(20), 40) if 4 <= y <= 11 and 3 <= x <= 12 and x % 3 else (46 + n(3), 42 + n(3), 40 + n(3))))
im = Image.new('RGBA', (16, 16), (56, 54, 54, 255)); d = ImageDraw.Draw(im); d.rectangle([0, 0, 15, 15], outline=(30, 30, 32, 255)); d.ellipse([3, 3, 12, 12], fill=(226, 220, 200, 255), outline=(178, 136, 62, 255)); d.line([7, 8, 10, 5], fill=(170, 30, 24, 255)); im.save(f'{T}/grand_boiler_gauge.png')
for nm, lb in (('boiler_door', 'Boiler Fire Door'), ('boiler_gauge', 'Boiler Gauge')):
    w(f'{M}/grand_{nm}.json', {"parent": "minecraft:block/orientable", "textures": {"front": b('grand_' + nm), "side": b('grand_boiler_cap'), "top": b('grand_boiler_cap')}}); states('grand_' + nm); item('grand_' + nm); NAMES[nm] = lb
tex('grand_cellar_lamp', lambda x, y: (255, 226, 160) if 4 <= x <= 11 and 4 <= y <= 11 and x % 4 != 3 else ((36, 34, 32) if 3 <= x <= 12 and 3 <= y <= 12 else (96 + n(6), 93 + n(6), 87 + n(6)))); cube_g('cellar_lamp', 'Caged Cellar Lamp')

# =====================================================================================================================
# lang, loot, tags
# =====================================================================================================================
L = f'{A}/lang/en_us.json'; lang = json.load(open(L)); lang.update({'block.office_rooms.grand_' + k: v for k, v in NAMES.items()}); lang['biome.office_rooms.grand_hotel'] = 'The Abandoned Hotel'
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
w(f'{D}/worldgen/biome/grand_hotel.json', {"has_precipitation": False, "temperature": 0.7, "downfall": 0.0, "effects": {"fog_color": 0x20160E, "sky_color": 0x20160E, "water_color": 0x3F5F5A, "water_fog_color": 0x1B2A28}, "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})
for q in NAMES:
    e = {"type": "minecraft:item", "name": O + 'grand_' + q}
    if q.startswith('door'):
        e["conditions"] = [{"condition": "minecraft:block_state_property", "block": O + 'grand_' + q, "properties": {"half": "lower"}}]
    w(f'{D}/loot_tables/blocks/grand_{q}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [e], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
STONE = {'plaster', 'ceiling', 'ceiling_lamp', 'ceiling_lamp_off', 'tile_black', 'tile_white', 'bath_tile', 'bath_floor', 'cellar_brick', 'cellar_floor', 'cellar_lamp', 'sconce', 'sconce_off', 'number', 'sign', 'candelabra',
         'boiler', 'boiler_cap', 'boiler_door', 'boiler_gauge', 'boiler_floor', 'chandelier_rod', 'chandelier_hub', 'chandelier_arm', 'chandelier_candles'}
for tool, names in (('pickaxe', [q for q in NAMES if q in STONE]), ('axe', [q for q in NAMES if q not in STONE])):
    p = f'{R}/data/minecraft/tags/blocks/mineable/{tool}.json'; t = json.load(open(p)) if os.path.exists(p) else {"replace": False, "values": []}
    t["values"] += [O + 'grand_' + q for q in names if O + 'grand_' + q not in t["values"]]; w(p, t)
print('0.54.0 assets ok:', len(NAMES), 'blocks')
