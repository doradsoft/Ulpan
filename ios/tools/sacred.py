"""Bundle the Android source's exact spellings, questions and rabbinic citations."""
import json
import re
import sys
from pathlib import Path


def data():
    source = Path("android/app/src/main/java/com/doradsoft/ulpan/sanctity/SacredRounds.kt").read_text(encoding="utf8")
    words, rest = source.split("internal enum class Formation")
    labels = [name.replace("|", "") for name in re.findall(r'Reading\("([^"]+)"', words)]
    assert len(labels) == 25
    formations = {
        key: dict(title=title, source=citation, question=prompt.replace("|", ""))
        for key, title, citation, prompt in re.findall(
            r'([A-Z]+)\("([^"]+)", "([^"]+)",\s*Reading\("([^"]+)"', rest)
    }
    assert set(formations) == {"INDIVIDUAL", "JOINT", "RANKS", "DESERT", "CITY", "REST", "BOX", "COLUMN"}
    mount = json.loads(Path("android/app/src/main/assets/har_habayit.json").read_text(encoding="utf8"))
    assert len(mount) == len({place["id"] for place in mount}) == 10
    return dict(degrees=labels[:10], mount=mount, camps=labels[10:13],
                banners=[labels[i:i+3] for i in range(13, 25, 3)], formations=formations)


if __name__ == "__main__":
    output = Path(sys.argv[1])
    output.mkdir(parents=True, exist_ok=True)
    (output / "sacred.json").write_text(json.dumps(data(), ensure_ascii=False, separators=(",", ":")), encoding="utf8")
