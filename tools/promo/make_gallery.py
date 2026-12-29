"""Gallery pictures: the whole screenshot, lightly developed, with a small caption. JPEG, below 2 MB each."""
import os, importlib.util
import numpy as np, cv2
from PIL import Image, ImageDraw, ImageFilter
H = os.path.dirname(os.path.abspath(__file__))
sp = importlib.util.spec_from_file_location('b', f'{H}/make_banners_0570.py'); b = importlib.util.module_from_spec(sp); sp.loader.exec_module(b)
W, HH = 2560, 1018; OUT = f'{b.D}/gallery'; os.makedirs(OUT, exist_ok=True)
P = [('hotel', 'The Hotel Lobby', 'The night staff keeps smiling.', .9), ('mall', 'The Dead Mall', 'Everything must go. Everyone already did.', .95), ('cinema', 'The Abandoned Cinema', 'The popcorn is still warm.', .9),
     ('pool', 'The Poolrooms', 'Something is at the end of the hall.', .95), ('maze', 'The Maze', 'Mind the gaps.', .95), ('city', 'Level 11: The Endless City', 'Eternal noon. He has been standing there for a while.', 1.05),
     ('waiting', 'The Waiting Room', 'Please take a seat. It did.', 1.0), ('atrium', 'A Deep Atrium', 'Hundreds of windows. Nobody looks out.', .95), ('office', 'Open-Plan Office', 'Someone is working late.', .9),
     ('canteen', 'The Break Room', 'Your table is ready.', .95), ('corridor', 'Hotel Corridor', 'Left or right? It makes no difference.', .95), ('meg', 'The M.E.G. Base', 'An office of your own, high above it all.', 1.0),
     ('hood', 'The Neighbourhood', 'The lights are on. Nobody is home.', .85), ('lights', 'Lights Out', 'When the speakers say STOP, you stop.', .9), ('deep', 'Level 37.1: The Deep End', 'Swim down.', .85), ('ship', 'The SS Fun =)', 'Gate 26 is boarding.', 1.05)]
yy, xx = np.mgrid[0:HH, 0:W].astype(np.float32)
for i, (k, t, s, e) in enumerate(P, 1):
    a = b.develop(b.crop(k, W, HH, .5, .5, 1.0), k, e)
    a = b.finish(a, focus=(.5, .5), text='none', bloom=.55, shaft=.25, haze=.035, dof=0, dustn=0)
    q = np.clip(1.25 - np.hypot(xx / 900, (HH - yy) / 300), 0, 1)[..., None]; a = a * (1 - .62 * q)
    im = b.lens(a, .5, .010); d = ImageDraw.Draw(im)
    d.rectangle([56, HH - 150, 61, HH - 52], fill=b.GOLD)
    b.line(im, 80, HH - 159, t, b.font(b.TITLE, 64), 2, b.CREAM); b.line(im, 81, HH - 88, s, b.font('IBMPlexMono-Medium', 30), .5, b.GOLD)
    n = f'{OUT}/{i:02d}_{k}.jpg'; im.save(n, quality=92, subsampling=0, optimize=True); print(os.path.basename(n), os.path.getsize(n) // 1024, 'KB')
