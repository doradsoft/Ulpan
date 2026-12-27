import { type PointerEvent, useEffect, useState } from "react";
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

const meat: Tile[] = [
  ["עוף", "chicken"],
  ["בשר", "meat"],
  ["מרק בשר", "soup"],
];
const dairy: Tile[] = [
  ["חלב", "milk_carton"],
  ["גבינה", "cheese"],
  ["יוגורט", "yogurt"],
  ["חמאה", "butter"],
];
const sides: Tile[] = [
  ["תפוח", "apple"],
  ["גזר", "carrot"],
  ["ביצה", "egg"],
  ["לחם", "bread"],
  ["עגבנייה", "tomato"],
  ["תפוח אדמה", "potato"],
];
const tools: Tile[][] = [
  [
    ["כף בשרית", "spoon_meat"],
    ["מזלג בשרי", "fork_meat"],
    ["סכין בשרי", "knife_meat"],
    ["צלחת בשרית", "plate_meat"],
  ],
  [
    ["כף חלבית", "spoon_dairy"],
    ["מזלג חלבי", "fork_dairy"],
    ["סכין חלבי", "knife_dairy"],
    ["צלחת חלבית", "plate_dairy"],
  ],
];
const customs = [
  "מנהג רוב ישראל · שש שעות",
  "מנהג יוצאי גרמניה · שלוש שעות",
  "מנהג יהודי הולנד · שעה אחת",
];
export const waits = [6, 3, 1];
const time = (t: number) =>
  `${String(Math.floor(t) % 24).padStart(2, "0")}:${t % 1 === 0 ? "00" : "30"}`;
