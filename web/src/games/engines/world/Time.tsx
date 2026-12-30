import { KeepPlaces } from "@/components/KeepPlaces";
import { Reading } from "@/core/reading";
import { type PointerEvent, useState } from "react";
import {
  Art,
  type Board,
  Sort,
  type Sorting,
  drag,
  pick,
  shuffle,
  useFeedback,
  useQuestion,
} from "./shared";

// WeekRound.Day uses the ordinal שֵׁנִי. The general vocabulary also contains
// the same unpointed spelling for the construct numeral שְׁנֵי.
export const weekdays = [
  ["רא|שון", "ʁi|ʃˈon"],
  ["ש|ני", "ʃe|nˈi"],
  ["שלי|שי", "ʃli|ʃˈi"],
  ["ר|בי|עי", "ʁe|vi|ʔˈi"],
  ["ח|מי|שי", "χa|mi|ʃˈi"],
  ["שי|שי", "ʃi|ʃˈi"],
  ["ש|בת", "ʃa|bˈat"],
].map(([marked, ipa], i) => ({
  label: new Reading(marked.replaceAll("|", ""), ipa.replaceAll("|", "")),
  asked:
    i === 6
      ? new Reading(`${marked}?`, ipa)
      : new Reading(`יום ${marked}?`, `jˈom ${ipa}`),
}));
const icons = [
  "sparkles",
  "cloud",
  "organism_tulip",
  "sun",
  "fish",
  "organism_lion",
  "candle",
];
const colors = [
  "#F28C7D",
  "#F2B263",
  "#9BCB77",
  "#66C2B5",
  "#6FAEE8",
  "#AC8FE0",
  "#FFD75E",
];
const ids = weekdays.map((_, i) => i);
const mod = (n: number) => ((n % 7) + 7) % 7;
export function week(level: number) {
  const basic = shuffle(ids.slice(0, 6));
  const jumps = level
    ? [pick([1, -1]), ...shuffle([2, -2]), ...shuffle([3, -3, 4]).slice(0, 2)]
    : [1, 1, 1, 1];
  return [
    { today: 0, jump: 0, masked: false, tray: shuffle(ids) },
    ...jumps.map((jump, i) => {
      const crossing = i === 1 || i === 3;
      const today = level
        ? pick(ids.filter((d) => (d + jump < 0 || d + jump >= 7) === crossing))
        : [basic[0], basic[1], 6, basic[2]][i];
      return { today, jump, masked: i >= 3 && !!level, tray: [] };
    }),
  ];
}
export function Week({
  p,
  round,
}: { p: Board; round: ReturnType<typeof week>[number] }) {
  const { today, jump, masked, tray } = round;
  const [hung, set] = useState(0);
  const prefix = `איזה יום בא ${["", "", "יומיים ", "שלושה ימים ", "ארבעה ימים "][Math.abs(jump)]}${jump > 0 ? "אחרי" : "לפני"}`;
  const suffix = weekdays[today].asked;
  useQuestion(
    p,
    jump ? `${prefix} ${suffix.text}` : "הרכיבו את השבוע",
    jump ? undefined : "תלו את הימים לפי הסדר, מיום ראשון ועד שבת",
    [],
    jump ? [prefix, suffix] : [],
    !jump,
  );
  const target = jump ? mod(today + jump) : hung;
  const { ok, fail, msg } = useFeedback(p);
  function choose(day: number) {
    if (p.solved || (!jump && day < hung)) return;
    const { label } = weekdays[day];
    if (day !== target) return fail(label);
    if (!jump) set(hung + 1);
    ok(!!jump || hung === 6, label);
    if (!jump && hung !== 6) p.reader.speakReading(label);
  }
  const front = jump
    ? today + (p.solved ? jump : 0)
    : hung + (p.solved ? 7 : 0);
  const rotation = (-front * 360) / 7;
  function cabin(i: number, inTray = false) {
    const hide = masked && !p.solved && i !== today && i !== mod(today + 1);
    const step = mod((i - today) * Math.sign(jump));
    const blank = !inTray && !jump && i >= hung;
    return (
      <button
        key={i}
        type="button"
        {...(inTray ? drag(() => choose(i)) : {})}
        disabled={blank || (!jump && !inTray)}
        aria-label={hide ? "תא בגלגל" : weekdays[i].label.text}
        data-lit={p.hintActive && target === i}
        style={{
          background: blank ? "#ffffff88" : colors[i],
          ...(!inTray
            ? { transform: `rotate(${-rotation - (i * 360) / 7}deg)` }
            : {}),
        }}
        onClick={() => choose(i)}
      >
        {!blank && (
          <>
            <div>
              <Art pic={icons[i]} size={i === 6 ? "42%" : "74%"} />
              {i === 6 && <Art pic="candle" size="42%" />}
            </div>
            {!hide && weekdays[i].label.text}
            {p.hintActive && step >= 1 && step <= Math.abs(jump) && (
              <b>{step}</b>
            )}
          </>
        )}
      </button>
    );
  }
  return (
    <>
      <div
        className="world-wheel"
        data-destination="wheel"
        style={{
          animation:
            p.solved && jump ? `world-day .4s ${Math.abs(jump)}` : undefined,
        }}
      >
        <div
          className="world-ring"
          style={{
            transform: `rotate(${rotation}deg)`,
            transitionDuration: p.solved ? "1.5s" : ".42s",
          }}
        >
          {ids.map((i) => (
            <div
              key={i}
              className="world-spoke"
              style={{ transform: `rotate(${(i * 360) / 7}deg)` }}
            >
              {cabin(i)}
            </div>
          ))}
        </div>
        {jump !== 0 && (
          <div style={{ position: "absolute", bottom: 0, left: "19%" }}>
            <Art pic="boy_back_0" size={68} />
          </div>
        )}
      </div>
      {!jump && (
        <div className="world-row world-cabins">
          <KeepPlaces>
            {tray.filter((i) => i >= hung).map((i) => cabin(i, true))}
          </KeepPlaces>
        </div>
      )}
      {msg}
    </>
  );
}

