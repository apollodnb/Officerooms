"""Office Rooms 0.50.0: sounds of the M.E.G. base, synthesised here (numpy/scipy), no foreign audio material.
Run: python3 tools/gen_sounds_0500.py"""
import json, os
import numpy as np
from gen_sounds import SR, t_axis, lowpass, highpass, bandpass, normalize
from gen_sounds_0180 import n, verb, env, mix, put, out, write_ogg

rng = np.random.default_rng(20261221)


def crackle(sec):
    y = 0.25 * lowpass(n(sec), 500)                         # the soft roar of the gas
    for _ in range(int(sec * 14)):
        at = rng.uniform(0, sec - 0.05)
        k = int(0.01 * SR)
        click = bandpass(rng.standard_normal(k), 1500, 6000) * np.exp(-np.arange(k) / (0.0015 * SR))
        put(y, click * rng.uniform(0.2, 0.8), at)
    return y


def water(sec, lo, hi, gurgle):
    y = bandpass(n(sec), lo, hi)
    tt = t_axis(sec)
    return y * (1 + gurgle * np.sin(2 * np.pi * 3.1 * tt) * np.sin(2 * np.pi * 0.7 * tt))


def beep(freqs, dur, gap):
    total = len(freqs) * (dur + gap) + 0.1
    y = np.zeros(int(total * SR))
    for i, f in enumerate(freqs):
        tt = t_axis(dur)
        put(y, np.sin(2 * np.pi * f * tt) * env(dur, 0.005, 0.03), i * (dur + gap))
    return y


if __name__ == '__main__':
    for k in range(3):
        out(f'meg/fireplace{k + 1}.ogg', crackle(2.5), -20)
        out(f'meg/fountain{k + 1}.ogg', lowpass(water(2.0, 400, 3000, 0.3), 2500) * env(2.0, 0.3, 0.6), -22)
        out(f'meg/shower{k + 1}.ogg', water(1.5, 2000, 9000, 0.1) * env(1.5, 0.2, 0.4), -22)
    out('meg/card_ok.ogg', beep([1320, 1760], 0.07, 0.03), -14)
    buzz = np.sign(np.sin(2 * np.pi * 180 * t_axis(0.35))) * env(0.35, 0.01, 0.05) * 0.5
    out('meg/card_deny.ogg', lowpass(buzz, 2000), -16)
    sec = 2.4
    tt = t_axis(sec)
    hiss = bandpass(n(sec), 2500, 8000) * env(sec, 0.2, 0.5) * 0.5
    pump = np.sin(2 * np.pi * 50 * tt) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 6 * tt))) * env(sec, 0.05, 0.3) * 0.4
    out('meg/coffee.ogg', mix(hiss, lowpass(pump, 300)), -16)
    y = np.zeros(int(2.2 * SR))
    for start, hz in ((0.05, 659.3), (0.35, 830.6), (0.65, 987.8)):   # a rising three-tone chime
        t2 = t_axis(1.4)
        put(y, (np.sin(2 * np.pi * hz * t2) + 0.25 * np.sin(4 * np.pi * hz * t2)) * np.exp(-t2 * 3.0), start)
    out('meg/lift.ogg', verb(lowpass(y, 4000), 1.4, 0.3, 3000), -16)
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'office_rooms', 'sounds.json')
    s = json.load(open(root))
    for nm in ('fireplace', 'fountain', 'shower'):
        s[f'meg.{nm}'] = {"subtitle": f"subtitles.office_rooms.meg.{nm}", "sounds": [f"office_rooms:meg/{nm}{k}" for k in range(1, 4)]}
    for nm in ('card_ok', 'card_deny', 'coffee', 'lift'):
        s[f'meg.{nm}'] = {"subtitle": f"subtitles.office_rooms.meg.{nm}", "sounds": [f"office_rooms:meg/{nm}"]}
    json.dump(s, open(root, 'w'), indent=1)
    print('0.50.0 sounds ok')