function Wait({ custom, start }: { custom: number; start: number }) {
  const { hint, level, correct, miss, step } = useBoard();
  const [hours, setHours] = useState(0);
  const [open, setOpen] = useState(false);
  const goal = waits[custom];
  const current = start + hours;
  function turn(e: PointerEvent<SVGSVGElement>) {
    const r = e.currentTarget.getBoundingClientRect();
    const x = e.clientX - r.left - r.width / 2;
    const y = e.clientY - r.top - r.height / 2;
    if (Math.hypot(x, y) < r.width * 0.08) return;
    const unit = level === 3 ? 0.5 : 1;
    const raw = ((Math.atan2(x, -y) * 6) / Math.PI - start + 36) % 12;
    const next = Math.round(raw / unit) * unit;
    setHours(next === 12 ? 0 : Math.min(next, 11));
    step();
  }
  return (
    <>
      <strong>{customs[custom]}</strong>
      <span>
        אכלנו עוף בשעה <bdi>{time(start)}</bdi>
      </span>
      <Row style={{ alignItems: "center" }}>
        <svg
          viewBox="-100 -100 200 200"
          style={{
            width: "min(54%,29vh)",
            touchAction: "none",
            cursor: "grab",
          }}
          onPointerDown={(e) => {
            e.currentTarget.setPointerCapture(e.pointerId);
            turn(e);
          }}
          onPointerMove={(e) => {
            if (e.currentTarget.hasPointerCapture(e.pointerId)) turn(e);
          }}
          role="img"
          aria-label={time(current)}
        >
          <circle r="97" fill="#fffdfa" stroke="#559889" strokeWidth="5" />
          {seq(12).map((i) => (
            <text
              key={i}
              x={Math.sin((i * Math.PI) / 6) * 79}
              y={6 - Math.cos((i * Math.PI) / 6) * 79}
              textAnchor="middle"
              fontSize="18"
              fill="#153f38"
            >
              {i || 12}
            </text>
          ))}
          {hint && (
            <path
              stroke="#d99925"
              d="M0 0V-59"
              strokeWidth="7"
              strokeDasharray="5"
              transform={`rotate(${(start + goal) * 30})`}
            />
          )}
          <path
            d="M0 0V-53"
            stroke="#176553"
            strokeWidth="9"
            strokeLinecap="round"
            transform={`rotate(${current * 30})`}
          />
          <path
            d="M0 0V-67"
            stroke="#a24d32"
            strokeWidth="5"
            strokeLinecap="round"
            transform={`rotate(${current * 360})`}
          />
        </svg>
        <Action
          lit={hint && hours === goal}
          onClick={() => {
            if (hours !== goal)
              return miss(hours < goal ? "עוד לא" : "אפשר כבר קודם");
            setOpen(true);
            correct("עכשיו מותר!");
          }}
          style={{ background: "#e1eeff" }}
        >
          <span
            style={{
              position: "relative",
              width: 62,
              height: 90,
              borderRadius: 8,
              background: "#aac6cd",
              border: "2px solid #608696",
              overflow: "hidden",
            }}
          >
            <span
              style={{
                ...box(50, 15, 100, 30),
                background: "#fff",
                borderBottom: "2px solid #608696",
              }}
            />
            <Art id="milk_carton" style={box(50, 65, 75, 60)} />
            {!open && (
              <span style={{ ...box(50, 65, 100, 70), background: "#eff9ff" }}>
                <i
                  style={{
                    ...box(15, 31, 8, 37),
                    background: "#608696",
                    borderRadius: 5,
                  }}
                />
              </span>
            )}
          </span>
          <bdi>{time(current)}</bdi>
          {open ? "עכשיו מותר!" : "פתחו את המקרר"}
        </Action>
      </Row>
      <input
        type="range"
        min="0"
        max="11"
        step={level === 3 ? 0.5 : 1}
        dir="ltr"
        aria-label="סובבו את המחוג"
        value={hours}
        onChange={(e) => {
          setHours(+e.target.value);
          step();
        }}
      />
      {hint && <span>{time(start + goal)}</span>}
    </>
  );
}
export function kitchen(level: number) {
  const cabinet = (groups: Tile[][]) =>
    round(
      "לאן זה שייך?",
      "בשר וחלב · יו״ד פ״ז–צ״ז",
      <Sort
        cabinet
        bins={
          [
            ["בשרי", "meat"],
            ["חלבי", "milk_carton"],
            ["פרווה", "apple"],
          ].slice(0, groups.length) as Tile[]
        }
        items={groups.flatMap((g, i) => g.map((t): [Tile, number] => [t, i]))}
      />,
      undefined,
      groups
        .flat()
        .map((t) => t[1])
        .join(),
    );
  const m = mix(meat);
  const d = mix(dairy);
  const p = mix<Tile>([...sides, ["דג", "fish"]]);
  if (level === 0)
    return [
      cabinet([[m[0]], [d[0]]]),
      cabinet([[m[1], m[2]], [d[1]]]),
      cabinet([m.slice(0, 2), d.slice(2)]),
    ];
  if (level === 1) {
    const meal = (milk: boolean) => {
      const label = milk ? "ארוחה חלבית" : "ארוחה בשרית";
      return round(
        "מה מגישים?",
        "בשר וחלב לא יחד · יו״ד פ״ז",
        <Collect
          picture={milk ? "plate_dairy" : "plate_meat"}
          heading={label}
          groups={[
            [...mix(milk ? d : m).slice(0, 2), ...mix(sides).slice(0, 2)],
          ]}
          extras={mix(milk ? m : d).slice(0, 2)}
          why="בשר וחלב לא יחד"
        />,
        label,
      );
    };
    const serve = mix([meal(true), meal(false)]);
    return [
      cabinet([m.slice(0, 1), d.slice(0, 2), p.slice(0, 2)]),
      serve[0],
      cabinet([m.slice(1, 3), d.slice(2, 3), p.slice(2, 5)]),
      serve[1],
    ];
  }
  const wait = (i: number) => {
    const start = pick([11, 12, 13, 14]) + (level === 3 ? 0.5 : 0);
    return round(
      "מתי מותר חלב?",
      "סובבו את המחוג קדימה מהארוחה הבשרית · יו״ד פ״ט",
      <Wait custom={i} start={start} />,
      customs[i].replace(" ·", ":"),
      `${i}-${start}`,
    );
  };
  if (level === 2) {
    const milk = pick([true, false]);
    const pot = milk ? "סיר חלבי" : "סיר בשרי";
    return [
      cabinet([
        [["כשר בשרי", "tin"]],
        [
          ["כשר חלבי", "chocolate"],
          ["בחזקת חלבי", "cookie"],
        ],
        [
          ["כשר פרווה", "snack"],
          ["כשר פרווה", "cereal"],
        ],
      ]),
      wait(0),
      round(
        "מה מתאים?",
        "הביאו את הכלים לסיר · יו״ד פ״ז–צ״ז",
        <Collect
          heading={pot}
          picture={milk ? "pot_dairy" : "pot_meat"}
          groups={[mix(tools[Number(milk)]).slice(0, 3)]}
          extras={mix(tools[Number(!milk)]).slice(0, 3)}
        />,
        pot,
      ),
      round(
        "מה עושים לפני בשר?",
        "אחרי חלב וגבינה רכה. אחרי גבינה קשה יש מנהג להמתין · יו״ד פ״ט",
        <Collect
          picture="milk_boy"
          groups={[
            [
              ["מים לשטוף", "item_bottle"],
              ["לחם לקנח", "bread"],
            ],
            [["עוף", "chicken"]],
          ]}
          why="קודם קינוח והדחה"
        />,
      ),
    ];
  }
  const cooked = (rema: boolean) => {
    const rice: Tile = ["אורז מסיר בשרי נקי", "rice_bowl"];
    const heading = rema
      ? "ארוחה חלבית לפי הרמ״א"
      : "ארוחה חלבית לפי השולחן ערוך";
    return round(
      "מה מגישים?",
      "לכתחילה · נ״ט בר נ״ט · יו״ד צ״ה א׳–ב׳",
      <Collect
        heading={heading}
        picture="plate_dairy"
        groups={[
          [
            ["אטריות מסיר חלבי", "noodles"],
            pick(d),
            pick(sides),
            ...(rema ? [] : [rice]),
          ],
        ]}
        extras={[pick(m), ...(rema ? [rice] : [])]}
      />,
      heading,
    );
  };
  const waits = mix([0, 1, 2]);
  return [
    round(
      "איך מכשירים?",
      "כבולעו כך פולטו · יו״ד קכ״א",
      <Sort
        bins={[
          ["הגעלה", "pot"],
          ["ליבון", "flame"],
          ["אין תקנה", "shards"],
        ]}
        items={[
          [["סיר מתכת", "pot"], 0],
          [["כף מתכת", "spoon"], 0],
          [["רשת צלייה", "grill_grate"], 1],
          [["שיפוד", "skewer"], 1],
          [["סיר חרס", "clay_pot"], 2],
        ]}
      />,
    ),
    wait(waits[0]),
    cooked(false),
    wait(waits[1]),
    cooked(true),
  ];
}

