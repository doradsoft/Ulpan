"""Balance the selected Android tests across CI runners using past execution times."""

from collections.abc import Iterable


MAX_SHARDS = 6
TARGET_MS = 180_000
MIN_SHARD_MS = 60_000
FALLBACK_MS = 12_000
SAMPLE_CAP = 20


def _history(timings):
    """Bad or absent timing data affects estimates only. The selector owns membership."""
    if not isinstance(timings, dict):
        return {}
    return {
        case: {"meanMs": row["meanMs"], "samples": row["samples"]}
        for case, row in timings.items()
        if isinstance(case, str) and case.strip() and isinstance(row, dict)
        and type(row.get("meanMs")) is int and row["meanMs"] > 0
        and type(row.get("samples")) is int and 0 < row["samples"] <= SAMPLE_CAP
    }


def update(timings: dict | None, samples: dict[str, int]) -> dict:
    """Keep unrun timings and give each new observation at least 1/20 of the weight."""
    history = _history(timings)
    for case, duration in samples.items():
        if not isinstance(case, str) or not case.strip() or type(duration) is not int or duration <= 0:
            raise ValueError(f"Invalid test timing for {case!r}")
        prior = history.get(case, {"meanMs": 0, "samples": 0})
        count = min(SAMPLE_CAP, prior["samples"] + 1)
        total = prior["meanMs"] * (count - 1) + duration
        history[case] = {"meanMs": (total + count // 2) // count, "samples": count}
    return history


def plan(cases: Iterable[str], timings: dict | None = None) -> list[list[str]]:
    """Place long tests first, breaking ties by test ID and then by runner index."""
    history = _history(timings)
    weights = {}
    for case in cases:
        if not isinstance(case, str) or not case.strip() or case in weights:
            raise ValueError(f"Invalid or duplicate test ID: {case!r}")
        weights[case] = history.get(case, {}).get("meanMs", FALLBACK_MS)

    count = min(MAX_SHARDS, len(weights), (sum(weights.values()) + TARGET_MS - 1) // TARGET_MS)
    shards = [[] for _ in range(count)]
    loads = [0] * count
    for case in sorted(weights, key=lambda test: (-weights[test], test)):
        index = loads.index(min(loads))
        shards[index].append(case)
        loads[index] += weights[case]

    # A few short tests alone don't justify booting another emulator.
    while len(loads) > 1 and min(loads) < MIN_SHARD_MS:
        index = loads.index(min(loads))
        work = loads.pop(index)
        tests = shards.pop(index)
        target = loads.index(min(loads))
        shards[target].extend(tests)
        loads[target] += work
    return [sorted(shard) for shard in shards]
