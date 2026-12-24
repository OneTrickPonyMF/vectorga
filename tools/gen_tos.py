"""Sintetiza la tos de las esporas (3 variantes, originales): ruido + pulsos filtrados por formantes.

Uso: python3 tools/gen_tos.py <carpeta>  (escribe tos1..3.wav; después pasar a OGG mono con ffmpeg -c:a libvorbis)
"""
import numpy as np, scipy.signal as sg, scipy.io.wavfile as wf, sys, os
OUT = sys.argv[1] if len(sys.argv) > 1 else "."
SR = 44100

def burst(rng, dur, f0, formants, gain):
    n = int(SR * dur)
    t = np.arange(n) / SR
    noise = rng.standard_normal(n)
    # componente sonora áspera: tren de pulsos con jitter
    period = SR / f0
    voiced = np.zeros(n)
    pos = 0.0
    while pos < n:
        voiced[int(pos)] = 1.0
        pos += period * (1 + rng.uniform(-0.08, 0.08))
    voiced = sg.lfilter([1], [1, -0.97], voiced)
    src = 0.75 * noise + 0.6 * voiced / (np.abs(voiced).max() + 1e-9) * 3
    out = np.zeros(n)
    for f, bw, g in formants:
        b, a = sg.iirpeak(f, f / bw, fs=SR)
        out += g * sg.lfilter(b, a, src)
    # envolvente: ataque seco, caída rápida, cola de aire
    env = np.minimum(t / 0.006, 1.0) * (0.75 * np.exp(-t / 0.07) + 0.25 * np.exp(-t / 0.22))
    env *= np.clip((dur - t) / 0.03, 0, 1)
    return gain * out * env

def cough(seed):
    rng = np.random.default_rng(seed)
    f0 = rng.uniform(105, 150)
    f1 = rng.uniform(520, 720)
    f2 = rng.uniform(1150, 1500)
    forms = [(f1, 5, 1.0), (f2, 7, 0.6), (rng.uniform(2400, 2800), 9, 0.25)]
    parts = [burst(rng, rng.uniform(0.30, 0.38), f0, forms, 1.0)]
    gap = np.zeros(int(SR * rng.uniform(0.05, 0.12)))
    second = burst(rng, rng.uniform(0.18, 0.26), f0 * 1.05, [(f1 * 1.08, 5, 1.0), (f2, 7, 0.5)], rng.uniform(0.45, 0.65))
    sig = np.concatenate(parts + [gap, second, np.zeros(int(SR * 0.05))])
    # inhalación corta y ronca antes, muy baja
    pre_n = int(SR * 0.12)
    pre = rng.standard_normal(pre_n)
    b, a = sg.butter(2, [900, 3000], btype="band", fs=SR)
    pre = sg.lfilter(b, a, pre) * np.hanning(pre_n) * 0.08
    sig = np.concatenate([pre, sig])
    b, a = sg.butter(2, 90, btype="high", fs=SR)
    sig = sg.lfilter(b, a, sig)
    sig = np.tanh(2.2 * sig / (np.abs(sig).max() + 1e-9))  # algo de saturación de garganta
    sig = sig / np.abs(sig).max() * 0.85
    return (sig * 32767).astype(np.int16)

for i, seed in enumerate((11, 23, 37), start=1):
    wf.write(os.path.join(OUT, f"tos{i}.wav"), SR, cough(seed))
print("ok")
