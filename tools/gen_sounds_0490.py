"""Office Rooms 0.49.0: room hums (seamless loops per room type), single distant footsteps, an elevator arriving by
itself (ding, doors). Synthesised here (numpy/scipy), no foreign audio material. Run: python3 tools/gen_sounds_0490.py"""
import json, os
import numpy as np
from gen_sounds import SR, t_axis, lowpass, highpass, bandpass, normalize
from gen_sounds_0180 import n, verb, env, mix, put, out, write_ogg

rng = np.random.default_rng(20261219)
L = 8.0                                                   # loop length in seconds


def cnoise(sec, lo, hi):
    """Noise that loops without a seam: band-limited in the frequency domain of exactly one loop."""
    k = int(sec * SR)
    spec = np.fft.rfft(rng.standard_normal(k))
    f = np.fft.rfftfreq(k, 1 / SR)
    spec[(f < lo) | (f > hi)] = 0
    y = np.fft.irfft(spec, k)
    return y / (np.abs(y).max() + 1e-9)


def tone(sec, hz, amp=1.0):
    hz = round(hz * sec) / sec                            # whole cycles per loop
    return amp * np.sin(2 * np.pi * hz * t_axis(sec))


def lfo(sec, hz, depth):
    hz = max(1, round(hz * sec)) / sec
    return 1 + depth * np.sin(2 * np.pi * hz * t_axis(sec))


def hums():
    # office: mains hum and the fizz of fluorescent tubes
    office = mix(tone(L, 60, 0.5) + tone(L, 120, 0.35) + tone(L, 180, 0.08), 0.18 * cnoise(L, 3000, 7000) * lfo(L, 0.5, 0.3))
    # server room: fan noise and a thin whine
    server = mix(0.9 * cnoise(L, 150, 1400) * lfo(L, 0.25, 0.08), tone(L, 960, 0.06) + tone(L, 100, 0.25))
    # pool: a slow pump and water in the pipes
    pool = mix(tone(L, 48, 0.5) * lfo(L, 0.75, 0.25), 0.5 * cnoise(L, 80, 600) * lfo(L, 0.125, 0.3))
    # machines: a heavy throb
    machine = mix((tone(L, 40, 0.6) + tone(L, 80, 0.3)) * lfo(L, 2.0, 0.35), 0.35 * cnoise(L, 60, 900))
    # hotel: air handling behind the walls
    hotel = mix(0.7 * cnoise(L, 60, 500) * lfo(L, 0.125, 0.15), tone(L, 55, 0.2))
    for name, y in (('server', server), ('pool', pool), ('machine', machine), ('hotel', hotel)):
        write_ogg(f'ambient/hum/{name}.ogg', normalize(lowpass(y, 4000) if name != 'office' else y, -26))   # no fades: seamless


def steps():
    """A single footstep on carpet over concrete, heard through a wall."""
    for k in range(4):
        sec = 0.5
        tt = t_axis(sec)
        thud = np.sin(2 * np.pi * (70 + 8 * k) * tt) * np.exp(-tt * 28)
        scuff = bandpass(n(sec), 300, 1500) * np.exp(-tt * 18) * 0.35
        out(f'ambient/liminal/footstep{k + 1}.ogg', lowpass(mix(thud, scuff), 900), -14)


def elevator():
    sec = 3.0
    y = np.zeros(int(sec * SR))
    for start, hz in ((0.15, 1046.5), (0.55, 784.0)):        # a two-tone chime, falling
        tt = t_axis(1.4)
        put(y, (np.sin(2 * np.pi * hz * tt) + 0.3 * np.sin(2 * np.pi * hz * 2 * tt)) * np.exp(-tt * 3.2), start)
    out('ambient/liminal/elevator_ding.ogg', verb(lowpass(y, 3500), 1.8, 0.4, 2500), -16)
    sec = 2.4
    tt = t_axis(sec)
    slide = bandpass(n(sec), 200, 2500) * env(sec, 0.3, 0.8) * (0.6 + 0.4 * np.sin(2 * np.pi * 1.5 * tt))
    clunk = np.zeros(int(sec * SR))
    put(clunk, np.sin(2 * np.pi * 90 * t_axis(0.3)) * np.exp(-t_axis(0.3) * 20), 2.05)
    out('ambient/liminal/elevator_doors.ogg', verb(mix(slide, clunk), 1.2, 0.3, 2000), -18)


if __name__ == '__main__':
    hums()
    steps()
    elevator()
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'office_rooms', 'sounds.json')
    s = json.load(open(root))
    for name in ('server', 'pool', 'machine', 'hotel'):
        s[f'ambient.hum.{name}'] = {"sounds": [{"name": f"office_rooms:ambient/hum/{name}", "stream": True}]}
    s['ambient.liminal.footstep'] = {"sounds": [{"name": f"office_rooms:ambient/liminal/footstep{k}", "attenuation_distance": 32} for k in range(1, 5)]}
    s['ambient.liminal.elevator_ding'] = {"sounds": [{"name": "office_rooms:ambient/liminal/elevator_ding", "attenuation_distance": 40}]}
    s['ambient.liminal.elevator_doors'] = {"sounds": [{"name": "office_rooms:ambient/liminal/elevator_doors", "attenuation_distance": 32}]}
    json.dump(s, open(root, 'w'), indent=1)
    print('0.49.0 sounds ok')
