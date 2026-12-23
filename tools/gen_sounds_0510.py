"""Office Rooms 0.51.0: sounds of the Deep End, synthesised here (numpy/scipy), no foreign audio material.
Run: python3 tools/gen_sounds_0510.py"""
import json, os
import numpy as np
from gen_sounds import SR, t_axis, lowpass, highpass, bandpass
from gen_sounds_0180 import n, verb, env, mix, put, out

rng = np.random.default_rng(3710)


def drip(pitch):
    k = int(0.18 * SR)
    tt = np.arange(k) / SR
    f = pitch * (1 + 0.8 * np.exp(-tt * 40))                      # the falling "plink" of a drop into still water
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 22)


if __name__ == '__main__':
    # ambience: a deep, still room full of water, an air handler far away, the water lapping at the tiles
    sec = 12.0
    tt = t_axis(sec)
    hum = lowpass(n(sec), 90) * 1.6 + 0.08 * np.sin(2 * np.pi * 47 * tt)
    lap = bandpass(n(sec), 200, 900) * (0.35 + 0.3 * np.sin(2 * np.pi * 0.23 * tt) ** 2)
    y = mix(hum, lap * 0.6)
    for _ in range(7):
        put(y, drip(rng.uniform(700, 1300)) * rng.uniform(0.15, 0.35), rng.uniform(0.3, sec - 0.4))
    out('deep/ambient.ogg', verb(y, 2.5, 0.5, 2500), -24)
    for k in range(3):
        y = np.zeros(int(1.4 * SR))
        for j in range(rng.integers(1, 3)):
            put(y, drip(rng.uniform(600, 1400)), 0.05 + j * rng.uniform(0.25, 0.6))
        out(f'deep/drip{k + 1}.ogg', verb(y, 1.8, 0.55, 3000), -20)
    # a Faceling: slow, wet breathing with no mouth to breathe through (muffled, nasal)
    for k in range(3):
        sec = 2.6
        tt = t_axis(sec)
        breath = bandpass(n(sec), 300, 1400) * (np.sin(np.pi * np.clip(tt / 1.1, 0, 1)) ** 2 + 0.7 * np.sin(np.pi * np.clip((tt - 1.3) / 1.2, 0, 1)) ** 2)
        wet = bandpass(n(sec), 1800, 4000) * 0.15 * (rng.random(len(tt)) < 0.002).astype(float).cumsum() % 2
        out(f'deep/faceling{k + 1}.ogg', verb(lowpass(breath + wet * 0.2, 1600), 1.6, 0.3, 2000), -22)
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'office_rooms', 'sounds.json')
    s = json.load(open(root))
    s['deep.ambient'] = {"subtitle": "subtitles.office_rooms.deep.ambient", "sounds": [{"name": "office_rooms:deep/ambient", "stream": True}]}
    s['deep.drip'] = {"subtitle": "subtitles.office_rooms.deep.drip", "sounds": [f"office_rooms:deep/drip{k}" for k in range(1, 4)]}
    s['deep.faceling'] = {"subtitle": "subtitles.office_rooms.deep.faceling", "sounds": [f"office_rooms:deep/faceling{k}" for k in range(1, 4)]}
    json.dump(s, open(root, 'w'), indent=1)
    print('0.51.0 sounds ok')
