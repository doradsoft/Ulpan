"""Make the gragger and the splash of the listening games. Run at the repo root."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22_050
ASSETS = Path(__file__).resolve().parents[1] / "android/app/src/main/assets"


def save(name, samples):
    peak = max(map(abs, samples))
    data = b"".join(struct.pack("<h", round(s / peak * 21_000)) for s in samples)
    with wave.open(str(ASSETS / name), "wb") as file:
        file.setnchannels(1)
        file.setsampwidth(2)
        file.setframerate(RATE)
        file.writeframes(data)


def gragger(rng):
    """Wooden teeth that snap about 26 times a second. The clip repeats without a seam."""
    size = RATE  # one second
    out = [0.0] * size
    for tooth in range(26):
        start = round((tooth + rng.uniform(-0.12, 0.12)) * size / 26)
        loud = rng.uniform(0.7, 1)
        for i in range(RATE // 22):
            t = i / RATE
            wood = math.sin(2 * math.pi * 910 * t) + 0.7 * math.sin(2 * math.pi * 1730 * t) + 0.4 * math.sin(2 * math.pi * 2650 * t)
            snap = rng.uniform(-1, 1) * math.exp(-t * 900)
            out[(start + i) % size] += loud * (wood * math.exp(-t * 170) + 1.6 * snap)
    return out


def splash(rng):
    out, low = [], 0.0
    for i in range(round(RATE * 0.5)):
        t = i / RATE
        low += (0.06 + 0.3 * math.exp(-t * 9)) * (rng.uniform(-1, 1) - low)
        out.append(low * min(1, t * 90) * math.exp(-t * 8) * min(1, (0.5 - t) * 40))
    return out


if __name__ == "__main__":
    save("gragger.wav", gragger(random.Random(14)))
    save("splash.wav", splash(random.Random(3)))
