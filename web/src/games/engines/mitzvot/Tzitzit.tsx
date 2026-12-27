import { type PointerEvent, useState } from "react";
import {
  Action,
  Art,
  Collect,
  Row,
  Sort,
  type Tile,
  box,
  mix,
  pick,
  round,
  seq,
  useBoard,
} from "./Board";
import { Wind } from "./Wind";

const garments: Tile[] = [
  ["טלית קטן", "garment_katan"],
  ["טלית גדול", "garment_gadol"],
  ["מטפחת", "garment_scarf"],
  ["גלימה", "garment_cape"],
  ["חולצה", "garment_shirt"],
];
function Tassel() {
  return (
    <svg aria-hidden="true" width="28" height="53" viewBox="0 0 28 53">
      <g stroke="#566075" fill="#fffdf3">
        {seq(8).map((i) => (
          <path key={i} d={`M14 8 L${3 + i * 3} 50`} strokeWidth="2" />
        ))}
        <rect x="10" y="1" width="8" height="18" rx="3" />
        {seq(5).map((i) => (
          <ellipse key={i} cx="14" cy={3 + i * 4} rx="6" ry="2" />
        ))}
      </g>
    </svg>
  );
}
function Line({ ids }: { ids: number[] }) {
  const { hint, step, correct, miss } = useBoard();
  const [done, setDone] = useState<string[]>([]);
  function hang(slot: string) {
    const i = Number(slot[0]);
    if (done.includes(slot)) return;
    if (i >= 2) return miss(i === 2 ? "רק שלוש כנפות" : "אין לה כנפות");
    setDone([...done, slot]);
    if (done.length + 1 === ids.filter((i) => i < 2).length * 4)
      correct("ארבע כנפות!");
    else step(garments[i][0]);
  }
  return (
    <>
      <Row
        style={{
          paddingBlock: 15,
          background: "linear-gradient(#9ad9fa 0%,#ecf8ff 82%,#b4dd92 82%)",
          borderRadius: 18,
        }}
      >
        {ids.map((i) => (
          <div
            key={i}
            className="mt-scene"
            style={{
              width: "min(45%,185px)",
              aspectRatio: "1",
              background: "none",
              marginBottom: 14,
            }}
          >
            <Art id={garments[i][1]!} style={box(50, 50, 100, 100)} />
            {seq(4).map((c) => {
              const slot = `${i}:${c}`;
              const x = i === 1 ? 9.5 : 18;
              const y = i === 1 ? 25 : 14;
              return (
                <Action
                  key={c}
                  drop={slot}
                  label={`${garments[i][0]} · פינה ${c + 1}`}
                  lit={hint && i < 2 && !done.includes(slot)}
                  onClick={() => hang(slot)}
                  style={{
                    ...box(c % 2 ? 100 - x : x, c < 2 ? y : 100 - y, 36, 38),
                    background: "transparent",
                    boxShadow: "none",
                    border: "none",
                  }}
                >
                  {done.includes(slot) && (
                    <span
                      style={{
                        position: "absolute",
                        top: "50%",
                        height: "100%",
                      }}
                    >
                      <Tassel />
                    </span>
                  )}
                </Action>
              );
            })}
          </div>
        ))}
      </Row>
      <Row>
        <Action onClick={() => step("ציצית")} onDrop={hang}>
          <Tassel />
          ציצית
        </Action>
      </Row>
    </>
  );
}

