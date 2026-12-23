"""0.55.0: the picture palace: fabric walls, terrazzo, gold ornament, curtains, seats, projectors, film. Own designs
throughout (no foreign assets). Run: python3 tools/gen_0550.py (uses the helpers of gen_0520.py)"""
import os
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'gen_0520.py')).read().split('# ====')[0])
rnd = random.Random(1550)
SERIF = '/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf'
FULL = [0, 0, 16, 16]
C = 'cine_'
NAMES, STONE = {}, set()
jar = zipfile.ZipFile('/root/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')


def note(name, label, stone):
    NAMES[name] = label
    if stone:
        STONE.add(name)


def cube_c(name, label, fn=None, stone=True, size=16):
    if fn:
        tex(C + name, fn, size)
    cube(C + name); note(name, label, stone)


def tb(name, label, top, bottom, side, stone=True):
    w(f'{M}/{C}{name}.json', {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": b(top), "bottom": b(bottom), "side": b(side)}})
    w(f'{A}/blockstates/{C}{name}.json', {"variants": {"": {"model": b(C + name)}}}); item(C + name); note(name, label, stone)


def piece(name, label, textures, els, render=None, stone=False):
    model(C + name, textures, els, render); states(C + name); item(C + name); note(name, label, stone)


def flat(name, c, v=3, a=255):
    tex(name, lambda x, y: (*[k + n(v) for k in c], a))


def stairs(name, label, top, side, bottom, stone=False):
    bs = jar.read('assets/minecraft/blockstates/stone_brick_stairs.json').decode()
    for suf, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        w(f'{M}/{C}{name}{suf}.json', {"parent": f"minecraft:block/{parent}", "textures": {"bottom": b(bottom), "top": b(top), "side": b(side)}})
    w(f'{A}/blockstates/{C}{name}.json', json.loads(bs.replace('minecraft:block/stone_brick_stairs', b(C + name)))); item(C + name); note(name, label, stone)


GOLD = (196, 150, 70)
# =====================================================================================================================
# halls: four styles
# =====================================================================================================================
FAB = {'burgundy': (126, 36, 48), 'red': (158, 40, 38), 'blue': (52, 66, 120), 'deco': (44, 98, 84)}
TITLE = {'burgundy': 'Burgundy', 'red': 'Red', 'blue': 'Night Blue', 'deco': 'Art Deco'}
for s_, col in FAB.items():
    dk = tuple(v * .62 for v in col); lt = tuple(min(255, v * 1.28 + 8) for v in col)
    if s_ == 'deco':
        def wall(x, y, col=col, dk=dk):                       # overlapping scallops, each with three gold ribs
            best = dk
            for cx, cy in ((16, 32), (0, 16), (32, 16), (16, 0)):
                dx, dy = x + .5 - cx, y + .5 - cy
                q = math.hypot(dx, dy)
                if dy <= 0 and q < 16:
                    a = abs(math.atan2(dx, -dy))
                    best = tuple(v + n(4) for v in GOLD) if q > 14.6 or q < 3 else tuple(v * .82 + n(4) for v in GOLD) if 5 < q < 12.6 and min(abs(a - t) * q for t in (0, .55, 1.1)) < .5 else tuple(v * (1.12 - q * .02) + n(2) for v in col)
                    break
            return best
    else:
        def wall(x, y, col=col, dk=dk, lt=lt):                # padded fabric: soft vertical folds, a seam and buttons
            if y == 15 or x == 0:
                return dk
            if y in (7,) and x % 8 == 4:
                return tuple(v * .4 for v in col)
            k = 1 + .16 * math.sin((x + .5) / 16 * math.pi * 4)
            return tuple(v * k + n(3) for v in col)
    cube_c('wall_' + s_, TITLE[s_] + ' Fabric Wall' if s_ != 'deco' else 'Art Deco Fan Wall', wall, False, 32 if s_ == 'deco' else 16)

    def trim(x, y, col=col, dk=dk):
        if s_ == 'deco':
            if y in (0, 15) or y == 3:
                return tuple(v + n(5) for v in GOLD)
            return tuple(v * .8 + n(3) + (14 if (x * 3 + y * 5) % 23 == 0 else 0) for v in (52, 78, 70))
        if x in (0, 15):
            return (40, 24, 18)
        if x in (3, 12):
            return tuple(v + n(5) for v in GOLD)
        g = math.sin(x * 1.7 + math.sin(y * .4 + x)) * 6
        return (92 + g, 56 + g, 36 + g)
    cube_c('trim_' + s_, TITLE[s_] + ' Trim', trim, False)
    acc = {'burgundy': (190, 150, 76), 'red': (206, 160, 84), 'blue': (122, 150, 206), 'deco': (206, 168, 92)}[s_]

    def carpet(x, y, col=col, acc=acc):
        base = tuple(v * .8 for v in col)
        if s_ == 'burgundy':                                  # loose confetti and swirls
            q = math.hypot((x + 3) % 16 - 8, y - 8)
            if 4.4 < q < 5.4 and x > 4:
                return tuple(v * .8 + n(4) for v in acc)
            return tuple(v * .8 for v in (70, 130, 140)) if (x * 7 + y * 11) % 37 == 0 else tuple(v + n(4) for v in base)
        if s_ == 'red':
            a, c_ = abs(x % 8 - 3.5), abs(y % 8 - 3.5)
            return tuple(v * .78 + n(4) for v in acc) if 2.4 < a + c_ < 3.6 else tuple(v * (1.1 if a + c_ < 1.4 else 1) + n(4) for v in base)
        if s_ == 'blue':
            return tuple(v + n(6) for v in acc) if (x * 5 + y * 9) % 41 == 0 else tuple(v * .8 for v in acc) if (x * 3 - y * 7) % 53 == 0 else tuple(v + n(4) for v in base)
        k = (x + abs(y - 8)) % 8
        return tuple(v * .8 + n(4) for v in acc) if k == 0 else tuple(v * (.78 if k == 1 else 1) + n(4) for v in base)
    tex(f'cine_carpet_{s_}', carpet)
    tex(f'cine_riser_{s_}', lambda x, y, col=col, acc=acc: tuple(v * .9 + n(4) for v in acc) if y == 0 else tuple(v * .35 for v in col) if y == 1 else tuple(v * .66 + n(3) for v in col))
    cl_ = {'burgundy': (58, 44, 46), 'red': (178, 160, 124), 'blue': (30, 36, 62), 'deco': (196, 182, 146)}[s_]

    def ceil(x, y, c=cl_):
        if s_ in ('burgundy', 'blue'):                        # acoustic tiles
            return tuple(v * .55 for v in c) if x % 8 == 0 or y % 8 == 0 or (x % 8 % 3 == 1 and y % 8 % 3 == 1) else tuple(v + n(2) for v in c)
        e = min(x, y, 15 - x, 15 - y)
        return tuple(v * .78 for v in c) if e == 0 else (tuple(v + n(5) for v in GOLD) if e == 2 else tuple(v + n(3) for v in c))
    cube_c('ceiling_' + s_, TITLE[s_] + ' Hall Ceiling', ceil)
for s_ in FAB:
    tb('carpet_' + s_, TITLE[s_] + ' Cinema Carpet', 'cine_carpet_' + s_, 'cine_ceiling_red' if s_ != 'deco' else 'cine_ceiling_deco', 'cine_riser_' + s_, False)
    stairs('carpet_stairs_' + s_, TITLE[s_] + ' Carpeted Stairs', 'cine_carpet_' + s_, 'cine_riser_' + s_, 'cine_riser_' + s_)

# =====================================================================================================================
# lobby
# =====================================================================================================================
def terr(base, chips):
    pts = [(rnd.randrange(16), rnd.randrange(16), rnd.choice(chips)) for _ in range(17)]

    def f(x, y):
        for px, py, c in pts:
            if (x - px) % 16 in (0, 1) and (y - py) % 16 == 0:
                return tuple(v + n(5) for v in c)
        return tuple(v + n(3) for v in base)
    return f
tex('cine_terrazzo_cream', terr((214, 200, 172), [(176, 134, 112), (160, 152, 138), (232, 224, 204), (188, 162, 116)]))
tex('cine_terrazzo_dark', terr((52, 40, 42), [(120, 60, 56), (150, 146, 136), (86, 72, 70), (170, 132, 66)]))
tex('cine_terrazzo_gold', lambda x, y: tuple(v + n(6) for v in (GOLD if (x + y) % 7 else (226, 186, 104))))
tex('cine_lobby_ceiling', lambda x, y: (150, 128, 92) if x in (0, 15) or y in (0, 15) else ((206, 188, 150) if min(x, y, 15 - x, 15 - y) == 1 else (188 + n(3), 172 + n(3), 138 + n(3))))
tex('cine_fascia', lambda x, y: (120, 84, 34) if y in (0, 15) else ((228, 186, 104) if y in (1, 8) else ((150, 108, 46) if (x + (y // 4) * 2) % 4 == 0 else tuple(v + n(5) for v in GOLD))))
for k in ('cream', 'dark', 'gold'):
    tb('terrazzo_' + k, k.title() + ' Terrazzo', 'cine_terrazzo_' + k, 'cine_lobby_ceiling', 'cine_fascia')
cube_c('lobby_ceiling', 'Lobby Ceiling'); cube_c('fascia', 'Gold Fascia')
cube_c('dado', 'Marble Dado', lambda x, y: tuple(v + n(5) for v in GOLD) if y in (0, 1) else ((60, 38, 36) if y == 15 else tuple(v + n(3) + (26 if abs(((x * 2 + y * 3 + int(3 * math.sin(y))) % 19) - 9) < 1 else 0) for v in (112, 62, 58))))


def paper(x, y):                                              # calm cream damask: a lozenge and a small star in half drop
    best = (204 + n(2), 184 + n(2), 146 + n(2))
    for cx, cy in ((16, 16), (0, 0), (32, 0), (0, 32), (32, 32)):
        q = abs(x + .5 - cx) + abs(y + .5 - cy) * .8
        if 9.4 < q < 10.4:
            best = (184, 158, 112)
        elif q < 2.2:
            best = (150, 60, 58)
        elif 3.4 < q < 4.2:
            best = (190, 166, 122)
    return best
cube_c('lobby_wall', 'Lobby Wall Panel', paper, False, 32)
cube_c('frieze', 'Stepped Frieze', lambda x, y: tuple(v + n(5) for v in GOLD) if y in (0, 15) or (y == 4 + min(x % 8, 7 - x % 8) * 2) else ((96, 32, 38) if y > 4 + min(x % 8, 7 - x % 8) * 2 else (200 + n(3), 182 + n(3), 146 + n(3))))
for off in (0, 1):
    c1, c2 = ((255, 226, 164), (240, 190, 112)) if not off else ((146, 134, 110), (120, 108, 86))
    tex('cine_lobby_lamp' + '_off' * off, lambda x, y: tuple(v + n(5) for v in GOLD) if min(x, y, 15 - x, 15 - y) in (0, 1) or (6 <= x <= 9 and x in (6, 9) and False) else ((c1 if (abs(x - 7.5) + abs(y - 7.5)) < 5 else c2) if abs(abs(x - 7.5) - abs(y - 7.5)) > .6 else (150, 110, 50)))
    cube_c('lobby_lamp' + '_off' * off, 'Lobby Ceiling Lamp' + ' (Off)' * off)
cube_c('cove_light', 'Cove Light', lambda x, y: tuple(v + n(5) for v in GOLD) if y in (0, 1, 14, 15) else (255 - abs(y - 7) * 5, 214 - abs(y - 7) * 9, 146 - abs(y - 7) * 10))
cube_c('bulb_band', 'Band of Bulbs', lambda x, y: (255, 240, 200) if math.hypot(x % 8 - 3.5, y % 8 - 3.5) < 1.6 else ((236, 176, 90) if math.hypot(x % 8 - 3.5, y % 8 - 3.5) < 2.6 else tuple(v + n(3) for v in (120, 30, 34))))
cube_c('marble_panel', 'Marble Panel', lambda x, y: (150, 128, 100) if x == 0 or y == 15 else tuple(v + n(3) - (30 if abs(((x * 3 + y * 2 + int(4 * math.sin(x * .7))) % 23) - 11) < 1 else 0) for v in (208, 192, 164)))
tex('cine_stair_side', lambda x, y: tuple(v + n(5) for v in GOLD) if y == 0 else (170 + n(4), 152 + n(4), 124 + n(4)))
stairs('terrazzo_stairs', 'Terrazzo Stairs', 'cine_terrazzo_cream', 'cine_stair_side', 'cine_marble_panel', True)
tex('cine_m_brass', lambda x, y: (190 + n(6) + (20 if (x + y) % 7 == 0 else 0), 146 + n(6), 68 + n(5))); flat('cine_m_dark', (44, 38, 38), 3); flat('cine_m_iron', (74, 76, 80), 4); flat('cine_m_steel', (150, 152, 154), 5)
tex('cine_m_glass', lambda x, y: (206, 224, 226, 70) if (x - y) % 9 else (240, 248, 248, 120)); tex('cine_m_wood', lambda x, y: tuple(v + math.sin(x * 1.9 + math.sin(y * .35 + x)) * 6 + n(2) for v in (112, 68, 42)))
tex('cine_m_light', lambda x, y: (255, 232, 176)); tex('cine_m_amber', lambda x, y: (250 - y * 3, 196 - y * 3, 106 - y)); tex('cine_m_dead', lambda x, y: (134 + n(3), 122 + n(3), 98 + n(3))); flat('cine_m_cream', (210, 194, 160), 3)
flat('cine_m_velvet', (150, 26, 32), 5); flat('cine_m_leather', (110, 40, 40), 5); tex('cine_m_red', lambda x, y: (240, 60, 40)); flat('cine_m_sheet', (206, 200, 184), 4)
MT = {"b": 'cine_m_brass', "d": 'cine_m_dark', "i": 'cine_m_iron', "s": 'cine_m_steel', "g": 'cine_m_glass', "w": 'cine_m_wood', "l": 'cine_m_light', "c": 'cine_m_cream', "v": 'cine_m_velvet'}


def use(*k):
    return {q: MT[q] for q in k}
piece('glass_rail', 'Brass and Glass Railing', use('b', 'g'), [el([0, 14, 0], [16, 16, 2.4], "#b"), el([0, 0, .2], [16, 1.6, 2.2], "#b"), el([0, 1.6, 1], [16, 14, 1.4], "#g"), el([0, 1.6, .4], [1.2, 14, 2], "#b"), el([14.8, 1.6, .4], [16, 14, 2], "#b")], 'translucent')
tex('cine_flute', lambda x, y: (214 + n(3), 198 + n(3), 164 + n(3)) if x % 4 in (1, 2) else ((166, 148, 114) if x % 4 == 0 else (188, 170, 136)))
piece('column', 'Fluted Column', {"f": 'cine_flute', "b": 'cine_m_brass'}, [el([2, 0, 2], [14, 16, 14], "#f"), el([4, 0, 1], [12, 16, 15], "#f"), el([1, 0, 4], [15, 16, 12], "#f")], stone=True)
piece('column_base', 'Fluted Column Base', {"f": 'cine_flute', "b": 'cine_m_brass', "m": 'cine_dado'}, [el([0, 0, 0], [16, 8, 16], "#m"), el([.5, 8, .5], [15.5, 10, 15.5], "#b"), el([2, 10, 2], [14, 16, 14], "#f"), el([4, 10, 1], [12, 16, 15], "#f"), el([1, 10, 4], [15, 16, 12], "#f")], stone=True)
piece('column_cap', 'Lit Column Capital', {"f": 'cine_flute', "b": 'cine_m_brass', "l": 'cine_m_amber'}, [el([2, 0, 2], [14, 5, 14], "#f"), el([1, 5, 1], [15, 6.5, 15], "#b"), el([.5, 6.5, .5], [15.5, 11, 15.5], "#l", shade=False), el([0, 11, 0], [16, 13, 16], "#b"), el([0, 13, 0], [16, 16, 16], "#f")], stone=True)
piece('lamp_rod', 'Lamp Rod', use('b'), [el([7.4, 0, 7.4], [8.6, 16, 8.6], "#b")], stone=True)
piece('star_lamp', 'Star Lamp', use('b', 'l'), [el([7.4, 8, 7.4], [8.6, 16, 8.6], "#b"), el([6, 6, 6], [10, 10, 10], "#b"), *[el(f_, t_, "#b") for f_, t_ in (([-2, 7.6, 7.6], [18, 8.4, 8.4]), ([7.6, -2, 7.6], [8.4, 8, 8.4]), ([7.6, 7.6, -2], [8.4, 8.4, 18]))],
      *[el([x - 1.3, y - 1.3, z - 1.3], [x + 1.3, y + 1.3, z + 1.3], "#l", shade=False) for x, y, z in ((-2, 8, 8), (18, 8, 8), (8, -2, 8), (8, 8, -2), (8, 8, 18), (2.5, 2.5, 8), (13.5, 13.5, 8), (13.5, 2.5, 8), (2.5, 13.5, 8), (8, 2.5, 2.5), (8, 13.5, 13.5), (8, 2.5, 13.5), (8, 13.5, 2.5))]], stone=True)

# =====================================================================================================================
# corridors and back of house
# =====================================================================================================================
tex('cine_service_floor', lambda x, y: (100 + n(5), 98 + n(5), 92 + n(5)) if rnd.random() > .05 else (76, 74, 70)); tex('cine_corridor_ceiling', lambda x, y: (120, 96, 70) if x in (0, 15) or y in (0, 15) else (176 + n(3), 158 + n(3), 124 + n(3)))
tb('service_floor', 'Service Floor', 'cine_service_floor', 'cine_service_ceiling', 'cine_service_floor')
tex('cine_service_ceiling', lambda x, y: (70, 68, 64) if y % 8 == 0 else (120 + n(4), 117 + n(4), 108 + n(4))); cube_c('service_ceiling', 'Service Ceiling')
tb('corridor_ceiling', 'Corridor Ceiling', 'cine_service_floor', 'cine_corridor_ceiling', 'cine_service_floor')
for off in (0, 1):
    tex('cine_corridor_lamp' + '_off' * off, lambda x, y: (120, 96, 70) if x in (0, 15) or y in (0, 15) else (((255, 222, 154) if not off else (142, 130, 104)) if math.hypot(x - 7.5, y - 7.5) < 4.4 else (tuple(v + n(5) for v in GOLD) if math.hypot(x - 7.5, y - 7.5) < 6 else (176 + n(3), 158 + n(3), 124 + n(3)))))
    tb('corridor_lamp' + '_off' * off, 'Corridor Lamp' + ' (Off)' * off, 'cine_service_floor', 'cine_corridor_lamp' + '_off' * off, 'cine_service_floor')
    cube_c('service_lamp' + '_off' * off, 'Service Lamp' + ' (Off)' * off, lambda x, y: ((250, 240, 206) if not off else (126, 122, 108)) if 5 <= x <= 10 and 1 <= y <= 14 and y % 5 else ((50, 50, 50) if 4 <= x <= 11 else (120 + n(4), 117 + n(4), 108 + n(4))))
def service(x, y):                                            # whitewashed brick, green gloss paint up to nowhere
    o = (y // 4 % 2) * 4
    if y % 4 == 3 or (x + o) % 8 == 7:
        return (124, 118, 104)
    q = random.Random((((x + o) % 16) // 8) * 17 + y // 4 * 5).randint(-8, 8)
    return (164 + q + n(3), 156 + q + n(3), 134 + q + n(3))
cube_c('service_wall', 'Whitewashed Brick', service)
tex('cine_service_edge', lambda x, y: ((214, 170, 40) if (x // 2) % 2 else (40, 38, 36)) if y < 2 else (92 + n(5), 90 + n(5), 84 + n(5)))
stairs('service_stairs', 'Service Stairs', 'cine_service_floor', 'cine_service_edge', 'cine_service_floor', True)
piece('darkroom_lamp', 'Darkroom Lamp', {"i": 'cine_m_iron', "r": 'cine_m_red'}, [el([6, 5, 15], [10, 12, 16], "#i"), el([7.2, 8, 12], [8.8, 9.4, 15], "#i"), el([5.6, 9.6, 10], [10.4, 11, 14.4], "#i"), el([6.2, 5, 10.6], [9.8, 9.6, 13.8], "#r", shade=False)], stone=True)
def door_tex(up):
    def f(x, y):
        if x in (0, 15) or (up and y == 0) or (not up and y == 15):
            return (46, 20, 22)
        if up:
            q = math.hypot(x - 7.5, y - 7.5)
            if q < 3.2:
                return (150 + (x + y) * 3, 170 + (x + y) * 3, 172 + (x + y) * 3)
            if q < 4.6:
                return tuple(v + n(6) for v in GOLD)
        if not up and 10 <= y <= 14:
            return tuple(v + n(6) for v in GOLD)
        if (x - 3) % 5 == 0 and y % 5 == 2:
            return tuple(v + n(6) for v in GOLD)
        return tuple(v + n(4) - ((x + y) % 5 == 0) * 18 for v in (132, 34, 38))
    return f
DV = json.loads(jar.read('assets/minecraft/blockstates/dark_oak_door.json').decode())
tex('cine_door_top', door_tex(True)); tex('cine_door_bottom', door_tex(False))
for half in ('bottom', 'top'):
    for h_ in ('left', 'left_open', 'right', 'right_open'):
        w(f'{M}/cine_door_{half}_{h_}.json', {"parent": f"minecraft:block/door_{half}_{h_}", "textures": {"bottom": b('cine_door_bottom'), "top": b('cine_door_top')}})
w(f'{A}/blockstates/cine_door.json', json.loads(json.dumps(DV).replace('minecraft:block/dark_oak_door', b('cine_door'))))
im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); im.paste(Image.open(f'{T}/cine_door_top.png'), (8, 0)); im.paste(Image.open(f'{T}/cine_door_bottom.png'), (8, 16)); im.save(f'{IT}/cine_door.png')
w(f'{A}/models/item/cine_door.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + "item/cine_door"}}); note('door', 'Padded Cinema Door', False)
piece('projection_window', 'Projection Window', {"g": 'cine_m_glass', "i": 'cine_m_iron'}, [el([0, 0, 6], [16, 1, 10], "#i"), el([0, 15, 6], [16, 16, 10], "#i"), el([0, 1, 6], [1, 15, 10], "#i"), el([15, 1, 6], [16, 15, 10], "#i"), el([1, 1, 7.6], [15, 15, 8.4], "#g")], 'translucent', True)
def reel(x, y):
    q = math.hypot(x - 7.5, y - 7.5); a = math.atan2(y - 7.5, x - 7.5)
    if q > 7.6:
        return (0, 0, 0, 0)
    if q > 6.6 or q < 1.6:
        return (164 + n(5), 166 + n(5), 170 + n(5))
    for k in range(5):
        if math.hypot(x - 7.5 - 4.1 * math.cos(k * 2 * math.pi / 5), y - 7.5 - 4.1 * math.sin(k * 2 * math.pi / 5)) < 1.8:
            return (34, 28, 26)
    return (118 + n(4), 120 + n(4), 124 + n(4))
tex('cine_reel', reel); tex('cine_m_green', lambda x, y: tuple(v + n(3) for v in (70, 92, 84)))
PJ = {"i": 'cine_m_iron', "s": 'cine_m_steel', "d": 'cine_m_dark', "g": 'cine_m_green', "r": 'cine_reel', "l": 'cine_m_light', "x": 'cine_m_dead', "b": 'cine_m_brass'}
model('cine_projector_35mm', PJ, [el([3, 0, 2], [13, 2, 15], "#d"), el([5, 2, 5], [11, 9, 12], "#g"), el([4, 9, 3], [12, 12, 14], "#g"), el([11, 3, 7], [11.4, 6, 10], "#b"), el([4, 12, 1], [12, 16, 15], "#g"), el([3.4, 4, 6], [4, 12, 14], "#r", faces=('east', 'west'), uv={"east": FULL, "west": FULL}),
      el([2.4, 3, 5], [5, 13, 15], "#d", faces=('north', 'south', 'up', 'down'))], 'cutout')
for lit in (0, 1):
    model('cine_projector_35mm_top' + ('' if lit else '_off'), PJ, [el([4, 0, 3], [12, 8, 15], "#g"), el([6, 2.6, -1], [10, 6.6, 3], "#s"), el([6.6, 3.2, -1.3], [9.4, 6, -1], "#l" if lit else "#x", shade=False), el([12, 1, 5], [13, 7, 12], "#s"), el([13, 3, 7], [13.4, 5, 9], "#b"), el([6, 8, 9], [10, 12, 15], "#s"), el([7, 12, 11], [9, 16, 13], "#d"),
          el([7.7, 8, 0], [8.3, 18, 10], "#r", faces=('east', 'west'), uv={"east": FULL, "west": FULL}), el([7.4, 12, 4], [8.6, 14, 6], "#d"), *([el([12.05, 5.4, 12.2], [12.3, 6.2, 13], "#l", shade=False)] if lit else [])], 'cutout')
states('cine_projector_35mm', [(f"lit={l_},upper={u_}", 'cine_projector_35mm' if u_ == 'false' else 'cine_projector_35mm_top' + ('' if l_ == 'true' else '_off')) for l_ in ('true', 'false') for u_ in ('true', 'false')]); item('cine_projector_35mm', 'cine_projector_35mm_top'); note('projector_35mm', '35 mm Projector', True)
im = Image.new('RGBA', (32, 32), (52, 50, 50, 255)); d = ImageDraw.Draw(im)
for r_ in range(2):
    d.rectangle([0, r_ * 16 + 14, 31, r_ * 16 + 15], fill=(112, 114, 118, 255)); x = 1
    while x < 28:
        k = rnd.choice((3, 3, 4)); c_ = rnd.choice(((168, 170, 174), (150, 152, 156), (176, 138, 66), (120, 60, 52), (132, 134, 138)))
        if rnd.random() < .85:
            t_ = r_ * 16 + rnd.choice((2, 3, 4)); d.rectangle([x, t_, x + k - 1, r_ * 16 + 13], fill=(*c_, 255)); d.line([x, t_, x, r_ * 16 + 13], fill=tuple(int(v * .6) for v in c_) + (255,)); d.rectangle([x + 1, r_ * 16 + 7, x + k - 1, r_ * 16 + 9], fill=(232, 224, 200, 255))
        x += k
im.save(f'{T}/cine_film_shelf_front.png')
piece('film_shelf', 'Film Shelf', {"f": 'cine_film_shelf_front', "i": 'cine_m_iron'}, [el([0, 0, 7], [16, 16, 16], "#i", per={"north": "#f"}, uv={"north": FULL})], stone=True)
piece('rewind_bench', 'Rewind Bench', {**PJ, "w": 'cine_m_wood'}, [el([0, 9, 2], [16, 10.5, 16], "#w"), *[el([x, 0, z], [x + 1.4, 9, z + 1.4], "#i") for x in (.6, 14) for z in (2.6, 14)], el([0.6, 3, 3], [15.4, 4, 15.4], "#w"), *[e for x in (4, 12) for e in (el([x - .7, 10.5, 8.5], [x + .7, 16, 10], "#i"), el([x - 3.9, 9.8, 8.2], [x + 3.9, 17.6, 8.4], "#r", faces=('north', 'south'), uv={"north": FULL, "south": FULL}))], el([6.6, 10.5, 9], [9.4, 12.5, 12], "#s")], 'cutout')
tex('cine_can_top', lambda x, y: (0, 0, 0, 0) if math.hypot(x - 7.5, y - 7.5) > 7.9 else ((110, 112, 116) if math.hypot(x - 7.5, y - 7.5) > 6.6 else ((232, 224, 200) if 5 <= x <= 10 and 6 <= y <= 9 else (164 + n(5), 166 + n(5), 170 + n(5)))))
tex('cine_can_side', lambda x, y: (110, 112, 116) if y % 4 == 0 else (164 + n(5), 166 + n(5), 170 + n(5)))
def can(x, z, y, r_):
    return [el([x - r_, y, z - r_ * .42], [x + r_, y + 2, z + r_ * .42], "#s"), el([x - r_ * .42, y, z - r_], [x + r_ * .42, y + 2, z + r_], "#s"), el([x - r_ * .74, y, z - r_ * .74], [x + r_ * .74, y + 2.01, z + r_ * .74], "#s"), el([x - r_, y + 2.05, z - r_], [x + r_, y + 2.06, z + r_], "#t", faces=('up',), uv={"up": FULL})]
piece('film_cans', 'Film Cans', {"s": 'cine_can_side', "t": 'cine_can_top'}, [e for k, (x, z) in enumerate(((8, 8), (8.6, 7.4), (7.4, 8.3), (8.2, 8.2), (7.6, 7.6))) for e in can(x, z, k * 2, 5.6)] + can(12, 12.4, 0, 3), 'cutout', True)
im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
for k in range(7):
    cx, cy, r_ = rnd.randint(9, 22), rnd.randint(9, 22), rnd.randint(4, 9); d.arc([cx - r_, cy - r_ * .8, cx + r_, cy + r_ * .8], rnd.randint(0, 180), rnd.randint(260, 420), fill=(38, 26, 20, 255), width=2)
for _ in range(60):
    x, y = rnd.randrange(32), rnd.randrange(32)
    if im.getpixel((x, y))[3]:
        im.putpixel((x, y), (150, 120, 84, 255))
im.save(f'{T}/cine_loose_film.png')
piece('loose_film', 'Loose Film', {"f": 'cine_loose_film'}, [el([0, .1 + k, 0], [16, .2 + k, 16], "#f", faces=('up', 'down'), rot={"origin": [8, .2, 8], "axis": "y", "angle": a_}, uv={"up": FULL, "down": FULL}) for k, a_ in ((0, 0), (.8, 45), (1.6, -22.5))], 'cutout')

# =====================================================================================================================
# halls
# =====================================================================================================================
cube_c('screen_sepia', 'Screen (Silent Film)', lambda x, y: tuple(v + n(9) for v in ((206, 178, 126) if rnd.random() > .02 else (90, 70, 44))), False)
def bright(name):
    m = json.load(open(f'{M}/{name}.json')); m['elements'] = [dict(el([0, 0, 0], [16, 16, 16], '#all', shade=False), forge_data={"block_light": 15, "sky_light": 15})]; m['parent'] = 'minecraft:block/block'; m['textures'].setdefault('particle', m['textures']['all']); w(f'{M}/{name}.json', m)
cube_c('screen_grey', 'Screen (Film Leader, Edge)', lambda x, y: tuple(v + n(5) for v in (176, 176, 168)), False); bright('cine_screen_grey'); bright('cine_screen_sepia')
L_ = Image.new('RGB', (128, 128), (176, 176, 168)); d = ImageDraw.Draw(L_)
d.pieslice([8, 8, 120, 120], -90, 24, fill=(140, 140, 132)); d.line([8, 64, 120, 64], fill=(40, 40, 40)); d.line([64, 8, 64, 120], fill=(40, 40, 40))
for r_ in (56, 44):
    d.ellipse([64 - r_, 64 - r_, 64 + r_, 64 + r_], outline=(34, 34, 34), width=2)
d.text((64, 64), "3", font=ImageFont.truetype(FONT, 72), fill=(20, 20, 20), anchor='mm')
for k in range(26):
    x = rnd.randrange(128); y = rnd.randrange(128); d.line([x, y, x + rnd.randint(-1, 1), y + rnd.randint(2, 14)], fill=(120, 120, 114))
for t in range(64):
    x, y = t % 8 * 16, t // 8 * 16; q = L_.crop((x, y, x + 16, y + 16)).convert('RGBA'); px = q.load()
    for i in range(16):
        for j in range(16):
            v = n(5); px[i, j] = cl((*[c_ + v for c_ in px[i, j][:3]], 255))
    q.save(f'{T}/cine_leader_{t}.png'); w(f'{M}/cine_leader_{t}.json', {"parent": "minecraft:block/block", "textures": {"f": b(f'cine_leader_{t}'), "s": b('cine_screen_grey'), "particle": b('cine_screen_grey')}, "elements": [dict(el([0, 0, 0], [16, 16, 16], '#s', per={"north": "#f"}, shade=False), forge_data={"block_light": 15, "sky_light": 15})]})
states('cine_screen_leader', [(f"tile={t}", f'cine_leader_{t}') for t in range(64)]); item('cine_screen_leader', 'cine_leader_27'); note('screen_leader', 'Screen (Film Leader)', False)
def velvet(hem, val=False):
    def f(x, y):
        if val:
            y_ = 12 + 3 * math.sin(x / 16 * math.pi)
            if y > y_ + 1:
                return (0, 0, 0, 0)
            if y > y_ - 2:
                return tuple(v + n(10) for v in ((226, 180, 92) if x % 2 else (176, 130, 54)))
        if hem and y > 12:
            return tuple(v + n(8) for v in ((226, 180, 92) if (x % 2 or y == 13) else (150, 108, 44)))
        k = .72 + .36 * math.sin((x + .5) / 16 * math.pi * 4)
        return (170 * k + n(3), 30 * k + n(3), 36 * k + n(2))
    return f
tex('cine_curtain', velvet(False)); tex('cine_curtain_hem', velvet(True)); tex('cine_valance', velvet(False, True))
def folds(t):
    return [el([0, 0, 9], [16, 16, 11], t), *[el([x, 0, 7], [x + 4, 16, 13], t) for x in (0, 8)]]
piece('curtain', 'Velvet Stage Curtain', {"c": 'cine_curtain'}, folds("#c")); piece('curtain_hem', 'Stage Curtain Hem', {"c": 'cine_curtain_hem'}, folds("#c"))
piece('valance', 'Curtain Valance', {"c": 'cine_valance'}, [el([0, 0, 7], [16, 16, 7.5], "#c", faces=('north', 'south'), uv={"north": FULL, "south": FULL}), el([0, 0, 11], [16, 16, 11.5], "#c", faces=('north', 'south'), uv={"north": FULL, "south": FULL})], 'cutout')
cube_c('gold_fluting', 'Gold Fluting', lambda x, y: (236, 194, 112) if x % 4 == 1 else ((140, 98, 40) if x % 4 == 3 else tuple(v + n(5) for v in GOLD)))
def orn(x, y):                                                # a rosette in a frame, own ornament
    e = min(x, y, 15 - x, 15 - y); q = math.hypot(x - 7.5, y - 7.5); a = math.atan2(y - 7.5, x - 7.5)
    if e == 0:
        return (128, 90, 36)
    if e == 1:
        return (232, 190, 108)
    if q < 1.6:
        return (244, 208, 130)
    if q < 2.6 + 2.6 * abs(math.cos(a * 3)):
        return tuple(v + 16 + n(5) for v in GOLD)
    return (150 + n(5), 40 + n(3), 40 + n(3)) if q < 6.2 else tuple(v * .82 + n(5) for v in GOLD)
cube_c('gold_ornament', 'Gold Ornament', orn)
def box_front(x, y):
    e = min(x, 15 - x, y - 4, 15 - y)
    if y < 3:
        return (164 + n(5), 28 + n(4), 34 + n(4))
    if y == 3 or e == 0:
        return (232, 190, 108)
    if e == 1:
        return (140, 98, 40)
    q = math.hypot(x - 7.5, (y - 9.5) * 1.3)
    return tuple(v + n(5) for v in GOLD) if q < 3 or abs(q - 5) < .7 else (206 + n(3), 188 + n(3), 150 + n(3))
tex('cine_box_front', box_front)
piece('box_parapet', 'Box Parapet', {"f": 'cine_box_front', "v": 'cine_m_velvet', "b": 'cine_m_brass'}, [el([0, 0, 1], [16, 12, 5], "#f", per={"up": "#v"}, uv={"north": [0, 4, 16, 16], "south": [0, 4, 16, 16]}), el([0, 12, 0], [16, 15, 6], "#v"), el([0, 0, .4], [16, 1.4, 5.4], "#b")])
tex('cine_speaker', lambda x, y: (26, 24, 24) if (x + y) % 2 and 1 < x < 14 and 1 < y < 14 else (64, 56, 50)); piece('speaker', 'Hall Loudspeaker', {"f": 'cine_speaker', "w": 'cine_m_wood'}, [el([3.5, 2, 10], [12.5, 14, 16], "#w", per={"north": "#f"}, uv={"north": FULL})])
for off in (0, 1):
    t_ = 'cine_m_dead' if off else 'cine_m_amber'
    piece('wall_light' + '_off' * off, 'Hall Wall Light' + ' (Off)' * off, {"b": 'cine_m_brass', "l": t_}, [el([5, 3, 15], [11, 13, 16], "#b"), el([5.5, 5, 11.5], [10.5, 7, 15], "#b"), el([6, 7, 12], [10, 12, 15], "#l", shade=bool(off)), el([6, 3.6, 12], [10, 5, 15], "#l", shade=bool(off))], stone=True)
    piece('fan_light' + '_off' * off, 'Fan Light' + ' (Off)' * off, {"b": 'cine_m_brass', "l": t_}, [el([6.4, 1, 13], [9.6, 4, 16], "#b"), el([7, 4, 13.6], [9, 15.5, 15.6], "#l", shade=bool(off)), *[el([x, 4, 14], [x + 1.7, h_, 15.4], "#l", shade=bool(off)) for x, h_ in ((5, 13.5), (9.3, 13.5), (3, 11), (11.3, 11), (1, 8), (13.3, 8))], *[el([x, 3.4, 13.7], [x + .3, h_, 15.7], "#b") for x, h_ in ((6.7, 14), (9, 14), (4.7, 11.6), (11, 11.6), (2.7, 9), (13, 9))], el([1, 3, 13.4], [15, 4, 15.8], "#b")], stone=True)
tex('cine_keys', lambda x, y: (30, 26, 26) if y in (0, 5, 10, 15) else ((236, 230, 212) if x % 2 or y % 5 > 2 else (28, 26, 26))); tex('cine_stops', lambda x, y: (250, 210, 120) if y % 4 == 2 and x % 3 == 1 else (112 + n(4), 66 + n(4), 40 + n(4)))
piece('organ', 'Cinema Organ', {"w": 'cine_m_wood', "k": 'cine_keys', "s": 'cine_stops', "b": 'cine_m_brass', "l": 'cine_m_amber'}, [el([0, 0, 5], [16, 9, 16], "#w"), el([1, 9, 3], [15, 10, 10], "#k", uv={"up": FULL}), el([1.6, 10, 5.5], [14.4, 11, 11], "#k", uv={"up": FULL}), el([0, 9, 10], [16, 16, 16], "#w", per={"north": "#s"}), el([0, 9, 4], [1, 14, 10], "#l", shade=False), el([15, 9, 4], [16, 14, 10], "#l", shade=False), el([5, 16, 11], [11, 18, 12], "#b")])
tex('cine_stage_boards', lambda x, y: (54, 34, 22) if y % 4 == 3 or (x + (y // 4) * 5) % 16 == 0 else tuple(v + math.sin(y * 1.9 + math.sin(x * .3)) * 5 + n(3) for v in (124, 82, 52))); cube_c('stage_boards', 'Stage Boards', None, False)
st = [(rnd.randrange(32), rnd.randrange(32), rnd.random()) for _ in range(13)]
tex('cine_star_ceiling', lambda x, y: next(((255, 244, 206) if q > .4 else (176, 186, 220) for a, c_, q in st if a == x and c_ == y), (26 + y // 8 + n(1), 32 + y // 8 + n(1), 66 + y // 6 + n(2))), 32); cube_c('star_ceiling', 'Starry Ceiling')
SC = {0: (150, 40, 52), 1: (172, 36, 34), 2: (56, 76, 138), 3: (54, 112, 94)}
for k, c_ in SC.items():
    tex(f'cine_seat_{k}', lambda x, y: tuple(v * (.72 if x in (0, 15) or y == 15 else 1.08 if x % 5 == 2 else 1) + n(5) for v in c_)); tex(f'cine_seat_{k}_torn', lambda x, y: (206, 190, 150) if (x - y) % 13 in (0, 1) and 3 < x < 12 or rnd.random() < .05 else tuple(v * .8 + n(6) for v in c_))
def seat(k, st_):
    X = {"c": f'cine_seat_{k}', "t": f'cine_seat_{k}_torn', "d": 'cine_m_dark', "w": 'cine_m_wood', "s": 'cine_m_sheet', "b": 'cine_m_brass'}
    arms = [el([0, 0, 6], [1.6, 9, 13], "#d"), el([14.4, 0, 6], [16, 9, 13], "#d"), el([-.1, 9, 3.6], [1.9, 10.4, 13], "#w"), el([14.1, 9, 3.6], [16.1, 10.4, 13], "#w")]
    back = [el([2, 6, 11.4], [14, 17, 13.4], "#c"), el([1.8, 5, 13.4], [14.2, 17.6, 14.4], "#w"), el([3, 15.4, 10.8], [13, 18, 13], "#c")]
    if st_ == 0:
        return X, arms + back + [el([2, 5, 2.6], [14, 8, 11.6], "#c"), el([2.6, 4, 3.4], [13.4, 5, 11], "#d")]
    if st_ == 1:
        return X, arms + back + [el([2, 5.4, 8.4], [14, 13.6, 11.2], "#c"), el([2.6, 6, 7.6], [13.4, 13, 8.4], "#w")]
    if st_ == 2:
        return X, [arms[0], arms[2], el([14.4, 0, 6], [16, 6, 13], "#d"), el([2, 6, 11.4], [14, 13, 13.4], "#t"), el([1.8, 5, 13.4], [14.2, 14, 14.4], "#w"), el([2, 1.6, 2], [14, 4.4, 11], "#t", rot={"origin": [8, 3, 11], "axis": "x", "angle": 22.5})]
    return X, [el([-.2, 0, 3], [16.2, 11, 14.6], "#s"), el([.6, 11, 9.6], [15.4, 18, 14.6], "#s"), el([.4, 0, 2.4], [6, 9.6, 3], "#s"), el([8, 0, 2.2], [14, 9.8, 3], "#s")]
for k in SC:
    for st_ in range(4):
        X, E_ = seat(k, st_); model(f'cine_seat_{k}_{st_}', X, E_)
states('cine_seat', [(f"color={k},state={q}", f'cine_seat_{k}_{q}') for k in SC for q in range(4)]); item('cine_seat', 'cine_seat_1_0'); note('seat', 'Cinema Seat (Palace)', False)

# =====================================================================================================================
# furniture and signs
# =====================================================================================================================
piece('bench', 'Velvet Bench', {"v": 'cine_m_velvet', "b": 'cine_m_brass', "d": 'cine_m_dark'}, [el([0, 3, 3], [16, 8, 13], "#v"), el([0, 8, 12.4], [16, 15, 15.4], "#v"), el([0, 2, 3.4], [16, 3, 15], "#b"), *[el([x, 0, z], [x + 1.4, 2, z + 1.4], "#d") for x in (1, 13.6) for z in (4, 13)], *[el([x, 11, 12.2], [x + .8, 11.8, 12.5], "#b") for x in (3.6, 11.6)]])
piece('ashtray', 'Standing Ashtray', use('b', 'd', 's'), [el([5, 0, 5], [11, 1, 11], "#b"), el([7.3, 1, 7.3], [8.7, 9, 8.7], "#b"), el([5, 9, 5], [11, 11.4, 11], "#b"), el([5.8, 11.4, 5.8], [10.2, 11.6, 10.2], "#d"), el([7, 11.5, 6], [7.6, 12.1, 9], "#s")], stone=True)
tex('cine_table_top', lambda x, y: tuple(v + n(5) for v in GOLD) if min(x, y, 15 - x, 15 - y) == 0 else (tuple(v + n(3) for v in (44, 98, 84)) if abs(x - 7.5) + abs(y - 7.5) < 5 else (214 + n(3), 200 + n(3), 172 + n(3))))
piece('cafe_table', 'Café Table', {"t": 'cine_table_top', "b": 'cine_m_brass', "c": 'cine_m_sheet', "d": 'cine_m_dark'}, [el([1, 11, 1], [15, 12.4, 15], "#b", per={"up": "#t"}, uv={"up": FULL}), el([7, 1, 7], [9, 11, 9], "#d"), el([4, 0, 4], [12, 1, 12], "#d"), el([4, 12.4, 5], [6.4, 14.2, 7.4], "#c"), el([3.4, 12.4, 4.4], [7, 12.7, 8], "#c"), el([10, 12.4, 9], [11.4, 15, 10.4], "#b")], stone=True)
tex('cine_bar_front', lambda x, y: tuple(v + n(5) for v in GOLD) if y in (1, 14) or x == 7 or x == 8 else ((40, 24, 18) if x in (0, 15) else tuple(v + n(3) for v in ((44, 98, 84) if abs(x - 7.5) + abs(y - 7.5) < 6 else (104, 62, 40)))))
piece('bar_counter', 'Tea Room Bar', {"f": 'cine_bar_front', "w": 'cine_m_wood', "m": 'cine_marble_panel', "b": 'cine_m_brass'}, [el([0, 0, 2], [16, 14, 15], "#w", per={"north": "#f"}, uv={"north": FULL}), el([0, 14, 0], [16, 16, 16], "#m"), el([0, 3, .4], [16, 4, 1.4], "#b")])
im = Image.new('RGBA', (32, 32), (62, 40, 28, 255)); d = ImageDraw.Draw(im)
for r_ in range(2):
    d.rectangle([0, r_ * 16 + 14, 31, r_ * 16 + 15], fill=(132, 84, 52, 255))
    for k in range(6):
        if rnd.random() < .9:
            x = 1 + k * 5; c_ = rnd.choice(((60, 110, 70), (150, 90, 40), (180, 180, 170), (110, 40, 44), (70, 90, 130))); d.rectangle([x, r_ * 16 + 6, x + 2, r_ * 16 + 13], fill=(*c_, 255)); d.line([x + 1, r_ * 16 + 2, x + 1, r_ * 16 + 6], fill=(*c_, 255)); d.rectangle([x, r_ * 16 + 9, x + 2, r_ * 16 + 11], fill=(226, 216, 188, 255))
im.save(f'{T}/cine_bottles.png'); piece('bottle_shelf', 'Bottle Shelf', {"f": 'cine_bottles', "w": 'cine_m_wood'}, [el([0, 0, 9], [16, 16, 16], "#w", per={"north": "#f"}, uv={"north": FULL})])
im = Image.new('RGBA', (32, 32), (176, 136, 88, 255)); d = ImageDraw.Draw(im); [im.putpixel((x, y), cl((176 + n(6), 136 + n(6), 88 + n(5), 255))) for x in range(32) for y in range(32)]; d.fontmode = '1'
for i, q in enumerate(('LOST', '+', 'FOUND')):
    d.text((16, 9 + i * 7), q, font=ImageFont.truetype(COND, 9), fill=(110, 30, 28, 255), anchor='mm')
im.save(f'{T}/cine_lost_front.png'); flat('cine_card', (176, 136, 88), 6); flat('cine_card_in', (70, 50, 32), 5)
piece('lost_and_found_box', 'Lost and Found Box', {"f": 'cine_lost_front', "c": 'cine_card', "i": 'cine_card_in', "v": 'cine_m_velvet', "s": 'cine_m_sheet', "g": 'cine_m_green'}, [el([1, 0, 2], [15, 11, 14], "#c", per={"north": "#f", "up": "#i"}, uv={"north": FULL}), el([1, 11, 1], [15, 11.6, 2.4], "#c", rot={"origin": [8, 11, 2], "axis": "x", "angle": 22.5}), el([1, 11, 13.6], [15, 14, 14], "#c"), el([3, 10, 4], [7, 13, 9], "#v"), el([8, 10, 5], [13, 12.4, 11], "#s"), el([5, 10, 9], [9, 12, 12], "#g")])
TEXTS = ['STALLS', 'BALCONY', 'CIRCLE', 'BOXES', 'STAFF ONLY', 'RESTROOMS', 'ARCADE', 'PALACE 1931']
for t, s_ in enumerate(TEXTS):
    im = Image.new('RGBA', (64, 32), (30, 26, 28, 255)); d = ImageDraw.Draw(im); d.rectangle([1, 1, 62, 30], outline=(*GOLD, 255)); d.rectangle([3, 3, 60, 28], fill=(108, 26, 32, 255) if t != 4 else (34, 34, 36, 255)); d.fontmode = '1'
    size = 17; F_ = FONT if t == 4 else SERIF
    while ImageFont.truetype(F_, size).getlength(s_) > 54:
        size -= 1
    d.text((32, 16), s_, font=ImageFont.truetype(F_, size), fill=(255, 226, 158, 255) if t != 4 else (236, 220, 80, 255), anchor='mm'); im.save(f'{T}/cine_sign_{t}.png')
    model(f'cine_sign_{t}', {"f": f'cine_sign_{t}', "b": 'cine_m_brass'}, [el([0, 4, 14.6], [16, 12, 16], "#b", per={"north": "#f"}, uv={"north": FULL}, shade=False)])
states('cine_sign', [(f"text={t}", f'cine_sign_{t}') for t in range(8)]); item('cine_sign', 'cine_sign_0'); note('sign', 'Cinema Sign', True)

# =====================================================================================================================
# lang, loot, tags, biome
# =====================================================================================================================
L = f'{A}/lang/en_us.json'; lang = json.load(open(L)); lang.update({'block.office_rooms.cine_' + k: v for k, v in NAMES.items()}); lang['biome.office_rooms.grand_cinema'] = 'The Abandoned Cinema'
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
w(f'{D}/worldgen/biome/grand_cinema.json', {"has_precipitation": False, "temperature": 0.7, "downfall": 0.0, "effects": {"fog_color": 0x1C1210, "sky_color": 0x1C1210, "water_color": 0x3F5F5A, "water_fog_color": 0x1B2A28}, "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})
for q in NAMES:
    e = {"type": "minecraft:item", "name": O + C + q}
    cond = {'door': {"half": "lower"}, 'projector_35mm': {"upper": "false"}}.get(q)
    if cond:
        e["conditions"] = [{"condition": "minecraft:block_state_property", "block": O + C + q, "properties": cond}]
    w(f'{D}/loot_tables/blocks/{C}{q}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [e], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for tool, names in (('pickaxe', [q for q in NAMES if q in STONE]), ('axe', [q for q in NAMES if q not in STONE])):
    p = f'{R}/data/minecraft/tags/blocks/mineable/{tool}.json'; t = json.load(open(p)); t["values"] += [O + C + q for q in names if O + C + q not in t["values"]]; w(p, t)
print('0.55.0 assets ok:', len(NAMES), 'blocks')
