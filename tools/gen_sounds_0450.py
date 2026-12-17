"""Office Rooms 0.45.0: sounds of the Skinstealer and the Lights Out loudspeakers. Synthesised here (numpy/scipy); the
loudspeaker voice is espeak-ng (generated, then filtered into an old factory PA). No foreign audio material.
Run: python3 tools/gen_sounds_0450.py (needs espeak-ng and ffmpeg)"""
import os, subprocess, tempfile
import numpy as np
from scipy.io import wavfile
from scipy.signal import resample
from gen_sounds import SR, t_axis, lowpass, highpass, bandpass, normalize
from gen_sounds_0180 import n, verb, sat, env, wobble, growl, breath, clicks, thud, tear, mix, put, out

rng = np.random.default_rng(20261217)


def speak(text, speed=105, pitch=22):
    with tempfile.NamedTemporaryFile(suffix='.wav', delete=False) as tmp:
        subprocess.run(['espeak-ng', '-v', 'en-us', '-s', str(speed), '-p', str(pitch), '-w', tmp.name, text], check=True)
        sr, x = wavfile.read(tmp.name)
    os.unlink(tmp.name)
    x = x.astype(np.float64) / 32768.0
    if sr != SR:
        x = resample(x, int(len(x) * SR / sr))
    return x


def pa(x):
    """Old horn loudspeaker across a big yard: band-limited, overdriven, slapback echo, long tail."""
    x = bandpass(x, 450, 3200)
    x = sat(normalize(x, 0) * 1.0, 3.5)
    y = np.concatenate([x, np.zeros(int(0.6 * SR))])
    for d, g in ((0.11, 0.45), (0.23, 0.3), (0.41, 0.18)):
        i = int(d * SR)
        y[i:i + len(x)] += g * x
    return verb(y, 2.6, 0.45, 2200)


def chime(notes):
    sec = 0.55 * len(notes) + 0.6
    y = np.zeros(int(sec * SR))
    for k, f in enumerate(notes):
        tt = t_axis(0.9)
        tone = (np.sin(2 * np.pi * f * tt) + 0.35 * np.sin(2 * np.pi * f * 2.01 * tt) + 0.12 * np.sin(2 * np.pi * f * 3.0 * tt)) * np.exp(-tt * 3.5)
        put(y, tone, k * 0.55)
    return y


def announcement(text, notes, buzz=False):
    c = chime(notes)
    v = speak(text)
    y = np.zeros(len(c) + len(v) + int(0.2 * SR))
    put(y, c * 0.6, 0)
    put(y, v, len(c) / SR - 0.1)
    if buzz:                                                           # mains hum through the speakers
        t = t_axis(len(y) / SR)
        y += 0.05 * np.sign(np.sin(2 * np.pi * 50 * t)) * env(len(y) / SR, 0.2, 0.4)
    return pa(y)


def lights_out():
    out('ambient/lights_out/go.ogg', announcement('Go. Lights on. Keep working.', [523.3, 659.3, 784.0]), -3, 0.01, 0.5)
    out('ambient/lights_out/wait.ogg', announcement('Wait. Stand still. Put your light away.', [784.0, 659.3, 523.3], True), -3, 0.01, 0.5)
    out('ambient/lights_out/stop.ogg', announcement('Stop. Lights out. Nobody moves.', [392.0, 370.0, 349.2], True), -2, 0.01, 0.8)
    # the main breaker: a heavy relay clunk, a spark, then the hum of the floodlights dying down
    sec = 2.2
    t = t_axis(sec)
    x = thud(0.5, 48, 0.6, 0.8) * 1.4
    spark = bandpass(n(0.12), 2500, 9000) * np.exp(-t_axis(0.12) * 30)
    hum = (np.sin(2 * np.pi * 100 * t) + 0.4 * np.sin(2 * np.pi * 200 * t)) * np.exp(-t * 2.2) * 0.25
    y = mix(x, put(np.zeros(int(0.3 * SR)), spark, 0.02), hum)
    out('ambient/lights_out/switch.ogg', verb(y, 2.0, 0.5, 1800), -2, 0.002, 0.6)


def skinstealer():
    # reveal: skin pulled off in long wet rips, then a rising, choked shriek
    sec = 2.6
    y = np.zeros(int(sec * SR))
    put(y, tear(0.9) * 1.1, 0.0)
    put(y, tear(0.7) * 1.3, 0.7)
    t = t_axis(1.2)
    f = 160 * (1 + 1.6 * (t / 1.2) ** 1.5) * wobble(1.2, 8, 0.05)
    from gen_sounds_0180 import voice
    s = voice(f, ((900, 1, 300), (2400, .7, 500), (3600, .4, 600)), sub=0.3, jitter=0.03)
    s = sat(normalize(s, 0) * env(1.2, 0.15, 0.3), 3)
    put(y, s * 0.9, 1.25)
    out('entity/skinstealer/reveal.ogg', verb(y, 1.4, 0.35), -1)
    # hunt loop: fast wet clicking of the split jaw over ragged breathing
    sec = 4.0
    loop = mix(breath(sec, 250, 2600, 6.0, rasp=2.0, wet=0.6) * 0.8, clicks(sec, 46, 700, 3500, 600) * 1.2,
               growl(sec, 52, 34, ((300, 1, 140), (800, .5, 220)), 0.8) * 0.35)
    out('entity/skinstealer/hunt_loop.ogg', loop, -4, 0.05, 0.05)
    for k in (1, 2):
        sec = 1.4 + 0.3 * k
        a = mix(clicks(sec, 10 + 6 * k, 600, 3000, 500), breath(sec, 300, 2000, 1.0, rasp=1.0) * 0.5)
        out(f'entity/skinstealer/ambient{k}.ogg', verb(a, 1.0, 0.3), -8)
    for k in (1, 2):
        sec = 0.7
        tt = t_axis(sec)
        from gen_sounds_0180 import voice
        h = voice(230 * (1 - 0.35 * tt / sec) * (1 + 0.15 * k), ((800, 1, 260), (2200, .6, 420)), sub=0.5, jitter=0.04)
        out(f'entity/skinstealer/hurt{k}.ogg', sat(normalize(h, 0) * env(sec, 0.01, 0.3), 3) + tear(sec) * 0.3, -2)
    sec = 2.4
    tt = t_axis(sec)
    from gen_sounds_0180 import voice
    d = voice(190 * (1 - 0.6 * tt / sec), ((700, 1, 240), (1900, .5, 400)), sub=0.8, jitter=0.05)
    d = sat(normalize(d, 0) * env(sec, 0.02, 1.2), 2.5)
    out('entity/skinstealer/death.ogg', verb(mix(d, put(np.zeros(int(sec * SR)), thud(0.4, 40), 1.6)), 1.6, 0.4), -2)


if __name__ == '__main__':
    lights_out()
    skinstealer()
    print('0.45.0 sounds ok')
