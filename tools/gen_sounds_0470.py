"""Office Rooms 0.47.0: a phone ringing far away in the offices, a vent fan. Synthesised here (numpy/scipy), no foreign
audio material. Run: python3 tools/gen_sounds_0470.py (needs ffmpeg)"""
import json, os
import numpy as np
from gen_sounds import SR, t_axis, lowpass, highpass, bandpass, normalize
from gen_sounds_0180 import n, verb, env, mix, put, out

rng = np.random.default_rng(20261218)


def phone():
    """An old office phone, two rings, heard through several walls."""
    for k in range(2):
        sec = 5.2
        y = np.zeros(int(sec * SR))
        for start in (0.2, 2.6):
            tt = t_axis(1.1)
            ring = np.sin(2 * np.pi * 440 * tt) + np.sin(2 * np.pi * 480 * tt)
            ring *= (np.sin(2 * np.pi * 20 * tt) > 0) * 0.6 + 0.4            # the bell clapper
            ring *= env(1.1, 0.02, 0.15)
            put(y, ring, start)
        y = lowpass(bandpass(y, 300, 1800), 900 - 200 * k)                    # through the walls
        out(f'ambient/liminal/phone{k + 1}.ogg', verb(y, 2.2, 0.5, 1500), -22)


def fan():
    for k in range(2):
        sec = 3.0
        tt = t_axis(sec)
        hum = 0.5 * np.sin(2 * np.pi * (118 + 6 * k) * tt) + 0.25 * np.sin(2 * np.pi * 236 * tt)
        wob = 1 + 0.15 * np.sin(2 * np.pi * (4.5 + k) * tt)
        noise = lowpass(n(sec), 700)
        x = mix(hum * wob, 0.6 * noise * wob)
        out(f'block/vent_fan{k + 1}.ogg', x * env(sec, 0.4, 0.6), -18)


if __name__ == '__main__':
    phone()
    fan()
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'office_rooms', 'sounds.json')
    s = json.load(open(root))
    s['ambient.liminal.phone'] = {"sounds": [{"name": "office_rooms:ambient/liminal/phone1", "volume": 0.6, "attenuation_distance": 32},
                                             {"name": "office_rooms:ambient/liminal/phone2", "volume": 0.5, "attenuation_distance": 32}]}
    s['block.vent_fan'] = {"sounds": [{"name": "office_rooms:block/vent_fan1", "volume": 0.4, "attenuation_distance": 10},
                                      {"name": "office_rooms:block/vent_fan2", "volume": 0.4, "attenuation_distance": 10}]}
    json.dump(s, open(root, 'w'), indent=1)
    print('0.47.0 sounds ok')
