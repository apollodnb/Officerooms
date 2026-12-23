"""0.53.0: Level 11 part two: subway, canals, school, hospital, Base Beta, power plant, cars and billboards. Own designs
throughout (no foreign assets). Run: python3 tools/gen_0530.py (after gen_0520.py, whose helpers it uses)"""
import os
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'gen_0520.py')).read().split('# ====')[0])
rnd = random.Random(1153)


def flat(name, c, v=3, a=255):
    tex(name, lambda x, y: (*[k + n(v) for k in c], a))


def concrete(c, forms=True):
    def f(x, y):
        v = n(4) - (26 if forms and (y == 15 or x == 15) else 0)
        return tuple(k + v for k in c)
    return f


def piece(name, textures, els, render=None):
    model(name, textures, els, render); states(name); item(name)


def text(d, xy, s, size, fill, font=COND, anchor='mm'):
    d.fontmode = '1'; d.text(xy, s, font=ImageFont.truetype(font, size), fill=(*fill, 255), anchor=anchor)


def pic(w_, h_, bg):
    im = Image.new('RGBA', (w_, h_), (*bg, 255)); return im, ImageDraw.Draw(im)


# =====================================================================================================================
# subway
# =====================================================================================================================
def rail(x, y):
    if x in (2, 3, 12, 13):
        return (150 + n(6), 146 + n(6), 142 + n(6)) if x in (2, 13) else (92 + n(5), 80 + n(5), 70 + n(5))
    if y % 8 < 3:
        return (72 + n(5), 60 + n(5), 48 + n(4))
    return [58 + n(14)] * 3
tex('city_rail', rail)
w(f'{M}/city_rail.json', {"parent": "minecraft:block/cube_top", "textures": {"top": b('city_rail'), "side": b('city_concrete_grey')}}); states('city_rail'); item('city_rail')


