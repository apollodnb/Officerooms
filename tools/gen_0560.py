"""0.56.0: the rebuilt mall: polished floors, storefronts, neon, escalator panels, department stores, dummies, carousel,
cameras. Own designs throughout (no foreign assets). Run: python3 tools/gen_0560.py (uses the helpers of gen_0550.py)"""
import os
HERE = os.path.dirname(os.path.abspath(__file__))
exec(open(os.path.join(HERE, 'gen_0550.py')).read().split('GOLD = (')[0].replace('__file__', repr(os.path.join(HERE, 'gen_0550.py'))))
rnd = random.Random(1560)
C = 'galleria_'
NAMES.clear(); STONE.clear()
CREAM, TERRA, TEAL, PINK, BROWN = (222, 206, 176), (186, 98, 66), (58, 150, 146), (226, 104, 150), (92, 62, 46)
CEIL = 'mall_ceiling'

# =====================================================================================================================
# floors and walls
# =====================================================================================================================
def polished(c, vein=16):
    def f(x, y):
        if x == 15 or y == 15:
            return tuple(v * .8 for v in c)
        if x == 0 or y == 0:
            return tuple(min(255, v + 14) for v in c)
        k = 9 if abs(((x * 2 + y * 3 + int(3 * math.sin(y * .7))) % vein) - vein / 2) < .8 else 0
        return tuple(v + k + n(2) for v in c)
    return f
tex('galleria_edge_side', lambda x, y: (236, 238, 238) if y in (1, 2) else ((92, 96, 98) if y in (0, 15) else (168 + n(4), 172 + n(4), 174 + n(4))))
for nm, lb, c in (('floor_cream', 'Cream Mall Floor', CREAM), ('floor_terracotta', 'Terracotta Mall Floor', TERRA), ('floor_teal', 'Teal Mall Floor', TEAL)):
    tex(C + nm, polished(c)); tb(nm, lb, C + nm, CEIL, 'galleria_edge_side')
crack = [(3, 2), (4, 3), (5, 4), (5, 5), (6, 6), (7, 7), (7, 8), (8, 9), (9, 9), (10, 10), (6, 8), (5, 9), (4, 10), (11, 11), (12, 11), (8, 6), (9, 5), (10, 5)]
pf = polished(CREAM); tex('galleria_floor_cracked', lambda x, y: (120, 104, 86) if (x, y) in crack else pf(x, y)); tb('floor_cracked', 'Cracked Mall Floor', 'galleria_floor_cracked', CEIL, 'galleria_edge_side')
tex('galleria_gallery_edge', lambda x, y: (176, 180, 182) if x in (0, 15) or y in (0, 15) else polished((206, 196, 176))(x, y)); tb('gallery_edge', 'Gallery Edge (Chrome)', 'galleria_gallery_edge', CEIL, 'galleria_edge_side')
cube_c('plaster', 'Mall Plaster', lambda x, y: (214 + n(3), 202 + n(3), 180 + n(3)) if (x * 7 + y * 3) % 29 else (200, 188, 166))
cube_c('pilaster', 'Mall Pilaster', lambda x, y: (150, 132, 110) if x in (0, 15) else ((238, 228, 208) if x in (1, 5, 10) else ((196, 182, 158) if x in (4, 9, 14) else (222 + n(2), 210 + n(2), 188 + n(2)))))
cube_c('cornice', 'Mall Cornice', lambda x, y: [(240, 232, 214), (224, 212, 190), (150, 132, 110), (212, 200, 178), (228, 216, 194), (228, 216, 194), (206, 194, 170), (150, 132, 110), (58, 150, 146), (58, 150, 146), (42, 116, 114), (206, 194, 170), (228, 216, 194), (212, 200, 178), (150, 132, 110), (120, 104, 86)][y])
for nm, c in (('brown', BROWN), ('teal', (36, 104, 104)), ('rose', (168, 74, 98)), ('mustard', (188, 136, 48))):
    cube_c('fascia_' + nm, nm.title() + ' Storefront Fascia', lambda x, y, c=c: tuple(v * .7 for v in c) if y % 4 == 3 else tuple(v * (1.12 if y % 4 == 0 else 1) + n(3) for v in c))
def neon(c, on):
    def f(x, y):
        if 6 <= y <= 9:
            return tuple(min(255, v * .45 + 150) for v in c) if y in (7, 8) and on else (c if on else tuple(v * .28 + 60 for v in c))
        if y in (4, 5, 10, 11):
            return tuple(v * .55 + 30 for v in c) if on else (88, 90, 92)
        return (tuple(int(v * .3) + 26 for v in c) if on else (150 + n(3), 154 + n(3), 156 + n(3))) if y not in (0, 15) else (44, 46, 48)
    return f
cube_c('neon_teal', 'Teal Neon Band', neon((70, 230, 220), True)); cube_c('neon_pink', 'Pink Neon Band', neon((255, 96, 170), True)); cube_c('neon_off', 'Dead Neon Band', neon((160, 150, 160), False))
def bright(name):
    m = json.load(open(f'{M}/{name}.json')); m['elements'] = [dict(el([0, 0, 0], [16, 16, 16], '#all'), forge_data={"block_light": 15, "sky_light": 15})]; m['parent'] = 'minecraft:block/block'; m['textures'].setdefault('particle', m['textures']['all']); w(f'{M}/{name}.json', m)
bright('galleria_neon_teal'); bright('galleria_neon_pink')
cube_c('roof_rib', 'Roof Rib', lambda x, y: (226, 228, 226) if x in (2, 13) or y in (2, 13) else ((108, 112, 112) if x in (0, 15) or y in (0, 15) else ((90, 94, 94) if (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)) else (188 + n(3), 192 + n(3), 190 + n(3)))))
cube_c('escalator_panel', 'Escalator Panel', lambda x, y: (150, 154, 156) if y == 15 or x == 0 else ((216, 220, 220) if y == 0 else ((TEAL if y in (7, 8) else (184 + n(2) + (x * 5 % 7), 188 + n(2) + (x * 5 % 7), 190 + n(2) + (x * 5 % 7))))))
stone_f = polished((206, 190, 162), 12); cube_c('stone_block', 'Mall Stone', stone_f)
tex('galleria_stone_side', lambda x, y: (240, 230, 208) if y == 0 else ((150, 134, 110) if y == 1 else (190 + n(4), 174 + n(4), 146 + n(4)))); stairs('stone_stairs', 'Mall Stone Stairs', 'galleria_stone_block', 'galleria_stone_side', 'galleria_stone_block', True)

