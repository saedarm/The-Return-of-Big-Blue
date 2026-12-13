"""Synthesizes every sound and music loop for Big Blue's Revenge.

Run:  python tools/make_sfx.py   (needs numpy + scipy)
Writes 22050 Hz mono 16-bit WAVs into assets/sfx and assets/music.
Drop in your own file with the same name to replace any of them.
"""
import os
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, lfilter

SR = 22050
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets")
rng = np.random.default_rng(7)


def t(d):
    return np.arange(int(SR * d)) / SR


def env(n, a=0.005, r=None, d=None):
    e = np.ones(n)
    na = max(1, int(a * SR))
    e[:na] = np.linspace(0, 1, na)
    if d is not None:
        e *= np.exp(-np.arange(n) / (d * SR))
    if r:
        nr = min(n, int(r * SR))
        e[-nr:] *= np.linspace(1, 0, nr)
    return e


def noise(d):
    return rng.uniform(-1, 1, int(SR * d))


def E(x, **k):
    return x * env(len(x), **k)


def lp(x, f):
    b, a = butter(2, min(f / (SR / 2), 0.99), "low")
    return lfilter(b, a, x)


def hp(x, f):
    b, a = butter(2, min(f / (SR / 2), 0.99), "high")
    return lfilter(b, a, x)


def bp(x, lo, hi):
    b, a = butter(2, [lo / (SR / 2), min(hi / (SR / 2), 0.99)], "band")
    return lfilter(b, a, x)


def sweep(f0, f1, d, wave="sin"):
    tt = t(d)
    f = np.linspace(f0, f1, len(tt))
    ph = 2 * np.pi * np.cumsum(f) / SR
    if wave == "sq":
        return np.sign(np.sin(ph))
    if wave == "saw":
        return 2 * ((ph / (2 * np.pi)) % 1) - 1
    if wave == "tri":
        return 2 * np.abs(2 * ((ph / (2 * np.pi)) % 1) - 1) - 1
    return np.sin(ph)


def tone(f, d, wave="sin"):
    return sweep(f, f, d, wave)


def cat(*xs):
    return np.concatenate(xs)


def mix(*xs):
    n = max(len(x) for x in xs)
    out = np.zeros(n)
    for x in xs:
        out[: len(x)] += x
    return out


def save(name, x, folder="sfx", gain=0.9):
    x = np.asarray(x, dtype=float)
    m = np.max(np.abs(x)) or 1
    x = x / m * gain
    os.makedirs(os.path.join(ROOT, folder), exist_ok=True)
    wavfile.write(os.path.join(ROOT, folder, name + ".wav"), SR, (x * 32767).astype(np.int16))


# ------------------------------------------------------------------ weapons
save("sling", mix(lp(noise(0.12), 2500) * env(len(t(0.12)), d=0.03), sweep(600, 200, 0.12) * env(len(t(0.12)), d=0.04) * 0.6))
save("nerf", mix(hp(noise(0.09), 900) * env(len(t(0.09)), d=0.02), sweep(300, 120, 0.09, "sq") * env(len(t(0.09)), d=0.03) * 0.3))
save("soaker", mix(bp(noise(0.35), 1500, 6000) * env(len(t(0.35)), a=0.01, d=0.12), sweep(200, 80, 0.2) * env(len(t(0.2)), d=0.05) * 0.5))
save("paintball", mix(sweep(900, 150, 0.1, "tri") * env(len(t(0.1)), d=0.03), lp(noise(0.1), 1800) * env(len(t(0.1)), d=0.02)))
save("blower", bp(noise(0.25), 200, 1400) * env(len(t(0.25)), a=0.03, r=0.08) + 0.3 * tone(110, 0.25, "saw") * env(len(t(0.25)), a=0.03, r=0.08))
save("potato", mix(lp(noise(0.3), 600) * env(len(t(0.3)), d=0.08), sweep(140, 50, 0.3) * env(len(t(0.3)), d=0.1)))
save("turkey", mix(lp(noise(0.4), 500) * env(len(t(0.4)), d=0.1), cat(sweep(500, 900, 0.08, "sq"), sweep(900, 400, 0.12, "sq")) * 0.25))
save("zap", mix(*[sweep(rng.uniform(800, 2400), rng.uniform(200, 900), 0.18, "sq") * env(len(t(0.18)), d=0.06) * 0.4 for _ in range(4)], hp(noise(0.18), 3000) * env(len(t(0.18)), d=0.05)))
save("glitter", mix(*[np.pad(tone(rng.uniform(2000, 5000), 0.08) * env(len(t(0.08)), d=0.03), (int(i * 0.025 * SR), 0)) for i in range(10)]))
save("reload", cat(lp(noise(0.05), 3000) * env(len(t(0.05)), d=0.01), np.zeros(int(0.12 * SR)), mix(tone(1200, 0.04, "sq") * 0.3, lp(noise(0.04), 4000)) * env(len(t(0.04)), d=0.01)))
save("empty", tone(1800, 0.03, "sq") * env(len(t(0.03)), d=0.008))
save("melee", mix(sweep(300, 700, 0.15) * env(len(t(0.15)), d=0.06), bp(noise(0.15), 300, 1200) * env(len(t(0.15)), d=0.03) * 0.6))