def tile(c, g):
    def f(x, y):
        o = 4 if (y // 4) % 2 else 0
        if y % 4 == 3 or (x + o) % 8 == 7:
            return tuple(k + n(4) for k in g)
        q = random.Random((((x + o) % 16) // 8) * 7 + y // 4 * 13).randint(-6, 6)
        return tuple(k + q + n(2) + (8 if y % 4 == 0 else 0) for k in c)
    return f
tex('city_subway_tile', tile((206, 204, 190), (132, 128, 116))); cube('city_subway_tile')
tex('city_subway_tile_line', tile((34, 104, 76), (70, 84, 74))); cube('city_subway_tile_line')
tex('city_tactile', lambda x, y: (232, 190, 60) if x % 4 in (1, 2) and y % 4 in (1, 2) else (190 + n(5), 148 + n(5), 40 + n(4))); cube('city_tactile')
im, d = pic(32, 32, (22, 96, 66)); d.rectangle([1, 1, 30, 30], outline=(236, 238, 230, 255)); d.ellipse([7, 4, 24, 21], fill=(236, 238, 230, 255)); text(d, (16, 13), "11", 12, (22, 96, 66), FONT); text(d, (16, 26), "SUBWAY", 7, (236, 238, 230)); im.save(f'{T}/city_subway_sign.png')
FULL = [0, 0, 16, 16]
model('city_subway_sign', {"i": 'city_m_iron'}, [el([7, 0, 7], [9, 16, 9], "#i")])
model('city_subway_sign_top', {"i": 'city_m_iron', "f": 'city_subway_sign'}, [el([7, 0, 7], [9, 3, 9], "#i"), el([1, 2, 6.5], [15, 16, 9.5], "#i", per={"north": "#f", "south": "#f"}, uv={"north": FULL, "south": FULL})])
states('city_subway_sign', [("upper=false", 'city_subway_sign'), ("upper=true", 'city_subway_sign_top')]); item('city_subway_sign', 'city_subway_sign_top')
tex('city_train_panel', lambda x, y: (34, 104, 76) if 9 <= y <= 11 else ((206, 206, 200) if y == 12 else (166 + n(3) + (5 if y % 2 else 0), 170 + n(3), 172 + n(3)))); cube('city_train_panel')
tex('city_train_window', lambda x, y: (120, 124, 126, 255) if y in (0, 1, 14, 15) else ((90, 94, 96, 255) if x in (0, 15) else ((236, 244, 246, 60) if (x + y) % 16 in (6, 7) else (150, 170, 174, 46)))); cube('city_train_window', 'translucent')
flat('city_m_orange', (196, 98, 40), 5); flat('city_m_mint', (166, 196, 176), 3); flat('city_m_white', (226, 228, 224), 2); flat('city_m_sheet', (212, 222, 222), 3)
piece('city_train_seat', {"o": 'city_m_orange', "a": 'city_m_alu'}, [el([0.5, 6, 5], [15.5, 7.5, 15], "#o"), el([0.5, 7.5, 13.5], [15.5, 15.5, 15], "#o"), el([6, 0, 12], [10, 6, 15], "#a")])
piece('city_railing', {"i": 'city_m_iron'}, [el([0, 14, 0], [16, 15.5, 1.5], "#i"), el([0, 2, 0.4], [16, 3, 1.1], "#i"), *[el([x, 3, 0.4], [x + 0.8, 14, 1.1], "#i") for x in (1.5, 4.7, 7.9, 11.1, 14.3)], el([0, 0, 0], [1.4, 14, 1.4], "#i")])


def stones(x, y):
    row = y // 5; o = 5 if row % 2 else 0
    if y % 5 == 4 or (x + o) % 8 == 7:
        return (58, 62, 54)
    q = random.Random((((x + o) % 16) // 8) * 11 + row * 5).randint(-12, 12)
    moss = 1 if rnd.random() < 0.12 + y * 0.012 else 0
    return (116 + q + n(5) - moss * 34, 116 + q + n(5) - moss * 6, 108 + q + n(5) - moss * 40)
tex('city_canal_wall', stones); cube('city_canal_wall')
jar = zipfile.ZipFile('/root/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')
BS = jar.read('assets/minecraft/blockstates/stone_brick_stairs.json').decode()
for suf, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
    t = b('city_sidewalk')
    w(f'{M}/city_sidewalk_stairs{suf}.json', {"parent": f"minecraft:block/{parent}", "textures": {"bottom": t, "top": t, "side": t}})
w(f'{A}/blockstates/city_sidewalk_stairs.json', json.loads(BS.replace('minecraft:block/stone_brick_stairs', b('city_sidewalk_stairs')))); item('city_sidewalk_stairs')

# =====================================================================================================================
# school
# =====================================================================================================================
def locker(up):
    def f(x, y):
        k = x % 8
        if k in (0, 7) or (up and y == 0) or (not up and y == 15):
            return (46, 72, 66)
        if up and 3 <= y <= 7 and y % 2 == 1 and 2 <= k <= 5:
            return (30, 48, 44)
        if up and 10 <= y <= 11 and 2 <= k <= 4:
            return (214, 210, 190)
        if not up and 1 <= y <= 4 and k == 5:
            return (176, 180, 178)
        return (92 + n(3), 132 + n(3), 120 + n(3))
    return f
tex('city_locker', locker(False)); tex('city_locker_top', locker(True)); flat('city_locker_side', (74, 108, 98))
for s_ in ('', '_top'):
    model('city_locker' + s_, {"s": 'city_locker_side', "f": 'city_locker' + s_}, [el([0, 0, 4], [16, 16, 16], "#s", per={"north": "#f"}, uv={"north": FULL})])
states('city_locker', [("upper=false", 'city_locker'), ("upper=true", 'city_locker_top')]); item('city_locker', 'city_locker_top')
im, d = pic(96, 32, (112, 82, 54)); d.rectangle([2, 2, 93, 28], fill=(36, 62, 50, 255))
for q in range(40):
    x = rnd.randint(4, 88); y = rnd.randint(4, 26); d.line([x, y, x + rnd.randint(2, 6), y], fill=(50, 78, 66, 255))
for i, t in enumerate(("11 + 11 = 11", "11 x 11 = 11")):
    text(d, (6, 9 + i * 10), t, 9, (206, 212, 204), COND, 'lm')
text(d, (90, 9), "NOON", 8, (214, 200, 150), COND, 'rm'); text(d, (90, 21), "SIT", 8, (206, 212, 204), COND, 'rm')
for k in range(3):
    im.crop((k * 32, 0, k * 32 + 32, 32)).save(f'{T}/city_chalkboard_{k}.png')
    model(f'city_chalkboard_{k}', {"w": 'city_m_wood', "f": f'city_chalkboard_{k}'}, [el([0, 1, 15], [16, 16, 16], "#w", per={"north": "#f"}, uv={"north": FULL}), el([0, 0.4, 13.5], [16, 1.2, 16], "#w")])
states('city_chalkboard', [(f"part={k}", f'city_chalkboard_{k}') for k in range(3)]); item('city_chalkboard', 'city_chalkboard_1')

# =====================================================================================================================
# hospital: bed: part 0 = head end; the bed runs in the direction it faces (north in the model)
# =====================================================================================================================
BD = {"a": 'city_m_alu', "s": 'city_m_sheet', "w": 'city_m_white', "m": 'city_m_mint', "b": 'city_m_black'}
legs = lambda z: [e for x in (1.5, 13) for e in (el([x, 1.5, z], [x + 1.5, 6, z + 1.5], "#a"), el([x, 0, z], [x + 1.5, 1.5, z + 1.5], "#b"))]
model('city_hospital_bed_0', BD, legs(12) + [el([1, 6, 0], [15, 7, 15], "#a"), el([1.5, 7, 0], [14.5, 9.5, 15], "#s"), el([3, 9.5, 8.5], [13, 11, 14], "#w"), el([1.5, 9.5, 0], [14.5, 10, 6], "#m"), el([1, 6, 15], [15, 14, 16], "#w"), el([0.4, 9, 2], [1, 12, 10], "#a"), el([15, 9, 2], [15.6, 12, 10], "#a")])
model('city_hospital_bed_1', BD, legs(3) + [el([1, 6, 1], [15, 7, 16], "#a"), el([1.5, 7, 1], [14.5, 9.5, 16], "#s"), el([1.5, 9.5, 2], [14.5, 10, 16], "#m"), el([1, 6, 0], [15, 11.5, 1], "#w"), el([5, 8, -0.2], [9, 11, 0], "#a")])
states('city_hospital_bed', [(f"part={k}", f'city_hospital_bed_{min(k, 1)}') for k in range(3)]); item('city_hospital_bed', 'city_hospital_bed_0')
tex('city_m_bag', lambda x, y: (206, 224, 220, 190) if y > 5 else (226, 238, 236, 130))
piece('city_iv_stand', {"a": 'city_m_alu', "g": 'city_m_bag', "b": 'city_m_black'}, [
    el([7.6, 1, 7.6], [8.4, 16, 8.4], "#a"), el([4, 0.3, 7.5], [12, 1.1, 8.5], "#b"), el([7.5, 0.3, 4], [8.5, 1.1, 12], "#b"), el([4.5, 15.2, 7.7], [11.5, 15.9, 8.3], "#a"),
    el([4.2, 9.5, 7.3], [7, 15, 8.7], "#g"), el([5.4, 3, 7.9], [5.7, 9.5, 8.1], "#g")], 'translucent')
tex('city_curtain', lambda x, y: tuple(v + [8, 2, -10, -4][x % 4] + n(2) for v in (150, 186, 170)))
piece('city_curtain', {"c": 'city_curtain', "a": 'city_m_alu'}, [el([0, 0, 7.4], [16, 16, 8.6], "#c")])
wheel = lambda x: [el([x, 1, 5], [x + 1, 11, 13], "#b", faces=('north', 'south', 'up', 'down', 'east', 'west')), el([x - 0.1, 3, 7], [x + 1.1, 9, 11], "#a")]
piece('city_wheelchair', {"b": 'city_m_black', "a": 'city_m_alu', "m": 'city_m_blue'}, wheel(2) + wheel(13) + [
    el([3.5, 6.5, 4], [12.5, 8, 12], "#m"), el([3.5, 8, 11.5], [12.5, 16, 12.5], "#m"), el([3, 10.5, 4], [4, 11.5, 12], "#b"), el([12, 10.5, 4], [13, 11.5, 12], "#b"),
    el([4, 1, 1.5], [7, 2, 4], "#a"), el([9, 1, 1.5], [12, 2, 4], "#a"), el([3.4, 2, 3.5], [4.2, 6.5, 4.3], "#a"), el([11.8, 2, 3.5], [12.6, 6.5, 4.3], "#a"), el([3.4, 14.5, 12.5], [4.4, 15.5, 15], "#b"), el([11.6, 14.5, 12.5], [12.6, 15.5, 15], "#b")])
piece('city_surgery_lamp', {"w": 'city_m_white', "g": 'city_m_glow', "a": 'city_m_alu'}, [
    el([7.3, 9, 7.3], [8.7, 16, 8.7], "#a"), el([2, 7, 2], [14, 9, 14], "#w"), *[el([x, 6.6, z], [x + 3, 7, z + 3], "#g", shade=False) for x in (3.5, 9.5) for z in (3.5, 9.5)], el([6.5, 6.6, 6.5], [9.5, 7, 9.5], "#g", shade=False)])
flat('city_red_panel', (178, 34, 30), 4); cube('city_red_panel')

# =====================================================================================================================
# Base Beta and the plant
# =====================================================================================================================
im, d = pic(32, 32, (70, 82, 64)); d.rectangle([2, 4, 17, 15], fill=(28, 32, 28, 255)); d.rectangle([4, 6, 15, 9], fill=(226, 190, 90, 255)); d.line([10, 6, 10, 9], fill=(170, 30, 20, 255))
for k in range(3):
    d.ellipse([20, 3 + k * 7, 25, 8 + k * 7], fill=(24, 26, 24, 255))
for k in range(5):
    d.line([4, 18 + k * 2, 16, 18 + k * 2], fill=(34, 40, 32, 255))
d.point([28, 5], fill=(80, 255, 110, 255)); im.save(f'{T}/city_radio.png'); flat('city_radio_side', (64, 76, 58), 3)
piece('city_radio', {"s": 'city_radio_side', "f": 'city_radio', "a": 'city_m_alu', "b": 'city_m_black'}, [
    el([1, 0, 4], [15, 10, 12], "#s", per={"north": "#f"}, uv={"north": [0, 0, 16, 16]}), el([2, 10, 7], [14, 11, 9], "#b"), el([13, 10, 10], [13.5, 24, 10.5], "#a")])
im, d = pic(32, 32, (232, 186, 34)); d.rectangle([0, 0, 31, 31], outline=(20, 20, 20, 255)); d.ellipse([4, 3, 27, 26], fill=(20, 20, 20, 255)); d.ellipse([5, 4, 26, 25], fill=(232, 186, 34, 255))
for a in (-120, 0, 120):
    d.pieslice([6, 5, 25, 24], a - 30 + 90 + 180, a + 30 + 90 + 180, fill=(20, 20, 20, 255))
d.ellipse([12, 11, 19, 18], fill=(232, 186, 34, 255)); d.ellipse([13, 12, 18, 17], fill=(20, 20, 20, 255)); im.save(f'{T}/city_radiation_sign.png')
piece('city_radiation_sign', {"i": 'city_m_iron', "y": 'city_m_yellow', "f": 'city_radiation_sign'}, [el([7.3, 0, 7.6], [8.7, 16, 8.8], "#i"), el([2, 4, 7], [14, 16, 7.6], "#y", per={"north": "#f"}, uv={"north": FULL})])
tex('city_fence', lambda x, y: (0, 0, 0, 0) if (x + y) % 5 and (x - y) % 5 else (150, 154, 154, 255))
piece('city_fence', {"f": 'city_fence', "a": 'city_m_alu'}, [el([0, 0, 8], [16, 16, 8], "#f", faces=('north', 'south')), el([0, 0, 7.4], [1.2, 16, 8.6], "#a"), el([0, 15, 7.6], [16, 16, 8.4], "#a")], 'cutout')
tex('city_control_rod', lambda x, y: (40, 42, 46) if x % 5 == 4 or y == 0 else ((176 + n(4), 180 + n(4), 184 + n(4)) if y > 3 else (190, 60, 40))); cube('city_control_rod')

# =====================================================================================================================
# cars: two halves (part 0 = front, looks north); black glass, nobody inside
# =====================================================================================================================
PAINT = [(150, 42, 36), (56, 84, 116), (196, 190, 172), (74, 92, 70), (62, 60, 62)]
for i, c in enumerate(PAINT):
    tex(f'city_car_paint_{i}', lambda x, y, c=c: tuple(k + n(2) + (10 if y < 2 else -8 if y > 12 else 0) for k in c))
tex('city_car_glass', lambda x, y: tuple(v + max(0, 12 - (x + y)) * 2 for v in (14, 17, 20)))
tex('city_car_grille', lambda x, y: (30, 30, 32) if y % 3 == 0 else (150, 152, 152)); flat('city_car_tire', (24, 24, 25), 3)
tex('city_car_light', lambda x, y: (232, 226, 200)); tex('city_car_tail', lambda x, y: (150, 26, 20)); flat('city_car_plate', (214, 208, 180), 2)
for i in range(len(PAINT)):
    TX = {"p": f'city_car_paint_{i}', "g": 'city_car_glass', "c": 'city_m_alu', "r": 'city_car_grille', "t": 'city_car_tire', "l": 'city_car_light', "k": 'city_car_tail', "n": 'city_car_plate'}
    wh = lambda z: [e for x in (-7.2, 20) for e in (el([x, 0, z], [x + 3.2, 8, z + 8], "#t"), el([x - 0.1, 2.5, z + 2.5], [x + 3.3, 5.5, z + 5.5], "#c"))]
    model(f'city_car_{i}_front', TX, wh(-9) + [
        el([-7, 4, -15], [23, 12.5, 19.2], "#p"), el([-6, 12.5, -14], [22, 13.2, 2], "#p"), el([-7.2, 4, -16], [23.2, 7, -14.8], "#c"),
        el([0, 7.5, -15.4], [16, 11.5, -15], "#r"), el([-6.3, 7.8, -15.5], [-0.8, 11.3, -15], "#l"), el([16.8, 7.8, -15.5], [22.3, 11.3, -15], "#l"), el([5, 4.6, -16.0], [11, 6.6, -15.95], "#n"),
        el([-4.8, 12.5, 1], [20.8, 21.4, 2], "#g", rot={"origin": [8, 12.5, 1], "axis": "x", "angle": 22.5}),
        el([-5, 12.5, 5], [21, 20.5, 19.2], "#g"), el([-5.2, 20, 5], [21.2, 21.6, 19.2], "#p"), el([-5.3, 12.5, 17], [21.3, 20.5, 19], "#p"), el([-7.1, 11, 4], [23.1, 11.6, 19.2], "#c")])
    model(f'city_car_{i}_rear', TX, wh(14) + [
        el([-7, 4, -3.2], [23, 12.5, 31], "#p"), el([-6, 12.5, 17], [22, 13.2, 30], "#p"), el([-7.2, 4, 30.8], [23.2, 7, 32], "#c"),
        el([-6.5, 8, 31], [-1, 11, 31.4], "#k"), el([17, 8, 31], [22.5, 11, 31.4], "#k"), el([4.5, 8, 31], [11.5, 10.5, 31.3], "#n"),
        el([-5, 12.5, -3.2], [21, 20.5, 13], "#g"), el([-5.2, 20, -3.2], [21.2, 21.6, 12.6], "#p"), el([-5.3, 12.5, 9.5], [21.3, 20.5, 12.6], "#p"),
        el([-4.8, 12.5, 16], [20.8, 21.2, 17], "#g", rot={"origin": [8, 12.5, 17], "axis": "x", "angle": -22.5}), el([-7.1, 11, -3.2], [23.1, 11.6, 14], "#c")])
states('city_car', [(f"paint={i},rear={'true' if r_ else 'false'}", f'city_car_{i}_{"rear" if r_ else "front"}') for i in range(len(PAINT)) for r_ in (0, 1)])

# =====================================================================================================================
# billboards: 160 x 96 px, cut into two halves
# =====================================================================================================================
def ad(i, bg, fn):
    im, d = pic(160, 96, bg); fn(im, d)
    d.rectangle([0, 0, 159, 95], outline=(60, 62, 64, 255), width=2)
    for k in range(2):
        im.crop((k * 80, 0, k * 80 + 80, 96)).save(f'{T}/city_ad_{i}_{k}.png')
        model(f'city_billboard_{i}_{k}', {"f": f'city_ad_{i}_{k}', "i": 'city_m_iron'}, [el([-12, -16, 5], [28, 32, 7], "#i", per={"north": "#f"}, uv={"north": FULL})])


def person(d, x, y, s, coat, skin=(206, 180, 156)):
    d.ellipse([x - 9 * s, y - 34 * s, x + 9 * s, y - 12 * s], fill=(*skin, 255)); d.pieslice([x - 10 * s, y - 38 * s, x + 10 * s, y - 14 * s], 180, 360, fill=(54, 38, 28, 255))
    d.polygon([(x - 18 * s, y + 24 * s), (x - 12 * s, y - 10 * s), (x + 12 * s, y - 10 * s), (x + 18 * s, y + 24 * s)], fill=(*coat, 255))


def a0(im, d):
    d.rectangle([0, 60, 160, 96], fill=(92, 122, 84, 255)); [person(d, 34 + k * 30, 76, 0.9 - 0.25 * (k == 1), c) for k, c in enumerate([(120, 40, 40), (196, 160, 60), (50, 80, 120)])]
    text(d, (80, 13), "HOME IS BEHIND YOU", 14, (40, 52, 70)); text(d, (138, 46), "Homes", 9, (40, 52, 70)); text(d, (138, 56), "from 11", 9, (40, 52, 70))
def a1(im, d):
    d.ellipse([18, 14, 86, 82], fill=(238, 232, 214, 255), outline=(40, 34, 30, 255), width=3); d.line([52, 48, 52, 22], fill=(30, 28, 28, 255), width=3); d.line([52, 48, 52, 30], fill=(30, 28, 28, 255), width=5)
    text(d, (122, 36), "IT IS", 16, (238, 232, 214)); text(d, (122, 58), "NOON", 20, (238, 200, 90))
def a2(im, d):
    d.rounded_rectangle([20, 14, 50, 84], 8, fill=(232, 222, 196, 255)); d.rectangle([28, 6, 42, 16], fill=(70, 110, 130, 255)); d.rectangle([20, 34, 50, 60], fill=(70, 110, 130, 255)); text(d, (35, 47), "almond", 8, (240, 238, 228))
    text(d, (106, 30), "STILL COLD.", 16, (40, 80, 100)); text(d, (106, 52), "STILL FREE.", 16, (40, 80, 100)); text(d, (106, 74), "Do not ask who fills them.", 7, (70, 100, 116))
def a3(im, d):
    text(d, (80, 26), "NOW HIRING", 24, (240, 236, 220)); text(d, (80, 54), "YOU", 34, (240, 196, 60), FONT); text(d, (80, 82), "Apply at any door that opens", 9, (240, 236, 220))
def a4(im, d):
    d.polygon([(64, 96), (76, 40), (84, 40), (96, 96)], fill=(70, 70, 72, 255)); [d.line([80, 92 - k * 14, 80, 86 - k * 14], fill=(226, 190, 60, 255), width=2) for k in range(4)]
    text(d, (80, 14), "VISIT LEVEL 11", 16, (30, 70, 52)); text(d, (80, 30), "You already have.", 9, (30, 70, 52))
def a5(im, d):
    person(d, 40, 70, 1.3, (60, 60, 66)); text(d, (110, 30), "SMILE", 24, (150, 40, 36)); text(d, (110, 54), "It costs nothing.", 9, (60, 56, 54)); text(d, (110, 66), "It is not possible.", 9, (60, 56, 54))
def a6(im, d):
    text(d, (80, 48), "THIS SPACE IS WATCHING", 10, (120, 122, 122))
def a7(im, d):
    d.ellipse([14, 18, 74, 78], fill=(30, 34, 38, 255)); d.ellipse([22, 26, 66, 70], fill=(46, 52, 58, 255))
    text(d, (116, 26), "WHO", 18, (236, 230, 214)); text(d, (116, 46), "TURNED THE", 11, (236, 230, 214)); text(d, (116, 64), "SUN OFF?", 15, (238, 200, 90))
for i, (bg, fn) in enumerate([((206, 218, 220), a0), ((46, 58, 70), a1), ((226, 236, 236), a2), ((126, 36, 32), a3), ((214, 222, 214), a4), ((236, 226, 206), a5), ((226, 228, 226), a6), ((84, 72, 88), a7)]):
    ad(i, bg, fn)
states('city_billboard', [(f"ad={i},right={'true' if k else 'false'}", f'city_billboard_{i}_{k}') for i in range(8) for k in range(2)]); item('city_billboard', 'city_billboard_1_0')

# =====================================================================================================================
# lang, loot, advancements
# =====================================================================================================================
NAMES = {'rail': 'Subway Rails', 'subway_tile': 'Subway Tiles', 'subway_tile_line': 'Green Subway Tiles', 'tactile': 'Platform Edge', 'subway_sign': 'Subway Sign', 'train_panel': 'Subway Car Panel', 'train_window': 'Subway Car Window',
         'train_seat': 'Subway Seat', 'railing': 'Iron Railing', 'canal_wall': 'Canal Wall', 'sidewalk_stairs': 'Sidewalk Steps', 'locker': 'School Locker', 'chalkboard': 'Chalkboard', 'hospital_bed': 'Hospital Bed', 'iv_stand': 'Drip Stand',
         'curtain': 'Hospital Curtain', 'wheelchair': 'Wheelchair', 'surgery_lamp': 'Surgery Lamp', 'radio': 'M.E.G. Field Radio', 'radiation_sign': 'Radiation Sign', 'fence': 'Chain-link Fence', 'control_rod': 'Control Rods',
         'red_panel': 'Red Facade Panel', 'billboard': 'Billboard', 'car': 'Car'}
L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
lang.update({'block.office_rooms.city_' + k: v for k, v in NAMES.items()})
lang.update({'entity.office_rooms.city_car': 'Empty Car', 'subtitles.office_rooms.city.radio': 'Radio crackles', 'subtitles.office_rooms.city.car': 'Tyres roll', 'subtitles.office_rooms.city.train': 'A train, far away', 'subtitles.office_rooms.city.geiger': 'Geiger counter ticks'})
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)


def entry(name, weight, lo=1, hi=1):
    e = {"type": "minecraft:item", "name": name, "weight": weight}
    if hi > 1:
        e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
    return e


def chest(name, *pools):
    w(f'{D}/loot_tables/chests/{name}.json', {"type": "minecraft:chest", "pools": list(pools)})


def rolls(lo, hi, *e):
    return {"rolls": {"type": "minecraft:uniform", "min": lo, "max": hi}, "entries": list(e)}


chest('city_medic', rolls(2, 5, entry(O + 'bandage', 5, 1, 4), entry(O + 'almond_water', 3, 1, 3), entry(O + 'gas_filter', 2, 1, 2), entry('minecraft:golden_apple', 1), entry(O + 'portable_battery', 1), entry('minecraft:glass_bottle', 2, 1, 4)))
chest('city_base', rolls(4, 7, entry(O + 'almond_water', 4, 2, 5), entry(O + 'bandage', 3, 2, 4), entry(O + 'gas_filter', 3, 1, 3), entry(O + 'portable_battery', 3, 1, 3), entry(O + 'glowstick', 3, 3, 8), entry('minecraft:bread', 3, 3, 8), entry(O + 'office_coin', 3, 4, 12)),
      {"rolls": 1, "entries": [entry(O + 'level_3_access_card', 2), entry(O + 'gas_mask', 2), entry(O + 'wayfinder', 1), entry(O + 'research_file', 2)]})
chest('city_plant', rolls(3, 5, entry(O + 'glitched_ingot', 2, 1, 2), entry(O + 'research_file', 3, 1, 2), entry(O + 'toxic_crystal', 2, 1, 3), entry('minecraft:diamond', 2, 2, 5), entry('minecraft:netherite_scrap', 1, 1, 2), entry(O + 'gas_filter', 3, 2, 4)))
chest('city_sky', rolls(2, 4, entry(O + 'office_coin', 3, 5, 15), entry(O + 'almond_water', 3, 1, 3), entry('minecraft:feather', 3, 2, 8), entry('minecraft:ender_pearl', 2, 1, 2), entry(O + 'research_file', 1)))
for a in ('subway', 'school', 'hospital', 'base', 'plant', 'sky'):
    w(f'{D}/advancements/milestones/level_11_{a}.json', {"criteria": {"done": {"trigger": "minecraft:impossible"}}})
print('0.53.0 assets ok:', len(NAMES), 'blocks')
