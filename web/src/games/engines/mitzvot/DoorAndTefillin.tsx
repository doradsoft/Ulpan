import { type PointerEvent, useRef, useState } from "react";
import {
  Action,
  Art,
  Collect,
  Face,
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

type Tilt = "מנהג אשכנז" | "מנהג ספרד";
export function Door({
  inside = false,
  tilt,
  lights = false,
}: { inside?: boolean; tilt?: Tilt; lights?: boolean }) {
  const { hint, correct, step, miss } = useBoard();
  const [placed, setPlaced] = useState(false);
  const [angle, setAngle] = useState(tilt === "מנהג ספרד" ? 45 : 0);
  const target = inside || lights ? "0:1" : "1:1";
  const name = lights ? "חנוכייה" : "מזוזה";
  const art = lights ? "hanukkiah" : "mezuzah";
  function put(slot: string) {
    if (placed) return;
    if (slot !== target)
      return miss(
        slot[0] !== target[0]
          ? lights
            ? "מול המזוזה"
            : "בצד ימין של הנכנס"
          : slot[2] === "0"
            ? lights
              ? "נמוך יותר"
              : "רחוק מהמשקוף"
            : "גבוה יותר",
      );
    setPlaced(true);
    if (!tilt) correct(lights ? "כל הרחוב רואה!" : "המזוזה במקום!");
    else step(tilt);
  }
  const heights = lights
    ? ["מעל עשרה טפחים", "בין שלושה לעשרה טפחים", "למטה משלושה טפחים"]
    : ["ליד המשקוף", "השליש העליון", "באמצע", "למטה"];
  return (
    <>
      {tilt && <strong>{tilt}</strong>}
      <div
        className="mt-scene"
        style={{
          width: "min(100%,350px,48vh)",
          aspectRatio: "1 / 1",
          background: "#b07447",
          borderTop: "10px solid #87472a",
        }}
      >
        <div
          style={{
            ...box(50, 50, 62, 100),
            background: inside
              ? "linear-gradient(#a7dfff 66%,#97cf76 66%)"
              : "linear-gradient(#fff0cc 72%,#cd9c6d 72%)",
          }}
        >
          <Art
            id={inside ? "tree_green" : "couch"}
            style={inside ? box(21, 46, 42, 41) : box(45, 48, 85, 45)}
          />
          <div
            className={inside ? "mt-approach" : "mt-enter"}
            style={{ position: "absolute", inset: 0 }}
          >
            <Art
              id={inside ? "child" : "boy_back_0"}
              style={box(50, 67, 76, 62)}
            />
            {inside && <Art id="child_happy" style={box(50, 67, 76, 62)} />}
          </div>
        </div>
        {[0, 1].map((side) =>
          heights.map((h, i) => {
            const slot = `${side}:${i}`;
            const y = lights ? [25, 68, 91][i] : [7, 26, 52, 83][i];
            return (
              <Action
                key={slot}
                label={`${side ? "ימין" : "שמאל"} ${h}`}
                drop={slot}
                lit={hint && target === slot}
                onClick={() => put(slot)}
                style={{
                  ...box(
                    side ? 90.5 : 9.5,
                    y,
                    18,
                    lights ? [48, 32, 16][i] : [14, 22, 27, 32][i],
                  ),
                  border: "1px dashed #fff9",
                  borderRadius: 6,
                  boxShadow: "none",
                  background: "#ffffff14",
                }}
              >
                {placed && slot === target ? (
                  <Art
                    id={art}
                    style={{
                      width: "100%",
                      height: "100%",
                      direction: "ltr",
                      transform: `rotate(${angle}deg)`,
                    }}
                  />
                ) : lights ? (
                  <span
                    style={{
                      fontSize: "0.77rem",
                      color: "#fff",
                      background: "#61381f",
                      borderRadius: 5,
                      padding: 2,
                    }}
                  >
                    {["מעל 10", "3–10", "מתחת ל־3"][i]}
                  </span>
                ) : null}
              </Action>
            );
          }),
        )}
        {lights && <Art id="mezuzah" style={box(89, 28, 12, 16)} />}
      </div>
      {placed && tilt ? (
        <>
          <span>
            {hint
              ? tilt === "מנהג ספרד"
                ? "זקופה"
                : "הראש כלפי פנים"
              : "סובבו את המזוזה"}
          </span>
          <input
            aria-label="זווית המזוזה"
            type="range"
            dir="ltr"
            min={-45}
            max={45}
            step={15}
            value={angle}
            onChange={(e) => {
              const a = Number(e.target.value);
              setAngle(a);
              if (tilt === "מנהג ספרד" ? a === 0 : a <= -30)
                correct("המזוזה במקום!");
            }}
          />
        </>
      ) : (
        <Row>
          <Action onClick={() => step(name)} onDrop={put}>
            <Art id={art} size={54} alt={name} />
          </Action>
        </Row>
      )}
    </>
  );
}

function Scroll() {
  const { hint, correct } = useBoard();
  const [written, setWritten] = useState(false);
  const [roll, setRoll] = useState(0);
  return written ? (
    <>
      <div
        style={{
          width: `${Math.max(6, 100 - roll)}%`,
          alignSelf: "flex-start",
          paddingBlock: 24,
          background: "#f6dea2",
          borderLeft: "16px ridge #d5b478",
          overflow: "hidden",
          whiteSpace: "nowrap",
        }}
      >
        שמע ישראל
        <br />
        והיה אם שמוע
      </div>
      <strong>גללו את הקלף</strong>
      <input
        type="range"
        dir="ltr"
        value={roll}
        aria-label="גללו את הקלף"
        onChange={(e) => {
          const n = +e.target.value;
          setRoll(n);
          if (n > 96) correct("הקלף בתוך הבית!");
        }}
      />
      {hint && "מהסוף להתחלה · ימינה"}
    </>
  ) : (
    <Collect
      groups={[[["שמע ישראל"]], [["והיה אם שמוע"]]]}
      extras={[["קדש לי כל בכור"], ["והיה כי יביאך"]]}
      picture="scroll_rolled"
      finish={() => setWritten(true)}
    />
  );
}
function Plans({ plans }: { plans: boolean[] }) {
  const { hint, correct, step, miss } = useBoard();
  const [at, setAt] = useState(0);
  const up = plans[at];
  const [hinge] = useState(() => plans.map(() => pick([true, false])));
  return (
    <>
      <div
        className="mt-scene"
        style={{
          width: "min(100%,370px)",
          aspectRatio: "1.25",
          background: "linear-gradient(#ffe4b2 50%,#dfecc1 50%)",
        }}
      >
        <svg
          aria-hidden="true"
          viewBox="0 0 250 200"
          style={{
            width: "100%",
            transform: `scale(${hinge[at] ? 1 : -1},${up ? 1 : -1})`,
          }}
        >
          <path d="M0 100h80m90 0h80" stroke="#745033" strokeWidth="11" />
          <path d="M170 100v-90" stroke="#975e22" strokeWidth="6" />
          <path
            d="M80 100 A90 90 0 0 1 170 10"
            stroke="#975e22"
            strokeWidth="3"
            fill="none"
            strokeDasharray="6"
          />
        </svg>
        {[false, true].map((right) => (
          <Action
            key={String(right)}
            lit={hint && right === up}
            style={box(right ? 78 : 22, 50, 18, 24)}
            onClick={() => {
              if (right !== up) return miss("נכנסים לאן שהדלת נפתחת");
              if (at === plans.length - 1) correct();
              else {
                step();
                setAt(at + 1);
              }
            }}
          >
            <Art id="mezuzah" size={46} alt={right ? "ימין" : "שמאל"} />
          </Action>
        ))}
      </div>
      <span>
        {at + 1} / {plans.length}
      </span>
    </>
  );
}
const rooms: Tile[] = [
  ["דלת הכניסה", "door"],
  ["סלון", "couch"],
  ["חדר שנה", "bed"],
  ["מטבח", "soup"],
  ["חדר ילדים", "teddy"],
  ["חדר לימוד", "books"],
  ["חדר רחצה", "bathtub"],
  ["שירותים", "toilet"],
  ["סוכת החג", "sukkah"],
  ["ארון מטאטאים קטן מד׳ על ד׳ אמות", "broom"],
];
export function mezuzah(level: number) {
  const fix = (tilt?: Tilt) =>
    round(
      "קבעו את המזוזה",
      "יו״ד רפ״ט ב׳, ו׳",
      <Door inside={level === 2} tilt={tilt} />,
      tilt,
    );
  const house = (needs: number[], exempt: number[]) =>
    round(
      "איפה צריך מזוזה?",
      "יו״ד רפ״ו ד׳, י״א, י״ג",
      <Collect
        picture="mezuzah"
        groups={[needs.map((i) => rooms[i])]}
        extras={exempt.map((i) => rooms[i])}
        why="פטור ממזוזה"
      />,
    );
  if (level === 1)
    return [fix(), house([0, 1, 2], [7]), fix(), house([0, 3, 4, 5], [6, 7])];
  if (level === 2)
    return [
      fix(),
      round("מה כתוב בקלף?", "יו״ד רפ״ח", <Scroll />),
      house(mix([0, 1, 3, 4]).slice(0, 3), [6, 7, 8]),
    ];
  const tilts = mix<Tilt>(["מנהג אשכנז", "מנהג ספרד"]);
  return [
    fix(tilts[0]),
    round(
      "ימין לפי הדלת",
      "היכר ציר · יו״ד רפ״ט ג׳",
      <Plans plans={mix([true, false, pick([true, false])])} />,
    ),
    fix(tilts[1]),
    house(mix([5, 3, 1, 2]).slice(0, 3), [8, 9, pick([6, 7])]),
  ];
}

const pieces: Tile[] = [
  ["טלית", "garment_gadol"],
  ["של יד", "tefillin_yad"],
  ["של ראש", "tefillin_rosh"],
];
// Physical coordinates and layers from TefillinSpot and TefillinBoy, iOS.
const spots: [string, number, number, number, number][] = [
  ["שיער", 50, 13, 40, 15],
  ["מצח", 50, 27, 40, 13],
  ["גוף", 50, 70, 42, 50],
  ["הזרוע שכותבת", 20, 58, 20, 24],
  ["היד שכותבת", 17, 86, 24, 28],
  ["הזרוע השנייה", 80, 58, 20, 24],
  ["היד השנייה", 83, 86, 24, 28],
];
function Dress({ lefty }: { lefty: boolean }) {
  const { hint, step, miss, correct, level } = useBoard();
  const [next, setNext] = useState(level === 3 ? 0 : 1);
  const [selected, setSelected] = useState<number | null>(null);
  const [turns, setTurns] = useState(0);
  const wind = (next === 2 && turns < 7) || next === 3;
  function put(i: number, spot: number) {
    if (i !== next) return miss(`קודם ${pieces[next][0]}`);
    if (i === 0 && ![2, 3, 5].includes(spot)) return miss("על הגוף");
    if (i === 1 && spot !== 5)
      return miss(spot === 6 ? "גבוה יותר" : "על היד החלשה");
    if (i === 2 && spot !== 0)
      return miss(spot === 1 ? "גבוה יותר" : "על הראש");
    setNext(next + 1);
    setSelected(null);
    step(["טלית", "שבע כריכות", "כורכים על כף היד"][i]);
  }
  const remain = pieces.map((_, i) => i).filter((i) => i >= next);
  return (
    <>
      <div
        className="mt-scene"
        style={{ width: "min(100%,330px,40vh)", aspectRatio: "400/450" }}
      >
        <div
          style={{
            position: "absolute",
            inset: 0,
            transform: lefty ? "scaleX(-1)" : undefined,
          }}
        >
          <Art id="tefillin_boy" style={box(50, 50, 100, 100)} />
          {["tallit", "yad", "rosh"].map(
            (id, i) =>
              i < next &&
              (i !== 0 || level === 3) && (
                <Art
                  key={id}
                  id={`tefillin_${id}_worn`}
                  style={box(50, 50, 100, 100)}
                />
              ),
          )}
          <Art id="pencil" style={box(16, 89, 20, 18)} />
          {seq(turns).map((i) => (
            <i
              key={i}
              style={{
                ...box(
                  i < 7 ? 79 : 77,
                  i < 7 ? 72 + i * 2.45 : 90 + (i - 7) * 2.1,
                  13,
                  1.3,
                ),
                background: "#242227",
              }}
            />
          ))}
        </div>
        {!wind &&
          spots.map(([name, x, y, w, h], s) => (
            <Action
              label={name}
              key={name}
              drop={String(s)}
              lit={hint && s === [2, 5, 0][next]}
              onClick={() =>
                selected === null ? step(name) : put(selected, s)
              }
              style={{
                ...box(lefty ? 100 - x : x, y, w, h),
                background: selected === null ? "transparent" : "#ffeb9d24",
                border: selected === null ? "none" : "1px dashed #824a22",
                boxShadow: "none",
              }}
            >
              {null}
            </Action>
          ))}
      </div>
      {wind ? (
        <Wind
          lit={hint}
          label={next === 2 ? "שבע כריכות" : "כורכים על כף היד"}
          number={next === 2 ? turns : turns - 7}
          total={next === 2 ? 7 : 3}
          turn={() => {
            setTurns(turns + 1);
            if (turns === 9) correct("בוקר טוב!");
            else step();
          }}
        />
      ) : (
        <Row>
          {remain.map((i) => (
            <Action
              key={i}
              onDrop={(slot) => put(i, +slot)}
              lit={selected === i || (hint && i === next)}
              onClick={() => {
                step(pieces[i][0]);
                setSelected(i);
              }}
            >
              <Face tile={pieces[i]} />
            </Action>
          ))}
          {next === 2 && (
            <Action onClick={() => miss("לא מדברים עכשיו")}>
              <Art id="clean_boy" size={62} />
              מה נשמע?
            </Action>
          )}
        </Row>
      )}
    </>
  );
}

const paths = [
  [
    [98, 150],
    [102, 112],
    [116, 80],
    [140, 54],
    [174, 34],
    [214, 27],
    [256, 32],
    [296, 52],
    [326, 84],
  ],
  [
    [344, 116],
    [350, 156],
    [347, 200],
    [336, 240],
    [318, 270],
    [304, 304],
    [312, 338],
    [326, 372],
  ],
];
// TefillinHead.at in the native profile's 400 × 420 coordinate system.
function pathPoint(i: number, percent: number) {
  const path = paths[i];
  const t = (percent * (path.length - 1)) / 100;
  const a = Math.min(path.length - 2, Math.floor(t));
  return path[a].map((v, k) => v + (path[a + 1][k] - v) * (t - a));
}
function Head() {
  const { hint, correct, miss, step } = useBoard();
  const [parts, setParts] = useState(() => [pick([4, 85]), pick([5, 97])]);
  const [locked, setLocked] = useState([false, false]);
  const names = ["הבית", "הקשר"];
  const held = useRef<number | null>(null);
  function slide(e: PointerEvent<HTMLDivElement>) {
    if (held.current === null) return;
    const i = held.current;
    const rect = e.currentTarget.getBoundingClientRect();
    const x = ((e.clientX - rect.left) * 400) / rect.width;
    const y = ((e.clientY - rect.top) * 420) / rect.height;
    let best = Number.POSITIVE_INFINITY;
    let target = 0;
    for (let part = 0; part <= 100; part++) {
      const [px, py] = pathPoint(i, part);
      const d = Math.hypot(px - x, py - y);
      if (d < best) {
        best = d;
        target = part;
      }
    }
    setParts(parts.map((v, k) => (i === k ? target : v)));
    return target;
  }
  function check(i: number, part = parts[i]) {
    const [a, b] = i === 0 ? [33, 58] : [31, 47];
    if (part < a || part > b)
      return miss(
        i === 0
          ? part < a
            ? "אחורה יותר"
            : "קדימה יותר"
          : part < a
            ? "נמוך יותר"
            : "גבוה יותר",
      );
    setLocked(locked.map((t, k) => t || i === k));
    if (locked[1 - i]) correct("בדיוק במקום!");
    else step();
  }
  return (
    <>
      <div
        className="mt-scene"
        style={{
          width: "min(100%,300px,39vh)",
          aspectRatio: "400/420",
          touchAction: "none",
        }}
        onPointerDown={(e) => {
          const slot = (e.target as HTMLElement).dataset.part;
          if (slot === undefined || locked[+slot]) return;
          e.currentTarget.setPointerCapture(e.pointerId);
          held.current = +slot;
        }}
        onPointerMove={slide}
        onPointerCancel={() => {
          held.current = null;
        }}
        onPointerUp={(e) => {
          if (held.current === null) return;
          const target = slide(e);
          check(held.current, target);
          held.current = null;
        }}
      >
        <Art id="tefillin_profile" style={box(50, 50, 100, 100)} />
        {hint &&
          [45, 40].map((v, i) => {
            const [x, y] = pathPoint(i, v);
            return (
              <span
                key={i}
                style={{
                  ...box(x / 4, y / 4.2, 16, 16),
                  border: "4px dashed #c2750d",
                  borderRadius: "50%",
                }}
              />
            );
          })}
        {parts.map((part, i) => {
          const [x, y] = pathPoint(i, part);
          return (
            <span
              key={i}
              data-part={i}
              style={{
                ...box(x / 4, y / 4.2, i ? 8 : 13, i ? 7 : 11),
                cursor: locked[i] ? "default" : "grab",
                background: "#211f21",
                borderRadius: "12%",
                border: locked[i] ? "3px solid #19b876" : "1px solid white",
              }}
            />
          );
        })}
      </div>
      {names.map((n, i) => (
        <Row key={n}>
          <input
            type="range"
            dir="ltr"
            aria-label={n}
            disabled={locked[i]}
            value={parts[i]}
            style={{ width: "56%" }}
            onChange={(e) =>
              setParts(parts.map((x, k) => (i === k ? +e.target.value : x)))
            }
          />
          <Action onClick={() => check(i)} used={locked[i]}>
            {n} {locked[i] ? "✓" : hint ? (i ? "40%" : "45%") : ""}
          </Action>
        </Row>
      ))}
    </>
  );
}
export function tefillin(level: number) {
  const l = pick([true, false]);
  const dress = round(
    "מניחים תפילין",
    "על היד שלא כותבים בה, ובראש היכן שמתחיל השיער · או״ח כ״ז",
    <Dress lefty={l} />,
    undefined,
    String(l),
  );
  if (level === 2)
    return [
      dress,
      round(
        "איפה הבית והקשר?",
        "הבית מהמקום שמתחיל בו השיער, והקשר בסוף הגולגולת, מעל הגומה · או״ח כ״ז",
        <Head />,
      ),
      round(
        "איזה קלף לאן?",
        "ארבעה בתים בשל ראש, בית אחד בשל יד · או״ח ל״ב",
        <Sort
          bins={[pieces[1], pieces[2]]}
          items={[
            [["ארבע פרשיות", "scroll_rolled"], 0],
            ...seq(4).map((): [Tile, number] => [["פרשייה אחת", "sheet"], 1]),
          ]}
        />,
      ),
      round(
        "חולצים תפילין",
        "או״ח כ״ח ב׳",
        <Collect groups={[[pieces[2]], [pieces[1]]]} picture="tefillin_bag" />,
      ),
    ];
  const rashi = pick([true, false]);
  const ashkenaz = pick([true, false]);
  const order = (r: boolean) =>
    round(
      "מה סדר הפרשיות?",
      "הסדר מימין לשמאל, למי שעומד מול המניח · או״ח ל״ד א׳",
      <Collect
        heading={r ? "לפי רש״י" : "לפי רבינו תם"}
        groups={[
          "קדש",
          "והיה כי יביאך",
          ...(r ? ["שמע", "והיה אם שמוע"] : ["והיה אם שמוע", "שמע"]),
        ].map((s) => [[s]])}
      />,
      r ? "לפי רש״י" : "לפי רבינו תם",
    );
  return [
    dress,
    order(rashi),
    round(
      "מה מברכים?",
      ashkenaz
        ? "הרמ״א · ואחר כך אומרים ברוך שם · או״ח כ״ה ה׳"
        : "כשלא מפסיקים בין של יד לשל ראש · או״ח כ״ה ה׳",
      <>
        <strong>
          {ashkenaz ? "מנהג אשכנז · הרמ״א" : "מנהג ספרד · השולחן ערוך"}
        </strong>
        <Sort
          bins={[pieces[1], pieces[2]]}
          items={[
            [["להניח תפילין"], 0],
            [["על מצוות תפילין"], ashkenaz ? 1 : -1],
            [["בלי ברכה נוספת"], ashkenaz ? -1 : 1],
          ]}
        />
      </>,
      ashkenaz ? "מנהג אשכנז" : "מנהג ספרד",
    ),
    pick([true, false])
      ? round(
          "איזו שין בכל צד?",
          "ימין ושמאל של מי שמניח · או״ח ל״ב מ״ב",
          <Sort
            bins={[["ימין"], ["שמאל"]]}
            items={[
              [["שלשה ראשים", "shin_3"], 0],
              [["ארבעה ראשים", "shin_4"], 1],
            ]}
          />,
        )
      : round(
          "מתי מניחים תפילין?",
          "בימות החול · או״ח ל״א, תקנ״ה",
          <Collect
            picture="tefillin_rosh"
            groups={[
              [
                ["יום שלישי"],
                ["ראש חודש"],
                ["חנוכה"],
                ["פורים"],
                ["תשעה באב במנחה"],
              ],
            ]}
            extras={[["שבת"], ["ראש השנה"], ["יום כיפור"], ["שבועות"]]}
          />,
        ),
    order(!rashi),
  ];
}
