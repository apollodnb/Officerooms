"""0.52.0: sounds of the Endless City: near silence with wind between the towers, far-off noises without a source, and
the moment the street falls silent. Synthesised. Run: python3 tools/gen_sounds_0520.py"""
import json, os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_sounds_0510 import *          # noqa: the same helpers

rng = np.random.default_rng(1100)

if __name__ == '__main__':
    sec = 16.0
    tt = t_axis(sec)
    gust = 0.35 + 0.3 * np.sin(2 * np.pi * tt / 16) ** 2 + 0.2 * np.sin(2 * np.pi * tt / 8 + 1) ** 2
    y = mix(lowpass(n(sec), 160) * 1.2, bandpass(n(sec), 260, 700) * gust * 0.35)
    y = mix(y, 0.025 * np.sin(2 * np.pi * 311 * tt) * gust ** 2 + 0.05 * np.sin(2 * np.pi * 50 * tt))
    out('city/ambient.ogg', verb(y, 2.5, 0.4, 1800), -30)

    def horn(f, s):
        k = np.arange(int(s * SR)) / SR
        return (np.sign(np.sin(2 * np.pi * f * k)) * 0.4 + np.sin(2 * np.pi * f * 1.26 * k)) * np.minimum(1, k * 20) * np.minimum(1, (s - k) * 12)

    # 1: a car horn many blocks away, 2: a subway train under the street, 3: a radio behind a window, 4: a door
    y = np.zeros(int(3 * SR)); put(y, horn(392, 0.5), 0.1); put(y, horn(392, 0.9), 0.8)
    out('city/distant1.ogg', verb(lowpass(y, 900), 3.5, 0.8, 900), -26)
    s = 6.0; k = t_axis(s); env = np.sin(np.pi * k / s) ** 2
    y = lowpass(n(s), 70) * env * 3 + bandpass(n(s), 90, 200) * env * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 2.2 * k)))
    out('city/distant2.ogg', verb(y, 1.5, 0.3, 400), -22)
    s = 5.0; k = t_axis(s); y = np.zeros(len(k))
    for j, f in enumerate([330, 392, 440, 392, 330, 294, 330, 247]):
        q = np.arange(int(0.7 * SR)) / SR; put(y, np.sin(2 * np.pi * f * q + 0.4 * np.sin(2 * np.pi * 5 * q)) * np.exp(-q * 3), 0.1 + j * 0.58)
    out('city/distant3.ogg', verb(bandpass(mix(y, n(s) * 0.05), 400, 1500), 2.5, 0.6, 1200), -30)
    y = np.zeros(int(2 * SR)); q = np.arange(int(0.4 * SR)) / SR; put(y, np.sin(2 * np.pi * 85 * q) * np.exp(-q * 14) + n(0.4)[:len(q)] * np.exp(-q * 40) * 0.5, 0.05)
    out('city/distant4.ogg', verb(lowpass(y, 700), 3.0, 0.8, 800), -24)
    # the effect breaks: the wind stops, a low tone swells
    s = 6.0; k = t_axis(s)
    y = (np.sin(2 * np.pi * 41 * k) + 0.6 * np.sin(2 * np.pi * 43.5 * k) + 0.25 * np.sin(2 * np.pi * 123 * k)) * np.minimum(1, k / 2.5) * np.minimum(1, (s - k) / 1.5)
    out('city/broken.ogg', verb(mix(y, bandpass(n(s), 2000, 5000) * 0.02 * np.minimum(1, k / 3)), 2.0, 0.3, 900), -16)
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'office_rooms', 'sounds.json')
    j = json.load(open(root))
    j['city.ambient'] = {"subtitle": "subtitles.office_rooms.city.ambient", "sounds": [{"name": "office_rooms:city/ambient", "stream": True}]}
    j['city.distant'] = {"subtitle": "subtitles.office_rooms.city.distant", "sounds": [f"office_rooms:city/distant{q}" for q in range(1, 5)]}
    j['city.broken'] = {"subtitle": "subtitles.office_rooms.city.broken", "sounds": ["office_rooms:city/broken"]}
    json.dump(j, open(root, 'w'), indent=1)
    print('0.52.0 sounds ok')
