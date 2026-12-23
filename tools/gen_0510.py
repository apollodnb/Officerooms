"""0.51.0: Level 37.1, the Deep End: block textures, models, blockstates, item models, lang, loot, biome and
advancements. Own designs (no foreign assets). Run: python3 tools/gen_0510.py"""
import json, math, os, random
from PIL import Image

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{R}/assets/office_rooms'; D = f'{R}/data/office_rooms'; O = 'office_rooms:'
T = f'{A}/textures/block'; M = f'{A}/models/block'; IT = f'{A}/textures/item'
rnd = random.Random(371)


def n(a):
    return rnd.randint(-a, a)


def cl(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(o, open(p, 'w'), indent=1)


def save(name, px, folder=T):
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), cl(px[y][x]))
    im.save(f'{folder}/{name}.png')


def grime():
    """A soft dirt field (0..1): darker toward the bottom and in a few blotches."""
    blots = [(rnd.uniform(0, 16), rnd.uniform(0, 16), rnd.uniform(2, 5)) for _ in range(3)]
    f = [[0.0] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            v = 0.12 * y / 15
            for bx, by, r in blots:
                d = math.hypot(x - bx, y - by)
                v += max(0, 1 - d / r) * 0.35
            f[y][x] = min(1, v)
    return f


def mosaic(tile, grout, dirt=0.3, odd=None):
    """Small 3 x 3 pool tiles with a 1 px grout line, each tile slightly different, filthy grout, grime."""
    g = grime()
    px = [[None] * 16 for _ in range(16)]
    shades = {}
    for ty in range(4):
        for tx in range(4):
            c = tile
            if odd and rnd.random() < 0.12:
                c = odd
            shades[(tx, ty)] = [c[k] + n(7) for k in range(3)]
    for y in range(16):
        for x in range(16):
            dark = g[y][x] * dirt
            if x % 4 == 3 or y % 4 == 3:
                base = shades[(min(3, x // 4), min(3, y // 4))]
                c = [base[k] * 0.55 + grout[k] * 0.45 + n(4) for k in range(3)]   # grout: filthy, but not a black grid
                c = [v * (1 - dark * 0.6) for v in c]
            else:
                c = shades[(x // 4, y // 4)][:]
                if x % 4 == 0 and y % 4 == 0:
                    c = [v + 10 for v in c]                                   # glaze highlight
                c = [v * (1 - dark) + (60 * dark if k == 1 else 40 * dark) for k, v in enumerate(c)]
            px[y][x] = (*c, 255)
    return px


WHITE = ((198, 198, 186), (78, 74, 64))
save('deep_tile', mosaic(*WHITE, dirt=0.5, odd=(180, 184, 168)))
save('deep_tile_blue', mosaic((44, 66, 96), (20, 24, 30), dirt=0.25, odd=(56, 82, 104)))
save('deep_tile_yellowed', mosaic((198, 172, 118), (112, 92, 58), dirt=0.45, odd=(184, 160, 102)))
save('deep_tile_grey', mosaic((150, 150, 144), (72, 72, 66), dirt=0.45, odd=(136, 140, 132)))
# cracked: a dark crack across the white mosaic
cr = mosaic(*WHITE, dirt=0.3)
x = 2.0
for y in range(16):
    x += rnd.uniform(-0.6, 1.0)
    for dx in (0, 1) if y % 3 else (0,):
        xx = int(x) + dx
        if 0 <= xx < 16:
            r_, g_, b_, a_ = cr[y][xx]
            cr[y][xx] = (int(r_ * 0.6), int(g_ * 0.6), int(b_ * 0.58), 255)
save('deep_tile_cracked', cr)
# broken: some tiles fell off, the rough concrete bed shows
br = mosaic(*WHITE, dirt=0.3)
for (tx, ty) in [(1, 1), (2, 1), (1, 2), (3, 3), (0, 3)]:
    for y in range(ty * 4 - 1 if ty else 0, ty * 4 + 4):
        for x in range(tx * 4 - 1 if tx else 0, min(16, tx * 4 + 4)):
            br[y][x] = (104 + n(8), 102 + n(8), 96 + n(8), 255)
save('deep_tile_broken', br)
# raw concrete: pores, a rust streak, water stains
cc = [[(126 + n(6), 124 + n(6), 118 + n(6), 255) for x in range(16)] for y in range(16)]
for _ in range(10):
    cc[rnd.randint(0, 15)][rnd.randint(0, 15)] = (100, 98, 94, 255)
for x in range(16):
    for y in range(12, 16):
        r, g_, b, a = cc[y][x]
        cc[y][x] = (r - 14, g_ - 10, b - 10, 255)
save('deep_concrete', cc)
# the glowing opening in the wall: a dirty tile frame, a recessed pale cold light
wl = mosaic(*WHITE, dirt=0.4)
for y in range(4, 12):
    for x in range(4, 12):
        d = max(abs(x - 7.5), abs(y - 7.5))
        e = 1 - d / 4.5
        wl[y][x] = (170 + 70 * e, 214 + 36 * e, 206 + 40 * e, 255)
for i in range(3, 13):
    wl[3][i] = wl[12][i] = wl[i][3] = wl[i][12] = (54, 58, 54, 255)
save('deep_wall_light', wl)
# ceiling strip: dark grey mosaic with a pale strip down the middle
st = mosaic((112, 114, 112), (56, 56, 54), dirt=0.3)
for y in range(16):
    for x in range(6, 10):
        e = 1 - abs(x - 7.5) / 2.5
        st[y][x] = (180 + 50 * e, 224 + 28 * e, 216 + 30 * e, 255)
save('deep_ceiling_strip', st)
fl = [[(120 + 60 * (1 - max(abs(x - 7.5), abs(y - 7.5)) / 8) + n(4), 200 + n(5), 150 + n(5), 255) if 0 < x < 15 and 0 < y < 15
       else (60, 66, 60, 255) for x in range(16)] for y in range(16)]
save('deep_filter_lamp', fl)

for name in ('deep_tile', 'deep_tile_blue', 'deep_tile_yellowed', 'deep_tile_grey', 'deep_tile_cracked', 'deep_tile_broken',
             'deep_concrete', 'deep_wall_light', 'deep_ceiling_strip', 'deep_filter_lamp'):
    w(f'{M}/{name}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": O + "block/" + name}})
    w(f'{A}/blockstates/{name}.json', {"variants": {"": {"model": O + "block/" + name}}})
    w(f'{A}/models/item/{name}.json', {"parent": O + "block/" + name})

# stairs (the spiral), from the grey mosaic; blockstate taken from the vanilla stone brick stairs (only model names change)
import zipfile
tx = O + "block/deep_tile_grey"
for suf, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
    w(f'{M}/deep_tile_stairs{suf}.json', {"parent": f"minecraft:block/{parent}", "textures": {"bottom": tx, "top": tx, "side": tx}})
jar = zipfile.ZipFile('/root/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')
bs = json.loads(jar.read('assets/minecraft/blockstates/stone_brick_stairs.json'))
for v in bs['variants'].values():
    v['model'] = v['model'].replace('minecraft:block/stone_brick_stairs', O + 'block/deep_tile_stairs')
w(f'{A}/blockstates/deep_tile_stairs.json', bs)
w(f'{A}/models/item/deep_tile_stairs.json', {"parent": O + "block/deep_tile_stairs"})

# ---------------------------------------------------------------------------------------------------------------------
# items: the artifact, the rebreather, the spawn egg
# ---------------------------------------------------------------------------------------------------------------------
def item(name, draw):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    draw(im)
    im.save(f'{IT}/{name}.png')
    w(f'{A}/models/item/{name}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": O + "item/" + name}})


def plug(im):
    # a round rubber drain plug, rusty metal cap, a ring and a short length of chain, dripping
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 9.5)
            if d < 5.2:
                rust = (138 + n(14), 72 + n(10), 40 + n(8)) if rnd.random() < 0.6 else (96 + n(8), 60 + n(6), 40 + n(6))
                if d > 4.2:
                    rust = (40, 34, 30)
                im.putpixel((x, y), (*cl(rust), 255))
    for a in range(0, 360, 30):
        x = int(round(7.5 + 1.6 * math.cos(math.radians(a))))
        y = int(round(4.5 + 1.4 * math.sin(math.radians(a))))
        im.putpixel((x, y), (150, 150, 144, 255))
    for y in range(0, 3):
        im.putpixel((7 + (y % 2), y), (130, 130, 124, 255))
    for (x, y) in [(11, 13), (11, 14), (4, 14)]:
        im.putpixel((x, y), (90, 150, 140, 220))
item('rusted_drain_plug', plug)


def rebreather(im):
    for y in range(3, 15):
        for x in range(8, 13):
            c = (214, 176, 40) if 0 < x - 8 < 4 else (150, 120, 30)
            im.putpixel((x, y), (*cl([v + n(6) for v in c]), 255))                # a small air cylinder
    for x in range(8, 13):
        im.putpixel((x, 2), (60, 60, 60, 255))
    for y in range(5, 10):
        for x in range(2, 8):
            im.putpixel((x, y), (30, 30, 34, 255))                                # mouthpiece
    for x in range(3, 7):
        im.putpixel((x, 7), (70, 70, 78, 255))
    for y in range(9, 13):
        im.putpixel((6, y), (40, 40, 44, 255))
item('rebreather', rebreather)
w(f'{A}/models/item/faceling_spawn_egg.json', {"parent": "minecraft:item/template_spawn_egg"})

# ---------------------------------------------------------------------------------------------------------------------
# lang, loot, biome, advancements
# ---------------------------------------------------------------------------------------------------------------------
L = f'{A}/lang/en_us.json'
lang = json.load(open(L))
lang.update({
    'block.office_rooms.deep_tile': 'Grimy Pool Tile', 'block.office_rooms.deep_tile_blue': 'Dark Blue Pool Tile',
    'block.office_rooms.deep_tile_yellowed': 'Yellowed Pool Tile', 'block.office_rooms.deep_tile_grey': 'Grey Pool Tile',
    'block.office_rooms.deep_tile_cracked': 'Cracked Pool Tile', 'block.office_rooms.deep_tile_broken': 'Broken Pool Tile',
    'block.office_rooms.deep_concrete': 'Unfinished Concrete', 'block.office_rooms.deep_wall_light': 'Glowing Wall Opening',
    'block.office_rooms.deep_ceiling_strip': 'Cold Light Strip', 'block.office_rooms.deep_tile_stairs': 'Grey Pool Tile Stairs',
    'block.office_rooms.deep_filter_lamp': 'Filtration Lamp',
    'item.office_rooms.rusted_drain_plug': 'Rusted Drain Plug',
    'item.office_rooms.rusted_drain_plug.desc': 'Pulled from the main drain of the Deep End. It is still dripping.',
    'item.office_rooms.rebreather': 'Rebreather', 'item.office_rooms.faceling_spawn_egg': 'Faceling Spawn Egg',
    'entity.office_rooms.faceling': 'Faceling',
    'subtitles.office_rooms.deep.faceling': 'Faceling breathes', 'subtitles.office_rooms.deep.ambient': 'Water laps',
    'subtitles.office_rooms.deep.drip': 'Water drips',
    'biome.office_rooms.deep_end': 'The Deep End',
})
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)

for name in ('deep_tile', 'deep_tile_blue', 'deep_tile_yellowed', 'deep_tile_grey', 'deep_tile_cracked', 'deep_tile_broken',
             'deep_concrete', 'deep_wall_light', 'deep_ceiling_strip', 'deep_filter_lamp', 'deep_tile_stairs'):
    w(f'{D}/loot_tables/blocks/{name}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + name}],
                                                                                     "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
tp = f'{R}/data/minecraft/tags/blocks/mineable/pickaxe.json'
tag = json.load(open(tp)) if os.path.exists(tp) else {"replace": False, "values": []}
for name in ('deep_tile', 'deep_tile_blue', 'deep_tile_yellowed', 'deep_tile_grey', 'deep_tile_cracked', 'deep_tile_broken',
             'deep_concrete', 'deep_wall_light', 'deep_ceiling_strip', 'deep_filter_lamp', 'deep_tile_stairs'):
    if O + name not in tag["values"]:
        tag["values"].append(O + name)
w(tp, tag)


def count(lo, hi):
    return [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]


def entry(name, weight, lo=1, hi=1):
    e = {"type": "minecraft:item", "name": name, "weight": weight}
    if hi > 1:
        e["functions"] = count(lo, hi)
    return e


w(f'{D}/loot_tables/chests/deep_end_vault.json', {"type": "minecraft:chest", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + "rusted_drain_plug"}]},
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + "rebreather"}]},
    {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
        entry(O + "office_coin", 4, 4, 12), entry(O + "almond_water", 3, 1, 3), entry(O + "gas_filter", 3, 1, 2),
        entry(O + "bandage", 2, 1, 3), entry(O + "portable_battery", 2, 1, 2), entry("minecraft:gold_ingot", 2, 1, 3)]}]})
