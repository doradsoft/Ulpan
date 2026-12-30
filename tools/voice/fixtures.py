"""Generate Noa test inputs and compare the outputs of compare.cc on the same device.

Run fixtures.py OUT to generate fixtures.tsv and seeded.onnx (requires onnx).
Use --compare OLD NEW for seeded runs, --timing OLD NEW for normal unseeded runs.
Each directory can hold a single run or matching subdirectories of fresh runs.
"""

import argparse
import csv
import json
import math
from pathlib import Path
from statistics import median
import struct

ASSETS = Path(__file__).resolve().parents[2] / "android/app/src/main/assets"
CONFIG = json.loads((ASSETS / "noa.json").read_text(encoding="utf-8"))
RATE = CONFIG["audio"]["sample_rate"]
HOP = CONFIG["hop_length"]


def english(name):
    data = json.loads((ASSETS / name).read_text(encoding="utf-8"))
    return next(pack for pack in data["languages"] if pack["id"] == "ENGLISH")


def readings():
    # Mark.QAMATS in Niqqud.kt and the train's arrival question in JourneyRound.kt.
    yield "qamats", "קמץ", "ka|mˈats", "noa"
    yield "train", "מתי הרכבת תגיע?", "ma|tˈaj ha|ʁa|kˈe|vet ta|ɡˈi|ʔa", "noa"
    lesson = english("languages.json")
    story = english("adventures.json")
    for name, text, pack in (
        ("cup", "cup", lesson),
        ("ball", "Where is the ball?", lesson),
        ("kitten", "A kitten sees a yellow lemon.", story),
    ):
        yield name, text, pack["pronunciations"][text], pack["speaker"]


def inputs():
    # NoaInput inserts a word boundary and interleaves blanks between phoneme IDs.
    for name, text, pronunciation, speaker in readings():
        ipa = pronunciation.replace("|", "")
        tail = " " if speaker == "ljspeech" and " " not in ipa else ""
        line = " " + ipa + tail + ("?" if text.endswith("?") else ".")
        tokens = [CONFIG["phoneme_id_map"][c][0] for c in "^" + "_".join(line) + "_$"]
        yield name, CONFIG["speaker_id_map"][speaker], 1.22 if speaker == "ljspeech" else 1.5, tokens


def generate(output):
    import onnx

    # The mobile C API has no global seed setter. Only the disposable test copy
    # gets seeds, leaving both noise scales and the shipping model unchanged.
    model = onnx.load(ASSETS / "noa.onnx")
    noise = [node for node in model.graph.node if node.op_type.startswith("Random")]
    if [node.op_type for node in noise] != ["RandomNormalLike", "RandomNormalLike"]:
        raise ValueError("Review the model's stochastic operators before comparing runtimes")
    for node, seed in zip(noise, (721.0, 1931.0)):
        node.attribute.append(onnx.helper.make_attribute("seed", seed))
    onnx.checker.check_model(model)
    output.mkdir(parents=True, exist_ok=True)
    onnx.save(model, output / "seeded.onnx")
    with (output / "fixtures.tsv").open("w", encoding="ascii", newline="\n") as stream:
        for name, sid, duration, ids in inputs():
            print(name, sid, duration, HOP, *ids, sep="\t", file=stream)


