"""Square project logos (1024), some of them also as short loops. Uses the development steps of make_banners_0570."""
import os, sys, importlib.util
import numpy as np, cv2
from PIL import Image, ImageDraw, ImageFont, ImageFilter
H = os.path.dirname(os.path.abspath(__file__))
sp = importlib.util.spec_from_file_location('b', f'{H}/make_banners_0570.py'); b = importlib.util.module_from_spec(sp); sp.loader.exec_module(b)
N = 1024; OUT = f'{b.D}/logos'; os.makedirs(OUT, exist_ok=True)
yy, xx = np.mgrid[0:N, 0:N].astype(np.float32)
def shot(k, box, e=1.0):
    im = cv2.imread(f'{b.D}/shots/{k}.png')[box[1]:box[3], box[0]:box[2], ::-1]
    n = b.DEV[k][5]
    if n: im = cv2.bilateralFilter(im, 0, n * 2.2, 2.2)
    a = cv2.resize(im.astype(np.float32) / 255, (N, N), interpolation=cv2.INTER_CUBIC).clip(0, 1)
    return b.develop(a, k, e)
def word(t, w, y, font=b.TITLE, stretch=1.0, h=None):
    """Mask of a word drawn exactly w wide; returns (mask 0..1, bottom)."""
    f = b.font(font, 700); l, tp, r, bt = f.getbbox(t)
    m = Image.new('L', (r - l, bt - tp), 0); ImageDraw.Draw(m).text((-l, -tp), t, font=f, fill=255)
    hh = int(h or (bt - tp) * w / (r - l) * stretch); m = m.resize((w, hh), Image.LANCZOS)
    o = Image.new('L', (N, N), 0); o.paste(m, ((N - w) // 2, int(y))); return np.asarray(o).astype(np.float32)[..., None] / 255, int(y) + hh
def grow(m, r): return cv2.dilate(m, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (2 * r + 1, 2 * r + 1)))[..., None] if r else m
def C(*c): return np.array(c, np.float32)
def shade(a, m, k=.85, s=26, d=10): 
    s_ = b.blur(np.roll(m, d, 0), s); return a * (1 - k * np.clip(s_ * 1.5, 0, 1))
def solid(a, m, top, bot, depth=16, side=C(.25, .15, .03)):
    """Letters with thickness, gradient, bevel."""
    ed = m.copy()
    for i in range(depth): ed = np.maximum(ed, np.roll(m, i + 1, 0))
    a = shade(a, ed); a = a * (1 - ed) + side * ed
    r = np.where(m.max((1, 2)) > .5)[0]; t = np.clip((yy - r[0]) / (r[-1] - r[0]), 0, 1)[..., None]
    col = C(*top) * (1 - t) + C(*bot) * t
    up = np.clip(m - np.roll(m, 5, 0), 0, 1); dn = np.clip(m - np.roll(m, -5, 0), 0, 1)
    return a * (1 - m) + (col + up * .35 - dn * .28).clip(0, 1.4) * m
def neon(a, m, col, on=1.0):
    col = C(*col); inner = m - cv2.erode(m, np.ones((17, 17)))[..., None]; core = inner - cv2.erode(inner, np.ones((7, 7)))[..., None] * 0
    a = a * (1 - .80 * np.clip(b.blur(grow(m, 10), 16) * 1.3, 0, 1))
    tube = cv2.GaussianBlur(inner, (0, 0), 1.2)[..., None]; hot = cv2.GaussianBlur(cv2.erode(inner, np.ones((5, 5))), (0, 0), 1.2)[..., None]
    a = a * (1 - tube) + (col * (.12 + .95 * on)) * tube
    a = a + hot * .9 * on
    return a + (b.blur(inner, 10) * 1.0 + b.blur(inner, 34) * 1.3 + b.blur(inner, 110) * 1.3) * col * on
def out(a, amount=1.4, grain=.014, edge=(236, 204, 108)):
    v = np.hypot(xx - N / 2, yy - N / 2)[..., None] / (N * .5); a = a * (1 - .5 * b.smooth(.75, 1.4, v))
    im = b.lens(a, amount, grain)
    if edge:
        d = ImageDraw.Draw(im); d.rectangle([0, 0, N - 1, N - 1], outline=edge, width=12); d.rectangle([12, 12, N - 13, N - 13], outline=(20, 14, 6), width=5)
    return im
def grin(size):
    t = np.asarray(Image.open(f'{H}/../../src/main/resources/assets/office_rooms/textures/entity/smiler_glowmask.png').convert('RGBA')).astype(int)
    m = Image.fromarray((((t[..., :3].max(2) > 90) & (t[..., 3] > 60)) * 255).astype(np.uint8))
    m = m.crop(m.getbbox()); k = size // m.width; return m.resize((m.width * k, m.height * k), Image.NEAREST)

def smiler(on=1.0, dx=0, wide=1.0):
    a = shot('maze', (1230, 330, 2130, 1230), .75) * C(.60, .56, .46) * .55
    d = np.hypot((xx - 512) / 420, (yy - 330) / 330)[..., None]
    a = a * (.05 + .95 * b.smooth(.55, 1.5, d))                                       # the dark it sits in
    g = grin(int(640 * wide)); o = Image.new('L', (N, N), 0); o.paste(g, ((N - g.width) // 2 + dx, 305 - g.height // 2)); m = np.asarray(o).astype(np.float32)[..., None] / 255
    a = a * (1 - m) + C(1.15, 1.2, 1.25) * m * on
    a = a + (b.blur(m, 9) * .5 + b.blur(m, 36) * .75 + b.blur(m, 120) * .9) * C(.55, .80, 1.05) * on
    m1, y = word('OFFICE', 860, 590, h=190); m2, _ = word('ROOMS', 860, 790, h=190)
    return out(solid(a, np.maximum(m1, m2), (1.05, .98, .80), (.98, .70, .20), 12), 3.0 if on > .5 else 9.0)
def mall(p=1.0, t=1.0):
    a = b.finish(shot('mall', (1080, 0, 2340, 1260), 1.0), focus=(.5, .5), text='none', bloom=1.0, shaft=.8, haze=.05, dof=.5, dustn=0) * .62
    m1, _ = word('OFFICE', 880, 230, h=270); m2, _ = word('ROOMS', 880, 540, h=270)
    return out(neon(neon(a, m1, (1.0, .16, .52), p), m2, (.10, .95, .82), t), 1.6, edge=(255, 92, 160))
def cinema():
    a = b.finish(shot('cinema', (1640, 575, 2290, 1225), 1.05), focus=(.55, .3), text='none', bloom=1.3, shaft=1.5, haze=.10, dof=.4, dustn=120)
    k = b.smooth(520, 680, yy)[..., None]; a = a * (1 - .88 * k)
    m1, _ = word('OFFICE', 860, 640, h=155); m2, _ = word('ROOMS', 860, 812, h=155)
    a = solid(a, np.maximum(m1, m2), (1.1, 1.0, .72), (1.0, .60, .10), 14, C(.36, .03, .03)); im = out(a, 1.6, edge=None); d = ImageDraw.Draw(im)
    d.rectangle([0, 0, N - 1, N - 1], outline=(120, 16, 18), width=40); d.rectangle([40, 40, N - 41, N - 41], outline=(236, 190, 90), width=5)
    A = np.asarray(im).astype(np.float32); L = np.zeros((N, N), np.uint8)
    for i in range(16):                                                              # marquee bulbs
        q = 20 + i * (N - 40) // 15
        for x, y in ((q, 20), (q, N - 20), (20, q), (N - 20, q)): cv2.circle(L, (int(x), int(y)), 11, 255, -1, cv2.LINE_AA)
    M = L.astype(np.float32)[..., None] / 255; A = A * (1 - M) + C(255, 240, 190) * M + (b.blur(M, 9) * .9 + b.blur(M, 26) * .9) * C(255, 170, 60)
    return Image.fromarray(A.clip(0, 255).astype(np.uint8))
def maze():
    a = b.finish(shot('maze', (1470, 330, 2270, 1130), 1.15), focus=(.72, .3), text='none', bloom=1.0, shaft=.8, haze=.08, hazecol=(1, .86, .4), dof=.4, dustn=60) * C(1.10, 1.02, .68)
    m1, _ = word('OFFICE', 880, 520, h=210); m2, _ = word('ROOMS', 880, 750, h=210); m = np.maximum(m1, m2)
    a = a + b.blur(grow(m, 14), 22) * C(.5, .36, .05)
    o = grow(m, 9); a = shade(a, o, .7, 18, 12); a = a * (1 - o) + C(1.05, .80, .16) * o
    return out(a * (1 - m) + C(.035, .028, .015) * m, 1.2, edge=(24, 18, 6))
def hound():
    a = shot('waiting', (2150, 640, 2610, 1100), 1.1)
    g = b.lum(a); a = a * .35 + g * C(1.0, .16, .10) * .85
    eyes = np.zeros((N, N, 1), np.float32)
    E = cv2.resize(cv2.imread(f'{b.D}/shots/waiting.png')[640:1100, 2150:2610], (N, N), interpolation=cv2.INTER_NEAREST).min(2); eyes[..., 0] = (E > 150) * (yy < 420)
    n, lab, st, _ = cv2.connectedComponentsWithStats((eyes[..., 0] > 0).astype(np.uint8)); keep = sorted(range(1, n), key=lambda i: -st[i, 4])[:2]
    eyes[..., 0] = np.isin(lab, keep)
    a = a * (.15 + .85 * (1 - b.smooth(.45, 1.35, np.hypot((xx - 470) / 520, (yy - 330) / 480)[..., None])))
    a = a * (1 - eyes) + eyes * 1.3 + (b.blur(eyes, 10) * .9 + b.blur(eyes, 40) * 2.2 + b.blur(eyes, 100) * 2.5) * C(1, .22, .12)
    m1, _ = word('OFFICE', 860, 590, h=190); m2, _ = word('ROOMS', 860, 790, h=190); m = np.maximum(m1, m2); a = shade(a, m, .95, 30, 6)
    r = np.random.default_rng(12); g = m.copy(); y = 0
    while y < N:                                                                     # torn scan lines
        h = int(r.integers(8, 46)); g[y:y + h] = np.roll(m[y:y + h], int(r.normal(0, 13)) if r.random() < .5 else 0, 1); y += h
    for c, dx in ((0, -11), (1, 0), (2, 11)):
        q = np.roll(g, dx, 1)[..., 0]; a[..., c] = a[..., c] * (1 - q) + q * 1.12
    a[::4] *= .72; return out(a, 5, .03, edge=(214, 40, 34))
def atrium():
    a = b.finish(shot('atrium', (1085, 0, 2454, 1369), 1.2), focus=(.5, .45), text='none', bloom=1.4, shaft=1.6, haze=.12, dof=.4, dustn=200)
    a = a * (1 - .45 * np.exp(-((yy - 512) / 300) ** 4))[..., None]
    m1, _ = word('OFFICE', 880, 225, h=275); m2, _ = word('ROOMS', 880, 535, h=275); m = np.maximum(m1, m2)
    a = solid(a, m, (1.10, 1.02, .84), (.95, .62, .16), 20); return out(a + (b.blur(m, 30) * .16 + b.blur(m, 90) * .22) * C(1, .72, .28), 1.6)
def gif(name, frames):
    fr = [f.resize((400, 400), Image.LANCZOS) for f, _ in frames]; pal = Image.new('RGB', (400, 400 * 3)); [pal.paste(fr[i % len(fr)], (0, 400 * i)) for i in range(3)]
    pal = pal.quantize(200, Image.MEDIANCUT); fr = [f.quantize(palette=pal, dither=Image.FLOYDSTEINBERG) for f in fr]
    fr[0].save(f'{OUT}/{name}.gif', save_all=True, append_images=fr[1:], duration=[d for _, d in frames], loop=0, optimize=True); print(name, os.path.getsize(f'{OUT}/{name}.gif') // 1024, 'KB')
if __name__ == '__main__':
    for n, f in (('logo_1_smiler', smiler), ('logo_2_neon', mall), ('logo_3_cinema', cinema), ('logo_4_yellow', maze), ('logo_5_glitch', hound), ('logo_6_gold', atrium)):
        f().resize((800, 800), Image.LANCZOS).save(f'{OUT}/{n}.png', optimize=True)
    a, d, f1 = smiler(), smiler(.05), smiler(.45, 6)
    gif('logo_1_smiler_animated', [(a, 1700), (d, 110), (a, 450), (f1, 80), (d, 420), (smiler(1.25, 0, 1.13), 600), (d, 160)])
    a = mall(); gif('logo_2_neon_animated', [(a, 1400), (mall(.12), 90), (a, 320), (mall(.12), 180), (a, 1000), (mall(1, .15), 90), (a, 320), (mall(1, .15), 120)])
