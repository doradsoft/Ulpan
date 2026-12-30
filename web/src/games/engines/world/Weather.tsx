import { KeepPlaces } from "@/components/KeepPlaces";
import { Reading } from "@/core/reading";
import { useState } from "react";
import { NumericGuide } from "../NumericGuide";
import {
  Art,
  type Board,
  Sort,
  type Sorting,
  type World,
  drag,
  pick,
  shuffle,
  useFeedback,
  useQuestion,
} from "./shared";

const random = (min: number, max: number) =>
  min + Math.floor(Math.random() * (max - min + 1));
const fahrenheit = (n: number) => Math.trunc((n * 9) / 5) + 32;
const wearFile = (s: string) => (s === "woolHat" ? "wool_hat" : s);
type Dress = { sky: string; tray: string[] };
type Ice = { degrees: number[] };
type Thermometer = {
  question: string;
  start: number;
  target: number;
  upper?: number;
  kind: "zones" | "pot" | "bed" | "abroad" | "change" | "set";
};

function forecast(plan: string) {
  switch (plan) {
    case "kite":
      return [
        random(10, 13),
        random(18, 24),
        random(0, 2) * 5,
        random(7, 9) * 5,
      ];
    case "snowman":
      return [
        -random(3, 6),
        random(-1, 1),
        random(16, 19) * 5,
        random(1, 3) * 5,
      ];
    case "puddles":
      return [
        random(5, 8),
        random(10, 13),
        random(16, 19) * 5,
        random(2, 4) * 5,
      ];
    case "beach":
      return [random(22, 25), random(31, 35), 0, random(1, 2) * 5];
    default:
      return [
        random(12, 15),
        random(21, 25),
        random(0, 1) * 5,
        random(1, 2) * 5,
      ];
  }
}
function weekPlan(d: World, numeric: boolean): Sorting {
  const plans = shuffle(Object.keys(d.plans)).slice(0, numeric ? 5 : 3);
  return {
    question: "מתי כדאי?",
    tiles: shuffle(plans).map((id) => ({
      id,
      name: d.plans[id].name,
      pic: d.plans[id].picture,
      to: id,
    })),
    places: plans.map((id, i) => {
      const [min, max, rain, wind] = forecast(id);
      return {
        id,
        name: `יום ${"אבגדה"[i]}׳`,
        view: (here) => (
          <>
            {!numeric && <Art pic={d.plans[id].sky} />}
            <bdi dir="ltr">
              {min}° / {max}°
            </bdi>
            <span>גשם {rain}%</span>
            <span>רוח {wind} קמ״ש</span>
            {here.length ? <Art pic={d.plans[id].picture} size={36} /> : "?"}
          </>
        ),
      };
    }),
  };
}
export function weather(
  d: World,
  level: number,
): (Sorting | Dress | Ice | Thermometer)[] {
  function dress(sky: string, n: number, extra: number): Dress {
    const fit = d.skies[sky].fits;
    const choices =
      sky === "snow"
        ? ["coat", ...shuffle(fit.filter((w) => w !== "coat"))]
        : shuffle(fit);
    const wrong = shuffle(
      sky === "sun"
        ? ["coat", "woolHat", "scarf", "gloves", "sweater"]
        : ["sandals", "sunhat", "sunglasses"],
    );
    return {
      sky,
      tray: shuffle([...choices.slice(0, n), ...wrong.slice(0, extra)]),
    };
  }
  if (!level) {
    const [a, b, c] = shuffle(["sun", "rain", "snow"]);
    return [dress(a, 1, 2), dress(b, 1, 2), dress(c, 2, 1), dress(a, 2, 2)];
  }
  if (level === 1) {
    const [a, b] = shuffle([
      dress("rain", 3, 2),
      dress("snow", 3, 2),
      dress("wind", 2, 3),
      dress("sun", 3, 2),
    ]);
    const [x, y] = shuffle<Thermometer>([
      {
        question: "הקפיאו את השלולית",
        start: 20,
        target: -15,
        upper: 0,
        kind: "zones",
      },
      {
        question: "עשו יום נעים",
        start: pick([2, 36]),
        target: 15,
        upper: 27,
        kind: "zones",
      },
      {
        question: "עשו יום חם",
        start: 6,
        target: 28,
        upper: 40,
        kind: "zones",
      },
    ]);
    const cold = random(-10, 16);
    return [a, x, { degrees: shuffle([cold, cold + random(9, 20)]) }, b, y];
  }
  function change(start: number, target: number): Thermometer {
    return {
      start,
      target,
      kind: "change",
      question: start < target ? "כמה מעלות בצהריים?" : "כמה מעלות בלילה?",
    };
  }
  if (level === 2) {
    const n = random(3, 34);
    const morning = random(8, 16);
    const noon = random(22, 30);
    return [
      {
        question: "כוונו את המדחום",
        start: n > 15 ? 2 : 28,
        target: n % 5 ? n : n + 1,
        kind: "set",
      },
      weekPlan(d, false),
      change(morning, morning + random(6, 12)),
      pick<Thermometer>([
        { question: "הרתיחו את המים", start: 20, target: 100, kind: "pot" },
        {
          question: "הורידו את החום לחום גוף רגיל",
          start: 40,
          target: 37,
          kind: "bed",
        },
      ]),
      change(noon, noon - random(7, 12)),
    ];
  }
  const target = pick([0, 10, 20, 30]);
  return [
    change(-random(2, 7), random(3, 9)),
    {
      question: "כוונו את המדחום",
      target,
      start: target > 15 ? 4 : 26,
      kind: "abroad",
    },
    weekPlan(d, true),
    change(random(2, 6), -random(2, 7)),
  ];
}
function Boy({ clothes, face }: { clothes: string[]; face: string }) {
  return (
    <div className="world-child">
      {["child", face, ...clothes.map((c) => `wear_${wearFile(c)}`)].map(
        (pic) => (
          <img
            key={pic}
            src={`/generated/art/object_${pic}.webp`}
            alt=""
            draggable="false"
          />
        ),
      )}
    </div>
  );
}
function Clothes({ p, round }: { p: Board; round: Dress }) {
  const { tray, sky } = round;
  const day = p.data.skies[sky];
  useQuestion(p, "מה לובשים?", undefined, [day.name]);
  const [worn, wear] = useState<string[]>([]);
  const { ok, fail, msg } = useFeedback(p);
  function add(id: string) {
    if (worn.includes(id)) return;
    if (!day.fits.includes(id)) return fail(day.complaint);
    const next = [...worn, id];
    wear(next);
    ok(
      tray.every((k) => !day.fits.includes(k) || next.includes(k)),
      "אפשר לצאת!",
    );
  }
  return (
    <>
      <strong>{day.name}</strong>
      <div className="world-street world-dressing" data-destination="boy">
        <div
          style={{
            transform: p.solved ? "translateX(-100%)" : "none",
            transition: "transform .8s",
          }}
        >
          <Boy
            clothes={Object.keys(p.data.wear).filter((id) => worn.includes(id))}
            face={
              p.solved
                ? "child_happy"
                : msg
                  ? sky === "sun"
                    ? "child_hot"
                    : "child_cold"
                  : "child_calm"
            }
          />
        </div>
        <Art
          pic={["rain", "snow"].includes(sky) ? `${sky}_cloud` : sky}
          size={108}
        />
      </div>
      <div className="world-row">
        <KeepPlaces>
          {tray
            .filter((id) => !worn.includes(id))
            .map((id) => (
              <button
                key={id}
                type="button"
                {...drag(() => add(id))}
                onClick={() => add(id)}
                data-lit={p.hintActive && day.fits.includes(id)}
              >
                <Art pic={`item_${wearFile(id)}`} />
                {p.data.wear[id].name}
              </button>
            ))}
        </KeepPlaces>
      </div>
      {msg}
    </>
  );
}
// Same feminine degree readings as Celsius in WeatherGame.swift.
export function degrees(n: number): Reading {
  if (n < 0) {
    const pos = degrees(-n);
    return new Reading(
      `מי|נוס ${pos.spelling}`,
      `mˈi|nus ${pos.pronunciation}`,
    );
  }
  if (n === 1) return new Reading("מ|ע|לה א|חת", "ma|ʔa|lˈa ʔa|χˈat");
  const units = [
    "ʔˈefes",
    "ʔaχˈat",
    "ʃtˈej",
    "ʃalˈoʃ",
    "ʔˈaʁba",
    "χamˈeʃ",
    "ʃˈeʃ",
    "ʃˈeva",
    "ʃmˈone",
    "tˈeʃa",
    "ʔˈeseʁ",
  ];
  const teens = [
    "ʔaχˈat",
    "ʃtˈejm",
    "ʃlˈoʃ",
    "ʔaʁbˈa",
    "χamˈeʃ",
    "ʃˈeʃ",
    "ʃvˈa",
    "ʃmˈone",
    "tʃˈa",
  ];
  const tens = [
    "",
    "ʔˈeseʁ",
    "ʔesʁˈim",
    "ʃloʃˈim",
    "ʔaʁbaʔˈim",
    "χamiʃˈim",
    "ʃiʃˈim",
    "ʃivʔˈim",
    "ʃmonˈim",
    "tiʃʔˈim",
  ];
  const spoken =
    n === 100
      ? "meʔˈa"
      : n < 11
        ? units[n]
        : n < 20
          ? `${teens[n - 11]},ʔesʁˈe`
          : tens[Math.floor(n / 10)] +
            (n % 10 ? `,ve${n % 10 === 2 ? "ʃtˈajim" : units[n % 10]}` : "");
  return new Reading(`${n} מעלות`, `${spoken},maʔalˈot`);
}
function Thermo({ p, round }: { p: Board; round: Thermometer }) {
  const { kind, target, start } = round;
  const [n, set] = useState(start);
  const [adjusted, setAdjusted] = useState(false);
  const [min, max] =
    kind === "pot" ? [0, 100] : kind === "bed" ? [35, 42] : [-15, 40];
  const up = n < target;
  const delta = target - start;
  const zones = kind === "zones";
  const card =
    kind === "set"
      ? `${target}°C`
      : kind === "abroad"
        ? `${fahrenheit(target)}°F`
        : "";
  const spoken =
    kind === "abroad"
      ? [degrees(fahrenheit(target)), "פרנהייט"]
      : kind === "set"
        ? [degrees(target)]
        : kind === "change"
          ? [
              delta > 0 ? (start < 0 ? "בלילה:" : "בבוקר:") : "בצהריים:",
              degrees(start),
              delta > 0 ? "עד הצהריים התחמם" : "עד הלילה התקרר",
              new Reading(
                `ב־${Math.abs(delta)} מעלות`,
                `be,${degrees(Math.abs(delta)).ipa}`,
              ),
            ]
          : [];
  useQuestion(
    p,
    round.question,
    kind === "abroad"
      ? "אותו חום בשתי שיטות: פרנהייט משמאל וצלזיוס מימין"
      : undefined,
    spoken,
  );
  function move(value: number, rest = true) {
    if (p.solved) return;
    set(value);
    setAdjusted(rest && (value !== start || adjusted));
    if (!rest) return;
    if (value >= target && value <= (round.upper ?? target))
      p.submitAnswer(true, {
        completionSpeech: zones
          ? value <= 0
            ? "המים קפאו"
            : value >= 28
              ? "חם"
              : "נעים"
          : degrees(value),
      });
    else if (!zones) p.reader.speakReading(degrees(value));
  }
  return (
    <>
      {kind === "change" && (
        <bdi dir="ltr">
          {start}° {delta > 0 ? "+" : "−"} {Math.abs(delta)}° = ?
        </bdi>
      )}
      {card && <bdi dir="ltr">{card}</bdi>}
      <div className="world-row">
        <div
          className="world-street"
          style={{
            background: n <= 0 ? "#dae5fa" : n > 27 ? "#ffe4a6" : undefined,
          }}
        >
          {kind === "pot" ? (
            <Art pic="pot" size={138} />
          ) : kind === "bed" ? (
            <Art pic="sick_man" size={138} />
          ) : (
            <>
              <div className="world-row" style={{ flexWrap: "nowrap" }}>
                <Art
                  pic={
                    n < 1 ? "tree_snow" : n < 12 ? "tree_bare" : "tree_green"
                  }
                  size="36%"
                />
                <Boy
                  clothes={
                    n < 12
                      ? ["coat", "wool_hat", "boots"]
                      : n >= 28
                        ? ["sunhat", "sandals"]
                        : ["sweater"]
                  }
                  face={
                    n < 12 ? "child_cold" : n >= 28 ? "child_hot" : "child_calm"
                  }
                />
              </div>
              <Art pic={n <= 0 ? "ice" : "puddle"} size={58} />
              <Art
                pic={n <= 0 ? "snowman" : n >= 15 ? "flower" : "cloud"}
                size={61}
              />
            </>
          )}
        </div>
        <div className="world-column">
          {!zones && (
            <>
              <bdi dir="ltr">
                {kind === "abroad" ? `${fahrenheit(n)}°F / ` : ""}
                {n}°C
              </bdi>
              <span style={{ minHeight: "1.5em" }}>
                <NumericGuide value={adjusted ? n : null} target={target} />
              </span>
            </>
          )}
          <button
            type="button"
            disabled={n === max}
            data-lit={p.hintActive && up}
            onClick={() => move(n + 1)}
          >
            חם יותר
          </button>
          <input
            type="range"
            min={min}
            max={max}
            aria-label="מדחום"
            value={n}
            className="world-thermometer"
            style={{
              writingMode: "vertical-lr",
              direction: "rtl",
              accentColor: "#bc382c",
              height: "clamp(140px,28dvh,260px)",
              width: 52,
              background: zones
                ? "linear-gradient(#ef7a6b 0 22%, #8cce9b 22% 46%, #82c5fc 46%)"
                : "#dddacb",
              borderRadius: 18,
              touchAction: "none",
            }}
            onChange={(e) => move(Number(e.currentTarget.value), false)}
            onPointerUp={(e) => move(+e.currentTarget.value)}
            onKeyUp={(e) => move(+e.currentTarget.value)}
          />
          <button
            type="button"
            disabled={n === min}
            data-lit={p.hintActive && !up}
            onClick={() => move(n - 1)}
          >
            קר יותר
          </button>
        </div>
      </div>
    </>
  );
}
function IceCream({ p, round }: { p: Board; round: Ice }) {
  useQuestion(p, "איפה קר יותר?", "שימו את הגלידה במקום שבו היא לא תימס");
  const { ok, fail, msg } = useFeedback(p);
  const cold = Math.min(...round.degrees);
  function test(d: number) {
    if (d === cold) ok(true);
    else fail("הגלידה נמסה");
  }
  return (
    <>
      <div className="world-row">
        {round.degrees.map((d) => (
          <button
            key={d}
            type="button"
            data-destination={String(d)}
            aria-label={d === cold ? "מדחום נמוך" : "מדחום גבוה"}
            onClick={() => test(d)}
            data-lit={p.hintActive && d === cold}
          >
            <div className="world-mercury">
              <i style={{ height: `${(100 * (d + 15)) / 55}%` }} />
            </div>
          </button>
        ))}
      </div>
      <button
        type="button"
        {...drag((id) => test(Number(id)))}
        aria-label="גלידה"
        onClick={() => p.reader.speakText("גלידה")}
      >
        <Art pic="icecream" />
      </button>
      {msg}
    </>
  );
}
export function Weather({
  p,
  round,
}: { p: Board; round: ReturnType<typeof weather>[number] }) {
  if ("degrees" in round) return <IceCream p={p} round={round} />;
  if ("sky" in round) return <Clothes p={p} round={round} />;
  if ("kind" in round) return <Thermo p={p} round={round} />;
  return <Sort p={p} round={round} />;
}
