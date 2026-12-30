"""Copy AGENTS.md to the places where other coding agents look for their rules."""
import argparse
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
# Codex reads AGENTS.md itself. Cursor applies a rule to every task only with this header.
COPIES = {
    ".claude/CLAUDE.md": "",
    "GEMINI.md": "",
    ".cursor/rules/ulpan.mdc": "---\ndescription: Working on Ulpan\nalwaysApply: true\n---\n\n",
    ".github/copilot-instructions.md": "",
}
NOTE = "<!-- Copied from AGENTS.md by tools/agent_rules.py. Edit AGENTS.md instead. -->\n\n"


def render(source, path):
    """Return the copy for [path], with its relative links still pointing at the same files."""
    up = "../" * path.count("/")
    return COPIES[path] + NOTE + re.sub(r"\]\((?![a-z]+:|#|/)", "](" + up, source)


def stale(root=ROOT):
    source = (root / "AGENTS.md").read_text(encoding="utf-8")
    return {path: text for path in COPIES if (text := render(source, path)) !=
            ((root / path).read_text(encoding="utf-8") if (root / path).is_file() else None)}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="fail if a copy differs, without writing")
    outdated = stale()
    if parser.parse_args().check:
        if outdated:
            raise SystemExit("Run python tools/agent_rules.py to update " + ", ".join(outdated))
    for name, content in outdated.items():
        (ROOT / name).parent.mkdir(parents=True, exist_ok=True)
        (ROOT / name).write_text(content, encoding="utf-8", newline="\n")
        print("Updated", name)
