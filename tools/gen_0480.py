"""0.48.0: Poolrooms - skylight, light beam, aged tiles. Own designs."""
import json, os, random
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{R}/assets/office_rooms'; D = f'{R}/data/office_rooms'; O = 'office_rooms:'
T = f'{A}/textures/block'
rnd = random.Random(480)
def n(a): return rnd.randint(-a, a)
def tex(name, fn):
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            c = fn(x, y); px[x, y] = tuple(max(0, min(255, int(v))) for v in c)
    im.save(f'{T}/{name}.png')
def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1)
# skylight: a bright diffuser behind a thin frame
def sky(x, y):
    if x in (0, 15) or y in (0, 15): return (226, 222, 206, 255)
    if x % 5 == 0 or y % 5 == 0: return (246, 242, 226, 255)
    return (255, 253, 242, 255)
tex('pool_skylight', sky)
# beam: almost clear, faint vertical streaks
streak = [rnd.randint(14, 30) for _ in range(16)]
tex('pool_light_beam', lambda x, y: (255, 250, 232, streak[x] + n(2)))
# aged tile: the same small mosaic, gone grey-green, darker grout, a few stains
stains = {(rnd.randint(0, 15), rnd.randint(0, 15)) for _ in range(9)}
shade = {(i, j): rnd.randint(-8, 4) for i in range(4) for j in range(4)}
def aged(x, y):
    if x % 4 == 3 or y % 4 == 3:
        c = (128, 140, 126)
    else:
        s = shade[(x // 4, y // 4)]; c = (176 + s, 190 + s, 172 + s)
    if (x, y) in stains or ((x - 1, y) in stains and y % 4 != 3): c = tuple(v - 22 for v in c)
    return tuple(v + n(2) for v in c) + (255,)
tex('pool_tile_aged', aged)
for nm in ('pool_skylight', 'pool_tile_aged'):
    w(f'{A}/models/block/{nm}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": O + "block/" + nm}})
    w(f'{A}/blockstates/{nm}.json', {"variants": {"": {"model": O + "block/" + nm}}})
    w(f'{A}/models/item/{nm}.json', {"parent": O + "block/" + nm})
    w(f'{D}/loot_tables/blocks/{nm}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + nm}],
      "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
C = {k: {"texture": "#b"} for k in ('north', 'south', 'east', 'west', 'up', 'down')}
w(f'{A}/models/block/pool_light_beam.json', {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "ambientocclusion": False,
  "textures": {"b": O + "block/pool_light_beam", "particle": O + "block/pool_light_beam"},
  "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "shade": False, "faces": C}]})
w(f'{A}/blockstates/pool_light_beam.json', {"variants": {"glow=false": {"model": O + "block/pool_light_beam"}, "glow=true": {"model": O + "block/pool_light_beam"}}})
L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
lang.update({'block.office_rooms.pool_skylight': 'Skylight', 'block.office_rooms.pool_tile_aged': 'Aged Pool Tile', 'block.office_rooms.pool_light_beam': 'Light Beam'})
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
print('ok')
