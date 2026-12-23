#!/usr/bin/env python3
"""Render the loop of י־ה ריבון for the seventh day of מעשה בראשית.

The words are by Rabbi Israel Najara. The widespread Ashkenazi folk tune was read from the notes in Hawa Naschira
(1935, page 153) and Die häuslichen Sabbatgesänge (1937), both shown at https://www.zemereshet.co.il/song.asp?id=568.
Where they differ, at the end of the refrain, this follows the second. The accompaniment was written for Ulpan.
The verse leads back into the refrain, so the file loops in time. Needs NumPy and ffmpeg.
"""
import subprocess
import sys
from pathlib import Path

import numpy as np

RATE = 44_100
EIGHTH = 0.34
# Note and length in eighths.
REFRAIN = """D4:1 F4:1 A4:2 D4:1 F4:1 A4:2 | G4:2 D4:2 D4:2 D4:2 | D5:2 D5:2 C5:1 Bb4:1 A4:1 D5:1 | A4:8
A4:1 Bb4:1 C5:2 A4:1 Bb4:1 C5:2 | D5:1 C5:1 Bb4:1 A4:1 G4:2 D4:2 | F4:2 F4:2 G4:2 F4:1 E4:1 | D4:8"""
VERSE = """C5:3 Bb4:0.5 A4:0.5 G4:3 D4:1 | F4:3 D4:1 C4:4 | D4:2 D4:2 F4:1 D4:1 F4:1 A4:1 | G4:4 D5:4
C5:3 Bb4:0.5 A4:0.5 G4:3 D4:1 | F4:3 D4:1 C4:4 | D4:2 D4:2 F4:1 D4:1 F4:1 A4:1 | G4:8"""
# Two chords for each bar.
CHORDS = """Dm Dm Gm Dm Bb F Dm Dm F F Bb Gm Dm A Dm Dm
F Gm Dm C Dm Dm Gm Gm F Gm Dm C Dm Dm Gm A""".split()
NOTES = {"Dm": "D3 A3 D4 F4", "Gm": "G2 D3 G3 Bb3", "Bb": "Bb2 F3 Bb3 D4", "F": "F2 C3 F3 A3", "A": "A2 E3 G3 C#4",
         "C": "C3 G3 C4 E4"}
STEPS = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}


def frequency(name):
    step = STEPS[name[0]] + {"b": -1, "#": 1}.get(name[1], 0)
    return 440 * 2 ** ((step + 12 * (int(name[-1]) - 4) - 9) / 12)


def pluck(name, seconds):
    """A soft harp string."""
    t, f = np.arange(int(RATE * seconds)) / RATE, frequency(name)
    tone = sum(np.sin(2 * np.pi * f * n * t) * np.exp(-t * (1.4 + 1.1 * n)) / n**1.7 for n in range(1, 9))
    return tone * np.minimum(1, t / 0.004) * np.minimum(1, (seconds - t) / 0.05)


def flute(name, seconds):
    """A warm sustained voice for the tune."""
    length = seconds + 0.12
    t, f = np.arange(int(RATE * length)) / RATE, frequency(name)
    phase = 2 * np.pi * f * t + 0.05 * f / 100 * np.sin(2 * np.pi * 4.8 * t) * np.clip((t - 0.25) / 0.4, 0, 1)
    tone = np.sin(phase) + 0.28 * np.sin(2 * phase) + 0.1 * np.sin(3 * phase) + 0.03 * np.sin(4 * phase)
    return tone * np.minimum(1, t / 0.06) * np.minimum(1, (length - t) / 0.12) * (0.86 + 0.14 * np.exp(-t))


def render():
    tune = [(n, float(d)) for n, d in (x.split(":") for x in (REFRAIN + " " + VERSE).replace("|", " ").split())]
    length = 4 * len(CHORDS)
    assert sum(d for _, d in tune) == length
    total = round(length * EIGHTH * RATE)
    loop = np.zeros(total)

    def add(sound, eighth, gain):
        # Whatever rings past the end continues at the start of the loop.
        np.add.at(loop, (np.arange(len(sound)) + round(eighth * EIGHTH * RATE)) % total, sound * gain)

    at = 0
    for name, eighths in tune:
        add(flute(name, eighths * EIGHTH), at, 0.30)
        add(pluck(name, 1.8), at, 0.16)
        at += eighths
    for i, chord in enumerate(CHORDS):
        bass, *upper = NOTES[chord].split()
        beat = 4 * i
        if i % 2 == 0 or CHORDS[i - 1] != chord:
            add(pluck(bass, 2.6), beat, 0.34)
        for j, name in enumerate(upper, start=1):
            add(pluck(name, 2.0), beat + j, 0.13)
    # A small room, also wrapped around the loop.
    room = np.random.default_rng(7).normal(size=int(1.4 * RATE)) * np.exp(-np.arange(int(1.4 * RATE)) / RATE * 4.5)
    room = np.convolve(room, np.ones(12) / 12, "same")
    wet = np.fft.irfft(np.fft.rfft(loop) * np.fft.rfft(room, total), total)
    mix = loop + wet * 0.16 * np.std(loop) / np.std(wet) * 2
    return (mix / np.abs(mix).max() * 0.7 * 32767).astype("<i2")


if __name__ == "__main__":
    target = Path(sys.argv[1]) if len(sys.argv) > 1 else \
        Path(__file__).resolve().parents[1] / "android/app/src/main/assets/shabbat_song.m4a"
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-c:a", "aac", "-b:a", "96k", "-movflags", "+faststart", str(target)], input=render().tobytes(), check=True)