const hamazon = "ברכת המזון";
const meEin = "מעין שלוש";
const michya = "על המחיה";
const etz = "על העץ";
const gefen = "על הגפן";
const nefashot = "בורא נפשות";
const none = "לא מברכים";
const labels: Record<string, Tile> = {
  bread: ["לחם", "bread"],
  pita: ["פיתה", "pita"],
  cake: ["עוגת חיטה", "cake"],
  cookie: ["עוגיית חיטה", "cookie"],
  pasta: ["אטריות חיטה", "spaghetti"],
  juice: ["מיץ ענבים", "wine"],
  grapes: ["ענבים", "grapes"],
  pomegranate: ["רימון", "pomegranate"],
  dates: ["תמרים", "dates"],
  figs: ["תאנים", "figs"],
  olives: ["זיתים", "olive"],
  apple: ["תפוח", "apple"],
  banana: ["בננה", "banana"],
  pear: ["אגס", "pear"],
  orange: ["תפוז", "orange"],
  cucumber: ["מלפפון", "cucumber"],
  tomato: ["עגבנייה", "tomato"],
  egg: ["ביצה", "egg"],
  rice: ["אורז", "rice_bowl"],
  water: ["מים קרים", "glass_full"],
  milk: ["חלב קר", "milk_carton"],
};
const loaves = ["bread", "pita"];
const grains = ["cake", "cookie", "pasta"];
const seven = ["grapes", "pomegranate", "dates", "figs", "olives"];
const tree = ["apple", "pear", "orange"];
const drinks = ["water", "milk", "juice"];
const three = [michya, gefen, etz];
const cards: Record<string, string[]> = {
  [hamazon]: ["bread"],
  [meEin]: ["cake", "wine", "grapes"],
  [michya]: ["cake"],
  [gefen]: ["wine"],
  [etz]: ["pomegranate"],
  [nefashot]: ["apple", "egg"],
  [none]: [],
};
type Part = [name: string, small?: "little" | "slow"];
function blessing(name: string) {
  if (loaves.includes(name)) return hamazon;
  if (grains.includes(name)) return michya;
  if (seven.includes(name)) return etz;
  if (name === "juice") return gefen;
  return nefashot;
}
// TableMeal.right. Score the entire meal at once, with no imposed order between blessings.
export function booklet(parts: Part[], level: number) {
  const counted = parts.filter(([, short]) => !short).map(([name]) => name);
  if (counted.length === 0) return [none];
  if (counted.some((f) => loaves.includes(f))) return [hamazon];
  const coveredTree = counted.some((f) => seven.includes(f));
  const juice = counted.indexOf("juice");
  const answers = counted
    .filter(
      (f, i) =>
        !(coveredTree && tree.includes(f)) &&
        !(juice >= 0 && i > juice && drinks.includes(f) && f !== "juice"),
    )
    .map(blessing);
  return Array.from(
    new Set(answers.map((b) => (level === 1 && three.includes(b) ? meEin : b))),
  );
}
function reason(parts: Part[], right: string[], card: string) {
  if (card === none) return "הוא אכל שיעור";
  if (right.includes(hamazon)) return "ברכת המזון פוטרת הכול";
  const short = parts.find(
    ([name, s]) => s && (blessing(name) === card || right.includes(none)),
  );
  if (short)
    return short[1] === "slow"
      ? "עבר יותר מדי זמן"
      : drinks.includes(short[0])
        ? "פחות מרביעית"
        : "פחות מכזית";
  if (
    card === nefashot &&
    right.includes(etz) &&
    parts.some(([name]) => tree.includes(name))
  )
    return "על העץ כולל כל פרי עץ";
  if (
    card === nefashot &&
    right.includes(gefen) &&
    parts.some(([name]) => ["milk", "water"].includes(name))
  )
    return "על הגפן פוטר משקים";
  const f = parts.find(([, short]) => !short)?.[0] ?? parts[0][0];
  const why =
    f === "rice"
      ? "אורז יוצא דופן"
      : grains.includes(f)
        ? "זה מחמשת מיני דגן"
        : f === "juice"
          ? "זה פרי הגפן"
          : seven.includes(f)
            ? "זה משבעת המינים"
            : "זה לא משבעת המינים";
  return parts.length === 1 ? why : `${labels[f][0]} · ${why}`;
}