w(f'{D}/loot_tables/chests/deep_end_crate.json', {"type": "minecraft:chest", "pools": [
    {"rolls": {"type": "minecraft:uniform", "min": 2, "max": 4}, "entries": [
        entry(O + "almond_water", 4, 1, 2), entry(O + "bandage", 3, 1, 2), entry(O + "glowstick", 3, 2, 4), entry(O + "gas_filter", 3),
        entry(O + "portable_battery", 2), entry(O + "office_coin", 3, 1, 5), entry(O + "chalk", 2, 2, 6)]},
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + "rebreather", "weight": 1}, {"type": "minecraft:empty", "weight": 7}]}]})

w(f'{D}/worldgen/biome/deep_end.json', {
    "has_precipitation": False, "temperature": 0.3, "downfall": 0.0,
    "effects": {"fog_color": 0x0D1714, "sky_color": 0x0D1714, "water_color": 0x1E4A40, "water_fog_color": 0x08201B,
                "ambient_sound": "office_rooms:deep.ambient",
                "additions_sound": {"sound": "office_rooms:deep.drip", "tick_chance": 0.006}},
    "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})

for a in ('discover_deep_end', 'deep_end_exit', 'faceling_followed'):
    w(f'{D}/advancements/milestones/{a}.json', {"criteria": {"done": {"trigger": "minecraft:impossible"}}})
print('0.51.0 assets ok')

# ---------------------------------------------------------------------------------------------------------------------
# 0.51.0 (user photos): the Poolrooms in cream-white tiles with fine grey grout, turquoise water, a bright biome
# ---------------------------------------------------------------------------------------------------------------------
rp = random.Random(37)


def pool_tile(size_tiles, tile=(242, 238, 224), grout=(188, 186, 176)):
    step = 16 // size_tiles
    px = [[None] * 16 for _ in range(16)]
    shade = {(a, b): rp.randint(-5, 4) for a in range(size_tiles) for b in range(size_tiles)}
    for y in range(16):
        for x in range(16):
            if x % step == step - 1 or y % step == step - 1:
                c = [grout[k] + rp.randint(-3, 3) for k in range(3)]
            else:
                d = shade[(x // step, y // step)]
                c = [tile[k] + d for k in range(3)]
                if x % step == 0 and y % step == 0:
                    c = [v + 6 for v in c]                                   # a glint of glaze
            px[y][x] = (*c, 255)
    return px


save('pool_tile', pool_tile(4))
save('pool_floor_tile', pool_tile(2, tile=(236, 232, 216), grout=(170, 168, 156)))
w(f'{D}/worldgen/biome/poolrooms.json', {
    "has_precipitation": False, "temperature": 0.8, "downfall": 0.0,
    "effects": {"fog_color": 0xDCD8C6, "sky_color": 0xDCD8C6, "water_color": 0x44CDB8, "water_fog_color": 0x63CFBE,
                "additions_sound": {"sound": "office_rooms:deep.drip", "tick_chance": 0.002}},
    "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})
lang = json.load(open(L))
lang['biome.office_rooms.poolrooms'] = 'The Poolrooms'
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
print('0.51.0 Poolrooms look ok')