const issues = [
  "ארבעה חוטים שלמים",
  "קצה קצר שאפשר לקשור",
  "חוט שלם נקרע בשורש",
  "שלושה חוטים",
  "מעל שלושה אגודלים",
  "ממש בשפה",
];
function Corner({
  kind = 0,
  ends = 8,
  fraction = 0.33,
}: { kind?: number; ends?: number; fraction?: number }) {
  const hole = kind === 4 ? 44 : kind === 5 ? 5 : 22;
  return (
    <svg
      width="145"
      viewBox="0 0 145 185"
      style={{ maxWidth: "100%" }}
      role="img"
      aria-label={issues[kind]}
    >
      <path d="M0 0H95V64H0" fill="#fffbf0" stroke="#c7b482" strokeWidth={3} />
      <path d="M0 10H95M0 21H95M0 28H95" stroke="#233662" strokeWidth={4} />
      <circle cx={95 - hole} cy={64 - hole} r={5} fill="#5b4c3e" />
      {seq(ends).map((i) => (
        <path
          key={i}
          d={`M${95 - hole} ${64 - hole} Q72 60 72 70 L72 ${70 + fraction * 104} L${72 + (i - (ends - 1) / 2) * 9} ${kind === 1 && i === 3 ? 143 : kind === 2 && (i === 3 || i === 4) ? 109 : 178}`}
          fill="none"
          stroke="#6b7481"
          strokeWidth="2.5"
        />
      ))}
      {ends === 8 && (
        <g fill="#fffef6" stroke="#5f6381">
          <rect x="65" y="70" width="14" height={104 * fraction} />
          {seq(5).map((i) => (
            <rect
              key={i}
              x="62"
              y={68 + i * fraction * 26}
              width="20"
              height="4"
              rx="2"
            />
          ))}
        </g>
      )}
    </svg>
  );
}
function Check({ cases }: { cases: number[] }) {
  const { hint, miss, step, correct } = useBoard();
  const [done, setDone] = useState<number[]>([]);
  return (
    <Row>
      {cases.map((c, i) => (
        <Action
          key={i}
          lit={hint && c >= 2 && !done.includes(i)}
          style={{ width: "min(45%,176px)", background: "#dbecfe" }}
          used={done.includes(i)}
          onClick={() => {
            if (c < 2) return miss("היא כשרה");
            setDone([...done, i]);
            if (done.length + 1 === cases.filter((n) => n >= 2).length)
              correct("בדקנו הכול!");
            else step();
          }}
        >
          <Corner kind={c} ends={c === 3 ? 6 : 8} />
          <small>{issues[c]}</small>
        </Action>
      ))}
    </Row>
  );
}
function Thread() {
  const { hint, correct, miss, step } = useBoard();
  const [n, setN] = useState(0);
  function add() {
    if (n === 4) return miss("יותר מדיי");
    setN(n + 1);
    step("חוט");
  }
  return (
    <>
      <Row>
        <Action
          drop="corner"
          onClick={add}
          label="השחילו חוט"
          style={{ background: "#dfecfd" }}
        >
          <Corner ends={2 * n} />
        </Action>
      </Row>
      <Row>
        <Action lit={hint && n < 4} onDrop={add} onClick={add}>
          <span
            aria-hidden="true"
            style={{ borderBottom: "4px double #5374a0", width: 72 }}
          />
          חוט
        </Action>
        <Action
          lit={hint && n === 4}
          onClick={() => (n === 4 ? correct("שמונה חוטים!") : miss("חסר חוט"))}
        >
          קשרו
        </Action>
      </Row>
    </>
  );
}
function Third() {
  const { hint, correct, miss } = useBoard();
  const [part, setPart] = useState(() => pick([72, 12]));
  return (
    <>
      <Row style={{ background: "#e1eeff", padding: 10, borderRadius: 16 }}>
        <Corner fraction={part / 100} />
      </Row>
      <input
        type="range"
        dir="ltr"
        min="8"
        max="90"
        value={part}
        aria-label="אורך הכריכות"
        onChange={(e) => setPart(+e.target.value)}
      />
      <Row>
        <Action
          onClick={() =>
            Math.abs(part / 100 - 1 / 3) < 0.045
              ? correct("שליש ושני שלישים!")
              : miss(part > 33 ? "פחות כריכות" : "יותר כריכות")
          }
        >
          בדיקה
        </Action>
      </Row>
      {hint && "שליש כרוך ושני שלישים חוטים חופשיים"}
    </>
  );
}
function Dawn() {
  const { hint, miss, step } = useBoard();
  const [light, setLight] = useState(0);
  const [morning, setMorning] = useState(false);
  const rise = (e: PointerEvent<HTMLDivElement>) => {
    const r = e.currentTarget.getBoundingClientRect();
    setLight(
      Math.max(
        0,
        Math.min(
          100,
          Math.round(((0.95 - (e.clientY - r.top) / r.height) * 100) / 0.65),
        ),
      ),
    );
    step();
  };
  if (morning)
    return (
      <>
        <strong>איזו ברכה עכשיו?</strong>
        <Sort
          bins={[garments[0], garments[1]]}
          items={[
            [["על מצוות ציצית"], 0],
            [["להתעטף בציצית"], 1],
          ]}
        />
      </>
    );
  return (
    <>
      <div
        className="mt-scene"
        style={{
          width: "min(100%,460px)",
          touchAction: "none",
          cursor: "ns-resize",
          height: 190,
          overflow: "hidden",
          background: `linear-gradient(hsl(208 55% ${12 + light * 0.7}%),hsl(38 65% ${15 + light * 0.65}%))`,
        }}
        onPointerDown={(e) => {
          e.currentTarget.setPointerCapture(e.pointerId);
          rise(e);
        }}
        onPointerMove={(e) => {
          if (e.currentTarget.hasPointerCapture(e.pointerId)) rise(e);
        }}
      >
        <Art id="sun" style={box(50, 95 - light * 0.65, 25, 45)} />
        <div
          style={{
            position: "absolute",
            inset: "74% 0 0",
            background: "#6a975c",
          }}
        />
        {["#205ab3", "#fff"].map((c, i) => (
          <div
            key={c}
            style={{
              ...box(20 + 60 * i, 45, 4, 76),
              background: light < 50 ? "#303750" : c,
              border: "1px solid #292f42",
              borderRadius: 10,
            }}
          />
        ))}
      </div>
      <input
        type="range"
        aria-label="זריחה"
        dir="ltr"
        value={light}
        onChange={(e) => {
          setLight(+e.target.value);
          step();
        }}
      />
      <Row>
        <Action
          lit={hint && light >= 50}
          onClick={() => {
            if (light < 50) return miss("עדיין חשוך");
            step("איזו ברכה עכשיו?");
            setMorning(true);
          }}
        >
          מברכים
        </Action>
      </Row>
      {hint && "משיכיר בין תכלת ללבן"}
    </>
  );
}

