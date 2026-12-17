"""0.46.0 part 2: the Lights Out cavern: red working lamps, machines, vents, gauges, conveyors, tanks, containers.
Own designs. Run: python3 tools/gen_0460b.py"""
import json, os, random, math
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = f'{R}/assets/office_rooms'; D = f'{R}/data/office_rooms'; O = 'office_rooms:'
M = f'{A}/models/block'
rnd = random.Random(4602)


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1)


def n(a=5): return rnd.randint(-a, a)
def cl(c): return tuple(max(0, min(255, int(v))) for v in c[:3]) + ((int(c[3]) if len(c) > 3 else 255),)
def nz(c, a=4): return tuple(v + n(a) for v in c[:3]) + tuple(c[3:])
def sh(c, k): return tuple(v * k for v in c[:3]) + tuple(c[3:])


def tex(name, fn, size=16):
    im = Image.new('RGBA', (size, size)); px = im.load()
    for y in range(size):
        for x in range(size):
            px[x, y] = cl(fn(x, y))
    im.save(f'{A}/textures/block/{name}.png')


def rust(c, x, y, k=0.07):
    if rnd.random() < k: return nz((110, 62, 34), 10)
    if rnd.random() < k / 2: return nz((80, 46, 28), 6)
    return nz(c, 5)


def lamp(lit):
    def f(x, y):
        if x in (0, 15) or y in (0, 15): return nz((40, 40, 44), 2)
        if x in (5, 10) or y in (5, 10): return nz((30, 30, 32), 2)               # the cage
        d = math.hypot(x - 7.5, y - 7.5)
        if lit: return nz((255, 60 + int(max(0, 6 - d) * 14), 40), 6)
        return nz((54, 18, 16), 3)
    return f
tex('lights_out_red_lamp_on', lamp(True))
tex('lights_out_red_lamp_off', lamp(False))
def dim_cage(x, y):
    if x in (0, 15) or y in (0, 15) or x in (5, 10) or y in (5, 10): return nz((50, 46, 40), 2)
    return nz((220, 150, 70), 6)
tex('lights_out_dim_cage', dim_cage)
def machine(x, y):
    if x in (0, 15) or y in (0, 15): return nz((58, 62, 66), 2)
    if (x in (2, 13)) and (y in (2, 13)): return (140, 140, 136)              # rivets
    if y == 7: return nz((48, 50, 54), 2)                                       # panel seam
    return rust((86, 92, 98), x, y, 0.05)
tex('lights_out_machine', machine)
tex('lights_out_machine_top', lambda x, y: (150, 130, 40) if (x + y) % 8 < 2 and (x in (0, 15) or y in (0, 15)) else rust((80, 86, 92), x, y, 0.06))
def vent(x, y):
    if x in (0, 15) or y in (0, 15): return nz((58, 62, 66), 2)
    return nz((24, 24, 26), 2) if y % 3 == 0 else nz((96, 100, 106), 4)
tex('lights_out_vent', vent)
def gauges(x, y):
    if x in (0, 15) or y in (0, 15): return nz((58, 62, 66), 2)
    for cx, cy in ((4.5, 4.5), (11, 4.5)):
        d = math.hypot(x - cx, y - cy)
        if d < 2.6:
            if abs((x - cx) - (y - cy) * 0.6) < 0.6 and d < 2.2: return (200, 30, 30)   # the needle
            return (226, 222, 200)
        if d < 3.3: return (30, 30, 30)
    if 3 <= x <= 12 and 10 <= y <= 12:
        return (40, 200, 70) if x % 3 == 0 else (30, 30, 30)                     # little lamps
    return nz((86, 92, 98), 4)
tex('lights_out_gauges', gauges)
def belt(x, y):
    if y in (0, 15): return nz((120, 120, 116), 3)                               # frame rails
    return nz((30, 30, 32), 2) if x % 4 == 0 else nz((48, 48, 50), 3)
tex('lights_out_conveyor_top', belt)
def belt_side(x, y):
    if y < 5: return (0, 0, 0, 0)
    if y == 5 or y == 15: return nz((140, 140, 136), 3)
    if (x % 4 == 1) and 7 <= y <= 13: return nz((60, 60, 62), 2)                  # rollers
    return nz((96, 100, 104), 4)
tex('lights_out_conveyor_side', belt_side)
def tank(x, y):
    if y in (0, 8) and x % 4 == 2: return (160, 160, 156)                         # rivet rows
    if y in (0, 8): return nz((150, 152, 150), 3)
    return rust((196, 198, 192), x, y, 0.04)
