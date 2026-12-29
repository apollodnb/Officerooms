"""Banner set for 0.57.0: real screenshots (shots/), developed and post processed here.
usage: make_banners_0570.py [name ...]      env BANNERS = folder with shots/, fonts/, out/ """
import math, os, sys
import cv2
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
D = os.environ.get('BANNERS', '/home/claude/banners')
ITEMS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/office_rooms/textures/item')
CREAM, GOLD = (246, 238, 220), (236, 204, 108)
LUM = np.array([.2126, .7152, .0722], np.float32)
def font(n, s): return ImageFont.truetype(f'{D}/fonts/{n}.ttf', s)
TITLE, MONO = 'BebasNeue-Regular', 'IBMPlexMono-SemiBold'

# shot: (exposure, gamma, tint of the light, tint of the shadows, saturation, denoise)
DEV = {
    'atrium':   (1.75, .98, (1.10, 1.0, .72), (.78, .95, 1.26), 1.25, 4),
    'office':   (2.2, .80, (1.06, 1.0, .84), (.84, 1.0, 1.12), 1.3, 3),
    'waiting':  (1.4, .84, (1.0, 1.0, .88), (.86, 1.0, 1.10), 1.2, 0),
    'canteen':  (1.45, .84, (1.0, 1.0, .86), (.86, .98, 1.14), 1.15, 0),
    'pool':     (1.35, .98, (.89, 1.02, 1.08), (.74, 1.06, 1.18), 1.3, 0),
    'corridor': (1.7, .88, (1.0, 1.0, .88), (.95, .95, 1.08), 1.05, 0),
    'hotel':    (1.5, .86, (1.0, 1.0, .90), (.92, .96, 1.10), 1.12, 0),
    'maze':     (1.3, .92, (1.0, 1.02, .88), (.95, 1.0, 1.0), 1.1, 0),
    'cinema':   (1.75, .84, (1.0, 1.0, .90), (.90, .95, 1.14), 1.12, 0),
    'mall':     (1.45, .90, (1.0, 1.0, .96), (.84, .98, 1.18), 1.25, 0),
    'hood':     (3.6, .86, (1.12, 1.0, .74), (.74, .95, 1.32), 1.40, 7),
    'city':     (.80, 1.22, (1.03, 1.0, .90), (.88, .98, 1.10), 1.02, 0),
    'lights':   (5.6, 1.35, (1.04, 1.0, .92), (.74, .96, 1.22), 1.7, 9),
    'ship':     (.92, 1.12, (1.0, 1.03, .98), (.80, 1.0, 1.12), 1.35, 0),
    'deep':     (3.6, .84, (.96, 1.06, .92), (.60, 1.10, 1.02), .9, 12),
    'meg':      (1.0, .98, (1.03, 1.0, .92), (.92, .97, 1.10), 1.08, 0),
}
def blur(a, s): 
    if s > 12:                                                     # big radii on a small copy
        h, w = a.shape[:2]; k = 4
        b = cv2.GaussianBlur(cv2.resize(a, (max(1, w // k), max(1, h // k)), interpolation=cv2.INTER_AREA), (0, 0), s / k)
        return cv2.resize(b, (w, h), interpolation=cv2.INTER_CUBIC).reshape(a.shape)
    return cv2.GaussianBlur(a, (0, 0), s).reshape(a.shape)
def lum(a): return (a @ LUM)[..., None]
def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)

def crop(shot, w, h, fx, fy, zoom):
    im = cv2.imread(f'{D}/shots/{shot}.png')[..., ::-1]
    n = DEV[shot][5]
    H, W = im.shape[:2]
    s = max(w / W, h / H) * zoom
    cw, ch = w / s, h / s
    x, y = (W - cw) * fx, (H - ch) * fy
    im = im[int(y):int(y + ch), int(x):int(x + cw)].copy()
    if n:                                                          # dark shots: clean the 8 bit steps before lifting them
        f = im.astype(np.float32); soft = cv2.bilateralFilter(f, 0, n * 2.0, 2.6)
        k = np.clip(lum(soft) / 26, 0, 1); col = blur(f, 9); grey = lum(soft)
        im = soft * k + (grey * col / (lum(col) + .5)) * (1 - k)
    return cv2.resize(im.astype(np.float32) / 255, (w, h), interpolation=cv2.INTER_AREA if s < 1 else cv2.INTER_CUBIC).clip(0, 1)

def develop(a, shot, exposure=1.0):
    e, g, hi, lo, sat, n = DEV[shot]
    a = a + np.random.default_rng(1).normal(0, .0016 if n else 0.0004, a.shape).astype(np.float32)
    a = a.clip(0, 1)
    l = lum(a)
    t = (l * e * exposure) ** g
    t = t * (1 + t / 2.6) / (1 + t)  * 1.30                         # soft shoulder
    a = a * (t / (l + 1e-3))
    # local contrast
    l = lum(a); base = blur(l, 38)
    a = a * np.clip(1 + .55 * (l - base) / (base + .16), .55, 1.7)
    a = a + .55 * (a - blur(a, 1.3))
    l = lum(a).clip(0, 1)
    a = l + (a - l) * sat
    k = smooth(.12, .62, l)
    a = a * (np.array(lo, np.float32) * (1 - k) + np.array(hi, np.float32) * k)
    return a.clip(0, 3).astype(np.float32)

def rays(src, cx, cy, n=36, length=.55):
    """Light shafts: the bright parts, zoomed towards (cx, cy)."""
    h, w = src.shape[:2]; k = 2
    s = cv2.resize(src, (w // k, h // k), interpolation=cv2.INTER_AREA)
    acc = np.zeros_like(s); tot = 0
    for i in range(n):
        z = 1 + length * i / n
        M = np.float32([[z, 0, cx / k * (1 - z)], [0, z, cy / k * (1 - z)]])
        f = (1 - i / n) ** 1.4
        acc += cv2.warpAffine(s, M, (w // k, h // k)) * f; tot += f
    return cv2.resize(blur(acc / tot, 2), (w, h))

def dust(w, h, light, seed, n=150, scale=1.0):
    r = np.random.default_rng(seed); out = np.zeros((h, w), np.float32)
    for i in range(n):
        x, y = int(r.uniform(0, w)), int(r.uniform(0, h))
        big = r.random() < .13
        rad = r.uniform(4, 11) * scale if big else r.uniform(.7, 1.9) * scale
        v = float(light[y, x, 0]) * (.16 if big else .8) * r.uniform(.4, 1)
        t = np.zeros_like(out[max(0, y - 40):y + 40, max(0, x - 40):x + 40])
        cv2.circle(t, (min(x, 40), min(y, 40)), int(round(rad)), v, -1, cv2.LINE_AA)
        out[max(0, y - 40):y + 40, max(0, x - 40):x + 40] += cv2.GaussianBlur(t, (0, 0), 1.6 if big else .8)
    return out[..., None]

def finish(a, focus=(.65, .5), text='left', bloom=1.0, shaft=1.0, haze=.10, hazecol=(1, .86, .62), dof=1.0, seed=7, dustn=150, dark=.86):
    h, w = a.shape[:2]
    fx, fy = focus[0] * w, focus[1] * h
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    # depth of field: sharp around the subject, soft at the edges and right in front
    d = np.hypot((xx - fx) / (w * .62), (yy - fy) / (h * 1.0))[..., None]
    m = smooth(.42, 1.05, d) * dof
    a = a * (1 - m) + blur(a, 3.4) * m
    # bloom in three sizes, light shafts
    b = np.maximum(a - .62, 0) * smooth(.5, .95, a.max(2, keepdims=True))
    b = np.minimum(b, 1.2)
    glow = blur(b, 5) * .55 + blur(b, 18) * .75 + blur(b, 60) * 1.1
    a = a + glow * .50 * bloom
    if shaft: a = a + rays(b, fx, fy) * .70 * shaft
    # haze: light hanging in the air, thicker in the distance
    far = np.exp(-(((xx - fx) / (w * .34)) ** 2 + ((yy - fy) / (h * .42)) ** 2))[..., None]
    air = blur(lum(a).clip(0, 1), 70)
    a = a * (1 - haze * far * .6) + np.array(hazecol, np.float32) * (haze * far * .55 + air * haze * .6)
    a = a + dust(w, h, air * 1.5 + .06, seed, dustn) * np.array([1, .9, .7], np.float32)
    # room for the text
    if text == 'left':
        t = 1 - smooth(.10, .66, xx / w)[..., None]
        a = a * (1 - dark * t) + np.array([.030, .026, .022], np.float32) * t
    elif text == 'center':
        t = np.exp(-(((xx - w / 2) / (w * .36)) ** 4 + ((yy - h * .5) / (h * .36)) ** 4))[..., None]
        a = a * (1 - dark * t)
    v = np.hypot((xx - w / 2) / (w * .5), (yy - h / 2) / (h * .5))[..., None]
    a = a * (1 - .52 * smooth(.62, 1.42, v))
    return a

def lens(a, amount=1.0, grain=.020, seed=3):
    """Colour fringes at the edges, film curve, grain."""
    h, w = a.shape[:2]; out = []
    for c, z in ((0, 1 + .0016 * amount), (1, 1), (2, 1 - .0016 * amount)):
        M = np.float32([[z, 0, w / 2 * (1 - z)], [0, z, h / 2 * (1 - z)]])
        out.append(cv2.warpAffine(a[..., c], M, (w, h), flags=cv2.INTER_LINEAR, borderMode=cv2.BORDER_REFLECT))
    a = np.stack(out, 2)
    a = 1 - np.exp(-a * 1.55); a = a / (1 - math.exp(-1.55 * 1.12))
    a = a.clip(0, 1); a = a * .86 + a * a * (3 - 2 * a) * .14
    g = np.random.default_rng(seed).normal(0, 1, (h, w, 1)).astype(np.float32)
    g = g * .7 + cv2.GaussianBlur(g, (0, 0), 1.0).reshape(h, w, 1) * .9
    a = a + g * grain * (1 - .55 * lum(a))
    a = a * (.985 + .015 * np.cos(np.arange(h) * math.pi * 2 / 3))[:, None, None]
    return Image.fromarray((a.clip(0, 1) * 255 + .5).astype(np.uint8))

# ---- lettering
def tw(t, f, sp): return sum(f.getlength(c) + sp for c in t) - sp
def mask(size, x, y, t, f, sp):
    m = Image.new('L', size, 0); d = ImageDraw.Draw(m)
    for c in t: d.text((x, y), c, font=f, fill=255); x += f.getlength(c) + sp
    return m
def title(img, x, y, t, f, sp, glow=(255, 190, 90)):
    m = mask(img.size, x, y, t, f, sp); box = m.getbbox()
    sh = m.filter(ImageFilter.GaussianBlur(9)); img.paste((0, 0, 0), (0, 0), sh.point(lambda p: int(p * .75)))
    a = np.asarray(img).astype(np.float32); M = np.asarray(m).astype(np.float32)[..., None] / 255
    g = (blur(M, 6) * .30 + blur(M, 22) * .42 + blur(M, 60) * .38) * np.array(glow, np.float32)
    a = 255 - (255 - a) * (1 - g / 255 * .9)
    # brass to cream, lit from above, with a thin bevel
    yy = np.clip((np.arange(img.size[1]) - box[1]) / (box[3] - box[1]), 0, 1)[:, None, None].astype(np.float32)
    col = np.array([255, 250, 236], np.float32) * (1 - yy) + np.array([232, 200, 128], np.float32) * yy
    up = np.clip(M - np.roll(M, 2, 0), 0, 1); dn = np.clip(M - np.roll(M, -2, 0), 0, 1)
    col = col + up * 45 - dn * 75
    a = a * (1 - M) + col.clip(0, 255) * M
    return Image.fromarray(a.clip(0, 255).astype(np.uint8))
def line(img, x, y, t, f, sp, fill):
    m = mask(img.size, x, y, t, f, sp)
    img.paste((0, 0, 0), (0, 0), m.filter(ImageFilter.GaussianBlur(4)))
    img.paste((0, 0, 0), (2, 2), m); img.paste(fill, (0, 0), m)
def plaque(img, x, y, t, size=23, center=False):
    f = font(MONO, size); w = int(tw(t, f, 4)) + 40; h = size + 22
    if center: x = int(x - w / 2)
    s = Image.new('L', img.size, 0); ImageDraw.Draw(s).rectangle([x + 3, y + 5, x + w + 3, y + h + 5], fill=210)
    img.paste((0, 0, 0), (0, 0), s.filter(ImageFilter.GaussianBlur(6)))
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    v = 1.10 - .42 * yy / h + .22 * np.exp(-((xx - w * .3 + yy * .8) / 26) ** 2)
    v += np.random.default_rng(5).normal(0, .035, (h, 1)).astype(np.float32)
    p = Image.fromarray((np.array([196, 160, 78], np.float32) * v[..., None]).clip(0, 255).astype(np.uint8)); d = ImageDraw.Draw(p)
    d.rectangle([0, 0, w - 1, h - 1], outline=(84, 62, 22), width=2); d.rectangle([5, 5, w - 6, h - 6], outline=(122, 94, 38))
    for cx in (12, w - 13): d.ellipse([cx - 2, h // 2 - 2, cx + 2, h // 2 + 2], fill=(92, 68, 26))
    xx = 20
    for c in t: d.text((xx, 8), c, font=f, fill=(38, 27, 8)); xx += f.getlength(c) + 4
    img.paste(p, (x, y))
def frame(img):
    """A lit tube along the top, a thin gold line around the picture."""
    w, h = img.size
    a = np.asarray(img).astype(np.float32); y = np.arange(h)[:, None, None].astype(np.float32)
    a = 255 - (255 - a) * (1 - np.exp(-y / 16) * .34 * np.array([1, .78, .40], np.float32))
    img = Image.fromarray(a.clip(0, 255).astype(np.uint8)); o = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = ImageDraw.Draw(o)
    d.rectangle([16, 18, w - 17, h - 17], outline=GOLD + (62,), width=1)
    for x, y, i, j in ((16, 18, 1, 1), (w - 17, 18, -1, 1), (16, h - 17, 1, -1), (w - 17, h - 17, -1, -1)):
        d.line([(x, y), (x + 30 * i, y)], fill=GOLD + (235,), width=3); d.line([(x, y), (x, y + 30 * j)], fill=GOLD + (235,), width=3)
    d.rectangle([0, 0, w, 4], fill=(255, 226, 150, 255)); d.rectangle([0, h - 4, w, h], fill=GOLD + (255,))
    return Image.alpha_composite(img.convert('RGBA'), o).convert('RGB')
def save(img, name): img.save(f'{D}/out/{name}.png', optimize=True); print(name, img.size, os.path.getsize(f'{D}/out/{name}.png') // 1024, 'KB')

def section(name, tag, t, sub, shot, fx=.5, fy=.5, zoom=1.0, exposure=1.0, **kw):
    W, H = 1600, 400
    img = lens(finish(develop(crop(shot, W, H, fx, fy, zoom), shot, exposure), seed=len(name) * 7, **kw))
    plaque(img, 74, 74, tag)
    s = 142
    while tw(t, font(TITLE, s), 5) > 980: s -= 2
    img = title(img, 70, 126 + (142 - s) // 2, t, font(TITLE, s), 5)
    d = ImageDraw.Draw(img); f = font(MONO, 25)
    rows = sub.split('|'); d.rectangle([74, 281, 78, 281 + 36 * len(rows) - 4], fill=GOLD)
    for i, r in enumerate(rows): line(img, 96, 279 + 36 * i, r, f, 1.2, CREAM if i else GOLD)
    save(frame(img), name)

def header(name):
    W, H = 1600, 640
    img = lens(finish(develop(crop('atrium', W, H, .5, .42, 1.0), 'atrium', 1.1), focus=(.52, .46), text='center', bloom=1.1, shaft=.7, haze=.10, dof=.7, dustn=260, dark=.45), 1.4)
    t = 'OFFICE ROOMS'; f = font(TITLE, 268)
    plaque(img, W // 2, 92, 'YOU FELL THROUGH THE FLOOR OF THE WORLD', 22, True)
    img = title(img, (W - tw(t, f, 12)) / 2, 128, t, f, 12)
    d = ImageDraw.Draw(img); d.rectangle([W / 2 - 80, 422, W / 2 + 80, 426], fill=GOLD)
    for y, s, z, c in ((446, 'AN ENDLESS LIMINAL OFFICE FOR MINECRAFT', 34, GOLD), (506, '90+ FLOORS  ·  10 MEGASTRUCTURES  ·  12 ARTIFACTS  ·  170 QUESTS', 24, CREAM), (546, 'FORGE 1.20.1  ·  NEOFORGE 1.21.1', 24, CREAM)):
        q = font(MONO, z); line(img, (W - tw(s, q, 3)) / 2, y, s, q, 3, c)
    save(frame(img), name)

TILES = [  # label, small line, shot, fx, fy, zoom, exposure
    ('THE POOLROOMS', 'NO LIFEGUARD ON DUTY', 'pool', .60, .5, 1.12, 1), ('THE HOTEL', 'NINE STOREYS', 'hotel', .36, .2, 1.0, 1.1), ('THE MAZE', 'MIND THE GAPS', 'maze', .60, .5, 1.0, 1.1),
    ('THE CINEMA', 'TWENTY HALLS', 'cinema', .62, .4, 1.0, 1.1), ('THE DEAD MALL', 'EVERYTHING MUST GO', 'mall', .5, .4, 1.0, 1.1), ('THE NEIGHBOURHOOD', 'NOBODY IS HOME', 'hood', .52, .55, 1.3, 1.1),
    ('LIGHTS OUT', 'FREEZE ON STOP', 'lights', .5, .5, 1.05, 1.1), ('THE SS FUN =)', 'GATE 26 IS BOARDING', 'ship', .43, .62, 1.0, 1.0), ('THE DEEP END', 'LEVEL 37.1', 'deep', .60, .42, 1.35, 1.1), ('THE ENDLESS CITY', 'LEVEL 11', 'city', .5, .5, 1.0, 1)]
def megastructures(name):
    """Ten photographs on a dark wall."""
    W, H = 1600, 900
    bg = blur(develop(crop('hotel', W, H, .5, .3, 1.0), 'hotel', .8), 9) * .42
    img = lens(finish(bg, focus=(.5, .4), text='none', bloom=.8, shaft=0, haze=.10, dof=0, dustn=260))
    plaque(img, W // 2, 52, 'HIDDEN BETWEEN NINETY FLOORS', 22, True)
    f = font(TITLE, 150); t = 'MEGASTRUCTURES'
    img = title(img, (W - tw(t, f, 9)) / 2, 88, t, f, 9)
    pw, ph, S = 284, 272, 3
    rot = [-2.6, 1.4, -1.1, 2.2, -1.8, 1.9, -1.5, 2.4, -2.1, 1.2]; dy = [6, -5, 8, -4, 5, -3, 7, -6, 3, -4]
    for i, (lab, small, shot, fx, fy, z, ex) in enumerate(TILES):
        iw, ih = (pw - 24) * S, 196 * S
        ph_ = lens(finish(develop(crop(shot, iw, ih, fx, fy, z), shot, ex * 1.12), focus=(.5, .5), text='none', bloom=1.0, shaft=.8, haze=.05, dof=0, dustn=0), 1.6, .016)
        rng = np.random.default_rng(i)
        paper = np.array([238, 229, 208], np.float32) + rng.normal(0, 3, (ph * S, pw * S, 1))
        yy, xx = np.mgrid[0:ph * S, 0:pw * S]; paper = paper * (1.03 - .12 * (yy / (ph * S))[..., None])
        c = Image.fromarray(paper.clip(0, 255).astype(np.uint8)); c.paste(ph_, (12 * S, 12 * S)); d = ImageDraw.Draw(c)
        d.rectangle([12 * S - 2, 12 * S - 2, 12 * S + iw + 1, 12 * S + ih + 1], outline=(120, 104, 74), width=2)
        ft = font(TITLE, 33 * S); d.text((14 * S, 212 * S), lab, font=ft, fill=(40, 30, 18))
        d.text((15 * S, 246 * S), small, font=font(MONO, 13 * S), fill=(140, 92, 30))
        c = c.convert('RGBA'); pad = 40 * S; big = Image.new('RGBA', (pw * S + 2 * pad, ph * S + 2 * pad), (238, 229, 208, 0)); big.paste(c, (pad, pad))
        tape = Image.new('RGBA', big.size, (0, 0, 0, 0)); cx = big.size[0] // 2 + int(rng.uniform(-60, 60)) * S // 2
        ImageDraw.Draw(tape).rectangle([cx - 38 * S, pad - 13 * S, cx + 38 * S, pad + 11 * S], fill=(232, 204, 122, 205)); tape = tape.rotate(rng.uniform(-5, 5), Image.BICUBIC, center=(cx, pad))
        big = Image.alpha_composite(big, tape).rotate(rot[i], Image.BICUBIC).resize((big.size[0] // S, big.size[1] // S), Image.LANCZOS)
        x = 56 + (i % 5) * 301 - 40; y = 268 + (i // 5) * 302 + dy[i] - 40
        al = big.getchannel('A'); sh = Image.new('L', img.size, 0); sh.paste(al, (x + 7, y + 12))
        img.paste((0, 0, 0), (0, 0), sh.filter(ImageFilter.GaussianBlur(11)).point(lambda p: int(p * .85))); img.paste(big.convert('RGB'), (x, y), al)
    save(frame(img), name)

ART = [('chlorine_pearl', 'CHLORINE PEARL'), ('faded_photograph', 'FADED PHOTOGRAPH'), ('thread_of_the_maze', 'THREAD OF THE MAZE'), ('room_key_000', 'ROOM KEY 000'), ('humming_fuse', 'HUMMING FUSE'), ('party_smile_badge', 'PARTY SMILE BADGE'),
       ('ticket_stub', 'TICKET STUB'), ('you_are_here_pin', 'YOU ARE HERE'), ('captains_compass', "CAPTAIN'S COMPASS"), ('main_breaker_handle', 'BREAKER HANDLE'), ('rusted_drain_plug', 'RUSTED DRAIN PLUG'), ('stopped_wristwatch', 'STOPPED WATCH')]
def artifacts(name):
    W, H = 1600, 660
    bg = blur(develop(crop('corridor', W, H, .5, .5, 1.0), 'corridor', .9), 7) * .5
    a = finish(bg, focus=(.5, .5), text='none', bloom=.8, shaft=0, haze=.10, dof=0, dustn=260)
    spots = [(163 + (i % 6) * 255, 330 + (i // 6) * 178) for i in range(12)]
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    for x, y in spots: a = a + (np.exp(-(((xx - x) / 74) ** 2 + ((yy - y) / 62) ** 2)) * .42)[..., None] * np.array([1, .74, .36], np.float32)
    img = lens(a); plaque(img, W // 2, 48, 'ANY TEN OF THEM MAKE THE UNDERSIDE KEY', 22, True)
    f = font(TITLE, 142); t = 'THE TWELVE ARTIFACTS'; img = title(img, (W - tw(t, f, 7)) / 2, 82, t, f, 7)
    for (x, y), (k, lab) in zip(spots, ART):
        it = Image.open(f'{ITEMS}/{k}.png').convert('RGBA'); it = it.crop((0, 0, it.width, it.width)); it = it.resize((96, 96), Image.NEAREST if 96 % it.width == 0 else Image.BOX)
        al = it.getchannel('A'); sh = Image.new('L', img.size, 0); sh.paste(al, (x - 43, y - 41)); img.paste((0, 0, 0), (0, 0), sh.filter(ImageFilter.GaussianBlur(6)))
        img.paste(it.convert('RGB'), (x - 48, y - 50), al); q = font(MONO, 18); line(img, x - tw(lab, q, .5) / 2, y + 60, lab, q, .5, CREAM)
    save(frame(img), name)

SECTIONS = {
    '01_office_update': ('NEW IN 0.57.0', 'THE OFFICE UPDATE', 'Four sectors. Deeper atriums.|Someone left the lights off.', 'office', .15, .52, 1.30, 1.05, dict(focus=(.78, .5), haze=.10)),
    '02_office_rooms': ('90+ FLOORS', 'THE OFFICE ROOMS', 'Endless floors. Fluorescent hum.|Nobody is at their desk.', 'canteen', .30, .46, 1.20, 1.0, dict(focus=(.75, .5), haze=.12)),
    '04_poolrooms': ('DEPTH UNKNOWN', 'THE POOLROOMS', 'Warm water. White tiles.|Eight legs at the end of the hall.', 'pool', .53, .55, 1.35, 1.0, dict(focus=(.72, .48), haze=.14, hazecol=(.80, 1, .95))),
    '05_hotel': ('ROOM 000', 'THE GRAND HOTEL', 'Nine storeys. No checkout.|The night staff keeps smiling.', 'hotel', .80, .42, 1.0, 1.05, dict(focus=(.70, .5), haze=.10)),
    '06_cinema': ('NOW SHOWING', 'THE PICTURE PALACE', 'About twenty halls, no two alike.|Please do not feed the audience.', 'cinema', .0, .51, 1.35, 1.1, dict(focus=(.77, .5), haze=.10)),
    '07_mall': ('EVERYTHING MUST GO', 'THE DEAD MALL', 'Four department stores, one carousel.|The dummies do not like being watched.', 'mall', .0, .40, 1.34, 1.1, dict(focus=(.67, .6), haze=.12)),
    '08_endless_city': ('LEVEL 11', 'THE ENDLESS CITY', 'Eternal noon under a white sky.|Follow the road signs.', 'city', .05, .55, 1.28, 1.0, dict(focus=(.63, .6), bloom=.55, shaft=.35, haze=.12, hazecol=(1, .97, .88), dark=.80)),
    '09_deep_end': ('LEVEL 37.1', 'THE DEEP END', 'A rotten copy, far beneath the pools.|Swim down.', 'deep', .62, .34, 1.25, 1.15, dict(focus=(.64, .5), bloom=1.3, haze=.09, hazecol=(.50, 1, .86))),
    '10_meg_base': ('TOP FLOOR', 'THE M.E.G. BASE', 'A lounge, a kitchen, a dog.|And an office of your own.', 'meg', .05, .40, 1.14, 1.0, dict(focus=(.60, .5), bloom=.8, shaft=.7, haze=.08)),
    '11_creatures': ('DO NOT RUN', 'CREATURES', 'Something is sitting in the waiting room.|It has been waiting for you.', 'waiting', .93, .62, 1.42, 1.25, dict(focus=(.70, .48), haze=.08)),
    '12_your_goal': ('LEFT OR RIGHT?', 'YOUR GOAL', 'Find ten artifacts. Build the key.|Go down.', 'corridor', .74, .56, 1.0, 1.05, dict(focus=(.62, .5), haze=.10)),
    '14_quest_book': ('14 CHAPTERS', 'THE QUEST BOOK', '170 quests, from your first day|down to the Underside.', 'hood', .72, .48, 1.22, 1.0, dict(focus=(.62, .5), bloom=1.3, haze=.08, hazecol=(.62, .78, 1))),
    '15_level0_underside': ('LEVEL 0', 'LEVEL 0 & THE UNDERSIDE', 'Above the top floor.|Beneath the bedrock.', 'maze', .04, .47, 1.30, 1.0, dict(focus=(.76, .5), haze=.10)),
    '16_installation': ('CLOCK IN', 'INSTALLATION', 'Forge 1.20.1  ·  NeoForge 1.21.1|GeckoLib required', 'lights', .02, .54, 1.32, 1.35, dict(focus=(.67, .5), haze=.10, hazecol=(.70, .82, 1))),
    '17_credits': ('GATE 26', 'CREDITS', 'Thank you for wandering the halls.|Mind the fog.', 'ship', .05, .62, 1.12, 1.0, dict(focus=(.60, .5), bloom=.6, shaft=.4, haze=.12, hazecol=(.82, .98, .94))),
}
if __name__ == '__main__':
    os.makedirs(f'{D}/out', exist_ok=True); want = sys.argv[1:]
    for n, fn in (('00_header', header), ('03_megastructures', megastructures), ('13_artifacts', artifacts)):
        if not want or n in want: fn(n)
    for n, (tag, t, sub, shot, fx, fy, z, ex, kw) in SECTIONS.items():
        if not want or n in want: section(n, tag, t, sub, shot, fx, fy, z, ex, **kw)
