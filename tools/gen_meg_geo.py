"""Office Rooms 0.50.0: the M.E.G. base's residents, own designs (GeckoLib geo + animations + textures).

- meg_dog: a big golden dog that sleeps in front of the fireplace (sleep, idle with a wagging tail, walk).
- meg_quartermaster: the travelling M.E.G. quartermaster in a dark field uniform with a cyan stripe,
  a cap, a respirator hanging from the neck and a heavy pack (idle, walk, offer).
Run: python3 tools/gen_meg_geo.py
"""
import math
import random
from geo_lib import Geo, keys, wave, ramp, snaps, clamp
from gen_mobs_geo import eye, SIDES


def fur(base, dark=(-38, -30, -22), light=(26, 22, 14), seed=7):
    """Soft fur: base colour, darker strands running down, lighter tips."""
    rnd = random.Random(seed)

    def paint(g, r, face, alpha):
        u, v, w, h = r
        for j in range(h):
            for i in range(w):
                t = rnd.random()
                c = list(base)
                if t < 0.22:
                    c = [c[k] + dark[k] * (0.4 + 0.6 * rnd.random()) for k in range(3)]
                elif t > 0.86:
                    c = [c[k] + light[k] for k in range(3)]
                if face == 'down':
                    c = [x * 0.82 for x in c]
                if face == 'up':
                    c = [x * 1.06 for x in c]
                g.px(u + i, v + j, tuple(clamp(x) for x in c) + (alpha,))
    return paint