def read_run(folder):
    token_counts = {name: len(ids) for name, _, _, ids in inputs()}
    cases = list(token_counts)
    with (folder / "metrics.tsv").open(encoding="ascii") as stream:
        rows = list(csv.DictReader(stream, delimiter="\t"))
    if not rows or len(rows) % len(token_counts):
        raise ValueError(f"Incomplete rounds in {folder}")
    for i, row in enumerate(rows):
        round_id, case_id = divmod(i, len(token_counts))
        name = cases[case_id]
        stem = folder / f"{round_id}-{name}"
        if row["round"] != str(round_id) or row["case"] != name or not row["version"]:
            raise ValueError(f"Missing or unexpected fixture at {stem}")
        samples = int(row["samples"])
        duration = samples * 1000 / RATE
        if not (math.isclose(float(row["duration_ms"]), duration)
                and math.isclose(float(row["slow_ms"]), duration / 0.667, rel_tol=1e-6)):
            raise ValueError(f"Unexpected playback duration at {stem}")
        for field in ("load_ms", "session_ms", "inference_ms", "render_ms", "peak_rss_kib"):
            value = float(row[field])
            if not math.isfinite(value) or value <= 0:
                raise ValueError(f"Invalid {field} at {stem}")
        if float(row["inference_ms"]) > float(row["render_ms"]):
            raise ValueError(f"Inconsistent synthesis timings at {stem}")
        tokens = token_counts[name]
        boundaries = stem.with_suffix(".frames").read_bytes()
        if int(row["tokens"]) != tokens or len(boundaries) != 4 * tokens:
            raise ValueError(f"Unexpected token or boundary count at {stem}")
        frames = struct.unpack(f"<{tokens}f", boundaries)
        if (not all(t.is_integer() and t >= 0 for t in frames)
                or tuple(sorted(frames)) != frames or frames[-1] * HOP != samples):
            raise ValueError(f"Invalid read-along boundaries at {stem}")
        pcm = stem.with_suffix(".pcm").read_bytes()
        if (len(pcm) != 2 * samples or samples <= 0
                or max(abs(s) for s, in struct.iter_unpack("<h", pcm)) not in (29499, 29500)):
            raise ValueError(f"Invalid normalized speech at {stem}")
    return rows


def stats(rows):
    first = rows[0]
    startup = float(first["load_ms"]) + float(first["session_ms"])
    result = {
        "load_ms": float(first["load_ms"]),
        "session_ms": float(first["session_ms"]),
        "first_clip_ms": startup + float(first["render_ms"]),
        "peak_rss_kib": max(int(r["peak_rss_kib"]) for r in rows),
    }
    warm = [r for r in rows if r["round"] != "0"]
    if warm:
        result["warm_inference_ms"] = median(float(r["inference_ms"]) for r in warm)
        for name, *_ in readings():
            result[name + "_ms"] = median(float(r["render_ms"]) for r in warm if r["case"] == name)
        # Unseeded audio length varies even between runs of the same binary.
        result["warm_real_time_factor"] = (sum(float(r["render_ms"]) for r in warm)
                                          / sum(float(r["duration_ms"]) for r in warm))
    return result


def compare(old, new, exact):
    if old.samefile(new):
        raise ValueError("Use separate original and candidate runs")
    runs = sorted(path.parent.relative_to(old) for path in old.rglob("metrics.tsv"))
    if not runs or runs != sorted(path.parent.relative_to(new) for path in new.rglob("metrics.tsv")):
        raise ValueError("Expected matching run folders")
    before, after = [], []
    clips = 0
    for run in runs:
        left, right = read_run(old / run), read_run(new / run)
        if len(left) != len(right) or any(a["version"] != b["version"] for a, b in zip(left, right)):
            raise ValueError(f"Runtime version or round count mismatch in {run}")
        if exact:
            for row in left:
                for ext in ("frames", "pcm"):
                    clip = run / f"{row['round']}-{row['case']}.{ext}"
                    if (old / clip).read_bytes() != (new / clip).read_bytes():
                        raise ValueError(f"Seeded output changed in {clip}")
        before.append(stats(left))
        after.append(stats(right))
        clips += len(left)
    print(f"{len(runs)} paired runs, {clips} clips per runtime, "
          + ("identical PCM and frame ends" if exact else "unseeded audio and frame ends validated"))
    print("median\toriginal\tcandidate\tchange")
    for key in before[0]:
        a, b = (median(item[key] for item in values) for values in (before, after))
        print(f"{key}\t{a:.6g}\t{b:.6g}\t{b / a - 1:+.2%}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    action = parser.add_mutually_exclusive_group(required=True)
    action.add_argument("output", nargs="?", type=Path)
    action.add_argument("--compare", nargs=2, type=Path, metavar=("ORIGINAL", "CANDIDATE"))
    action.add_argument("--timing", nargs=2, type=Path, metavar=("ORIGINAL", "CANDIDATE"))
    args = parser.parse_args()
    if args.output:
        generate(args.output)
    else:
        compare(*(args.compare or args.timing), exact=bool(args.compare))