# ------------------------------------------------------------------ hits / enemies
save("hit", lp(noise(0.06), 1800) * env(len(t(0.06)), d=0.015) + 0.5 * sweep(400, 150, 0.06) * env(len(t(0.06)), d=0.02))
save("headshot", mix(tone(1600, 0.12) * env(len(t(0.12)), d=0.04), tone(2400, 0.12) * env(len(t(0.12)), d=0.05) * 0.6, lp(noise(0.05), 3000) * 0.5))
save("kill", mix(lp(noise(0.35), 700) * env(len(t(0.35)), d=0.1), sweep(250, 60, 0.35) * env(len(t(0.35)), d=0.12)))


def groan(f0, d, seed):
    r = np.random.default_rng(seed)
    tt = t(d)
    vib = 1 + 0.04 * np.sin(2 * np.pi * 5 * tt)
    f = np.linspace(f0, f0 * 0.75, len(tt)) * vib
    ph = 2 * np.pi * np.cumsum(f) / SR
    src = 2 * ((ph / (2 * np.pi)) % 1) - 1
    v = bp(src, 300, 900) + 0.5 * bp(src, 900, 1600) + 0.15 * lp(r.uniform(-1, 1, len(tt)), 900)
    return v * env(len(tt), a=0.1, r=0.25)


save("groan1", groan(95, 1.0, 1))
save("groan2", groan(120, 0.8, 2))
save("groan3", groan(80, 1.2, 3))
save("sugar", E(cat(*[sweep(900, 1500, 0.06, "sq") * 0.4 for _ in range(4)]), d=0.2))
save("boss", mix(groan(55, 1.6, 9) * 1.2, lp(noise(1.6), 200) * env(len(t(1.6)), a=0.2, r=0.6)))
save("charge", mix(groan(70, 0.9, 11), sweep(60, 30, 0.9) * env(len(t(0.9)), a=0.05, r=0.3)))
save("gary", cat(*[tone(f, 0.11, "saw") * env(len(t(0.11)), r=0.03) * 0.5 for f in (220, 277, 330, 277, 220)]))

# ------------------------------------------------------------------ player
save("hurt", mix(lp(noise(0.2), 900) * env(len(t(0.2)), d=0.05), sweep(200, 90, 0.2) * env(len(t(0.2)), d=0.07)))
save("downed", cat(*[tone(f, 0.25, "tri") * env(len(t(0.25)), r=0.1) for f in (392, 349, 311, 233)]))
save("revive", cat(*[tone(f, 0.12, "tri") * env(len(t(0.12)), r=0.04) for f in (392, 523, 659, 784)]))
save("jump", sweep(250, 500, 0.12, "tri") * env(len(t(0.12)), d=0.05))
save("dead", cat(*[tone(f, 0.35, "saw") * env(len(t(0.35)), r=0.15) * 0.5 for f in (196, 185, 175, 98)]))