function Meal({ parts, allowNone }: { parts: Part[]; allowNone: boolean }) {
  const { level, hint, step, miss, correct } = useBoard();
  const right = booklet(parts, level);
  const [placed, setPlaced] = useState<string[]>([]);
  const [bites, setBites] = useState(0);
  const [hand] = useState(() =>
    mix(
      level === 1
        ? [hamazon, meEin, nefashot]
        : [hamazon, ...three, nefashot, ...(allowNone ? [none] : [])],
    ),
  );
  const steps = parts.flatMap(([, short], i) =>
    Array<number>(short === "little" ? 1 : 3).fill(i),
  );
  const current = steps[bites];
  useEffect(() => {
    if (current === undefined) return;
    const timer = setTimeout(
      () => setBites(bites + 1),
      parts[current][1] === "slow" ? 1430 : 710,
    );
    return () => clearTimeout(timer);
  }, [current, bites, parts]);
  const measured = parts.some(([, s]) => s);
  const timed = parts.some(([, s]) => s === "slow");
  function add(name: string) {
    setBites(steps.length);
    if (!right.includes(name)) return miss(reason(parts, right, name));
    setPlaced([...placed, name]);
    if (placed.length + 1 === right.length) correct("ברכנו על הכול!");
    else step(name);
  }
  return (
    <>
      <div style={{ background: "#fff0cf", borderRadius: 18 }}>
        <div
          data-drop="book"
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            minHeight: 118,
            gap: 12,
            padding: 6,
          }}
        >
          <div
            style={{
              position: "relative",
              width: "min(25%,75px)",
              height: 103,
              overflow: "hidden",
            }}
          >
            <Art id="kid_boy" style={box(50, 67, 100, 145)} />
            {current !== undefined && (
              <span key={bites} className="mt-bite">
                <Art id={labels[parts[current][0]][1]!} size={28} />
              </span>
            )}
          </div>
          <Row
            style={{
              width: "70%",
              gap: 0,
              padding: 6,
              background: "#fffdf1",
              border: "3px solid #b98a5b",
              borderRadius: 9,
              minHeight: 78,
            }}
          >
            {placed.length === 0 ? (
              <span className="mt-face">
                <Art id="siddur" size={42} />
                ברכה אחרונה
              </span>
            ) : (
              [true, false].map((group) => {
                const names = placed.filter(
                  (name) => (three.includes(name) || name === meEin) === group,
                );
                return (
                  names.length > 0 && (
                    <div
                      key={String(group)}
                      className="mt-face"
                      style={{
                        padding: 6,
                        background: group ? "#ddf2ca" : "#f6e5c4",
                        flex: 1,
                      }}
                    >
                      {names.map((name) => (
                        <span key={name}>{name}</span>
                      ))}
                    </div>
                  )
                );
              })
            )}
          </Row>
        </div>
        <Row
          style={{
            background: "#ddb17a",
            padding: 7,
            borderRadius: "0 0 16px 16px",
          }}
        >
          {parts.map(([f, short], i) => {
            const eaten = steps.slice(0, bites).filter((k) => k === i).length;
            return (
              <Action
                key={i}
                onClick={() => step(labels[f][0])}
                style={{
                  flex: "1 1 55px",
                  maxWidth: 174,
                  borderColor: i === current ? "#ba6d20" : "#c7915e",
                }}
              >
                <Art
                  id={labels[f][1]!}
                  size={65}
                  style={{ clipPath: `inset(0 0 ${eaten * 12}% 0)` }}
                />
                {labels[f][0]}
                {measured && (
                  <>
                    <span
                      style={{
                        position: "relative",
                        background: "#d4dde7",
                        height: 12,
                        width: "93%",
                        borderRadius: 8,
                      }}
                    >
                      <span
                        style={{
                          position: "absolute",
                          right: 0,
                          top: 0,
                          width: `${eaten * 30}%`,
                          height: 12,
                          borderRadius: 8,
                          background: "#3b8a6b",
                        }}
                      />
                      <i
                        style={{
                          position: "absolute",
                          right: "70%",
                          top: -3,
                          width: 3,
                          height: 18,
                          background: "#743b22",
                        }}
                      />
                    </span>
                    <small>
                      {short === "little" ? "פחות מ" : "לפחות "}
                      {drinks.includes(f) ? "רביעית" : "כזית"}
                    </small>
                  </>
                )}
                {timed && (
                  <small>
                    {short === "slow" ? "יותר מ" : "בתוך "}
                    {drinks.includes(f) ? "כדי שתיית רביעית" : "כדי אכילת פרס"}
                  </small>
                )}
              </Action>
            );
          })}
        </Row>
      </div>
      <Row>
        {hand.map((name) => (
          <Action
            key={name}
            lit={hint && !placed.includes(name) && right.includes(name)}
            used={placed.includes(name)}
            onClick={() => add(name)}
            onDrop={() => add(name)}
          >
            <Row>
              {cards[name].map((id) => (
                <Art key={id} id={id} size={42} />
              ))}
            </Row>
            {name}
          </Action>
        ))}
      </Row>
    </>
  );
}
export function blessings(level: number) {
  const loaf = pick(loaves);
  const grain = pick(grains);
  const fruit = pick(seven);
  const side = pick(["egg", "cucumber", "tomato", "water"]);
  const meal = (parts: Part[], allowNone = false) =>
    round(
      "מה מברכים?",
      "ברכה אחרונה על כל הסעודה יחד · או״ח קע״ד, קע״ז, קפ״ד, ר״ז–ר״י",
      <Meal parts={parts} allowNone={level === 3 || allowNone} />,
      undefined,
      parts.join(),
    );
  const table = (...foods: string[]) => meal(mix(foods).map((f) => [f]));
  const measures = (food: string[]) =>
    round(
      "מה השיעור?",
      "הניחו ליד כל מאכל ומשקה את שם השיעור · או״ח ר״י",
      <Sort
        bins={food.map((f) => labels[f])}
        items={food.flatMap((f, i) => {
          const drink = drinks.includes(f);
          return (
            level === 3
              ? [
                  drink ? "רביעית" : "כזית",
                  drink ? "כדי שתיית רביעית" : "כדי אכילת פרס",
                ]
              : [drink ? "רביעית" : "כזית"]
          ).map((name): [Tile, number] => [[name], i]);
        })}
      />,
    );
  if (level === 1)
    return mix([
      table(loaf, side),
      table(
        ...mix([
          "apple",
          "banana",
          "cucumber",
          "tomato",
          "egg",
          "pear",
          "orange",
          "water",
          "milk",
        ]).slice(0, 2),
      ),
      table(fruit, "juice"),
      table(grain),
    ]);
  if (level === 2)
    return [
      table(grain, "juice"),
      table(fruit, pick(tree)),
      measures(
        mix([
          ...mix([loaf, fruit, grain]).slice(0, 2),
          ...mix(drinks).slice(0, 2),
        ]),
      ),
      meal([[grain], ["water", "little"]], true),
      pick([true, false])
        ? meal(
            [
              ["cucumber", "little"],
              ["water", "little"],
            ],
            true,
          )
        : meal([[loaf], ["juice"], [side]], true),
      table(fruit, "egg"),
    ];
  return [
    measures(mix([fruit, "water"])),
    table("rice", pick(["cucumber", "egg", "tomato"])),
    meal([["juice"], [pick(["water", "milk"])], ["egg"]]),
    meal(
      pick([true, false])
        ? [[pick(["apple", "cucumber", "water", "milk"]), "slow"]]
        : [[grain], [pick(["water", "milk"]), "slow"]],
    ),
    table(fruit, pick(tree), "juice"),
    table(grain, "juice", "egg"),
  ];
}