function Cord({ groups, count }: { groups: string[]; count: number }) {
  let offset = 0;
  return (
    <Row
      style={{
        gap: 5,
        padding: 12,
        borderRadius: 15,
        background: "#779b7f",
        direction: "ltr",
      }}
    >
      {groups.map((g, i) => {
        const filled = count - offset;
        offset += g.length;
        return (
          <span
            key={i}
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 1,
              background: "#456852",
              paddingBlock: 8,
            }}
          >
            {seq(g.length).map((k) => (
              <span
                key={k}
                style={{
                  width: "clamp(5px,1.45vw,11px)",
                  height: 36,
                  borderRadius: 4,
                  background:
                    k < filled
                      ? g[k] === "b"
                        ? "#2459bf"
                        : "#fffdf3"
                      : "#5b8070",
                  border: "1px solid #31543e",
                }}
              />
            ))}
          </span>
        );
      })}
    </Row>
  );
}
function Tie({ sepharad }: { sepharad: boolean }) {
  const { hint, correct, miss, step, level } = useBoard();
  const groups = sepharad ? [10, 5, 6, 5] : [7, 8, 11, 13];
  const [group, setGroup] = useState(level === 3 && !sepharad ? 2 : 0);
  const [turns, setTurns] = useState(0);
  return (
    <>
      <strong>{sepharad ? "מנהג ספרד" : "מנהג אשכנז"}</strong>
      <Cord
        groups={groups.map((n) => "w".repeat(n))}
        count={groups.slice(0, group).reduce((a, b) => a + b, 0) + turns}
      />
      <Wind
        lit={hint && turns < groups[group]}
        turn={() => {
          if (turns === groups[group]) {
            setTurns(0);
            return miss("יותר מדיי");
          }
          step();
          setTurns(turns + 1);
        }}
        number={turns}
        total={groups[group]}
        label="כריכות"
      />
      <Row>
        <Action
          lit={hint && turns === groups[group]}
          onClick={() => {
            if (turns !== groups[group]) return miss("חסרה כריכה");
            if (group + 1 === (level === 2 ? 2 : 4))
              return correct(level === 2 ? "כל הכבוד!" : "ציצית כשרה!");
            step();
            setTurns(0);
            setGroup(group + 1);
          }}
        >
          קשרו
        </Action>
      </Row>
    </>
  );
}
// TekheletWay, TekheletGame.swift. w and b mark white and blue turns in order.
export const ways = [
  {
    name: "לפי הרמב״ם",
    ends: 1,
    groups: ["wbb", "bbb", "bbb", "bbb", "bbb", "bbb", "bbw"],
    big: 3,
    teen: 3,
  },
  {
    name: "לפי הראב״ד",
    ends: 2,
    groups: Array<string>(4).fill("wbwbwbw"),
    big: 2,
    teen: 2,
  },
  {
    name: "לפי תוספות",
    ends: 4,
    groups: ["wwwbbb", "wwwbbb", "wwwbbb", "www"],
    big: 2,
    teen: 1,
  },
  {
    name: "לפי הגר״א",
    ends: 2,
    groups: ["wwwbbbwwwbbb", "wwwbbbwwwbbb", "wwwbbbwwwbbb", "www"],
    big: 1,
    teen: 2,
  },
];
function Blue() {
  const { level, hint, miss, step, correct } = useBoard();
  const [index, setIndex] = useState(-1);
  const [n, setN] = useState(0);
  if (index < 0)
    return (
      <>
        <Row>
          {ways.map((w, i) => (
            <Action
              key={w.name}
              onClick={() => {
                step(w.name);
                setIndex(i);
              }}
            >
              {w.name}
            </Action>
          ))}
        </Row>
        {hint && "בחרו שיטה לכריכה"}
      </>
    );
  const way = ways[index];
  const teen = level === 3;
  const groups = way.groups.slice(
    teen ? way.teen : 0,
    teen ? undefined : way.big,
  );
  const pattern = groups.join("");
  return (
    <>
      <strong>
        {way.name} · {way.ends} מתוך שמונה קצוות תכלת
      </strong>
      <span>דוגמה</span>
      <Cord groups={groups} count={pattern.length} />
      <span>כורכים לבן ותכלת</span>
      <Cord groups={groups} count={n} />
      <Row>
        {["w", "b"].map((t) => (
          <Action
            key={t}
            lit={hint && pattern[n] === t}
            onClick={() => {
              if (pattern[n] !== t) return miss();
              setN(n + 1);
              if (n + 1 === pattern.length) correct("פתיל תכלת!");
              else step();
            }}
          >
            <span
              style={{
                width: 80,
                height: 14,
                background: t === "w" ? "white" : "#2459bf",
                borderRadius: 8,
                border: "1px solid #37668f",
              }}
            />
            {t === "w" ? "חוט לבן" : "חוט תכלת"}
          </Action>
        ))}
      </Row>
    </>
  );
}
export function tzitzit(level: number) {
  const line = (ids: number[]) =>
    round(
      "למי צריך ציצית?",
      "בגד של ארבע כנפות · או״ח י׳",
      <Line ids={mix(ids)} />,
      undefined,
      ids.join(),
    );
  const rest = mix([2, 3, 4]);
  if (level === 1)
    return [
      line([0, rest[0]]),
      round("משחילים חוטים", "או״ח י״א י״ב", <Thread />),
      line([1, 0, rest[1], rest[2]]),
    ];
  const check = () => {
    const bad = mix([2, 3, 4, 5]).slice(0, pick([1, 2]));
    const cases = mix([1, ...bad, ...Array<number>(3 - bad.length).fill(0)]);
    return round(
      "איפה הציצית פסולה?",
      "או״ח י״א ט׳–י׳, י״ב",
      <Check cases={cases} />,
      undefined,
      cases.join(),
    );
  };
  const sepharad = level === 3 && pick([true, false]);
  const tie = round(
    "כורכים וקושרים",
    "חמישה קשרים וארבע קבוצות כריכות",
    <Tie sepharad={sepharad} />,
    sepharad ? "מנהג ספרד" : "מנהג אשכנז",
  );
  const blue = round(
    "לפי מי כורכים?",
    "רמב״ם ציצית א׳ ו׳–ח׳, ראב״ד, תוספות מנחות ל״ח–ל״ט, הגר״א",
    <Blue />,
  );
  if (level === 2)
    return [
      round("מתי מברכים?", "או״ח י״ח ג׳, ח׳", <Dawn />),
      tie,
      blue,
      round(
        "איפה המצוות?",
        "רש״י על במדבר ט״ו ל״ט",
        <Collect
          heading="תרי״ג מצוות · 613"
          groups={[[["ציצית · 600"], ["חוטים · 8"], ["קשרים · 5"]]]}
          extras={[["כנפות · 4"], ["כריכות · 39"]]}
        />,
      ),
    ];
  return [
    check(),
    tie,
    round("עד איפה כורכים?", "או״ח י״א י״ד", <Third />),
    check(),
    blue,
  ];
}