def cloth(base, seam=None, seed=3):
    rnd = random.Random(seed)

    def paint(g, r, face, alpha):
        u, v, w, h = r
        for j in range(h):
            for i in range(w):
                d = rnd.randint(-6, 6)
                c = [clamp(base[k] + d) for k in range(3)]
                if face == 'down':
                    c = [int(x * 0.8) for x in c]
                g.px(u + i, v + j, tuple(c) + (alpha,))
        if seam and face in ('north', 'south', 'east', 'west') and w >= 3:
            for j in range(h):
                g.px(u + w // 2, v + j, seam + (alpha,))
    return paint


def flat(col):
    rnd = random.Random(sum(col))

    def paint(g, r, face, alpha):
        u, v, w, h = r
        for j in range(h):
            for i in range(w):
                d = rnd.randint(-4, 4)
                g.px(u + i, v + j, tuple(clamp(col[k] + d) for k in range(3)) + (alpha,))
    return paint


# =================================================================================================
def dog():
    g = Geo('meg_dog', seed=5050)
    GOLD = fur((206, 156, 84))
    CREAM = fur((232, 200, 146), seed=9)
    EAR = fur((176, 120, 60), seed=11)
    NOSE = flat((34, 28, 26))
    COLLAR = flat((40, 150, 170))
    TAG = flat((214, 196, 120))

    def face(g, r):
        u, v, w, h = r
        for cx in (1, w - 2):                                                    # dark, friendly eyes
            g.px(u + cx, v + 2, (32, 22, 16)); g.px(u + cx, v + 3, (24, 16, 12))
            g.px(u + cx, v + 2, (32, 22, 16))
        for i in range(1, w - 1):
            g.px(u + i, v + h - 1, (214, 166, 100))

    g.bone('root', None, [0, 0, 0])
    g.bone('body', 'root', [0, 10, 0])
    g.cube('body', [-3, 7, -6], [6, 6, 13], GOLD)
    g.cube('body', [-2.6, 6.6, -6.2], [5.2, 1.2, 9], CREAM)                      # pale belly
    g.cube('body', [-3.4, 8, -7], [6.8, 5.6, 4.5], GOLD, inflate=0.1)           # thick chest ruff
    g.bone('neck', 'body', [0, 11.5, -6.5], [-20, 0, 0])
    g.cube('neck', [-2.2, 10, -9], [4.4, 4.2, 3.4], GOLD)
    g.cube('neck', [-2.4, 10.4, -8.4], [4.8, 0.8, 2.4], COLLAR)                 # collar
    g.cube('neck', [-0.5, 9.4, -9.3], [1, 1, 0.3], TAG)                          # name tag
    g.bone('head', 'neck', [0, 13, -9])
    g.cube('head', [-2.5, 12, -13], [5, 5, 4.5], GOLD, face=None)
    g.cube('head', [-2.5, 12, -13.05], [5, 5, 0.1], GOLD, face=face)
    g.cube('head', [-1.5, 12, -16], [3, 2.6, 3.2], CREAM)                        # muzzle
    g.cube('head', [-0.7, 13.9, -16.4], [1.4, 0.9, 0.6], NOSE)
    g.bone('jaw', 'head', [0, 12.2, -13])
    g.cube('jaw', [-1.3, 11.3, -15.6], [2.6, 0.9, 2.8], CREAM)
    for side, s in SIDES:
        g.bone('ear_' + side, 'head', [s * 2.4, 16.6, -11], [0, 0, s * 12])
        g.cube('ear_' + side, [s * 2.4 - (1.6 if s > 0 else 0) + (0 if s > 0 else -0.0), 12.6, -12], [1.6, 4, 2.6], EAR,
               rot=[0, 0, s * 8], pivot=[s * 2.4, 16.6, -11])
    for side, s in SIDES:
        for end, z in (('f', -4.2), ('b', 4.6)):
            b = 'leg_%s%s' % (end, side)
            g.bone(b, 'body', [s * 2, 8, z])
            g.cube(b, [s * 2 - 1, 0.6, z - 1], [2, 7.6, 2], GOLD)
            g.cube(b, [s * 2 - 1.15, 0, z - 1.6], [2.3, 1.1, 2.6], CREAM)       # paw
            if end == 'b':
                g.cube(b, [s * 2 - 1.3, 4.5, z - 0.6], [2.6, 3.6, 3], GOLD)     # thigh feathering
    g.bone('tail', 'body', [0, 12, 7], [-35, 0, 0])
    g.cube('tail', [-0.9, 11, 7], [1.8, 1.8, 7.5], GOLD, rot=[-15, 0, 0], pivot=[0, 12, 7])
    g.cube('tail', [-1.3, 10.4, 9], [2.6, 1.2, 5], CREAM, rot=[-15, 0, 0], pivot=[0, 12, 7])

    A = {}
    L = 3.0
    A["idle"] = {"loop": True, "animation_length": L, "bones": {
        "tail": {"rotation": wave(L, [0, 26, 0], 0, n=12)}, "body": {"position": wave(L, [0, 0.15, 0], 0, n=6)},
        "head": {"rotation": snaps(L, [(1.0, 0.8, [6, 14, 0]), (2.2, 0.5, [0, -10, 4])], dur=0.25)},
        "jaw": {"rotation": snaps(L, [(0.4, 1.6, [14, 0, 0])], dur=0.2)}}}

    def gait(Lg, a):
        return {"leg_fr": {"rotation": wave(Lg, a)}, "leg_bl": {"rotation": wave(Lg, a)},
                "leg_fl": {"rotation": wave(Lg, -a)}, "leg_br": {"rotation": wave(Lg, -a)},
                "body": {"position": wave(Lg, [0, 0.4, 0], 0, n=12)}, "tail": {"rotation": wave(Lg, [0, 30, 0], 0, n=12)},
                "head": {"rotation": wave(Lg, [3, 0, 0], 0.7, n=12)}, "jaw": {"rotation": keys([(0, [12, 0, 0]), (Lg, [12, 0, 0])])}}
    A["walk"] = {"loop": True, "animation_length": 0.8, "bones": gait(0.8, 26)}
    # asleep: lying down, legs folded, head on the front paws, slow breathing, now and then an ear twitches
    L = 4.0
    lie = {"body": {"position": keys([(0, [0, -5.2, 0]), (L, [0, -5.2, 0])]), "rotation": wave(L, [1.2, 0, 0], 0, n=8, base=(0, 0, 4))},
           "leg_fr": {"rotation": keys([(0, [-80, 0, 0]), (L, [-80, 0, 0])])}, "leg_fl": {"rotation": keys([(0, [-80, 8, 0]), (L, [-80, 8, 0])])},
           "leg_br": {"rotation": keys([(0, [72, 0, -20]), (L, [72, 0, -20])])}, "leg_bl": {"rotation": keys([(0, [72, 0, 20]), (L, [72, 0, 20])])},
           "neck": {"rotation": keys([(0, [24, 0, 0]), (L, [24, 0, 0])])},
           "head": {"rotation": wave(L, [1.5, 0, 0], 0.4, n=8, base=(30, 18, 8))},
           "tail": {"rotation": keys([(0, [30, 60, 0]), (L, [30, 60, 0])])},
           "ear_l": {"rotation": snaps(L, [(2.7, 0.08, [0, 0, -14])], dur=0.05)}}
    A["sleep"] = {"loop": True, "animation_length": L, "bones": lie}
    return g.save(A)


# =================================================================================================
def quartermaster():
    g = Geo('meg_quartermaster', seed=6060)
    SUIT = cloth((38, 44, 56), seam=(28, 32, 42))
    SUIT2 = cloth((50, 58, 72), seed=5)
    STRIPE = flat((60, 200, 214))
    SKIN = flat((196, 152, 120))
    BOOT = flat((26, 24, 24))
    CAP = cloth((30, 34, 44), seed=8)
    PACK = cloth((72, 70, 58), seed=12)
    MASK = flat((54, 58, 60))
    FILTER = flat((150, 156, 150))
    BADGE = flat((214, 190, 90))

    def face(g, r):
        u, v, w, h = r
        for cx in (1, w - 3):
            g.px(u + cx, v + 3, (240, 236, 228)); g.px(u + cx + 1, v + 3, (40, 60, 70))
        for i in range(1, w - 1):
            g.px(u + i, v + 2, (90, 66, 50))                                      # brows
        g.px(u + w // 2, v + 4, (176, 132, 104)); g.px(u + w // 2, v + 5, (170, 124, 98))
        for i in range(2, w - 2):
            g.px(u + i, v + 6, (140, 92, 80))                                     # a thin, patient mouth
        for i in range(w):
            g.px(u + i, v + h - 1, (150, 112, 90))                                # stubble

    def chest(g, r):
        u, v, w, h = r
        for j in range(h):
            g.px(u + 1, v + j, (60, 200, 214))                                     # cyan stripe down the front
        for a in range(2):
            for b in range(2):
                g.px(u + w - 3 + a, v + 2 + b, (214, 190, 90))                     # M.E.G. badge

    g.bone('root', None, [0, 0, 0])
    g.bone('body', 'root', [0, 12, 0])
    g.cube('body', [-4, 12, -2], [8, 12, 4], SUIT, face=None)
    g.cube('body', [-4, 12, -2.05], [8, 12, 0.1], SUIT, face=chest)
    g.cube('body', [-4.3, 12, -2.3], [8.6, 1.6, 4.6], flat((30, 28, 26)))       # belt
    g.cube('body', [2.2, 12.2, -2.6], [1.4, 1.2, 0.6], BADGE)
    g.bone('pack', 'body', [0, 20, 2])
    g.cube('pack', [-3.5, 14, 2], [7, 9, 3.6], PACK)
    g.cube('pack', [-3, 23, 2.3], [6, 1.6, 2.6], flat((120, 84, 50)))           # rolled mat
    g.cube('pack', [3.5, 15, 2.6], [1, 4, 2], FILTER)                             # spare filter on the side
    g.bone('head', 'body', [0, 24, 0])
    g.cube('head', [-4, 24, -4], [8, 8, 8], SKIN, face=None)
    g.cube('head', [-4, 24, -4.05], [8, 8, 0.1], SKIN, face=face)
    g.cube('head', [-4.3, 30, -4.3], [8.6, 2.6, 8.6], CAP)
    g.cube('head', [-4, 30, -7], [8, 0.6, 3], CAP)                                # peak
    g.cube('head', [-1, 30.6, -4.5], [2, 1.2, 0.3], STRIPE)
    g.bone('mask', 'body', [0, 23, -2])
    g.cube('mask', [-2.5, 20.5, -3.6], [5, 3, 1.8], MASK)                        # respirator hanging at the chest
    g.cube('mask', [-3.5, 20.8, -4.3], [1.6, 1.6, 1.6], FILTER)
    g.cube('mask', [1.9, 20.8, -4.3], [1.6, 1.6, 1.6], FILTER)
    for side, s in SIDES:
        g.bone('arm_' + side, 'body', [s * 5, 22, 0])
        g.cube('arm_' + side, [s * 5 - 1.5 + (0 if s > 0 else 0), 12, -1.5], [3, 11, 3], SUIT2)
        g.cube('arm_' + side, [s * 5 - 1.55, 16, -1.55], [3.1, 1, 3.1], STRIPE)
        g.cube('arm_' + side, [s * 5 - 1.3, 11, -1.3], [2.6, 1.4, 2.6], SKIN)
        g.bone('leg_' + side, 'root', [s * 2, 12, 0])
        g.cube('leg_' + side, [s * 2 - 2, 2.5, -2], [4, 9.5, 4], SUIT)
        g.cube('leg_' + side, [s * 2 - 2.2, 6, -2.2], [1.4, 2.6, 2.4] if s < 0 else [1.4, 2.6, 2.4], PACK)   # cargo pocket
        g.cube('leg_' + side, [s * 2 - 2.1, 0, -2.6], [4.2, 2.8, 4.8], BOOT)

    A = {}
    L = 4.0
    A["idle"] = {"loop": True, "animation_length": L, "bones": {
        "body": {"position": wave(L, [0, 0.2, 0], 0, n=8)},
        "head": {"rotation": snaps(L, [(1.2, 1.0, [4, 18, 0]), (2.8, 0.6, [-2, -12, 0])], dur=0.3)},
        "arm_l": {"rotation": wave(L, [2, 0, 2], 0, n=8)}, "arm_r": {"rotation": wave(L, [2, 0, -2], 1, n=8)}}}

    def walk(Lw, a):
        return {"leg_l": {"rotation": wave(Lw, [a, 0, 0], 0)}, "leg_r": {"rotation": wave(Lw, [a, 0, 0], math.pi)},
                "arm_l": {"rotation": wave(Lw, [a * 0.7, 0, 0], math.pi)}, "arm_r": {"rotation": wave(Lw, [a * 0.7, 0, 0], 0)},
                "body": {"position": wave(Lw, [0, 0.4, 0], 0, n=12)}, "pack": {"rotation": wave(Lw, [2, 0, 0], 0.5, n=12)}}
    A["walk"] = {"loop": True, "animation_length": 1.1, "bones": walk(1.1, 26)}
    A["run"] = {"loop": True, "animation_length": 0.6, "bones": walk(0.6, 40)}
    A["offer"] = {"loop": False, "animation_length": 1.2, "bones": {
        "arm_r": {"rotation": ramp([(0, [0, 0, 0]), (0.3, [-70, -10, 0]), (0.9, [-70, -10, 0]), (1.2, [0, 0, 0])])},
        "head": {"rotation": ramp([(0, [0, 0, 0]), (0.3, [12, 0, 0]), (1.2, [0, 0, 0])])}}}
    return g.save(A)


if __name__ == '__main__':
    for f in (dog, quartermaster):
        g = f()
        print('%-20s bones %3d  cubes %3d' % (g.name, len(g.bones), sum(len(b['cubes']) for b in g.bones)))
