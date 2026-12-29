"""Square logos with an own 3x5 block alphabet in 3D: every pixel of a letter is one block of the mod."""
import os, sys, importlib.util
import numpy as np, cv2
from PIL import Image, ImageDraw
H = os.path.dirname(os.path.abspath(__file__))
sp = importlib.util.spec_from_file_location('l', f'{H}/make_logos.py'); l = importlib.util.module_from_spec(sp); sp.loader.exec_module(l)
b, C, N = l.b, l.C, l.N; T = f'{H}/../../src/main/resources/assets/office_rooms/textures/block'
G = {'O': '###/#.#/#.#/#.#/###', 'F': '###/#../##./#../#..', 'I': '#/#/#/#/#', 'C': '###/#../#../#../###', 'E': '###/#../##./#../###',
     'R': '###/#.#/##./#.#/#.#', 'M': '#...#/##.##/#.#.#/#...#/#...#', 'S': '###/#../###/..#/###'}
def tex(n, s):
    t = Image.open(f'{T}/{n}.png').convert('RGB'); t = t.crop((0, 0, t.width, t.width)).resize((s, s), Image.NEAREST); return np.asarray(t).astype(np.float32) / 255
def text(words, y0, mat, s=48, gap=20, lead=34, lit=lambda w, i, m: 0.0):
    """colour, mask, light. mat(word, letter, x, y) -> texture name or None"""
    col = np.zeros((N, N, 3), np.float32); m = np.zeros((N, N, 1), np.float32); li = np.zeros((N, N, 1), np.float32); rng = np.random.default_rng(4); y = y0
    for w, word in enumerate(words):
        W = sum(len(G[c].split('/')[0]) for c in word) * s + gap * (len(word) - 1); x = (N - W) // 2
        for i, c in enumerate(word):
            rows = G[c].split('/')
            for r, row in enumerate(rows):
                for q, v in enumerate(row):
                    if v != '#': continue
                    n = mat(w, i, q, r); t = tex(n, s) * (1 if lit(w, i, n) else rng.uniform(.92, 1.06)); e = np.ones((s, s, 1), np.float32)
                    e[:2] = 1.18; e[-2:] = .72; e[:, :2] *= 1.08; e[:, -2:] *= .82
                    Y, X = y + r * s, x + q * s
                    col[Y:Y + s, X:X + s] = t * (e if not lit(w, i, n) else 1); m[Y:Y + s, X:X + s] = 1; li[Y:Y + s, X:X + s] = lit(w, i, n)
            x += len(rows[0]) * s + gap
        y += 5 * s + lead
    return col, m, li
def put(a, col, m, li, depth=.10, vp=(512, 1250), side=.42, tint=(1, .9, .75), glow=(1, .8, .5), power=1.0, rim=5):
    """Extrudes the letters towards a point below: we look up at them."""
    n = 46
    def lay(im, z):
        M = np.float32([[z, 0, vp[0] * (1 - z)], [0, z, vp[1] * (1 - z)]]); r = cv2.warpAffine(im, M, (N, N), flags=cv2.INTER_LINEAR); return r.reshape(N, N, -1)
    back = np.zeros((N, N, 1), np.float32); body = np.zeros((N, N, 3), np.float32)
    for i in range(n, 0, -1):
        z = 1 - depth * i / n; k = lay(m, z); f = side * (1.0 - .55 * i / n)
        body = body * (1 - k) + lay(col, z) * k * f * C(*tint); back = np.maximum(back, k)
    al = np.maximum(back, m); o = np.clip(cv2.GaussianBlur(cv2.dilate(al, np.ones((2 * rim + 1,) * 2)), (0, 0), 1)[..., None], 0, 1)
    a = l.shade(a, o, .92, 30, 14); a = a * (1 - o) + C(.018, .014, .012) * o
    a = a * (1 - back) + body * back; sh = 1.12 - .22 * np.clip((l.yy % 1024) / 1024, 0, 1)[..., None]
    a = a * (1 - m) + col * sh * m * (1 + .45 * li)
    e = col * li
    return a + (b.blur(e, 8) * .35 + b.blur(e, 28) * .55 + b.blur(e, 90) * .9) * C(*glow) * power
def bg(k, box, e=1.0, dim=.7, **kw):
    q = dict(focus=(.5, .45), text='none', bloom=1.0, shaft=.8, haze=.07, dof=.9, dustn=140); q.update(kw)
    return b.finish(b.blur(l.shot(k, box, e), 1.2), **q) * dim