# =====================================================================================================================
# department stores
# =====================================================================================================================
def damask(base, tone):
    def f(x, y):
        best = tuple(v + n(2) for v in base)
        for cx, cy in ((16, 16), (0, 0), (32, 0), (0, 32), (32, 32)):
            dx, dy = abs(x + .5 - cx), y + .5 - cy
            if dx < 5 * max(0, 1 - abs(dy) / 10) or abs(math.hypot(dx - 7, dy - 4) - 3) < .8:
                best = tuple(v + n(2) for v in tone)
        return best
    return f
cube_c('store_wall_rose', 'Rose Store Wall', damask((214, 164, 160), (228, 186, 178)), False, 32)
cube_c('store_wall_walnut', 'Walnut Store Wall', lambda x, y: (52, 32, 22) if x == 0 or y == 15 else tuple(v + math.sin(x * 1.7 + math.sin(y * .3 + x)) * 7 + n(2) for v in ((124, 80, 50) if y > 1 else (150, 100, 66))), False)
cube_c('store_wall_navy', 'Navy Store Wall', damask((48, 58, 96), (62, 74, 120)), False, 32)
cube_c('store_wall_green', 'Green Store Wall', lambda x, y: (196, 206, 176) if x % 8 < 4 else (150, 176, 138) if x % 8 not in (4, 7) else (216, 222, 198), False)
def parq(x, y):
    q = (x // 8 + y // 8) % 2; a, b_ = (x % 8, y) if q else (y % 8, x)
    return (118, 76, 46) if a % 4 == 3 or b_ % 8 == 7 else tuple(v + math.sin(b_ * 1.3 + a) * 5 + n(3) for v in (176, 124, 78))
tex('galleria_store_parquet', parq); tb('store_parquet', 'Store Parquet', 'galleria_store_parquet', CEIL, 'galleria_edge_side', False)
for nm, lb, c, a_ in (('rose', 'Rose Store Carpet', (186, 104, 112), (206, 134, 138)), ('navy', 'Navy Store Carpet', (52, 60, 98), (78, 92, 142))):
    tex('galleria_store_carpet_' + nm, lambda x, y: tuple(v + n(5) for v in (a_ if (x % 8, y % 8) in ((3, 3), (4, 3), (3, 4), (4, 4)) else c))); tb('store_carpet_' + nm, lb, 'galleria_store_carpet_' + nm, CEIL, 'galleria_edge_side', False)
tex('galleria_store_tile', polished((226, 224, 218))); tb('store_tile', 'White Store Tile', 'galleria_store_tile', CEIL, 'galleria_edge_side')
tex('galleria_turf', lambda x, y: (60 + n(18), 128 + n(22), 54 + n(14))); tb('artificial_turf', 'Artificial Turf', 'galleria_turf', CEIL, 'galleria_edge_side', False)
tex('galleria_snow', lambda x, y: (236 + n(6), 240 + n(6), 246 + n(5)) if rnd.random() > .04 else (190, 214, 246)); tb('cotton_snow', 'Cotton Snow', 'galleria_snow', CEIL, 'galleria_snow', False)
def leaf(x, y):
    q = math.hypot((x % 16) - 8, ((y + (8 if x // 16 % 2 else 0)) % 16) - 8)
    return (122, 142, 96) if 2.5 < q < 4.5 and (x * 3 + y * 5) % 4 else (228 + n(2), 220 + n(2), 192 + n(2))
cube_c('showroom_wall_leaf', 'Showroom Wall (Leaves)', leaf, False, 32)
cube_c('showroom_wall_stripe', 'Showroom Wall (Stripes)', lambda x, y: (196 + n(2), 160 + n(2), 128 + n(2)) if x % 4 == 0 else (222 + n(2), 204 + n(2), 178 + n(2)), False)
cube_c('showroom_wall_dots', 'Showroom Wall (Dots)', lambda x, y: (210, 122, 74) if math.hypot(x % 8 - 3.5, y % 8 - 3.5) < 1.8 else (232 + n(2), 214 + n(2), 178 + n(2)), False)
cube_c('showroom_wall_winter', 'Showroom Wall (Winter)', lambda x, y: (244, 248, 252) if (x * 5 + y * 11) % 23 == 0 or y > 13 + math.sin(x) else (58 + y * 3, 78 + y * 4, 124 + y * 4), False)
def stained(x, y):                                            # petals around the corners, a lozenge in the middle, lead between
    cx, cy = min(x, 31 - x), min(y, 31 - y)
    q, a = math.hypot(cx, cy), math.atan2(cy, cx); m = abs(x - 15.5) + abs(y - 15.5)
    if abs(q - 14) < 1 or abs(m - 7) < 1 or q < 14 and abs(a - math.pi / 4) * q < .8 or min(cx, cy) == 0:
        return (40, 36, 40)
    if m < 7:
        return (246, 206, 116)
    if q < 14:
        return (206, 104, 116) if a < math.pi / 4 else (88, 164, 160)
    return (232, 214, 180)
cube_c('stained_glass', 'Stained Glass Ceiling', stained, True, 32); bright('galleria_stained_glass')
tex('galleria_podium_top', polished((236, 230, 218))); tex('galleria_podium_side', lambda x, y: (190, 150, 84) if y in (1, 14) else (232 + n(2), 226 + n(2), 214 + n(2))); tb('podium', 'Display Podium', 'galleria_podium_top', CEIL, 'galleria_podium_side', False)

# =====================================================================================================================
# carousel
# =====================================================================================================================
cube_c('carousel_mirror', 'Carousel Mirror', lambda x, y: (206, 160, 76) if x in (0, 1, 14, 15) or y in (0, 1, 14, 15) else ((240, 200, 116) if x in (2, 13) or y in (2, 13) else (170 + (x + y) * 3, 196 + (x + y) * 2, 204 + (x + y) * 2) if (x - y) % 9 else (244, 250, 250)))
cube_c('carousel_roof_red', 'Carousel Roof (Red)', lambda x, y: (150, 30, 34) if y == 15 or x == 15 else (196 + n(3), 48 + n(3), 46 + n(3)), False); cube_c('carousel_roof_cream', 'Carousel Roof (Cream)', lambda x, y: (190, 172, 132) if y == 15 or x == 15 else (240 + n(2), 226 + n(2), 190 + n(2)), False)
tex('galleria_boards', lambda x, y: (96, 58, 36) if x % 4 == 3 else (164 + n(6), 106 + n(6), 66 + n(5))); tex('galleria_boards_side', lambda x, y: (214, 170, 84) if y in (0, 7, 8, 15) else (188, 44, 44) if x % 8 < 4 else (240, 226, 190))
tex('galleria_m_brass', lambda x, y: (206 + n(6) + (20 if (x + y) % 7 == 0 else 0), 160 + n(6), 76 + n(5))); flat('galleria_m_white', (236, 230, 220), 4); flat('galleria_m_dark', (46, 42, 44), 3); flat('galleria_m_chrome', (188, 192, 194), 6); flat('galleria_m_iron', (92, 96, 98), 4)
tex('galleria_m_wood', lambda x, y: tuple(v + math.sin(x * 1.9 + math.sin(y * .35 + x)) * 6 + n(2) for v in (134, 86, 54))); tex('galleria_m_glass', lambda x, y: (200, 226, 230, 70) if (x - y) % 9 else (240, 250, 250, 130)); tex('galleria_m_light', lambda x, y: (255, 240, 206)); tex('galleria_m_red', lambda x, y: (196 + n(4), 44 + n(3), 42 + n(3)))
MT = {k: 'galleria_m_' + v for k, v in {"b": 'brass', "w": 'white', "d": 'dark', "c": 'chrome', "i": 'iron', "o": 'wood', "g": 'glass', "l": 'light', "r": 'red'}.items()}
def use(*k):
    return {q: MT[q] for q in k}
piece('carousel_boards', 'Carousel Boards', {"t": 'galleria_boards', "s": 'galleria_boards_side'}, [el([0, 0, 0], [16, 8, 16], "#s", per={"up": "#t", "down": "#t"})])
HC = {0: ((238, 230, 216), (188, 40, 48), (222, 180, 90)), 1: ((60, 48, 46), (58, 150, 146), (236, 226, 204)), 2: ((196, 140, 92), (60, 74, 140), (240, 216, 150)), 3: ((206, 206, 210), (226, 104, 150), (96, 92, 100))}
for k, (coat, cloth, mane) in HC.items():
    flat(f'galleria_horse_{k}', coat, 4); flat(f'galleria_horse_{k}_cloth', cloth, 5); tex(f'galleria_horse_{k}_mane', lambda x, y: tuple(v + (12 if x % 3 == 0 else -8) + n(4) for v in mane))
    model(f'galleria_horse_{k}', {"h": f'galleria_horse_{k}', "s": f'galleria_horse_{k}_cloth', "m": f'galleria_horse_{k}_mane', "b": MT['b'], "d": MT['d']}, [
        el([5, 7, 2], [11, 12.4, 14], "#h"), el([4.7, 8.4, 5], [11.3, 12.9, 11], "#s"), el([5.4, 12.8, 6], [10.6, 14.2, 10], "#d"), el([5.6, 14, 9.4], [10.4, 15.6, 10.6], "#d"),
        el([5.8, 11, 0], [10.2, 18, 4], "#h", rot={"origin": [8, 11, 2], "axis": "x", "angle": 22.5}), el([6, 16.4, -6.4], [10, 20, 0], "#h"), el([6.3, 15.8, -8.2], [9.7, 18.8, -6.2], "#h"), el([6.2, 20, -1.6], [7.2, 22, -.6], "#h"), el([8.8, 20, -1.6], [9.8, 22, -.6], "#h"),
        el([7.2, 12.4, 2.2], [8.8, 20.6, 4.6], "#m", rot={"origin": [8, 11, 2], "axis": "x", "angle": 22.5}), el([7.2, 19.6, -4], [8.8, 21, 0], "#m"), el([5.8, 17.4, -5], [10.2, 18, -4.2], "#s"), el([5.9, 18, -4], [6, 18.8, -3.2], "#d"), el([10, 18, -4], [10.1, 18.8, -3.2], "#d"),
        el([5.2, 2.4, 1], [7, 8, 3.2], "#h", rot={"origin": [6, 8, 2], "axis": "x", "angle": 45}), el([9, 1, 2.2], [10.8, 8, 4.4], "#h", rot={"origin": [10, 8, 3], "axis": "x", "angle": 22.5}), el([5.2, 0, 11.6], [7, 8, 13.8], "#h", rot={"origin": [6, 8, 13], "axis": "x", "angle": -45}), el([9, 0, 11.6], [10.8, 8, 13.8], "#h", rot={"origin": [10, 8, 13], "axis": "x", "angle": -22.5}),
        el([7, 4, 13.6], [9, 12, 16], "#m", rot={"origin": [8, 12, 14], "axis": "x", "angle": -22.5}), el([7.5, -14, 7.4], [8.5, 32, 8.4], "#b")])
states('galleria_horse', [(f"color={k}", f'galleria_horse_{k}') for k in HC]); item('galleria_horse', 'galleria_horse_0'); note('horse', 'Carousel Horse', False)
w(f'{M}/galleria_carousel.json', {"parent": "minecraft:block/cube_all", "textures": {"all": b('galleria_carousel_mirror')}}); states('galleria_carousel'); item('galleria_carousel'); note('carousel', 'Carousel Engine', True)

# =====================================================================================================================
# building pieces
# =====================================================================================================================
for nm, c in (('red', (190, 46, 46)), ('teal', (48, 138, 136))):
    tex('galleria_awning_' + nm, lambda x, y: tuple(v + n(3) for v in (c if x % 8 < 4 else (238, 228, 206)))); piece('awning_' + nm, nm.title() + ' Awning', {"a": 'galleria_awning_' + nm, "i": MT['i']}, [el([0, 11.6, .6], [16, 12.4, 18.4], "#a", rot={"origin": [8, 16, 16], "axis": "x", "angle": 22.5}), el([0, 1.4, -.2], [16, 5.4, .3], "#a"), el([1, 5, .4], [1.6, 5.8, 16], "#i"), el([14.4, 5, .4], [15, 5.8, 16], "#i")])
piece('glass_rail', 'Chrome and Glass Railing', use('c', 'g'), [el([0, 14.4, .2], [16, 16, 2.2], "#c"), el([0, 0, .6], [16, 1.4, 1.8], "#c"), el([0, 1.4, 1], [16, 14.4, 1.4], "#g"), el([7.4, 1.4, .5], [8.6, 14.4, 1.9], "#c")], 'translucent')
tex('galleria_shaft', lambda x, y: (240, 232, 214) if x in (3, 11) else ((176, 160, 136) if x in (0, 7, 15) else (220 + n(2), 208 + n(2), 184 + n(2))))
CO = {"s": 'galleria_shaft', "c": MT['c'], "t": 'galleria_floor_teal', "l": MT['l'], "r": 'galleria_floor_terracotta'}
def octo(y0, y1, r_, t):
    return [el([8 - r_, y0, 8 - r_ * .42], [8 + r_, y1, 8 + r_ * .42], t), el([8 - r_ * .42, y0, 8 - r_], [8 + r_ * .42, y1, 8 + r_], t), el([8 - r_ * .73, y0, 8 - r_ * .73], [8 + r_ * .73, y1, 8 + r_ * .73], t)]
piece('column', 'Mall Column', CO, octo(0, 16, 6.6, "#s"), stone=True)
piece('column_base', 'Mall Column Base', CO, octo(0, 9, 8, "#r") + octo(9, 11, 7.6, "#c") + octo(11, 16, 6.6, "#s"), stone=True)
piece('column_cap', 'Lit Mall Column Capital', CO, octo(0, 5, 6.6, "#s") + octo(5, 6.4, 7.4, "#c") + [e for e in octo(6.4, 11, 7.8, "#l")] + octo(11, 12.4, 8, "#c") + [el([0, 12.4, 0], [16, 16, 16], "#t")], stone=True)
tex('galleria_goods', lambda x, y: (232, 226, 214) if y > 11 else (rnd.choice([(226, 160, 170), (206, 176, 96), (170, 200, 210), (120, 80, 120), (240, 236, 226)]) if y % 4 in (1, 2) and x % 3 != 2 else (190, 206, 210)))
piece('display_case', 'Lit Display Case', {**use('o', 'c', 'g', 'l'), "f": 'galleria_goods'}, [el([0, 0, 1], [16, 7, 16], "#o"), el([0, 7, 2], [16, 8, 16], "#c"), el([.6, 8, 5], [15.4, 13, 15], "#f"), el([0, 8, .8], [16, 14.8, 1.2], "#g"), el([0, 14.8, 0], [16, 16, 16], "#g"), el([0, 13.6, 14.6], [16, 14.8, 15.6], "#l", shade=False)], 'translucent')
ADS = [('SALE', '-70%', (206, 40, 44), (255, 236, 120)), ('EVERYTHING', 'MUST GO', (28, 60, 110), (255, 255, 255)), ('OPEN', 'ALWAYS', (226, 104, 150), (255, 250, 220)), ('SMILE', 'YOU ARE HERE', (240, 196, 60), (60, 40, 30)), ('NEW', 'FACES', (40, 120, 116), (250, 230, 200)), ('LAST', 'DAYS', (24, 20, 26), (240, 60, 60))]
for i, (a_, b_, bg, fg) in enumerate(ADS):
    im = Image.new('RGBA', (64, 48), (*bg, 255)); d = ImageDraw.Draw(im); d.fontmode = '1'
    if i == 4:                                                 # three heads without faces
        for x in (12, 32, 52):
            d.ellipse([x - 7, 22, x + 7, 40], fill=(226, 206, 186, 255)); d.rectangle([x - 9, 40, x + 9, 48], fill=(60, 60, 70, 255))
    if i == 3:
        d.ellipse([22, 20, 42, 40], outline=(60, 40, 30, 255), width=2); d.point([(28, 27), (36, 27)], fill=(60, 40, 30, 255)); d.arc([26, 25, 38, 36], 20, 160, fill=(60, 40, 30, 255), width=2)
    size = 20
    while ImageFont.truetype(FONT, size).getlength(a_) > 58:
        size -= 1
    d.text((32, 11), a_, font=ImageFont.truetype(FONT, size), fill=(*fg, 255), anchor='mm')
    if i not in (3, 4):
        size = 20
        while ImageFont.truetype(FONT, size).getlength(b_) > 58:
            size -= 1
        d.text((32, 34), b_, font=ImageFont.truetype(FONT, size), fill=(*fg, 255), anchor='mm')
    d.rectangle([0, 0, 63, 47], outline=(*[int(v * .6) for v in bg], 255)); im.save(f'{T}/galleria_advert_{i}.png')
    model(f'galleria_advert_{i}', {"f": f'galleria_advert_{i}', "c": MT['c']}, [el([-8, -4, 13.6], [24, 20, 16], "#c"), dict(el([-7, -3, 13.4], [23, 19, 13.7], "#f", faces=('north',), uv={"north": FULL}, shade=False), forge_data={"block_light": 15, "sky_light": 15})])
states('galleria_advert', [(f"motif={i}", f'galleria_advert_{i}') for i in range(6)]); item('galleria_advert', 'galleria_advert_0'); note('advert', 'Light Box', True)
DEPT = ['PERFUME', 'WOMEN', 'MEN', 'LIVING ROOMS', 'BEDROOMS', 'KITCHENS', 'LAMPS', 'TELEVISION', 'CHRISTMAS', 'GARDEN', 'TOYS', 'NOT FOR SALE']
for i, t_ in enumerate(DEPT):
    im = Image.new('RGBA', (96, 32), (240, 232, 214, 255)); d = ImageDraw.Draw(im); d.rectangle([0, 0, 95, 31], outline=(150, 154, 156, 255), width=2); d.rectangle([2, 24, 93, 28], fill=(*TEAL, 255)); d.fontmode = '1'; size = 19
    while ImageFont.truetype(COND, size).getlength(t_) > 86:
        size -= 1
    d.text((48, 13), t_, font=ImageFont.truetype(COND, size), fill=(70, 46, 40, 255), anchor='mm'); im.save(f'{T}/galleria_dept_{i}.png')
    model(f'galleria_dept_sign_{i}', {"f": f'galleria_dept_{i}', "c": MT['c']}, [el([-8, 3, 7.2], [24, 14, 8.8], "#c", per={"north": "#f", "south": "#f"}, uv={"north": FULL, "south": FULL}, shade=False), el([-4, 14, 7.6], [-3, 32, 8.4], "#c"), el([19, 14, 7.6], [20, 32, 8.4], "#c")])
states('galleria_dept_sign', [(f"text={i}", f'galleria_dept_sign_{i}') for i in range(12)]); item('galleria_dept_sign', 'galleria_dept_sign_0'); note('dept_sign', 'Department Sign', True)
im = Image.new('RGBA', (32, 32), (250, 224, 80, 255)); d = ImageDraw.Draw(im); d.fontmode = '1'; d.rectangle([0, 0, 31, 31], outline=(200, 40, 40, 255), width=2); d.text((16, 11), 'NOW', font=ImageFont.truetype(COND, 11), fill=(200, 40, 40, 255), anchor='mm'); d.text((16, 22), '-70%', font=ImageFont.truetype(COND, 11), fill=(200, 40, 40, 255), anchor='mm'); im.save(f'{T}/galleria_price.png')
piece('price_tag', 'Price Stand', {"f": 'galleria_price', "c": MT['c']}, [el([5, 0, 6], [11, .8, 10], "#c"), el([7.6, .8, 7.6], [8.4, 8, 8.4], "#c"), el([4, 7, 7.5], [12, 14, 8.5], "#c", per={"north": "#f", "south": "#f"}, uv={"north": FULL, "south": FULL})], stone=True)

# =====================================================================================================================
# dummies: a smooth body, a head without a face, eight outfits
# =====================================================================================================================
tex('galleria_m_body', lambda x, y: (232 + n(2) - abs(x - 7) // 3, 214 + n(2) - abs(x - 7) // 3, 196 + n(2)))
OUT = {0: (236, 190, 70), 1: (206, 92, 112), 2: (206, 70, 60), 3: (32, 28, 34), 4: (120, 122, 128), 5: (44, 54, 92), 6: (74, 116, 84), 7: (232, 214, 196)}
LEG = {2: (66, 88, 134), 4: (108, 110, 116), 5: (40, 48, 82), 6: (150, 128, 96)}
for o_, c in OUT.items():
    def cloth(x, y):
        if o_ == 7:
            return (232 + n(2), 214 + n(2), 196 + n(2))
        if o_ == 2 and y % 4 < 2:
            return (238, 232, 220)
        if o_ == 0 and (x * 5 + y * 7) % 19 == 0:
            return (250, 246, 230)
        return tuple(v * (.86 if x % 5 == 0 else 1) + n(4) for v in c)
    tex(f'galleria_cloth_{o_}', cloth)
    if o_ in LEG:
        tex(f'galleria_legs_{o_}', lambda x, y: tuple(v * (.85 if x % 6 == 0 else 1) + n(4) for v in LEG[o_]))
    X = {"p": 'galleria_m_body', "c": f'galleria_cloth_{o_}', "l": f'galleria_legs_{o_}' if o_ in LEG else 'galleria_m_body', "k": MT['c'], "w": MT['w'], "d": MT['d']}
    lower = [el([3.6, 0, 3.6], [12.4, .7, 12.4], "#k"), el([5.4, .7, 6.4], [7.6, 13, 9.4], "#l"), el([8.4, .7, 6.8], [10.6, 13, 9.8], "#l"), el([5.4, .7, 5], [7.6, 2, 9.4], "#d" if o_ in LEG else "#p"), el([8.4, .7, 5.4], [10.6, 2, 9.8], "#d" if o_ in LEG else "#p"), el([5, 12, 6], [11, 16, 10], "#l" if o_ in LEG else "#c")]
    if o_ in (0, 1, 3):
        lo_ = 6 if o_ == 0 else 3 if o_ == 1 else 1
        lower += [el([4.4, lo_ + 4, 5], [11.6, 14, 11], "#c"), el([3.6, lo_, 4.2], [12.4, lo_ + 4, 11.8], "#c")]
    upper = [el([5, 0, 6], [11, 8.4, 10], "#c"), el([4.4, 4.4, 5.8], [11.6, 8.2, 10.2], "#c"), el([7, 8.4, 7], [9, 10.4, 9], "#p"), el([5.9, 10.2, 5.8], [10.1, 15.4, 10.2], "#p"), el([6.3, 15.4, 6.3], [9.7, 16.2, 9.7], "#p"),
             el([2.8, 1, 7], [4.6, 8, 9], "#c"), el([2.9, -3.4, 6.8], [4.5, 1, 8.8], "#p"), el([11.4, 3.4, 7], [13.2, 8, 9], "#c"), el([11.5, 2.4, 2.6], [13.1, 4.2, 8.6], "#c" if o_ in (1, 4, 5, 6) else "#p"), el([11.6, 2.5, 1.2], [13, 4.1, 2.6], "#p")]
    if o_ in (4, 5):
        upper += [el([7, 2, 5.7], [9, 8, 6], "#w"), el([7.6, 2, 5.5], [8.4, 7.6, 5.7], "#d")]
    if o_ == 1:
        upper += [el([5.4, 14.4, 5.2], [10.6, 16.6, 10.8], "#c"), el([4, 14.2, 3.8], [12, 14.8, 12.2], "#c")]
    model(f'galleria_mannequin_{o_}', X, lower); model(f'galleria_mannequin_{o_}_top', X, upper)
states('galleria_mannequin', [(f"outfit={o_},upper={u_}", f'galleria_mannequin_{o_}' + ('_top' if u_ == 'true' else '')) for o_ in OUT for u_ in ('false', 'true')]); item('galleria_mannequin', 'galleria_mannequin_1_top'); note('mannequin', 'Shop Window Dummy', True)

# =====================================================================================================================
# things
# =====================================================================================================================
flat('galleria_card', (178, 138, 92), 6); im = Image.new('RGBA', (32, 32)); [im.putpixel((x, y), cl((178 + n(6), 138 + n(6), 92 + n(5), 255))) for x in range(32) for y in range(32)]; d = ImageDraw.Draw(im); d.rectangle([14, 0, 18, 31], fill=(214, 186, 140, 255)); d.rectangle([3, 18, 12, 27], fill=(238, 232, 220, 255)); [d.line([4 + k, 20, 4 + k, 25], fill=(40, 36, 36, 255)) for k in (0, 2, 3, 5, 7)]; im.save(f'{T}/galleria_box_front.png')
piece('stock_box', 'Stock Box', {"f": 'galleria_box_front', "c": 'galleria_card'}, [el([1, 0, 2], [15, 12, 15], "#c", per={"north": "#f"}, uv={"north": FULL}), el([1, 12, 2], [15, 12.6, 8], "#c", rot={"origin": [8, 12, 2], "axis": "x", "angle": -22.5}), el([3, 12, 9], [11, 15, 14.6], "#c")])
tex('galleria_palm_bark', lambda x, y: (92, 66, 42) if y % 4 == 3 else (150 + n(6) - (y % 4) * 8, 112 + n(6) - (y % 4) * 6, 72 + n(5))); piece('palm_trunk', 'Palm Trunk', {"b": 'galleria_palm_bark'}, [el([5.6, 0, 5.6], [10.4, 16, 10.4], "#b"), *[el([5, y, 5], [11, y + 1.4, 11], "#b") for y in (2, 7, 12)]])
im = Image.new('RGBA', (64, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
for x in range(2, 62):
    y0 = 6 + (x - 2) ** 1.55 / 40; ln = 11 * math.sin(min(1, x / 40) * math.pi * .5) * (1 - max(0, x - 44) / 22)
    for s_ in (-1, 1):
        if x % 3:
            d.line([x, y0, x + 4, y0 + s_ * ln * (.6 if s_ < 0 else 1)], fill=(58 + n(14), 118 + n(18), 52 + n(10), 255))
    d.point([x, y0], fill=(120, 150, 80, 255)); d.point([x, y0 + 1], fill=(100, 130, 66, 255))
im.save(f'{T}/galleria_palm_frond.png')
piece('palm_crown', 'Palm Crown', {"b": 'galleria_palm_bark', "f": 'galleria_palm_frond'}, [el([5.8, 0, 5.8], [10.2, 5, 10.2], "#b")] + [e for a_ in (0, 45, -45, 22.5) for e in (
    el([8, -4, 8], [32, 11, 8.01], "#f", faces=('north', 'south'), rot={"origin": [8, 4, 8], "axis": "y", "angle": a_}, uv={"south": FULL, "north": [16, 0, 0, 16]}), el([-16, -4, 8], [8, 11, 8.01], "#f", faces=('north', 'south'), rot={"origin": [8, 4, 8], "axis": "y", "angle": a_}, uv={"south": [16, 0, 0, 16], "north": FULL}),
    el([8, -4, 8], [8.01, 11, 32], "#f", faces=('east', 'west'), rot={"origin": [8, 4, 8], "axis": "y", "angle": a_}, uv={"west": FULL, "east": [16, 0, 0, 16]}), el([8, -4, -16], [8.01, 11, 8], "#f", faces=('east', 'west'), rot={"origin": [8, 4, 8], "axis": "y", "angle": a_}, uv={"west": [16, 0, 0, 16], "east": FULL}))], 'cutout')
im = Image.new('RGBA', (64, 64), (62, 150, 146, 255)); d = ImageDraw.Draw(im); d.rectangle([0, 0, 63, 63], outline=(210, 214, 214, 255), width=3); d.ellipse([6, 6, 57, 57], fill=(248, 240, 220, 255), outline=(200, 160, 80, 255), width=2)
for k in range(12):
    a_ = math.radians(k * 30); r1 = 19 if k % 3 == 0 else 21; d.line([31.5 + r1 * math.sin(a_), 31.5 - r1 * math.cos(a_), 31.5 + 23 * math.sin(a_), 31.5 - 23 * math.cos(a_)], fill=(60, 40, 40, 255), width=2)
for ang, ln, wd in ((97, 13, 3), (84, 20, 2)):
    a_ = math.radians(ang); d.line([31.5, 31.5, 31.5 + ln * math.sin(a_), 31.5 - ln * math.cos(a_)], fill=(40, 28, 30, 255), width=wd)
d.ellipse([29, 29, 34, 34], fill=(200, 60, 60, 255)); im.save(f'{T}/galleria_clock_face.png')
piece('clock', 'Atrium Clock', {"f": 'galleria_clock_face', "c": MT['c'], "t": 'galleria_neon_teal'}, [el([-10, -10, -10], [26, 26, 26], "#c", per={k: "#f" for k in ('north', 'south', 'east', 'west')}, uv={k: FULL for k in ('north', 'south', 'east', 'west')}, shade=False), el([-12, 26, -12], [28, 28, 28], "#t"), el([-12, -12, -12], [28, -10, 28], "#t"), el([7, 28, 7], [9, 32, 9], "#c")], stone=True)
piece('camera', 'Security Camera', {**use('w', 'd', 'r', 'c')}, [el([6, 14.6, 6], [10, 16, 10], "#c"), el([7.4, 10, 7.4], [8.6, 14.6, 8.6], "#c"), el([5.6, 7, 3.4], [10.4, 11, 12.6], "#w", rot={"origin": [8, 9, 8], "axis": "x", "angle": -22.5}), el([6.4, 7.6, 2.6], [9.6, 10.4, 3.4], "#d", rot={"origin": [8, 9, 8], "axis": "x", "angle": -22.5}), el([9.4, 10.2, 3.2], [10, 10.8, 3.5], "#r", shade=False)], stone=True)
im = Image.new('RGBA', (32, 32), (52, 56, 58, 255)); d = ImageDraw.Draw(im)
for r_ in range(3):
    for c_ in range(5):
        d.rectangle([3 + c_ * 5, 4 + r_ * 6, 6 + c_ * 5, 7 + r_ * 6], fill=rnd.choice(((220, 60, 50, 255), (240, 200, 70, 255), (90, 200, 110, 255), (200, 206, 206, 255))))
d.ellipse([10, 22, 20, 31], fill=(28, 28, 30, 255), outline=(150, 154, 156, 255)); im.save(f'{T}/galleria_console_top.png')
im = Image.new('RGBA', (32, 32), (16, 34, 26, 255)); d = ImageDraw.Draw(im); [d.line([0, y, 31, y], fill=(22, 52, 38, 255)) for y in range(0, 32, 2)]; d.polygon([(0, 31), (10, 14), (21, 14), (31, 31)], fill=(52, 104, 76, 255)); d.rectangle([14, 11, 17, 19], fill=(150, 214, 170, 255)); d.rectangle([2, 2, 8, 4], fill=(190, 240, 200, 255)); d.rectangle([27, 2, 29, 4], fill=(230, 60, 50, 255)); im.save(f'{T}/galleria_console_screen.png')
piece('console', 'Camera Console', {"t": 'galleria_console_top', "s": 'galleria_console_screen', **use('i', 'd')}, [el([0, 0, 2], [16, 10, 16], "#i"), el([0, 10, 1], [16, 11.4, 10], "#i", per={"up": "#t"}, uv={"up": FULL}), el([1, 11, 10], [15, 22, 16], "#d", per={"north": "#s"}, uv={"north": FULL}, shade=False)], stone=True)
tex('galleria_gum', lambda x, y: rnd.choice([(230, 60, 60), (250, 210, 70), (80, 170, 220), (120, 200, 110), (250, 250, 250), (230, 120, 190)]) if (x + y) % 2 else (240, 240, 236))
piece('gumball_machine', 'Gumball Machine', {**use('r', 'c', 'g'), "k": 'galleria_gum'}, [el([5.6, 0, 5.6], [10.4, 1, 10.4], "#c"), el([7.2, 1, 7.2], [8.8, 7, 8.8], "#c"), el([5.4, 6, 5.4], [10.6, 9.4, 10.6], "#r"), el([7, 6.6, 4.8], [9, 8.4, 5.4], "#c"), el([5.2, 9.4, 5.2], [10.8, 13, 10.8], "#k"), el([4.8, 9.4, 4.8], [11.2, 14.6, 11.2], "#g"), el([5.4, 14.6, 5.4], [10.6, 16, 10.6], "#r")], 'translucent', True)
im = Image.new('RGBA', (32, 32), (150, 154, 158, 255)); d = ImageDraw.Draw(im); d.rectangle([0, 0, 31, 5], fill=(40, 90, 170, 255)); d.fontmode = '1'; d.text((16, 3), 'PHONE', font=ImageFont.truetype(COND, 8), fill=(255, 255, 255, 255), anchor='mm'); [d.rectangle([17 + c_ * 4, 9 + r_ * 4, 19 + c_ * 4, 11 + r_ * 4], fill=(226, 230, 230, 255)) for r_ in range(4) for c_ in range(3)]; d.rectangle([18, 26, 26, 29], fill=(50, 52, 54, 255)); im.save(f'{T}/galleria_phone_front.png')
piece('payphone', 'Payphone', {"f": 'galleria_phone_front', **use('i', 'd', 'c')}, [el([2, 4, 11], [14, 16, 16], "#i", per={"north": "#f"}, uv={"north": FULL}), el([3, 6, 9.6], [5.4, 14, 11], "#d"), el([3, 12.4, 8.8], [5.4, 14.4, 10], "#d"), el([3, 5.8, 8.8], [5.4, 7.8, 10], "#d"), el([1, 2, 8], [15, 3.4, 16], "#c"), el([1, 3.4, 9], [1.6, 16, 16], "#c"), el([14.4, 3.4, 9], [15, 16, 16], "#c"), el([4, 1, 10.4], [4.6, 6, 11], "#c")], stone=True)
im = Image.new('RGBA', (32, 64), (226, 104, 150, 255)); d = ImageDraw.Draw(im); d.rectangle([0, 0, 31, 9], fill=(250, 240, 220, 255)); d.fontmode = '1'; d.text((16, 5), 'PHOTOS', font=ImageFont.truetype(COND, 9), fill=(180, 40, 90, 255), anchor='mm')
for x in range(3, 21):
    d.line([x, 12, x, 50], fill=(60 + (x % 4) * 14, 40 + (x % 4) * 8, 90 + (x % 4) * 14, 255))
for k in range(4):
    d.rectangle([23, 14 + k * 9, 29, 21 + k * 9], fill=(20, 20, 24, 255)); d.ellipse([24, 15 + k * 9, 28, 20 + k * 9], fill=(226, 206, 186, 255))
d.rectangle([3, 51, 20, 63], fill=(24, 20, 26, 255)); im.crop((0, 0, 32, 32)).save(f'{T}/galleria_photo_top.png'); im.crop((0, 32, 32, 64)).save(f'{T}/galleria_photo_low.png'); tex('galleria_photo_side', lambda x, y: (226 + n(3), 104 + n(3), 150 + n(3)) if x % 8 < 4 else (250, 240, 220))
for u_, t_ in ((0, 'low'), (1, 'top')):
    model('galleria_photo_booth' + ('_top' if u_ else ''), {"f": 'galleria_photo_' + t_, "s": 'galleria_photo_side'}, [el([0, 0, 0], [16, 16, 16], "#s", per={"north": "#f"}, uv={"north": FULL})])
states('galleria_photo_booth', [("upper=false", 'galleria_photo_booth'), ("upper=true", 'galleria_photo_booth_top')]); item('galleria_photo_booth', 'galleria_photo_booth_top'); note('photo_booth', 'Photo Booth', True)
tex('galleria_fir', lambda x, y: (240, 90, 80) if (x * 7 + y * 5) % 41 == 0 else (250, 214, 100) if (x * 3 + y * 11) % 37 == 0 else (110, 170, 230) if (x * 5 + y * 13) % 53 == 0 else (30 + n(10), 82 + n(16), 46 + n(10)))
FR = {"f": 'galleria_fir', "o": MT['o'], "b": MT['b'], "r": MT['r']}
model('galleria_xmas_tree', FR, [el([5, 0, 5], [11, 3, 11], "#r"), el([7, 3, 7], [9, 5, 9], "#o"), el([0, 5, 0], [16, 8, 16], "#f"), el([1.4, 8, 1.4], [14.6, 11, 14.6], "#f"), el([2.4, 11, 2.4], [13.6, 14, 13.6], "#f"), el([1.6, 14, 1.6], [14.4, 16, 14.4], "#f")])
model('galleria_xmas_tree_top', FR, [el([2.6, 0, 2.6], [13.4, 3, 13.4], "#f"), el([4, 3, 4], [12, 6, 12], "#f"), el([5.2, 6, 5.2], [10.8, 9, 10.8], "#f"), el([6.4, 9, 6.4], [9.6, 12, 9.6], "#f"), el([7.4, 12, 7.4], [8.6, 14, 8.6], "#b"), el([6, 13, 7.6], [10, 15, 8.4], "#b", shade=False), el([7.2, 12, 7.6], [8.8, 16, 8.4], "#b", shade=False)])
states('galleria_xmas_tree', [("upper=false", 'galleria_xmas_tree'), ("upper=true", 'galleria_xmas_tree_top')]); item('galleria_xmas_tree', 'galleria_xmas_tree_top'); note('xmas_tree', 'Plastic Christmas Tree', False)
flat('galleria_pinkbird', (240, 120, 160), 6); piece('flamingo', 'Plastic Flamingo', {"p": 'galleria_pinkbird', **use('c', 'd')}, [el([6.4, 0, 7.6], [7, 8, 8.2], "#c"), el([9, 0, 7.6], [9.6, 8, 8.2], "#c"), el([5.4, 7.4, 4], [10.6, 11.4, 12], "#p"), el([6.4, 8.6, 12], [9.6, 10.6, 14.4], "#p"), el([7.2, 10, 3], [8.8, 16, 4.6], "#p"), el([7, 14.6, 1], [9, 17, 4.8], "#p"), el([7.4, 14.2, -.6], [8.6, 15.8, 1], "#d")])
piece('picket_fence', 'Picket Fence', use('w'), [el([0, 4, 8], [16, 5.6, 9], "#w"), el([0, 10, 8], [16, 11.6, 9], "#w"), *[e for x in (.6, 4.6, 8.6, 12.6) for e in (el([x, 0, 7], [x + 2.8, 13.6, 8], "#w"), el([x + .7, 13.6, 7], [x + 2.1, 15, 8], "#w"))]])
piece('pet_cage', 'Empty Pet Cage', use('c', 'i', 'o'), [el([0, 0, 1], [16, 1.4, 15], "#i"), el([0, 13.6, 1], [16, 15, 15], "#i"), *[el([x, 1.4, 1.2], [x + .6, 13.6, 1.8], "#c") for x in (0, 2.5, 5, 7.6, 10.2, 12.8, 15.4)], *[el([x, 1.4, 14.2], [x + .6, 13.6, 14.8], "#c") for x in (0, 2.5, 5, 7.6, 10.2, 12.8, 15.4)], el([4, 1.4, 5], [9, 2.4, 10], "#o")], stone=True)

# =====================================================================================================================
# lang, loot, tags, biome
# =====================================================================================================================
L = f'{A}/lang/en_us.json'; lang = json.load(open(L)); lang.update({'block.office_rooms.' + C + k: v for k, v in NAMES.items()}); lang['biome.office_rooms.dead_mall'] = 'The Dead Mall'
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
w(f'{D}/worldgen/biome/dead_mall.json', {"has_precipitation": False, "temperature": 0.7, "downfall": 0.0, "effects": {"fog_color": 0x161615, "sky_color": 0x161615, "water_color": 0x3F5F5A, "water_fog_color": 0x1B2A28}, "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})
for q in NAMES:
    e = {"type": "minecraft:item", "name": O + C + q}
    if q in ('mannequin', 'photo_booth', 'xmas_tree'):
        e["conditions"] = [{"condition": "minecraft:block_state_property", "block": O + C + q, "properties": {"upper": "false"}}]
    w(f'{D}/loot_tables/blocks/{C}{q}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [e], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for tool, names in (('pickaxe', [q for q in NAMES if q in STONE]), ('axe', [q for q in NAMES if q not in STONE])):
    p = f'{R}/data/minecraft/tags/blocks/mineable/{tool}.json'; t = json.load(open(p)); t["values"] += [O + C + q for q in names if O + C + q not in t["values"]]; w(p, t)
print('0.56.0 assets ok:', len(NAMES), 'blocks')
