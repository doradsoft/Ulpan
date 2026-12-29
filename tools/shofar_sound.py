#!/usr/bin/env python3
"""Render the blast of קול השופר, one long breath that the game stops when the finger lifts.

The tone is built from harmonics of a ram's horn. It slides up to its pitch as a real blast does, so that a tap, a groan
and a long תקיעה all begin the same way. No recording is used. Run from the repository root. Needs NumPy.
"""
import wave
from pathlib import Path

import numpy as np

RATE = 22_050
SECONDS = 8.4
PITCH = 466
# Strength of each harmonic in decibels.
HARMONICS = [0, -7, -6, -11, -16, -23, -29, -35, -40, -45, -48, -51]


def render():
    random = np.random.default_rng(590)
    t = np.arange(round(RATE * SECONDS)) / RATE

    def wander(speed):
        """A slow random movement between about -1 and 1, like an unsteady breath."""
        points = random.normal(0, 0.5, round(SECONDS * speed) + 2)
        return np.interp(t * speed, np.arange(len(points)), points)

    slide = 1 - 0.22 * np.exp(-t / 0.07)
    pitch = PITCH * slide * (1 + 0.012 * np.minimum(t / 3, 1) + 0.0035 * wander(9))
    phase = 2 * np.pi * np.cumsum(pitch) / RATE
    # The higher harmonics arrive a little later, when the lips press harder.
    tone = sum(10 ** (level / 20) * np.sin(n * phase + n * n) * (1 - np.exp(-t / (0.012 + 0.006 * n)))
               for n, level in enumerate(HARMONICS, 1))
    air = np.convolve(random.normal(0, 1, len(t)), [0.25, 0.5, 0.25], "same")
    sound = tone * (1 + 0.09 * wander(14)) + 0.05 * air * np.exp(-t / 0.12) + 0.012 * air
    sound = np.tanh(1.1 * sound / np.abs(sound).max())
    return sound * np.minimum(1, t / 0.008) * np.minimum(1, (SECONDS - t) / 0.25)


if __name__ == "__main__":
    sound = render()
    output = Path("android/app/src/main/assets/shofar.wav")
    with wave.open(str(output), "wb") as file:
        file.setparams((1, 2, RATE, 0, "NONE", ""))
        file.writeframes((sound / np.abs(sound).max() * 0.8 * 32767).astype("<i2").tobytes())