def face():
    a = l.shot('maze', (1230, 330, 2130, 1230), .75) * C(.60, .56, .46) * .5
    a = a * (.10 + .90 * b.smooth(.5, 1.5, np.hypot((l.xx - 512) / 520, (l.yy - 560) / 430)[..., None]))
    eye = lambda w, i, *_: w == 1 and i in (1, 2)
    a = put(a, *text(('OFFICE', 'ROOMS'), 92, lambda w, i, q, r: 'ceiling_light_on' if eye(w, i) else 'level0_wallpaper', lit=lambda w, i, n: .5 * eye(w, i)), glow=(.50, .80, 1.1), power=.75, vp=(512, 1150))
    g = l.grin(420); o = Image.new('L', (N, N), 0); g = g.crop((0, int(g.height * .36), g.width, g.height)); o.paste(g, (386 - g.width // 2, 722)); m = np.asarray(o).astype(np.float32)[..., None] / 255
    a = a * (1 - m) + C(1.15, 1.2, 1.25) * m; return l.out(a + (b.blur(m, 9) * .5 + b.blur(m, 36) * .7 + b.blur(m, 110) * .8) * C(.55, .8, 1.05), 2.2)
def yellow():
    a = bg('maze', (1470, 330, 2270, 1130), 1.0, .62)
    def mat(w, i, q, r): return 'level0_wallpaper_worn' if (w * 7 + i * 3 + q * 5 + r) % 11 == 0 else 'level0_wallpaper'
    return l.out(put(a, *text(('OFFICE', 'ROOMS'), 200, mat), tint=(1, .82, .5), side=.5), 1.3)
def pool():
    a = bg('pool', (1650, 150, 2800, 1300), 1.0, .72, hazecol=(.8, 1, .95))
    c, m, li = text(('OFFICE', 'ROOMS'), 200, lambda w, i, q, r: 'grand_bath_tile' if w else 'deep_tile'); c = c * (C(1.12, 1.12, 1.10) if 1 else 1)
    return l.out(put(a, c, m, li, tint=(.55, .95, .95), side=.55), 1.3, edge=(120, 214, 200))
def cinema():
    a = bg('cinema', (1640, 100, 2900, 1360), 1.0, .5)
    return l.out(put(a, *text(('OFFICE', 'ROOMS'), 200, lambda *_: 'cine_bulb_band', lit=lambda *_: .55), tint=(1, .5, .4), glow=(1, .62, .32), power=.8), 1.3)
def lamps():
    a = bg('office', (1750, 100, 2950, 1300), .8, .6); dead = {(0, 3), (1, 3)}
    return l.out(put(a, *text(('OFFICE', 'ROOMS'), 200, lambda w, i, q, r: 'lights_out_floodlight_off' if (w, i) in dead else 'lights_out_floodlight', lit=lambda w, i, n: 0.0 if n.endswith('off') else .8), tint=(.7, .85, 1), glow=(1, .86, .6), power=.75), 1.5)
def mix():
    a = bg('atrium', (1085, 0, 2454, 1369), 1.2, .8, shaft=1.3)
    M = [['level0_wallpaper', 'hotel_carpet', 'grand_bath_tile', 'hazard_stripes', 'cine_bulb_band', 'lights_out_container_blue'], ['deep_tile', 'grand_carpet_ochre', 'lights_out_red_lamp_on', 'cinema_wallpaper', 'grand_wallpaper_green']]
    return l.out(put(a, *text(('OFFICE', 'ROOMS'), 200, lambda w, i, q, r: M[w][i], lit=lambda w, i, n: .5 if n in ('cine_bulb_band', 'lights_out_red_lamp_on') else 0.0), tint=(1, .88, .72), glow=(1, .6, .3), power=.7), 1.4)
def smiler(a, cy=806, size=430, eyes=1.0):
    """The whole Smiler in the dark below the letters: a ragged black shape, eyes and teeth."""
    g = l.grin(size); cx = N // 2; k = 24; rng = np.random.default_rng(9); body = np.zeros((N, N), np.float32)
    rx, ry = g.width * .66, g.height * .74
    for y in range(0, N, k):
        for x in range(0, N, k):
            d = np.hypot((x + k / 2 - cx) / rx, (y + k / 2 - cy) / ry); p = 1.0 if d < .86 else max(0.0, 1.25 - d) * 1.5
            if d < 1.35 and y >= 606 and rng.random() < p: body[y:y + k, x:x + k] = 1
    hz = np.exp(-(((l.xx - cx) / 430) ** 2 + ((l.yy - cy) / 250) ** 2))[..., None]
    a = a + hz * C(.10, .12, .14); B = cv2.GaussianBlur(body, (0, 0), 1.2)[..., None]; a = a * (1 - B * .97) + C(.006, .006, .008) * B
    o = Image.new('L', (N, N), 0); o.paste(g, (cx - g.width // 2, cy - g.height // 2)); m = np.asarray(o).astype(np.float32)[..., None] / 255
    a = a * (1 - m) + C(1.15, 1.2, 1.25) * m * eyes
    return a + (b.blur(m, 8) * .40 + b.blur(m, 30) * .55 + b.blur(m, 100) * .75) * C(.55, .8, 1.05) * eyes
TOP = dict(y0=62, s=45, gap=18, lead=30)
def dark(a): return a * (1 - .72 * b.smooth(470, 760, l.yy))[..., None]
def words(mat, **k): return text(('OFFICE', 'ROOMS'), mat=mat, **TOP, **k)
def s_yellow(e=1.0):
    a = dark(bg('maze', (1470, 330, 2270, 1130), 1.0, .5))
    a = put(a, *words(lambda w, i, q, r: 'level0_wallpaper_worn' if (w * 7 + i * 3 + q * 5 + r) % 11 == 0 else 'level0_wallpaper'), tint=(1, .82, .5), side=.5, vp=(512, 1000)); return l.out(smiler(a, eyes=e), 1.6)
def s_lamps(e=1.0, on=.7):
    dead = {(0, 3), (1, 3)}; a = dark(bg('office', (1750, 100, 2950, 1300), .8, .5))
    a = put(a, *words(lambda w, i, q, r: 'lights_out_floodlight_off' if (w, i) in dead or on < .1 else 'lights_out_floodlight', lit=lambda w, i, n: 0.0 if n.endswith('off') else on), tint=(.7, .85, 1), glow=(1, .82, .5), power=.7, vp=(512, 1000)); return l.out(smiler(a, eyes=e), 1.6)
def s_hotel():
    a = dark(bg('hotel', (1500, 150, 2650, 1300), .95, .5))
    a = put(a, *words(lambda w, i, q, r: 'grand_carpet_red' if w == 0 else 'grand_carpet_ochre'), tint=(1, .8, .6), side=.45, vp=(512, 1000)); return l.out(smiler(a), 1.6)
def s_mix():
    a = dark(bg('atrium', (1085, 0, 2454, 1369), 1.2, .75, shaft=1.2))
    M = [['level0_wallpaper', 'hotel_carpet', 'grand_bath_tile', 'hazard_stripes', 'cine_bulb_band', 'lights_out_container_blue'], ['deep_tile', 'grand_carpet_ochre', 'lights_out_red_lamp_on', 'cinema_wallpaper', 'grand_wallpaper_green']]
    a = put(a, *words(lambda w, i, q, r: M[w][i], lit=lambda w, i, n: .5 if n in ('cine_bulb_band', 'lights_out_red_lamp_on') else 0.0), tint=(1, .88, .72), glow=(1, .6, .3), power=.6, vp=(512, 1000)); return l.out(smiler(a), 1.6)
if __name__ == '__main__':
    for n, f in (('logo_7_face', face), ('logo_8_blocks_yellow', yellow), ('logo_9_blocks_pool', pool), ('logo_10_blocks_cinema', cinema), ('logo_11_blocks_lamps', lamps), ('logo_12_blocks_mix', mix),
                 ('logo_13_smiler_yellow', s_yellow), ('logo_14_smiler_lamps', s_lamps), ('logo_15_smiler_hotel', s_hotel), ('logo_16_smiler_mix', s_mix)):
        if not sys.argv[1:] or n in sys.argv[1:]: f().resize((800, 800), Image.LANCZOS).save(f'{l.OUT}/{n}.png', optimize=True)
    if not sys.argv[1:] or 'gif' in sys.argv[1:]:
        on, dim, off, near = s_lamps(.0), s_lamps(.0, .25), s_lamps(.0, 0.0), s_lamps(1.05, 0.0)
        l.gif('logo_14_smiler_lamps_animated', [(on, 1600), (dim, 110), (on, 420), (off, 700), (near, 1500), (off, 240)])