# ------------------------------------------------------------------ house
save("board_break", mix(lp(noise(0.25), 1500) * env(len(t(0.25)), d=0.05), *[np.pad(bp(noise(0.05), 800, 3000) * env(len(t(0.05)), d=0.01), (int(rng.uniform(0, 0.15) * SR), 0)) for _ in range(5)]))
save("board_fix", mix(lp(noise(0.08), 800) * env(len(t(0.08)), d=0.015), tone(140, 0.08) * env(len(t(0.08)), d=0.03), np.pad(lp(noise(0.06), 900) * env(len(t(0.06)), d=0.012), (int(0.12 * SR), 0))))
save("door", mix(sweep(90, 60, 0.7, "saw") * env(len(t(0.7)), a=0.05, r=0.2) * 0.4, lp(noise(0.7), 400) * env(len(t(0.7)), a=0.02, r=0.3), np.pad(tone(880, 0.4) * env(len(t(0.4)), d=0.15), (int(0.5 * SR), 0))))
save("buy", cat(tone(880, 0.06, "sq") * 0.4, tone(1320, 0.12, "sq") * env(len(t(0.12)), d=0.05) * 0.4))
save("nomoney", cat(tone(220, 0.12, "sq"), tone(180, 0.2, "sq")) * 0.4)
save("perk", cat(*[mix(bp(noise(0.09), 300 + 150 * i, 900 + 150 * i), sweep(300 + 60 * i, 200 + 60 * i, 0.09) * 0.6) * env(len(t(0.09)), d=0.03) for i in range(4)], tone(1047, 0.3, "tri") * env(len(t(0.3)), d=0.12)))
save("oven", mix(tone(1760, 1.2) * env(len(t(1.2)), d=0.4), tone(2637, 1.2) * env(len(t(1.2)), d=0.3) * 0.4))
mb = [523, 659, 784, 1047, 784, 659, 587, 698, 880, 1175, 880, 698]
save("box_open", cat(*[mix(tone(f, 0.22), tone(f * 2, 0.22) * 0.3) * env(len(t(0.22)), d=0.12) for f in mb]))
save("box_result", cat(tone(784, 0.1, "tri"), tone(1047, 0.1, "tri"), tone(1568, 0.3, "tri") * env(len(t(0.3)), d=0.12)))
save("box_move", cat(*[mix(groan(70 - 4 * i, 0.32, 20 + i), tone(110 - 8 * i, 0.32, "saw") * 0.2) for i in range(4)]))
save("explode", mix(lp(noise(1.0), 400) * env(len(t(1.0)), d=0.25), sweep(120, 30, 1.0) * env(len(t(1.0)), d=0.2), hp(noise(0.2), 2000) * env(len(t(0.2)), d=0.04) * 0.5))
save("pu_spawn", E(cat(*[tone(f, 0.07) for f in (1047, 1319, 1568, 2093)]), r=0.1))
save("pu_grab", E(cat(*[tone(f, 0.08, "sq") * 0.4 for f in (784, 988, 1175, 1568, 1976)]), r=0.1))
save("round_start", E(mix(*[tone(f, 2.2, "saw") * 0.3 for f in (55, 82.5, 110)], lp(noise(2.2), 300) * 0.3), a=0.2, r=1.0))
save("round_end", cat(*[mix(tone(f, 0.4, "saw") * 0.3, tone(f * 1.5, 0.4) * 0.3) * env(len(t(0.4)), r=0.2) for f in (110, 98, 82.5)]))
siren = sweep(600, 1200, 0.25, "sq")
save("loot_stolen", cat(siren, siren[::-1], siren, siren[::-1]) * 0.35)
save("loot_escaped", cat(*[tone(f, 0.2, "saw") * env(len(t(0.2)), r=0.05) for f in (330, 262, 196, 131)]) * 0.5)
save("loot_returned", cat(*[tone(f, 0.08, "tri") for f in (523, 659, 784)]))
save("gameover", cat(*[mix(tone(f, 0.6, "saw") * 0.3, tone(f / 2, 0.6) * 0.4) * env(len(t(0.6)), r=0.3) for f in (220, 207, 196, 147)], E(lp(noise(1.5), 200), d=0.5)))