tex('lights_out_tank', tank)
tex('lights_out_tank_band', lambda x, y: nz((220, 176, 30), 6) if ((x + y) // 4) % 2 else nz((30, 30, 30), 2))
for k, c in {'red': (150, 46, 36), 'blue': (40, 70, 130), 'green': (46, 102, 60), 'orange': (196, 110, 34), 'gray': (110, 116, 118)}.items():
    def cont(x, y, c=c):
        if y in (0, 15): return nz(sh(c, 0.6), 3)
        if x % 3 == 0: return nz(sh(c, 0.78), 3)                                 # ribs
        return rust(c, x, y, 0.06)
    tex(f'lights_out_container_{k}', cont)

CUBES = {'lights_out_dim_cage': None, 'lights_out_vent': None, 'lights_out_gauges': None, 'lights_out_tank': None, 'lights_out_tank_band': None}
for k in ('red', 'blue', 'green', 'orange', 'gray'):
    CUBES[f'lights_out_container_{k}'] = None
for c in CUBES:
    w(f'{M}/{c}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": O + f"block/{c}"}})
    w(f'{A}/blockstates/{c}.json', {"variants": {"": {"model": O + f"block/{c}"}}})
    w(f'{A}/models/item/{c}.json', {"parent": O + f"block/{c}"})
w(f'{M}/lights_out_machine.json', {"parent": "minecraft:block/cube_bottom_top", "textures": {"side": O + "block/lights_out_machine",
   "top": O + "block/lights_out_machine_top", "bottom": O + "block/lights_out_machine_top"}})
w(f'{A}/blockstates/lights_out_machine.json', {"variants": {"": {"model": O + "block/lights_out_machine"}}})
w(f'{A}/models/item/lights_out_machine.json', {"parent": O + "block/lights_out_machine"})
for st in ('on', 'off'):
    m = {"parent": "minecraft:block/cube_all", "textures": {"all": O + f"block/lights_out_red_lamp_{st}"}}
    if st == 'on':
        m = {"parent": "minecraft:block/block", "textures": {"all": O + "block/lights_out_red_lamp_on", "particle": O + "block/lights_out_red_lamp_on"},
             "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "forge_data": {"block_light": 15, "sky_light": 15},
                           "faces": {f: {"texture": "#all", "cullface": f} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}]}
    w(f'{M}/lights_out_red_lamp_{st}.json', m)
w(f'{A}/blockstates/lights_out_red_lamp.json', {"variants": {"lit=true": {"model": O + "block/lights_out_red_lamp_on"},
                                                           "lit=false": {"model": O + "block/lights_out_red_lamp_off"}}})
w(f'{A}/models/item/lights_out_red_lamp.json', {"parent": O + "block/lights_out_red_lamp_on"})
w(f'{M}/lights_out_conveyor.json', {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
   "textures": {"t": O + "block/lights_out_conveyor_top", "s": O + "block/lights_out_conveyor_side", "f": O + "block/lights_out_machine",
                "particle": O + "block/lights_out_conveyor_top"},
   "elements": [{"from": [0, 9, 0], "to": [16, 11, 16], "faces": {"up": {"texture": "#t"}, "down": {"texture": "#f"},
                 "north": {"texture": "#s"}, "south": {"texture": "#s"}, "east": {"texture": "#f"}, "west": {"texture": "#f"}}},
                {"from": [1, 0, 1], "to": [3, 9, 3], "faces": {f: {"texture": "#f"} for f in ('north', 'south', 'east', 'west', 'up', 'down')}},
                {"from": [13, 0, 1], "to": [15, 9, 3], "faces": {f: {"texture": "#f"} for f in ('north', 'south', 'east', 'west', 'up', 'down')}},
                {"from": [1, 0, 13], "to": [3, 9, 15], "faces": {f: {"texture": "#f"} for f in ('north', 'south', 'east', 'west', 'up', 'down')}},
                {"from": [13, 0, 13], "to": [15, 9, 15], "faces": {f: {"texture": "#f"} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}]})
YR = {"north": 0, "east": 90, "south": 180, "west": 270}
w(f'{A}/blockstates/lights_out_conveyor.json', {"variants": {f"facing={d}": ({"model": O + "block/lights_out_conveyor", "y": r} if r else
                                                                            {"model": O + "block/lights_out_conveyor"}) for d, r in YR.items()}})
w(f'{A}/models/item/lights_out_conveyor.json', {"parent": O + "block/lights_out_conveyor"})

ALL = list(CUBES) + ['lights_out_machine', 'lights_out_red_lamp', 'lights_out_conveyor']
for name in ALL:
    w(f'{D}/loot_tables/blocks/{name}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + name}],
      "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
NAMES = {'lights_out_red_lamp': 'Red Work Light', 'lights_out_dim_cage': 'Dim Cage Light', 'lights_out_machine': 'Machine Housing',
         'lights_out_vent': 'Machine Vent', 'lights_out_gauges': 'Gauge Panel', 'lights_out_conveyor': 'Conveyor Belt', 'lights_out_tank': 'Riveted Tank Plate',
         'lights_out_tank_band': 'Hazard Band', 'lights_out_container_red': 'Red Container Wall', 'lights_out_container_blue': 'Blue Container Wall',
         'lights_out_container_green': 'Green Container Wall', 'lights_out_container_orange': 'Orange Container Wall', 'lights_out_container_gray': 'Grey Container Wall'}
L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
lang.update({f'block.office_rooms.{k}': v for k, v in NAMES.items()})
w(L, lang)
print('cavern blocks:', len(ALL))
