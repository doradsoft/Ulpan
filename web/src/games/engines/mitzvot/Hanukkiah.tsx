import { useRef, useState } from "react";
import {
  url,
  Action,
  Art,
  Collect,
  Row,
  type Tile,
  box,
  mix,
  pick,
  round,
  seq,
  useBoard,
} from "./Board";
import { Door } from "./DoorAndTefillin";

const nights = [
  "לילה ראשון",
  "לילה שני",
  "לילה שלישי",
  "לילה רביעי",
  "לילה חמישי",
  "לילה שישי",
  "לילה שביעי",
  "לילה שמיני",
];
const blessings = ["להדליק נר", "שעשה ניסים", "שהחיינו"];

// Cup 0 is at the physical right. Preserve both customs while a placement fits both.
export function rows(night: number, cups: number[], burning: number[]) {
  return [seq(night).reverse(), seq(night).map((i) => 8 - night + i)].filter(
    (order) =>
      cups.every((i) => order.includes(i)) &&
      burning.every((i, k) => order[k] === i),
  );
}
function Candle({ lit }: { lit: boolean }) {
  return (
    <span
      style={{
        display: "inline-block",
        width: 14,
        height: 56,
        borderRadius: "4px 4px 0 0",
        background: "linear-gradient(90deg,#cd7d2d,#fff8ac,#f5bd68)",
        position: "relative",
        boxShadow: lit ? "0 -20px 20px #ffcf33" : undefined,
      }}
    >
      {lit && (
        <Art
          id="flame"
          style={{ ...box(50, -15, 175, 56), maxWidth: "none" }}
        />
      )}
    </span>
  );
}
function Light({ night }: { night: number }) {
  const { level, miss, step, correct, hint } = useBoard();
  const [cups, setCups] = useState<number[]>([]);
  const [hold, setHold] = useState(false);
  const [burn, setBurn] = useState<number[]>([]);
  const [said, setSaid] = useState(0);
  const [order] = useState(() => mix(seq(3)));
  const needed = level < 2 ? 0 : night === 1 ? 3 : 2;
  const blessing = hold && said < needed;
  const open = rows(night, cups, burn);
  const suggestion = hold
    ? level === 0
      ? cups.find((i) => !burn.includes(i))
      : open[0]?.[burn.length]
    : open[0]
        ?.slice()
        .reverse()
        .find((c) => !cups.includes(c));
  const last = useRef(-1);
  const finger = useRef<HTMLSpanElement>(null);
  function touch(i: number) {
    if (blessing) return;
    if (!hold) {
      if (cups.includes(i) && level !== 0) {
        if (cups.length === night) miss("מדליקים עם השמש");
        return;
      }
      if (cups.length === night) return miss("יותר מדיי");
      const next = [...cups, level === 0 ? cups.length : i];
      if (rows(night, next, []).length === 0) return miss("מתחילים מהצד");
      setCups(next);
      step("נר");
      return;
    }
    if (!cups.includes(i) || burn.includes(i)) return;
    if (level !== 0 && !open.some((r) => r[burn.length] === i))
      return miss("מתחילים מהנר החדש");
    setBurn([...burn, i]);
    if (burn.length + 1 === night) correct("חנוכה שמח!");
    else step();
  }
  function take() {
    if (hold) return;
    if (cups.length !== night) return miss("חסר נר");
    step(needed ? "איזו ברכה עכשיו?" : "שמש");
    setHold(true);
  }
  return (
    <>
      <strong>{nights[night - 1]}</strong>
      <div
        className="mt-scene"
        style={{
          background: `linear-gradient(#13294c22,#131b3999), center/cover url(${url("dark_street")})`,
          width: "min(100%,600px)",
          height: "clamp(210px,36vh,325px)",
          boxShadow: "inset 0 0 0 6px #8b603c",
        }}
        onPointerDown={(e) => {
          if (!e.isPrimary) return;
          const target = e.target as HTMLElement;
          if (target.closest("[data-shamash]")) {
            take();
            e.currentTarget.setPointerCapture(e.pointerId);
            last.current = -1;
          } else if (hold && !blessing) {
            e.currentTarget.setPointerCapture(e.pointerId);
            const slot = target.closest<HTMLElement>("[data-cup]")?.dataset.cup;
            last.current = slot === undefined ? -1 : Number(slot);
            if (last.current !== -1) touch(last.current);
          }
        }}
        onPointerMove={(e) => {
          if (!hold || blessing || !e.buttons) return;
          const rect = e.currentTarget.getBoundingClientRect();
          if (finger.current) {
            finger.current.style.display = "block";
            finger.current.style.left = `${e.clientX - rect.left}px`;
            finger.current.style.top = `${e.clientY - rect.top}px`;
          }
          const slot = document
            .elementFromPoint(e.clientX, e.clientY)
            ?.closest<HTMLElement>("[data-cup]")?.dataset.cup;
          if (slot !== undefined && last.current !== Number(slot)) {
            last.current = Number(slot);
            touch(Number(slot));
          }
        }}
        onPointerUp={() => {
          if (finger.current) finger.current.style.display = "none";
        }}
        onPointerCancel={() => {
          if (finger.current) finger.current.style.display = "none";
        }}
      >
        <span
          ref={finger}
          style={{
            display: "none",
            position: "absolute",
            zIndex: 3,
            pointerEvents: "none",
            transform: "rotate(30deg)",
          }}
        >
          <Candle lit />
        </span>
        {burn.map((c, i) => (
          <span
            key={c}
            style={{
              ...box(12 + i * 10, 13, 3, 5),
              background: "#ffe878",
              boxShadow: "0 0 18px #ffd548",
            }}
          />
        ))}
        {burn.length > 0 && <Art id="family" style={box(23, 23, 22, 32)} />}
        <div
          style={{
            position: "absolute",
            bottom: 26,
            left: "7%",
            width: "86%",
            height: 12,
            background: "#d7a349",
            borderRadius: 10,
          }}
        />
        <div
          style={{
            position: "absolute",
            bottom: 7,
            left: "41%",
            width: "18%",
            height: 20,
            background: "#b47c30",
            borderRadius: 8,
          }}
        />
        <div
          style={{
            position: "absolute",
            bottom: 34,
            left: "2%",
            right: "2%",
            display: "flex",
            alignItems: "flex-end",
            direction: "rtl",
            touchAction: "none",
          }}
        >
          {seq(9).map((slot) => {
            const i = slot < 4 ? slot : slot - 1;
            const shamash = slot === 4;
            return (
              <div
                key={slot}
                data-cup={shamash ? undefined : i}
                data-shamash={shamash ? "yes" : undefined}
                style={{ flex: 1, minWidth: 0 }}
              >
                <Action
                  label={
                    shamash
                      ? "שמש"
                      : (cups.includes(i) ? "נר " : "קנה ") + (i + 1)
                  }
                  lit={
                    hint &&
                    (!hold && cups.length === night
                      ? shamash
                      : !shamash && !blessing && suggestion === i)
                  }
                  onClick={() => (shamash ? take() : touch(i))}
                  style={{
                    background: "transparent",
                    boxShadow: "none",
                    border: "none",
                    width: "100%",
                    height: shamash ? 155 : 110,
                    justifyContent: "end",
                    gap: 0,
                  }}
                >
                  {shamash
                    ? !hold && <Candle lit />
                    : cups.includes(i) && <Candle lit={burn.includes(i)} />}
                  <span
                    style={{
                      width: "78%",
                      height: 14,
                      borderRadius: "4px 4px 12px 12px",
                      background:
                        "linear-gradient(90deg,#a45c18,#ffe680,#b77526)",
                    }}
                  />
                  <span
                    style={{
                      width: 8,
                      background: "#d7a349",
                      height: shamash ? 76 : 36,
                    }}
                  />
                </Action>
              </div>
            );
          })}
        </div>
      </div>
      {blessing ? (
        <>
          <strong>איזו ברכה עכשיו?</strong>
          <Row>
            {order.map((i) => (
              <Action
                key={i}
                used={i < said}
                lit={hint && said === i}
                onClick={() => {
                  if (said !== i)
                    return miss(
                      night > 1 && i === 2 ? "רק בלילה הראשון" : "לפי הסדר",
                    );
                  setSaid(said + 1);
                  step(blessings[i]);
                }}
              >
                {blessings[i]}
              </Action>
            ))}
          </Row>
        </>
      ) : (
        <Row>
          {!hold && level === 0 && (
            <Action onClick={() => touch(0)} lit={hint && cups.length < night}>
              נר
            </Action>
          )}
          {!hold ? (
            <Action onClick={take} lit={hint && cups.length === night}>
              שמש
            </Action>
          ) : (
            <span>הדליקו עם השמש</span>
          )}
        </Row>
      )}
    </>
  );
}

