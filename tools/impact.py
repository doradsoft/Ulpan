"""Select tests from per-case coverage over the caller's suite-specific file manifest."""

import re


def _product(suite, path):
    if suite == "python":
        return path.startswith("tools/") and path.count("/") == 1 and path.endswith(".py") \
            and not path.startswith("tools/test_")
    return path.startswith("android/app/src/main/java/") and path.endswith(".kt")


def _valid(suite, baseline):
    if not isinstance(baseline, dict):
        return False
    files, rows = baseline.get("files"), baseline.get("tests")
    return (
        type(baseline.get("schema")) is int and baseline["schema"] == 1
        and baseline.get("suite") == suite and baseline.get("complete") is True
        and isinstance(baseline.get("snapshot"), str)
        and re.fullmatch("[0-9a-fA-F]{40}", baseline["snapshot"])
        and isinstance(files, dict) and bool(files)
        and all(isinstance(p, str) and p and isinstance(d, str) and re.fullmatch("[0-9a-fA-F]{64}", d)
                for p, d in files.items())
        and isinstance(rows, dict) and bool(rows)
        and all(isinstance(case, str) and case and isinstance(row, dict)
                and isinstance(row.get("source"), str) and row["source"] in files
                and isinstance(row.get("passed"), bool) and isinstance(row.get("covers"), list)
                and all(isinstance(p, str) and p in files for p in row["covers"])
                for case, row in rows.items())
    )


def select(suite: str, files: dict[str, str], tests: dict[str, str], baseline: dict | None) -> dict[str, list[str]]:
    """Return deterministic reasons for each selected case. The caller checks snapshot ancestry."""
    if suite not in ("jvm", "device", "python") or not tests:
        raise ValueError("Expected a known suite with discovered tests")
    if not _valid(suite, baseline):
        why = "missing baseline" if baseline is None else "invalid baseline"
        return {case: [why] for case in sorted(tests)}

    previous, rows = baseline["files"], baseline["tests"]
    reasons = {case: set() for case in sorted(tests)}
    for case, source in tests.items():
        if case not in rows:
            reasons[case].add("new test")
        elif rows[case]["source"] != source:
            reasons[case].add("moved test")
        elif not rows[case]["passed"]:
            reasons[case].add("previous failure")

    changed = {p for p in files.keys() | previous.keys() if files.get(p) != previous.get(p)}
    old_sources = {row["source"] for row in rows.values()}
    for path in changed:
        owners = [case for case, source in tests.items() if source == path]
        if owners:
            why = f"test source: {path}"
        elif path not in files and path in old_sources:
            # A renamed test is selected at its new location.
            continue
        elif _product(suite, path):
            owners = [case for case, row in rows.items()
                      if case in tests and row["passed"] and path in row["covers"]]
            why = f"covered: {path}" if owners else f"unmapped: {path}"
        else:
            why = f"shared input: {path}"
        for case in owners or tests:
            reasons[case].add(why)

    selected = {case: sorted(why) for case, why in reasons.items() if why}
    if not selected and (changed or tests.keys() != rows.keys()):
        return {case: ["unattributed change"] for case in reasons}
    return selected


def update(suite: str, files: dict[str, str], tests: dict[str, str], baseline: dict | None,
           evidence: dict[str, list[str]], snapshot: str) -> dict:
    """Publish only after all selected tests passed, retaining evidence for untouched cases."""
    selected = select(suite, files, tests, baseline)
    missing = selected.keys() - evidence.keys()
    if missing:
        raise ValueError(f"Missing successful evidence for {sorted(missing)}")
    if evidence.keys() - tests.keys():
        raise ValueError("Evidence contains undiscovered tests")

    rows = {}
    for case, source in sorted(tests.items()):
        paths = evidence[case] if case in evidence else baseline["tests"][case]["covers"]
        if not isinstance(paths, list) or not all(isinstance(p, str) and p in files for p in paths):
            raise ValueError(f"Invalid coverage for {case}")
        rows[case] = {"source": source, "covers": sorted(set(paths)), "passed": True}
    result = {"schema": 1, "suite": suite, "complete": True, "snapshot": snapshot,
              "files": dict(sorted(files.items())), "tests": rows}
    if not _valid(suite, result):
        raise ValueError("Invalid snapshot or file manifest")
    return result