const month = 29.53;
const wrap = (n: number) => ((n % month) + month) % month;
export const distance = (a: number, b: number) =>
  wrap(b - a + month / 2) - month / 2;
function wish(name: string, days: number[], slack: number, note = "") {
  return { name, days, slack, note };
}
const date = (name: string, day: number, note: string) =>
  wish(name, [day - 0.5], 0.9, note);
const shapes = [
  wish("ירח מלא", [14.75], 1.3),
  wish("חצי ירח", [7.4, 22.1], 1.2),
  wish("חרמש דק", [3, 26.5], 1.5),
  wish("שמים בלי ירח", [0], 1),
];
const dates = [
  date("ראש השנה", 1, "א׳ בתשרי"),
  date("יום הכיפורים", 10, "י׳ בתשרי"),
  date("ליל הסדר", 15, "ט״ו בניסן"),
  date("ל״ג בעומר", 18, "י״ח באייר"),
  date("נר ראשון של חנוכה", 25, "כ״ה בכסלו"),
  date("שבועות", 6, "ו׳ בסיוון"),
];
const kiddush = wish(
  "קידוש לבנה",
  [7.8],
  6.8,
  "כשהלבנה מתמלאת. ההתחלה לפי המנהג",
);
const lap = wish("סיבוב שלם", [], 0, "כ״ט י״ב תשצ״ג: לכן בחודש 29 או 30 יום");
type Wish = ReturnType<typeof wish>;
export const fits = (w: Wish, age: number) =>
  w.days.some((day) => Math.abs(distance(age, day)) <= w.slack + 1e-8);
