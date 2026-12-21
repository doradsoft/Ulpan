# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy==2.4.2", "onnxruntime==1.24.2"]
# ///
"""Render common ARM32 opening prompts from Ulpan's bundled Noa voice."""

import json
import re
import subprocess
import zipfile
from pathlib import Path

import numpy as np
import onnxruntime as ort

MAIN = Path(__file__).resolve().parents[1] / "android/app/src/main"
SRC = MAIN / "java/com/doradsoft/ulpan"
DEST = MAIN / "noa-prompts.zip"


def inputs():
    # Include literal questions, commands and the follow-ups on the shelf boards.
    # Interpolated questions still use live synthesis.
    commands = ("חברו", "מצאו", "בחרו", "הניחו", "כוונו", "סמנו", "הרכיבו", "פתרו",
                "ציירו", "גררו", "מיינו", "ענו", "מקמו", "כתבו", "הקלידו", "מהו המספר החסר?")
    for path in SRC.rglob("*.kt"):
        source = path.read_text(encoding="utf-8")
        for spelling, ipa in re.findall(r'\bReading\(\s*"([^"$]+)",\s*"([^"$]+)"\s*,?\s*\)', source):
            text = spelling.replace("|", "")
            if text.endswith("?") or text.startswith(commands) or path.stem in ("ShelfGame", "ColorsScreen"):
                yield " " + ipa.replace("|", "") + ("?" if text.endswith("?") else ".")

    retry = (SRC / "speech/QuestionSign.kt").read_text(encoding="utf-8")
    ipa = re.search(r'val retry = Reading\("[^"]+", "([^"]+)"', retry)[1]
    yield " " + ipa.replace("|", "") + "."

    # Shelf numbers use the standalone pronunciation with a comma between words.
    source = (SRC / "addition/NumberReading.kt").read_text(encoding="utf-8")
    sounds = re.findall(r'"[^"]+" to "([^"]+)"', source)
    twelve = re.search(r'2 -> "שתים" to "([^"]+)"', source)[1]
    suffix = re.search(r'words \+= "עש\|רה" to "([^"]+)"', source)[1]
    for ipa in sounds[:10] + [sounds[0] + "," + suffix, twelve + "," + suffix]:
        yield " " + ipa.replace("|", "") + "."


def render(session, config, text):
    # Same word boundary, token indices and scales as NoaVoice.synthesize.
    ids = config["phoneme_id_map"]
    symbols = "^" + "_".join(text) + "_$"
    tokens = np.array([[ids[c][0] for c in symbols]], dtype=np.int64)
    audio, ends = session.run(["output", "frame_ends"], {
        "input": tokens,
        "input_lengths": np.array([tokens.size], dtype=np.int64),
        "sid": np.array([0], dtype=np.int64),
        "scales": np.array([0.45, 1.5, 0.35], dtype=np.float32),
    })
    audio = audio.ravel()
    ends = ends.ravel().astype("<i4") * config["hop_length"]
    peak = np.abs(audio).max()
    assert 0 < peak < np.inf and len(ends) == tokens.size and ends[-1] == audio.size
    assert np.all(np.diff(ends) >= 0) and audio.size <= 8 * 22050
    pcm = (audio * (29500.0 / peak)).astype("<i2")
    # Keep phoneme endpoints so each game can choose its display syllables.
    # NoaInput.frameIndex(i) is 2 * (1 + i).
    return ends[2::2].tolist(), encode(pcm)


def encode(pcm):
    command = [
        "ffmpeg", "-v", "error", "-f", "s16le", "-ar", "22050", "-ac", "1", "-i", "pipe:0",
        "-c:a", "libvorbis", "-q:a", "4", "-fflags", "+bitexact", "-f", "ogg", "pipe:1",
    ]
    return subprocess.run(command, input=pcm.tobytes(), capture_output=True, check=True).stdout


def main():
    config = json.loads((MAIN / "assets/noa.json").read_text(encoding="utf-8"))
    ort.set_seed(1)
    options = ort.SessionOptions()
    options.intra_op_num_threads = 2
    options.inter_op_num_threads = 1
    session = ort.InferenceSession(str(MAIN / "assets/noa.onnx"), options, providers=["CPUExecutionProvider"])
    phrases = sorted(set(inputs()))
    temporary = DEST.with_suffix(".tmp")
    with zipfile.ZipFile(temporary, "w") as archive:
        index = {}
        for i, text in enumerate(phrases):
            ends, audio = render(session, config, text)
            index[text] = [i, *ends]
            archive.writestr(zipfile.ZipInfo(f"prompts/{i}.ogg"), audio)
        archive.writestr(zipfile.ZipInfo("prompts/index.json"), json.dumps(index, ensure_ascii=False))
    temporary.replace(DEST)
    print(f"{len(phrases)} prompts, {DEST.stat().st_size:,} bytes")


if __name__ == "__main__":
    main()
