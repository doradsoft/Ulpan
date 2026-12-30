import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import {
  openingPage,
  parseSiddur,
  prayerRuns,
} from "../../src/components/siddurBook";
import { getServerCreditsData } from "../../src/core/serverData";

const rites = parseSiddur(
  readFileSync("public/generated/data/siddur.tsv", "utf8"),
);

test("the offline export includes the shared weekday texts and source attributions", () => {
  const manifest = JSON.parse(
    readFileSync("public/generated/asset-manifest.json", "utf8"),
  );
  expect(typeof manifest["data/siddur.tsv"]).toBe("string");
  const credits = getServerCreditsData().find(
    (section) => section.title === "מקורות הסידור",
  );
  expect(credits?.text).toContain("Sefaria");
  expect(rites.map((rite) => rite.name)).toEqual([
    "אשכנז",
    "ספרד",
    "עדות המזרח",
  ]);
  for (const rite of rites) {
    expect(rite.services.map((item) => item.id)).toEqual([
      "shacharit",
      "mincha",
      "arvit",
      "bedtime",
      "meals",
    ]);
    const morning = rite.pages[openingPage(rite, false)];
    expect(morning.service.id).toBe("shacharit");
    expect(/[\u05b0-\u05bc]/.test(morning.text)).toBe(true);
    expect(morning.text.includes("\\n")).toBe(false);
    const amidah = rite.pages[openingPage(rite, true)];
    expect(amidah.service.id).toBe("shacharit");
    expect(amidah.section.title).toBe("עמידה · אבות");
  }
});

test("switching rites picks the matching prayer in the same service and falls back to the service's first page", () => {
  const [ashkenaz, sefard, mizrach] = rites;
  const mincha = ashkenaz.services.find((item) => item.id === "mincha")!;
  const avot = mincha.sections.find((item) => item.title === "עמידה · אבות")!;
  const continuation = ashkenaz.pages[avot.first + 1];
  expect(continuation.section).toBe(avot);
  const target = mizrach.pages[openingPage(mizrach, true, continuation)];
  expect(target.service.id).toBe("mincha");
  expect(target.section.title).toBe(avot.title);
  expect(openingPage(sefard, true, ashkenaz.pages[0])).toBe(0);
});

test("nested small print keeps all original brackets and paragraph breaks", () => {
  const source = rites
    .flatMap((rite) => rite.pages)
    .find((page) => page.text.includes("[["))!.text;
  const runs = prayerRuns(source);
  expect(runs.map((run) => run.text).join("")).toBe(source);
  expect(runs.some((run) => run.note && run.text.includes("[["))).toBe(true);
  expect(() => parseSiddur("")).toThrow();
  expect(() =>
    parseSiddur("ashkenaz\tאשכנז\tshacharit\tשחרית\tכותרת\t"),
  ).toThrow();
});