const lunarDays = [3, 7, 11, 15, 18, 22, 27];
function order(days: number[], sort = false): Sorting {
  const labels = ["ג׳", "ז׳", "י״א", "ט״ו", "י״ח", "כ״ב", "כ״ז"];
  return {
    question: sort ? "מתמלא או מתמעט?" : "מתי הירח כזה?",
    source: sort
      ? "בארץ ישראל: צד ימין מואר כשהירח מתמלא"
      : "הירח מתמלא עד ט״ו בחודש, ואז מתמעט",
    tiles: shuffle(
      days.map((day) => ({
        id: String(day),
        pic: day === 15 ? "moon_full" : `moon_${day}`,
        name:
          day === 15
            ? "ירח מלא"
            : (day === 3 || day === 27
                ? "חרמש דק"
                : day === 7 || day === 22
                  ? "חצי ירח"
                  : "כמעט מלא") + (day < 15 ? " מימין" : " משמאל"),
        to: sort ? (day < 15 ? "מתמלא" : "מתמעט") : String(day),
      })),
    ),
    places: sort
      ? ["מתמלא", "מתמעט"].map((id) => ({ id, name: id }))
      : days.map((day) => ({
          id: String(day),
          name: `${labels[lunarDays.indexOf(day)]} בחודש`,
        })),
    miss: sort ? "בצד השני" : "ביום אחר",
    done: "חודש שלם!",
  };
}
export function moon(level: number): (Sorting | Wish[])[] {
  if (!level)
    return [shuffle(shapes).slice(0, 3), shuffle(shapes), shuffle(shapes)];
  if (level === 1) {
    const nights = shuffle([
      dates[2],
      date("סוכות", 15, "ט״ו בתשרי: ירח מלא"),
      date("ט״ו בשבט", 15, "ט״ו בשבט: ירח מלא"),
      date("ט״ו באב", 15, "ט״ו באב: ירח מלא"),
    ]);
    const starts = shuffle([
      date("ראש חודש", 1, "א׳ בחודש: חרמש דק מאוד"),
      date("ראש השנה", 1, "א׳ בתשרי: בכסה ליום חגנו"),
    ]);
    return [
      shuffle(shapes),
      order([3, 7, 15, 22, 27]),
      [nights[0], starts[0], nights[1], starts[1]],
      order(lunarDays),
    ];
  }
  const first =
    level === 2
      ? shuffle([
          wish("מולד", [0], 0.9, "הירח בין השמש לארץ, ולא רואים אותו"),
          wish("רבע ראשון", [7.4], 0.9, "הצד הימני מואר"),
          wish("ירח מלא", [14.75], 0.9, "הארץ בין השמש לירח"),
          wish("רבע אחרון", [22.1], 0.9, "הצד השמאלי מואר"),
        ])
      : [
          ...shuffle([
            wish("ליקוי חמה", [0], 0.7, "רק במולד, כשהירח בדיוק בין השמש לארץ"),
            wish(
              "ליקוי לבנה",
              [14.75],
              0.7,
              "רק בירח מלא, כשהארץ בדיוק בין השמש לירח",
            ),
          ]),
          lap,
        ];
  const next = pick(dates.filter((d) => Math.abs(d.days[0] - 7.8) > 7.7));
  return [
    first,
    order(
      lunarDays.filter((i) => i !== 15),
      true,
    ),
    [
      kiddush,
      next,
      ...shuffle(dates.filter((d) => d !== next)).slice(0, level),
    ],
    order(lunarDays),
  ];
}
function Phase({ age, size = 104 }: { age: number; size?: number }) {
  // The terminator projects to a half ellipse. Israel sees the waxing moon lit on the right.
  const angle = (wrap(age) * Math.PI * 2) / month;
  const c = Math.cos(angle);
  const left = angle > Math.PI ? 1 : 0;
  return (
    <svg
      viewBox="-50 -50 100 100"
      width={size}
      style={{ maxWidth: "100%" }}
      aria-hidden="true"
    >
      <circle r="47" fill="#2c355a" stroke="#8491aa" />
      <path
        d={`M0 -47A47 47 0 0 ${left ? 0 : 1} 0 47 A${Math.max(0.001, 47 * Math.abs(c))} 47 0 0 ${c > 0 ? left : 1 - left} 0 -47`}
        fill="#fff5cc"
      />
    </svg>
  );
}
function Sky({ p, wishes }: { p: Board; wishes: Wish[] }) {
  const orbit = p.level >= 2;
  const [at, set] = useState(0);
  const w = wishes[at];
  const [age, move] = useState(
    () => [10.7, 4.8, 18.3].find((a) => !fits(w, a))!,
  );
  const [since, start] = useState(age);
  const [note, say] = useState("");
  useQuestion(
    p,
    w.name,
    orbit
      ? "גוררים את הירח סביב הארץ ורואים איך הוא נראה מישראל"
      : "מחליקים על השמיים, והימים עוברים",
  );
  const way =
    w === lap
      ? since + month - age
      : w.days
          .map((d) => distance(age, d))
          .sort((a, b) => Math.abs(a) - Math.abs(b))[0];
  function change(a: number, rest = true) {
    if (p.solved) return;
    move(a);
    if (note) say("");
    if (!rest || !(w === lap ? Math.abs(a - since) >= month - 0.5 : fits(w, a)))
      return;
    p.dismissHint();
    if (at + 1 === wishes.length)
      return p.submitAnswer(true, { explanation: w.note || "ירח יפה!" });
    say(w.note || "ירח יפה!");
    set(at + 1);
    start(a);
  }
  function point(e: PointerEvent<HTMLDivElement>, rest: boolean) {
    const r = e.currentTarget.getBoundingClientRect();
    const x = (e.clientX - r.left) / r.width;
    const y = (e.clientY - r.top) / r.height;
    const day = orbit
      ? (Math.atan2(0.5 - y, x - 0.5) * month) / (2 * Math.PI)
      : (1 - x) * month;
    change(age + distance(age, day), rest);
  }
  const angle = (age * 2 * Math.PI) / month;
  return (
    <>
      <div className="world-row world-moon">
        <div
          className="world-sky"
          onPointerDown={(e) => {
            e.currentTarget.setPointerCapture(e.pointerId);
            point(e, false);
          }}
          onPointerMove={(e) => {
            if (e.currentTarget.hasPointerCapture(e.pointerId)) point(e, false);
          }}
          onPointerUp={(e) => point(e, true)}
        >
          {orbit ? (
            <>
              <div className="world-orbit" />
              {note.startsWith("רק ב") && (
                <span
                  className="world-eclipse"
                  style={{ left: note.startsWith("רק במולד") ? "54%" : "17%" }}
                />
              )}
              <Art pic="earth" size="25%" />
              <span
                style={{ position: "absolute", right: "-12%", width: "27%" }}
              >
                <Art pic="sun" size="100%" />
              </span>
              <span
                style={{
                  position: "absolute",
                  left: `${50 + 31 * Math.cos(angle)}%`,
                  top: `${50 - 31 * Math.sin(angle)}%`,
                  translate: "-50% -50%",
                  width: "16%",
                  borderRadius: "50%",
                  background: "linear-gradient(90deg,#253152 50%,ivory 50%)",
                  aspectRatio: 1,
                  border: "2px solid white",
                }}
              />
            </>
          ) : (
            <>
              <Phase age={age} size={144} />
              <div className="world-lights">
                {Array.from({ length: 30 }, (_, i) => (
                  <i
                    key={i}
                    style={{
                      background:
                        Math.floor(wrap(age)) === i ? "gold" : "white",
                    }}
                  />
                ))}
              </div>
            </>
          )}
        </div>
        <div>
          {orbit && (
            <>
              <div>מישראל</div>
              <Phase age={age} />
            </>
          )}
          {p.level === 0 && (
            <div
              style={{ background: "#11204a", padding: 10, borderRadius: 20 }}
            >
              <Phase age={w.days[0]} size={74} />
            </div>
          )}
          <div dir="ltr">
            {at + 1} / {wishes.length}
          </div>
          {orbit && <div>{Math.floor(wrap(age)) + 1} בחודש</div>}
          {w === lap && <progress max={month} value={Math.abs(age - since)} />}
        </div>
      </div>
      <div className="world-row">
        {[1, -1].map((step) => (
          <button
            type="button"
            key={step}
            data-lit={p.hintActive && Math.sign(way) === step}
            onClick={() => change(age + step)}
          >
            {step === 1 ? "יום קדימה" : "יום אחורה"}
          </button>
        ))}
      </div>
      {!p.solved && note && <div>{note}</div>}
    </>
  );
}
export function Moon({ p, round }: { p: Board; round: Sorting | Wish[] }) {
  return Array.isArray(round) ? (
    <Sky p={p} wishes={round} />
  ) : (
    <Sort p={p} round={round} />
  );
}