# ------------------------------------------------------------------ powers / traps
save("robot", cat(*[tone(f, 0.07, "sq") * 0.35 for f in (1200, 1800, 900, 2400, 1500)], E(sweep(400, 1600, 0.3, "saw") * 0.3, r=0.1)))
save("turret", sweep(1800, 600, 0.07, "sq") * env(len(t(0.07)), d=0.025) * 0.5)
meow = groan(500, 0.45, 30)
save("claw", mix(E(cat(sweep(700, 1100, 0.15, "saw"), sweep(1100, 500, 0.3, "saw")), a=0.02, r=0.1) * 0.3, np.pad(hp(noise(0.12), 2500) * env(len(t(0.12)), d=0.03), (int(0.05 * SR), 0))))
save("yuri", E(cat(sweep(600, 1000, 0.15, "saw"), sweep(1000, 450, 0.35, "saw")), a=0.02, r=0.15) * 0.4)
save("heal", mix(*[np.pad(tone(f, 0.9) * env(len(t(0.9)), d=0.35), (int(i * 0.08 * SR), 0)) for i, f in enumerate((523, 659, 784, 1047, 1319))]))
save("loaf", E(cat(sweep(200, 600, 0.12, "tri"), sweep(600, 200, 0.12, "tri")), r=0.05))
save("loaf_boom", mix(lp(noise(0.9), 500) * env(len(t(0.9)), d=0.2), cat(*[tone(f, 0.15, "sq") * 0.2 for f in (392, 523, 659, 784, 1047, 1319)])))
save("trap_place", mix(*[np.pad(bp(noise(0.04), 2000, 6000) * env(len(t(0.04)), d=0.01), (int(rng.uniform(0, 0.25) * SR), 0)) for _ in range(12)]))
save("trap_snap", mix(hp(noise(0.08), 1500) * env(len(t(0.08)), d=0.02), tone(90, 0.3) * env(len(t(0.3)), d=0.1)))
save("lego", mix(*[np.pad(bp(noise(0.03), 1500, 5000) * env(len(t(0.03)), d=0.008), (int(rng.uniform(0, 0.1) * SR), 0)) for _ in range(4)]))

# ------------------------------------------------------------------ ui / cutscene
save("click", tone(1400, 0.03, "sq") * env(len(t(0.03)), d=0.01) * 0.5)
save("type", bp(noise(0.02), 1500, 5000) * env(len(t(0.02)), d=0.004))
save("slam", mix(lp(noise(1.2), 250) * env(len(t(1.2)), d=0.35), sweep(80, 35, 1.2) * env(len(t(1.2)), d=0.4), hp(noise(0.1), 3000) * env(len(t(0.1)), d=0.02)))
save("whoosh", bp(noise(0.4), 300, 3000) * np.sin(np.linspace(0, np.pi, int(0.4 * SR))))
save("honk", E(cat(tone(311, 0.25, "saw"), tone(277, 0.4, "saw")), r=0.1) * 0.5)


# ------------------------------------------------------------------ music
def kick(n):
    tt = np.arange(n) / SR
    return np.sin(2 * np.pi * np.cumsum(np.linspace(140, 45, n)) / SR) * np.exp(-tt * 18)


def snare(n):
    return hp(rng.uniform(-1, 1, n), 1500) * np.exp(-np.arange(n) / SR * 25) * 0.6


def hat(n):
    return hp(rng.uniform(-1, 1, n), 7000) * np.exp(-np.arange(n) / SR * 80) * 0.3


def note(f, d, wave="saw", decay=0.4):
    n = int(d * SR)
    return tone(f, d, wave) * env(n, a=0.005, d=decay)


