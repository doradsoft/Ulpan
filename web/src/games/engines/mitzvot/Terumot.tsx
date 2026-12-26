import { useRef, useState } from "react";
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

export const years = [0, 0, 1, 0, 0, 1, 2];
const kinds: Tile[] = [
  ["מעשר שני", "jerusalem"],
  ["מעשר עני", "poor_man"],
  ["שמיטה · הפקר", "sprout"],
];
const colors = ["#fed484", "#bdeca4", "#e4d8fc"];
function Wheel() {
  const { hint, miss, step, correct } = useBoard();
  const [done, setDone] = useState<number[]>([]);
  const [hand, setHand] = useState<number | null>(null);
  const [cards] = useState(() => mix([0, 1, 2]));
  const next = years.findIndex((_, i) => !done.includes(i));
  function paint(i: number, kind: number) {
    if (done.includes(i)) return;
    if (years[i] !== kind) return miss("לא בשנה הזאת");
    setDone([...done, i]);
    if (done.length === 6) correct("הגלגל מלא!");
    else {
      step(kinds[kind][0]);
      if (!years.some((v, k) => v === kind && i !== k && !done.includes(k)))
        setHand(null);
    }
  }
  return (
    <>
      <div
        className="mt-scene"
        style={{
          width: "min(100%,375px,46vh)",
          aspectRatio: 1,
          borderRadius: "50%",
          background:
            "radial-gradient(circle,#fcf2dd 32%,#abb773 33%,#dfedb2 64%,#b7c981 65%)",
        }}
      >
        <Art id="sprout" style={box(50, 50, 27, 27)} />
        {years.map((v, i) => {
          const a = (2 * Math.PI * i) / 7;
          return (
            <Action
              key={i}
              drop={String(i)}
              lit={
                hint &&
                !done.includes(i) &&
                (hand === null ? i === next : v === hand)
              }
              onClick={() => {
                if (hand !== null) paint(i, hand);
                else step();
              }}
              style={{
                ...box(50 + 36 * Math.sin(a), 50 - 36 * Math.cos(a), 25, 25),
                borderRadius: "50%",
                background: done.includes(i) ? colors[v] : "white",
              }}
            >
              {done.includes(i) ? <Art id={kinds[v][1]!} size={34} /> : null}
              {"אבגדהוז"[i]}׳
            </Action>
          );
        })}
      </div>
      <Row>
        {cards.map((i) => (
          <Action
            key={i}
            onDrop={(slot) => paint(+slot, i)}
            used={!years.some((v, k) => v === i && !done.includes(k))}
            lit={i === hand || (hint && hand === null && i === years[next])}
            style={{ background: colors[i], flex: "1 1 56px", maxWidth: 180 }}
            onClick={() => {
              setHand(i);
              step(kinds[i][0]);
            }}
          >
            <Art id={kinds[i][1]!} size={48} />
            {kinds[i][0]}
          </Action>
        ))}
      </Row>
    </>
  );
}

type Share = [number, number, string, string];
const first = (n: number): Share => [n, n / 10, "מעשר ראשון", "אחד מעשרה"];
const eyes: Share[] = [
  [120, 3, "עין יפה", "אחד מארבעים"],
  [100, 2, "עין בינונית", "אחד מחמישים"],
  [120, 2, "עין רעה", "אחד משישים"],
];
function Count({ shares }: { shares: Share[] }) {
  const { hint, correct, step, miss } = useBoard();
  const [at, setAt] = useState(0);
  const [marked, setMarked] = useState<number[]>([]);
  const held = useRef<{ marks: number[]; remove: boolean } | null>(null);
  const [count, need, name, part] = shares[at];
  function finish(marks: number[]) {
    held.current = null;
    if (marks.length < need) {
      setMarked(marks);
      return;
    }
    if (marks.length > need) {
      setMarked([]);
      miss("יותר מדי");
      return;
    }
    if (at === shares.length - 1) {
      setMarked(marks);
      correct();
      return;
    }
    step(shares[at + 1][2]);
    setAt(at + 1);
    setMarked([]);
  }
  function toggle(i: number) {
    return marked.includes(i) ? marked.filter((k) => k !== i) : [...marked, i];
  }
  return (
    <>
      <strong>
        {name} · {part}
      </strong>
      <span>
        סומנו {marked.length} מתוך {count}
      </span>
      <div
        style={{
          alignSelf: "center",
          width: `min(100%,${count > 30 ? "min(460px,46vh)" : "494px"})`,
          display: "grid",
          gridTemplateColumns: "repeat(10,minmax(0,1fr))",
          background: "#f8dead",
          border: "6px ridge #bf8853",
          borderRadius: 15,
          padding: 3,
          touchAction: "none",
        }}
        onPointerDown={(e) => {
          if (!e.isPrimary) return;
          const slot = (e.target as HTMLElement).closest<HTMLElement>(
            "[data-fruit]",
          )?.dataset.fruit;
          if (slot === undefined) return;
          e.currentTarget.setPointerCapture(e.pointerId);
          const marks = toggle(+slot);
          held.current = { marks, remove: marked.includes(+slot) };
          setMarked(marks);
          step();
        }}
        onPointerMove={(e) => {
          const h = held.current;
          if (!h) return;
          const slot = document
            .elementFromPoint(e.clientX, e.clientY)
            ?.closest<HTMLElement>("[data-fruit]")?.dataset.fruit;
          if (slot === undefined || h.marks.includes(+slot) !== h.remove)
            return;
          h.marks = h.remove
            ? h.marks.filter((i) => i !== +slot)
            : [...h.marks, +slot];
          setMarked(h.marks);
        }}
        onPointerCancel={() => {
          held.current = null;
        }}
        onPointerUp={() => {
          if (held.current) finish(held.current.marks);
        }}
      >
        {seq(count).map((i) => (
          <button
            type="button"
            key={i}
            aria-label={`פרי ${i + 1}`}
            aria-pressed={marked.includes(i)}
            data-fruit={i}
            onClick={(e) => {
              if (e.detail === 0) finish(toggle(i));
            }}
            style={{
              border: "none",
              borderRadius: "50%",
              position: "relative",
              aspectRatio: 1,
              padding: 0,
              cursor: "pointer",
              background: marked.includes(i) ? "#c8ffe4" : "transparent",
              outline: marked.includes(i)
                ? "2px solid #126558"
                : hint && i < need
                  ? "2px solid #d47309"
                  : undefined,
            }}
          >
            <Art
              id={["apple", "orange", "pomegranate"][at]}
              style={{
                ...box(50, 50, 90, 90),
                opacity: marked.includes(i) ? 0.35 : 1,
              }}
            />
            {marked.includes(i) && (
              <span
                style={{
                  ...box(50, 50, 100, 100),
                  pointerEvents: "none",
                  color: "#0a463e",
                  fontWeight: 900,
                }}
              >
                ✓
              </span>
            )}
          </button>
        ))}
      </div>
      {hint && <span>{need} פירות</span>}
    </>
  );
}

