import { type PointerEvent, useState } from "react";
import {
  url,
  Action,
  Art,
  Row,
  Sort,
  box,
  mix,
  pick,
  round,
  seq,
  useBoard,
} from "./Board";

// Native coordinates are fractions of the uncropped illustration, from its physical top left.
type Mark = [
  name: string,
  x: number,
  y: number,
  present: boolean,
  detail: string,
];
export type Creature = {
  name: string;
  art: string;
  marks: Mark[];
  source: string;
  bird?: boolean;
};
function land(
  name: string,
  art: string,
  x: number,
  y: number,
  mouthX: number,
  mouthY: number,
  chews: boolean,
  foot = "hoof_split",
): Creature {
  return {
    name,
    art,
    source: "ויקרא י״א · מפרסת פרסה, שוסעת שסע ומעלת גרה",
    marks: [
      ["פרסה שסועה", x, y, foot === "hoof_split", foot],
      ["מעלה גרה", mouthX, mouthY, chews, chews ? "cud_yes" : "cud_no"],
    ],
  };
}
const both = [
  land("פרה", "cow", 43, 94, 5, 34, true),
  land("כבשה", "sheep", 43, 95, 23, 50, true),
  land("עז", "goat", 62, 95, 10, 44, true),
  land("צבי", "deer", 40, 97, 12, 37, true),
];
const neither = [
  land("סוס", "horse", 48, 90, 6, 45, false, "hoof_whole"),
  land("כלב", "dog", 50, 94, 40, 48, false, "paw"),
  land("חתול", "cat", 45, 95, 12, 38, false, "paw"),
  land("פיל", "elephant", 34, 94, 24, 50, false, "foot_elephant"),
];
const pig = land("חזיר", "pig", 42, 94, 20, 60, false);
const chewers = [
  land("גמל", "camel", 55, 94, 6, 28, true, "foot_camel"),
  land("שפן", "hyrax", 45, 92, 10, 58, true, "paw"),
  land("ארנבת", "rabbit", 40, 95, 17, 53, true, "paw"),
];
const fish = (
  name: string,
  art: string,
  x = 57,
  y = 15,
  sx = 63,
  sy = 55,
  fin = "fin_yes",
  scale = "scale_yes",
): Creature => ({
  name,
  art,
  source: "ויקרא י״א · סנפיר וקשקשת",
  marks: [
    ["סנפיר", x, y, fin === "fin_yes", fin],
    ["קשקשת", sx, sy, scale === "scale_yes", scale],
  ],
});
const scaled = [
  fish("קרפיון", "carp"),
  fish("סלמון", "salmon"),
  fish("אמנון", "tilapia"),
];
const bare = [
  fish("כריש", "shark", 70, 14, 45, 24, "fin_yes", "scale_skin"),
  fish("תמנון", "octopus", 12, 52, 52, 42, "fin_arm", "scale_soft"),
  fish("סרטן", "crab", 28, 20, 50, 68, "fin_claw", "scale_shell"),
];
const slice: Creature = {
  name: "נתח דג",
  art: "fish_slice",
  marks: [["קשקשת", 50, 42, true, "scale_yes"]],
  source: "משנה נידה ו׳ ט׳ · כל שיש לו קשקשת יש לו סנפיר",
};
const bird = (name: string, art: string, known: boolean): Creature => ({
  name,
  art,
  bird: true,
  source: "חולין ג׳ ו׳, הרמ״א יו״ד פ״ב · אוכלים רק עוף שיש עליו מסורת",
  marks: [
    ...(art === "eagle"
      ? [["לא דורס", 22, 92, false, "prey_yes"] as Mark]
      : ([
          ["לא דורס", known ? 16 : 90, known ? 27 : 25, true, "prey_no"],
          ["אצבע יתרה", known ? 47 : 55, known ? 92 : 94, true, "toe_yes"],
          ["זפק", known ? 24 : 76, known ? 52 : 50, true, "crop_yes"],
          ["קורקבן נקלף", known ? 50 : 52, 60, true, "gizzard_yes"],
        ] as Mark[])),
    ["מסורת", 118, 82, known, known ? "tradition_yes" : "tradition_no"],
  ],
});
const birds = [
  bird("תרנגול", "rooster", true),
  bird("עוף לא מוכר", "bird_unknown", false),
  bird("עיט", "eagle", false),
];
export const creatures = [
  ...both,
  ...neither,
  pig,
  ...chewers,
  ...scaled,
  ...bare,
  slice,
  ...birds,
];
export function verdict(creature: Creature, found: number[]) {
  if (found.some((i) => !creature.marks[i][3])) return false;
  if (
    found.some((i) => creature.marks[i][0] === "קשקשת") ||
    creature.marks.every((_, i) => found.includes(i))
  )
    return true;
  return null;
}
const observed: Record<string, [string, string]> = {
  "פרסה שסועה": ["אין פרסה שסועה", "פרסה שסועה"],
  "מעלה גרה": ["לא מעלה גרה", "מעלה גרה"],
  סנפיר: ["אין סנפיר", "יש סנפיר"],
  קשקשת: ["אין קשקשת", "יש קשקשת"],
  "לא דורס": ["עוף דורס", "לא דורס"],
  "אצבע יתרה": ["אין אצבע יתרה", "יש אצבע יתרה"],
  זפק: ["אין זפק", "יש זפק"],
  "קורקבן נקלף": ["קורקבן לא נקלף", "קורקבן נקלף"],
  מסורת: ["אין מסורת", "יש מסורת"],
};
function Inspect({ animal, stars }: { animal: Creature; stars: boolean }) {
  const { hint, correct, step, miss } = useBoard();
  const { marks, art, bird } = animal;
  const [found, setFound] = useState<number[]>([]);
  const [near, setNear] = useState(-1);
  const [glass, setGlass] = useState([22, 17]);
  const [stamp, setStamp] = useState("");
  const known = verdict(animal, found);
  function move(x: number, y: number) {
    setGlass([x, y]);
    const distances = marks.map(([, mx, my]) => Math.hypot(x - mx, y - my));
    const d = Math.min(...distances);
    const i = d <= 13 ? distances.indexOf(d) : -1;
    setNear(i);
    if (i >= 0 && i !== near) {
      setFound((current) => (current.includes(i) ? current : [...current, i]));
      step(observed[marks[i][0]][Number(marks[i][3])]);
    }
  }
  function drag(e: PointerEvent<HTMLDivElement>) {
    const r = e.currentTarget.getBoundingClientRect();
    move(
      (100 * (e.clientX - r.left)) / r.width,
      (100 * (e.clientY - r.top)) / r.height,
    );
  }
  function press(good: boolean, label: string) {
    if (known === null) return miss("בודקים עוד");
    if (good !== known) return miss();
    setStamp(label);
    correct(animal === slice ? "יש גם סנפיר!" : label);
  }
  return (
    <>
      <strong>{animal.name}</strong>
      <div
        className="mt-scene"
        data-drop="animal"
        style={{
          width: "min(100%,560px)",
          paddingBlock: 28,
          background:
            animal.art === "fish_slice"
              ? "#f3d7af"
              : marks[0][0] === "סנפיר"
                ? "linear-gradient(#dff4fc,#75bedc)"
                : "linear-gradient(#c2ebff 67%,#b9db93 67%)",
          overflow: "hidden",
        }}
      >
        <div
          style={{
            position: "relative",
            marginLeft: bird ? "11%" : "auto",
            marginRight: "auto",
            width: bird ? "min(58%,30vh)" : "min(80%,35vh)",
            touchAction: "none",
            cursor: "crosshair",
          }}
          onPointerDown={(e) => {
            e.currentTarget.setPointerCapture(e.pointerId);
            drag(e);
          }}
          onPointerMove={(e) => {
            if (e.buttons) drag(e);
          }}
        >
          <img
            src={url(art)}
            alt={animal.name}
            draggable={false}
            style={{ display: "block", width: "100%", pointerEvents: "none" }}
          />
          {bird && <Art id="scroll_rolled" style={box(118, 82, 32, 32)} />}
          {marks.map(([label, x, y, good], i) => (
            <button
              type="button"
              aria-label={label}
              key={label}
              onClick={(e) => {
                if (e.detail === 0) move(x, y);
              }}
              style={{
                ...box(x, y, 22, 22),
                cursor: "crosshair",
                padding: 0,
                border: "none",
                minWidth: 28,
                minHeight: 28,
                color: good ? "#206438" : "#ad1d22",
                background: "transparent",
                borderRadius: "50%",
                fontSize: "1.5rem",
                fontWeight: 900,
              }}
            >
              {found.includes(i) ? (
                <span style={{ background: "white", borderRadius: 10 }}>
                  {good ? "✓" : "×"}
                </span>
              ) : (
                (hint || stars) && <Art id="star" size={30} />
              )}
            </button>
          ))}
          <div
            className={near < 0 && !found.length ? "mt-glass" : undefined}
            style={{
              position: "absolute",
              pointerEvents: "none",
              left: `${near < 0 ? glass[0] : Math.min(114, Math.max(14, glass[0]))}%`,
              top: `${near < 0 ? glass[1] : Math.min(85, Math.max(15, glass[1]))}%`,
              width: "42%",
              aspectRatio: 1,
              translate: "-50% -50%",
              borderRadius: "50%",
              border: "5px solid #815137",
              boxShadow: "0 2px 6px #132b4a55",
              background: near >= 0 ? "#fff" : "#d8f4ff",
            }}
          >
            {near >= 0 ? (
              <Art id={`sign_${marks[near][4]}`} style={box(50, 50, 95, 95)} />
            ) : (
              <span
                style={{
                  position: "relative",
                  display: "block",
                  borderRadius: "50%",
                  width: "100%",
                  height: "100%",
                  overflow: "hidden",
                }}
              >
                <img
                  alt=""
                  draggable={false}
                  src={url(art)}
                  style={{
                    display: "block",
                    position: "absolute",
                    width: "420%",
                    maxWidth: "none",
                    left: "50%",
                    top: "50%",
                    transform: `translate(-${glass[0]}%, -${glass[1]}%)`,
                  }}
                />
              </span>
            )}
            <i
              style={{
                ...box(108, 108, 18, 72),
                background: "#815137",
                borderRadius: 6,
                transform: "rotate(-42deg)",
              }}
            />
          </div>
        </div>
        {stamp && (
          <span
            style={{
              ...box(50, 46, 65, 33),
              display: "grid",
              placeContent: "center",
              background: "#ffffffea",
              fontSize: "2rem",
              borderRadius: 15,
              border: "3px solid currentColor",
              transform: "rotate(-10deg)",
            }}
          >
            {stamp}
          </span>
        )}
      </div>
      <Row>
        {marks.map(([name, , , present], i) => (
          <Action
            key={name}
            style={{ flexDirection: "row" }}
            onClick={() =>
              step(found.includes(i) ? observed[name][Number(present)] : name)
            }
          >
            {found.includes(i) ? (present ? "✓" : "✗") : "○"} {name}
          </Action>
        ))}
      </Row>
      <Row>
        {(bird ? ["אוכלים", "לא אוכלים"] : ["כשר", "לא כשר"]).map(
          (label, i) => (
            <Action
              key={label}
              onDrop={() => press(!i, label)}
              onClick={() => press(!i, label)}
              lit={hint && known === !i}
              style={{
                borderColor: i ? "#a82929" : "#1d7753",
                color: i ? "#a82929" : "#1d7753",
                minWidth: "32%",
              }}
            >
              {label}
            </Action>
          ),
        )}
      </Row>
    </>
  );
}
function Eggs() {
  const { hint, miss, correct, step } = useBoard();
  const [eggs] = useState(() =>
    mix([
      "good",
      "good",
      "sharp",
      "round",
      "swapped",
      pick(["good", "swapped"]),
    ]),
  );
  const [taken, setTaken] = useState<number[]>([]);
  const [look, setLook] = useState(-1);
  function take(i: number) {
    if (i < 0 || taken.includes(i)) return;
    if (eggs[i] !== "good")
      return miss(eggs[i] === "swapped" ? "החלמון בחוץ" : "הקצוות שווים");
    setTaken([...taken, i]);
    setLook(-1);
    if (taken.length + 1 === eggs.filter((e) => e === "good").length)
      correct("מצאנו!");
    else step();
  }
  return (
    <>
      <Row>
        {eggs.map((kind, i) => (
          <Action
            key={i}
            label={`ביצה ${i + 1}`}
            used={taken.includes(i)}
            lit={i === look || (hint && kind === "good")}
            style={{ width: "28%", maxWidth: 135 }}
            onDrop={() => take(i)}
            onClick={() => {
              step();
              setLook(i);
            }}
          >
            <Art id={`egg_${kind}${look === i ? "_in" : ""}`} size={83} />
          </Action>
        ))}
      </Row>
      <Row>
        <Action drop="basket" onClick={() => take(look)}>
          <Art id="basket" />
          לסל · {taken.length}
        </Action>
      </Row>
    </>
  );
}
export function signs(level: number) {
  const inspect = (a: Creature, stars = false) =>
    round(
      a === slice ? "רק נתח. הדג כשר?" : "בודקים סימנים",
      a.source,
      <Inspect animal={a} stars={stars} />,
      a.name,
    );
  if (level === 1) {
    const yes = mix(both);
    const no = mix(neither);
    const land = mix([yes[0], no[0], pick([yes[1], no[1]])]);
    const sea = mix([pick(scaled), pick(bare)]);
    return [land[0], sea[0], land[1], sea[1], land[2]].map((a) =>
      inspect(a, true),
    );
  }
  if (level === 2) {
    const pair = mix([pig, pick(chewers)]);
    return [
      inspect(pair[0], true),
      round(
        "איזה עוף כשר?",
        "העופות הטמאים כתובים בתורה, והכשרים ידועים במסורת",
        <Sort
          bins={[
            ["כשר במסורת", "sign_tradition_yes"],
            ["עוף טמא", "sign_prey_yes"],
          ]}
          items={[
            [["תרנגול", "rooster"], 0],
            [["יונה", "dove"], 0],
            [["אווז", "goose"], 0],
            [["עיט", "eagle"], 1],
            [["עורב", "raven"], 1],
            [["ינשוף", "owl"], 1],
          ]}
        />,
      ),
      inspect(slice),
      inspect(pair[1]),
      round(
        "אילו סימנים יש?",
        "ויקרא י״א · ארבעה עם סימן אחד",
        <Sort
          bins={[
            ["שני הסימנים", "sign_ok"],
            ["רק פרסה שסועה", "sign_hoof_split"],
            ["רק מעלה גרה", "sign_cud_yes"],
          ]}
          items={[...mix(both).slice(0, 2), pig, ...chewers].map((a) => [
            [a.name, a.art],
            a === pig ? 1 : both.includes(a) ? 0 : 2,
          ])}
        />,
      ),
    ];
  }
  const three = mix(birds);
  return [
    inspect(three[0]),
    round(
      "לאילו ביצים יש סימנים?",
      "יו״ד פ״ו א׳ · בדקו את הקצוות ואת החלמון",
      <Eggs />,
    ),
    inspect(three[1]),
    round(
      "מה כשר?",
      "היוצא מן הטמא טמא. הדבש בא מהפרחים · בכורות ה׳–ז׳",
      <Sort
        bins={[
          ["כשר", "sign_ok"],
          ["לא כשר", "sign_bad"],
        ]}
        items={[
          [["חלב עיזים", "goat"], 0],
          [["ביצת תרנגולת", "egg"], 0],
          [["דבש דבורים", "honey"], 0],
          [["חלב גמלים", "camel"], 1],
          [["חלב סוסות", "horse"], 1],
          [["ביצת עיט", "eagle"], 1],
        ]}
      />,
    ),
    inspect(three[2]),
  ];
}