export function straight(h: number[]) {
  return h[4] > h[0] && h.every((v, i) => i === 4 || v === h[0]);
}
function Forge({ bent }: { bent: number }) {
  const { hint, correct, step } = useBoard();
  const [heights, setHeights] = useState(() => {
    const bentArms = mix([0, 1, 2, 3, 5, 6, 7, 8]).slice(0, bent);
    return seq(9).map((i) =>
      i === 4
        ? bent > 4
          ? 2
          : 4
        : bentArms.includes(i)
          ? pick([0, 1, 3, 4])
          : 2,
    );
  });
  const common = seq(5).sort(
    (a, b) =>
      heights.filter((v, i) => v === b && i !== 4).length -
      heights.filter((v, i) => v === a && i !== 4).length,
  )[0];
  return (
    <>
      <Row
        style={{
          gap: 0,
          background: "#173359",
          padding: "22px 0",
          borderRadius: 18,
          direction: "ltr",
        }}
      >
        {heights.map((v, i) => (
          <label
            key={i}
            style={{
              width: "10.6%",
              display: "grid",
              position: "relative",
              color: "#fff",
              alignItems: "center",
              justifyItems: "center",
            }}
          >
            <span>{i === 4 ? "שמש" : " "}</span>
            <input
              type="range"
              aria-label={i === 4 ? "שמש" : `קנה ${i < 4 ? i + 1 : i}`}
              min="0"
              max="5"
              step="1"
              value={v}
              style={{
                writingMode: "vertical-lr",
                direction: "rtl",
                accentColor: "#ffd46a",
                width: "100%",
                height: 170,
                cursor: "ns-resize",
              }}
              onChange={(e) => {
                const next = heights.map((h, k) =>
                  i === k ? +e.target.value : h,
                );
                setHeights(next);
                if (straight(next)) correct("שמונה בשורה אחת!");
                else step();
              }}
            />
            <span
              style={{
                position: "absolute",
                pointerEvents: "none",
                bottom: 6 + v * 31,
                width: "84%",
                height: 14,
                background: "#f8b63e",
                borderRadius: "4px 4px 10px 10px",
              }}
            />
            {hint && (
              <span
                style={{
                  position: "absolute",
                  pointerEvents: "none",
                  bottom: 6 + (i === 4 ? 5 : common) * 31,
                  width: "100%",
                  height: 14,
                  border: "2px dashed #fff",
                }}
              />
            )}
          </label>
        ))}
      </Row>
      <span>ישרו את הקנים והגביהו את השמש</span>
    </>
  );
}

