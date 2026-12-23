"""Office Rooms 0.51.0: the Faceling of the Deep End, an own design (GeckoLib geo + animations + texture).
A thin, slightly too tall person in damp office clothes, bare feet, wet dark hair, and no face at all: smooth pale
skin where the eyes, nose and mouth should be. Animations: idle (a slow sway, the head tilting), walk (stiff, the
arms hang still), swim (slow breaststroke).
Run: python3 tools/gen_0510_geo.py"""
import math
import random
from geo_lib import Geo, wave, snaps, ramp, clamp
from gen_mobs_geo import SIDES
from gen_meg_geo import cloth, flat


def skin(base=(214, 200, 188), seed=37):
    rnd = random.Random(seed)

    def paint(g, r, face, alpha):
        u, v, w, h = r
        for j in range(h):
            for i in range(w):
                d = rnd.randint(-5, 5)
                c = [clamp(base[k] + d - (6 if j > h * 0.7 else 0)) for k in range(3)]
                if rnd.random() < 0.03:
                    c = [clamp(x - 18) for x in c]                       # damp blotches
                if face == 'down':
                    c = [int(x * 0.82) for x in c]
                g.px(u + i, v + j, tuple(c) + (alpha,))
    return paint


def blank(g, r):
    """Where the face should be: smooth, a faint hollow where eyes would sit and a shade where the nose is not."""
    u, v, w, h = r
    for cx in (1, w - 3):
        for i in range(2):
            g.px(u + cx + i, v + 3, (198, 184, 172))
    g.px(u + w // 2, v + 4, (204, 190, 178))
    g.px(u + w // 2 - 1, v + 4, (204, 190, 178))


def hair(base=(30, 26, 24), seed=41):
    rnd = random.Random(seed)

    def paint(g, r, face, alpha):
        u, v, w, h = r
        for j in range(h):
            for i in range(w):
                c = [clamp(base[k] + rnd.randint(-6, 8)) for k in range(3)]
                if rnd.random() < 0.08:
                    c = [clamp(x + 30) for x in c]                         # wet shine
                g.px(u + i, v + j, tuple(c) + (alpha,))
    return paint


def faceling():
    g = Geo('faceling', seed=3710)
    SKIN = skin()
    SHIRT = cloth((118, 128, 134), seam=(96, 104, 110), seed=11)
    WET = cloth((92, 102, 108), seed=12)
    PANTS = cloth((44, 46, 52), seed=13)
    HAIR = hair()
    g.bone('root', None, [0, 0, 0])
    g.bone('body', 'root', [0, 13, 0])
    g.cube('body', [-3.5, 13, -2], [7, 12, 4], SHIRT)
    g.cube('body', [-3.5, 13, -2.1], [7, 5, 0.2], WET)                     # soaked to the waist
    g.cube('body', [-1, 23.5, -2.2], [2, 1.5, 0.3], SKIN)                  # open collar
    g.bone('head', 'body', [0, 25, 0])
    g.cube('head', [-3.5, 25, -3.5], [7, 8.5, 7], SKIN, face=None)
    g.cube('head', [-3.5, 25, -3.55], [7, 8.5, 0.1], SKIN, face=blank)
    g.cube('head', [-3.8, 31, -3.8], [7.6, 2.8, 7.6], HAIR)
    g.cube('head', [-3.8, 27, 1.5], [7.6, 4.5, 2.4], HAIR)                 # wet hair down the back
    g.cube('head', [-3.9, 28, -3.0], [0.6, 3.5, 4], HAIR)
    g.cube('head', [3.3, 28, -3.0], [0.6, 3.5, 4], HAIR)
    for side, s in SIDES:
        g.bone('arm_' + side, 'body', [s * 4.6, 24, 0])
        g.cube('arm_' + side, [s * 4.6 - 1.25, 13.5, -1.25], [2.5, 11, 2.5], SHIRT)
        g.cube('arm_' + side, [s * 4.6 - 1.1, 10, -1.1], [2.2, 3.6, 2.2], SKIN)       # long bare forearms
        g.cube('arm_' + side, [s * 4.6 - 0.9, 8.4, -1.0], [1.8, 1.8, 2.0], SKIN)      # hands, too long
        g.bone('leg_' + side, 'root', [s * 1.8, 13, 0])
        g.cube('leg_' + side, [s * 1.8 - 1.7, 1, -1.7], [3.4, 12, 3.4], PANTS)
        g.cube('leg_' + side, [s * 1.8 - 1.6, 0, -2.4], [3.2, 1.2, 4], SKIN)          # bare feet
    A = {}
    L = 6.0
    A["idle"] = {"loop": True, "animation_length": L, "bones": {
        "body": {"rotation": wave(L, [0, 0, 1.5], 0, n=8)},
        "head": {"rotation": snaps(L, [(1.5, 1.4, [0, 0, 14]), (3.8, 1.2, [6, -20, -6])], dur=1.2)},
        "arm_l": {"rotation": wave(L, [1, 0, 1], 0, n=8)}, "arm_r": {"rotation": wave(L, [1, 0, -1], 1, n=8)}}}
    Lw = 1.6
    A["walk"] = {"loop": True, "animation_length": Lw, "bones": {
        "leg_l": {"rotation": wave(Lw, [22, 0, 0], 0)}, "leg_r": {"rotation": wave(Lw, [22, 0, 0], math.pi)},
        "arm_l": {"rotation": wave(Lw, [2, 0, 0], 0, n=8)}, "arm_r": {"rotation": wave(Lw, [2, 0, 0], 1, n=8)},
        "head": {"rotation": wave(Lw * 2, [0, 0, 6], 0, n=8)},
        "body": {"position": wave(Lw, [0, 0.3, 0], 0, n=12)}}}
    Ls = 2.4
    A["swim"] = {"loop": True, "animation_length": Ls, "bones": {
        "body": {"rotation": ramp([(0, [60, 0, 0]), (Ls, [60, 0, 0])])},
        "head": {"rotation": ramp([(0, [-50, 0, 0]), (Ls, [-50, 0, 0])])},
        "arm_l": {"rotation": wave(Ls, [0, 0, -40], 0, base=(-150, 0, 0))}, "arm_r": {"rotation": wave(Ls, [0, 0, 40], 0, base=(-150, 0, 0))},
        "leg_l": {"rotation": wave(Ls, [16, 0, 0], 0)}, "leg_r": {"rotation": wave(Ls, [16, 0, 0], math.pi)}}}
    return g.save(A)


if __name__ == '__main__':
    g = faceling()
    print('%-20s bones %3d  cubes %3d' % (g.name, len(g.bones), sum(len(b['cubes']) for b in g.bones)))
