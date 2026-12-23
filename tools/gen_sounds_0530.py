"""0.53.0: radio, rolling tyres, far trains, a Geiger counter. Synthesised. Run: python3 tools/gen_sounds_0530.py"""
import json, os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_sounds_0510 import *          # noqa: the same helpers

rng = np.random.default_rng(1153)

if __name__ == '__main__':
    for q in range(3):                                   # static with something voice-like underneath, no words
        s = 3.5; k = t_axis(s)
        syl = np.clip(np.sin(2 * np.pi * (2.6 + q * 0.4) * k + 2 * np.sin(2 * np.pi * 0.7 * k)), 0, 1)
        f0 = 118 + 14 * np.sin(2 * np.pi * 0.9 * k + q)
        ph = 2 * np.pi * np.cumsum(f0) / SR
        v = sum(np.sin(ph * h) / h for h in range(1, 14)) * syl
        y = mix(bandpass(v, 500, 2200) * 0.9, highpass(n(s), 1200) * (0.18 + 0.2 * (rng.random(len(k)) < 0.0004).astype(float).cumsum() % 2 * 0.3))
        out(f'city/radio{q + 1}.ogg', bandpass(y, 350, 3200), -20)
    for q in range(2):
        s = 1.6; k = t_axis(s)
        out(f'city/car{q + 1}.ogg', bandpass(n(s), 120, 900 + q * 200) * np.sin(np.pi * k / s) ** 1.5, -24)
    for q in range(2):
        s = 7.0; k = t_axis(s); e = np.sin(np.pi * k / s) ** 2
        y = lowpass(n(s), 90) * 3 * e
        for j in range(18):
            d = int(0.09 * SR); a = np.arange(d) / SR
            at = 1.0 + j * 0.28 + (0.1 if j % 2 else 0)
            put(y, np.sin(2 * np.pi * (170 + q * 20) * a) * np.exp(-a * 60) * 0.5 * np.sin(np.pi * at / s), at)
        out(f'city/train{q + 1}.ogg', verb(lowpass(y, 700), 3.0, 0.6, 700), -20)
    for q in range(3):
        s = 2.0; y = np.zeros(int(s * SR))
        for at in np.sort(rng.uniform(0, s - 0.05, 9 + q * 7)):
            a = np.arange(int(0.004 * SR)) / SR; put(y, np.sign(np.sin(2 * np.pi * 1900 * a)) * np.exp(-a * 900), float(at))
        out(f'city/geiger{q + 1}.ogg', y, -26)
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'office_rooms', 'sounds.json')
    j = json.load(open(root))
    for name, c in (('radio', 3), ('car', 2), ('train', 2), ('geiger', 3)):
        j['city.' + name] = {"subtitle": "subtitles.office_rooms.city." + name, "sounds": [f"office_rooms:city/{name}{q}" for q in range(1, c + 1)]}
    json.dump(j, open(root, 'w'), indent=1)
    print('0.53.0 sounds ok')