def song(bpm, bars, bass_notes, lead, chord_wave="tri", swing=False, drums=True):
    beat = 60 / bpm
    total = int(bars * 4 * beat * SR)
    out = np.zeros(total + SR)
    step = beat / 2
    for i in range(bars * 8):
        pos = int(i * step * SR)
        if drums:
            if i % 4 == 0:
                k = kick(int(0.3 * SR)); out[pos:pos + len(k)] += k * 0.9
            if i % 8 == 4:
                s = snare(int(0.2 * SR)); out[pos:pos + len(s)] += s
            h = hat(int(0.05 * SR)); out[pos:pos + len(h)] += h * (0.6 if i % 2 else 1)
        bn = bass_notes[(i // 8) % len(bass_notes)]
        b = lp(note(bn * (2 if i % 2 else 1), step, "saw", 0.12), 700) * 0.5
        out[pos:pos + len(b)] += b
        ln = lead[i % len(lead)]
        if ln:
            l = note(ln, step * 0.9, chord_wave, 0.15) * 0.22
            out[pos:pos + len(l)] += l
    return out[:total]


# menu: spooky but goofy, A minor, 100 bpm
A, C, D, E, F, G = 110, 130.8, 146.8, 164.8, 174.6, 196
menu = song(100, 8, [A, A, F, E], [440, 0, 523, 0, 659, 622, 587, 0, 440, 0, 523, 0, 698, 659, 0, 494], "tri")
menu = lp(menu, 5000)
save("menu", menu, "music", 0.7)
game = song(132, 8, [A, A, G, F, A, A, C, E], [880, 0, 0, 784, 0, 659, 0, 0, 880, 0, 1047, 0, 988, 0, 784, 0], "sq")
save("game", lp(game, 4000), "music", 0.6)
intro = song(90, 8, [D, D, A / 2 * 2, C], [0, 587, 0, 0, 698, 0, 659, 0, 0, 587, 0, 523, 0, 440, 0, 0], "tri", drums=False)
save("intro", lp(intro, 4500), "music", 0.6)
print("wrote sounds to", os.path.abspath(ROOT))

# ------------------------------------------------------------------ cutscene extras (added after the music so earlier sounds stay identical)
def thud(f0):
    n = int(0.22 * SR)
    tt = np.arange(n) / SR
    body = np.sin(2 * np.pi * np.cumsum(np.linspace(f0, f0 * 0.6, n)) / SR) * np.exp(-tt * 28)
    return body + lp(rng.uniform(-1, 1, n), 900) * np.exp(-tt * 60) * 0.6


save("knock", cat(thud(130), np.zeros(int(0.09 * SR)), thud(120), np.zeros(int(0.09 * SR)), thud(125)))
eng = t(3.0)
rumble = lp(rng.uniform(-1, 1, len(eng)), 180) * 2 + 0.5 * np.sign(np.sin(2 * np.pi * (28 + 6 * np.minimum(eng, 1.5)) * eng))
save("engine", lp(rumble, 400) * env(len(eng), a=0.3, r=0.8), gain=0.7)

# ominous sting when the game starts: sub boom, dark drone swell, two low bell tolls
om = t(5.0)
boom = np.sin(2 * np.pi * np.cumsum(np.linspace(55, 30, len(om))) / SR) * np.exp(-om * 1.6)
drone = sum(np.sign(np.sin(2 * np.pi * f * om)) for f in (36.7, 36.9, 43.6, 55.1)) / 4
drone = lp(drone, 260) * np.minimum(1, om / 1.5) * np.exp(-np.maximum(0, om - 3.2) * 1.8) * 0.7
def bell(f, start):
    x = np.zeros(len(om)); i = int(start * SR); tt = om[: len(om) - i]
    x[i:] = sum(a * np.sin(2 * np.pi * f * r * tt) * np.exp(-tt * d) for r, a, d in ((1, 1, 1.1), (2.4, 0.5, 1.8), (3.9, 0.3, 2.6), (5.2, 0.15, 3.5)))
    return x
save("ominous", boom * 1.2 + drone + 0.45 * (bell(98, 0.05) + bell(92.5, 2.3)), gain=0.95)