function Oil({ eve, count }: { eve: boolean; count: number }) {
  const { hint, correct, miss, step } = useBoard();
  const [filled, setFilled] = useState(() => seq(count).map(() => 0));
  const need = eve ? 90 : 30;
  const jug =
    count * need + (eve ? 48 : 24) - filled.reduce((a, b) => a + b, 0);
  function pour(i: number) {
    const amount = Math.min(15, jug, 138 - filled[i]);
    const next = filled.map((v, k) => (k === i ? v + amount : v));
    if (next.reduce((s, x) => s + Math.max(0, need - x), 0) > jug - amount) {
      setFilled(filled.map(() => 0));
      return miss("לא נשאר שמן");
    }
    setFilled(next);
    if (next.every((x) => x >= need)) correct("יש מספיק שמן!");
    else step();
  }
  return (
    <>
      <strong>
        {eve
          ? "ערב שבת · מדליקים שעה לפני צאת הכוכבים"
          : "יום חול · מדליקים בצאת הכוכבים"}
      </strong>
      <Row>
        {filled.map((v, i) => (
          <Action
            key={i}
            drop={String(i)}
            lit={hint && v < need}
            onClick={() => pour(i)}
            label={`כוסית ${i + 1}`}
          >
            <span
              style={{
                width: "clamp(26px,10vw,64px)",
                height: 138,
                background: `linear-gradient(to top,#eebb27 ${v}px, #edf4fe ${v}px)`,
                border: "2px solid #8999a4",
                borderTop: "none",
                borderRadius: "0 0 12px 12px",
              }}
            />
            <small>{v} דק׳</small>
          </Action>
        ))}
      </Row>
      <Row>
        <Action onDrop={(s) => pour(+s)} onClick={() => step("שמן זית")}>
          <Art id="jug" />
          שמן זית · {jug} דק׳
        </Action>
      </Row>
      {hint && <span>{need} דקות לכל כוסית</span>}
    </>
  );
}
export function hanukkiah(level: number) {
  const light = (n: number) =>
    round(
      "מדליקים נרות!",
      "בחלון · לשני הצדדים, מהנר החדש · או״ח תרע״ו ה׳, לבוש וט״ז",
      <Light night={n} />,
      nights[n - 1],
    );
  const forge = round(
    "תקנו את החנוכייה",
    "או״ח תרע״א ד׳, תרע״ג א׳",
    <Forge bent={level === 2 ? 7 : 3} />,
  );
  if (!level)
    return [
      light(pick([1, 2])),
      light(pick([3, 4])),
      light(pick([5, 6, 7, 8])),
    ];
  if (level === 1)
    return [light(pick([2, 3, 4])), forge, light(pick([5, 6, 7, 8]))];
  if (level === 2)
    return [
      forge,
      light(1),
      round(
        "איפה מדליקים?",
        "בפתח הפונה לרחוב · או״ח תרע״א ו׳–ז׳",
        <Door lights />,
      ),
      light(pick([4, 5, 6, 7, 8])),
    ];
  const oil = (eve: boolean) =>
    round(
      "כמה שמן צריך?",
      "עד חצי שעה אחרי צאת הכוכבים · או״ח תרע״ב ב׳",
      <Oil eve={eve} count={eve ? pick([2, 3]) : pick([3, 4])} />,
      eve ? "ערב שבת" : "יום חול",
    );
  const first = pick([true, false]);
  const lights: Tile = ["חנוכייה", "hanukkiah"];
  const havdalah: Tile = ["הבדלה", "havdalah_candle_lit"];
  const order = (heading: string, groups: Tile[], source: string) =>
    round(
      "מה עושים קודם?",
      source,
      <Collect
        heading={heading}
        picture="match"
        groups={groups.map((g) => [g])}
      />,
      heading.replace(" · ", ": "),
    );
  return [
    order(
      "ערב שבת",
      [lights, ["נרות שבת", "candles_lit"], ["קידוש", "kiddush_cup"]],
      "או״ח תרע״ט",
    ),
    oil(first),
    pick([true, false])
      ? order("מוצאי שבת בבית הכנסת", [lights, havdalah], "או״ח תרפ״א ב׳")
      : order(
          "מוצאי שבת בבית · מנהג ספרד",
          [havdalah, lights],
          "באשכנז יש שני מנהגים · או״ח תרפ״א ב׳",
        ),
    oil(!first),
  ];
}