const deed: Tile[] = [
  ["חותכים יותר ממאית", "kitchen_knife"],
  ["ברכה", "siddur"],
  ["נוסח ההפרשה", "notebook"],
  ["פודים על מטבע", "coin"],
  ["נותנים לעני", "poor_man"],
  ["עוטפים בכבוד", "wrapped"],
];
export function separation(year: number) {
  return year === 2
    ? [[0], [2], [3, 5]]
    : [[0], [1], [2], [year === 3 ? 4 : 3, 5]];
}
function kitchen(year: number) {
  const name =
    year === 2
      ? "ספק טבל, שנה שנייה"
      : year === 3
        ? "טבל ודאי, שנה שלישית"
        : "טבל ודאי, שנה ראשונה";
  return round(
    "מה עושים עכשיו?",
    "אומרים את הנוסח המלא מהסידור. את החלק שהפרשנו עוטפים ולא אוכלים · יו״ד של״א",
    <Collect
      picture="basket"
      heading={name}
      groups={separation(year).map((g) => g.map((i) => deed[i]))}
      extras={[deed[year === 2 ? 1 : year === 3 ? 3 : 4]]}
    />,
    name,
  );
}
function give(poor: boolean, ordered: boolean) {
  const bins: Tile[] = [
    ["כוהן", "kohen"],
    ["לוי", "levi"],
    poor ? ["עני", "poor_man"] : ["ירושלים", "jerusalem"],
  ];
  return round(
    "למי נותנים?",
    ordered ? "לפי סדר ההפרשה · במדבר י״ח, דברים י״ד" : "במדבר י״ח, דברים י״ד",
    <>
      {ordered && <strong>לפי סדר ההפרשה</strong>}
      <Sort
        bins={bins}
        ordered={ordered}
        items={[
          [["תרומה גדולה", "grapes"], 0],
          [["מעשר ראשון", "orange"], 1],
          [["תרומת מעשר", "apple"], 0],
          [[poor ? "מעשר עני" : "מעשר שני", "pomegranate"], 2],
        ]}
      />
    </>,
    undefined,
    String(poor),
  );
}
export function terumot(level: number) {
  const count = (shares: Share[]) =>
    round(
      "כמה מפרישים?",
      level === 3
        ? "תרומה גדולה · משנה תרומות ד׳ ג׳"
        : "העבירו אצבע על הפירות · במדבר י״ח",
      <Count shares={shares} />,
      shares[0][2],
    );
  if (level === 1) {
    const poor = pick([true, false]);
    return [
      give(poor, false),
      count([10, 20, 30].map(first)),
      give(!poor, true),
    ];
  }
  if (level === 2)
    return [
      round(
        "איזה מעשר בכל שנה?",
        "בחרו צבע וצבעו את שנות השמיטה · יו״ד של״א",
        <Wheel />,
      ),
      count([
        first(100),
        [10, 1, "תרומת מעשר", "אחד מעשרה"],
        [90, 9, "מעשר עני", "אחד מעשרה"],
      ]),
      kitchen(1),
    ];
  const sure = mix<Tile>([
    ["תפוזים מהשרון", "orange"],
    ["עגבניות מהגליל", "tomato"],
    ["רימונים מיהודה", "pomegranate"],
  ]);
  const exempt = mix<Tile>([
    ["תפוחים מצרפת", "apple"],
    ["בננות מאקוודור", "banana"],
    ["ענבים של שמיטה", "grapes"],
  ]);
  return [
    round(
      "חייבים להפריש?",
      "קראו מאיפה הגיע כל ארגז · יו״ד של״א",
      <>
        <strong>בארץ ישראל, אם לא צוין ספק, ידוע שלא הופרש</strong>
        <Sort
          bins={[["מפרישים בברכה"], ["מפרישים בלי ברכה"], ["פטור"]]}
          items={[
            [sure[0], 0],
            [sure[1], 0],
            [["ספק אם הופרש", "cucumber"], 1],
            [["לא ידוע אם הופרש", "pear"], 1],
            [exempt[0], 2],
            [exempt[1], 2],
          ]}
        />
      </>,
    ),
    kitchen(3),
    count(mix(eyes)),
    kitchen(2),
  ];
}
