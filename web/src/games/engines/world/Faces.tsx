import { useState } from "react";
import {
  Art,
  type Board,
  type Mood,
  type World,
  drag,
  pick,
  shuffle,
  useFeedback,
  useQuestion,
} from "./shared";
const zones: Record<string, number[]> = {
  גבות: [136, 134, 44, 18],
  ריסים: [136, 166, 38, 16],
  עיניים: [136, 200, 35, 23],
  אוזניים: [58, 224, 32, 48],
  אף: [200, 250, 30, 32],
  לחיים: [112, 278, 40, 28],
  פה: [200, 325, 58, 22],
};
export function parts() {
  const first = pick(["עיניים", "אוזניים", "פה", "אף"]);
  return [
    first,
    ...shuffle(Object.keys(zones).filter((x) => x !== first)).slice(0, 4),
  ];
}
function Face({
  pose = ["flat", "open", "smile"],
  blush = false,
}: { pose?: string[]; blush?: boolean }) {
  const [b, e, m] = pose;
  const y = b === "raised" ? 116 : b === "angry" ? 146 : 134;
  const tilt = b === "angry" ? 16 : b === "worried" ? -16 : 0;
  return (
    <svg viewBox="0 0 400 400" width="100%" aria-hidden="true">
      <g fill="#fbd7b8" stroke="#c28458" strokeWidth="4">
        <ellipse cx="58" cy="224" rx="30" ry="45" />
        <ellipse cx="342" cy="224" rx="30" ry="45" />
        <rect x="68" y="37" rx="120" width="264" height="343" />
        <path
          d="M190 226q-25 50 20 35"
          fill="none"
          strokeWidth="8"
          strokeLinecap="round"
        />
      </g>
      <path
        fill="#6b4423"
        d="M64 203Q24 12 200 16T336 203L294 102Q170 72 124 110L104 92Z"
      />
      <path fill="#125d60" d="M103 54C111 5 281 -21 298 54Q200 28 103 54" />
      {[1, -1].map((s) => (
        <g key={s} transform={s === 1 ? "" : "translate(400 0) scale(-1 1)"}>
          <path
            d={`M103 ${y - tilt} Q136 ${y - 9} 169 ${y + tilt}`}
            fill="none"
            stroke="#6b4423"
            strokeWidth="11"
            strokeLinecap="round"
          />
          <ellipse
            cx="112"
            cy="278"
            rx="33"
            ry="23"
            fill="#ef7677"
            opacity={blush ? 0.8 : 0.42}
          />
          <g
            transform={`translate(136 198) scale(1 ${e === "heavy" ? 0.44 : e === "wide" ? 1.45 : 1})`}
          >
            {e === "smiling" ? (
              <path
                d="M-30 0Q0 -34 30 0"
                fill="none"
                stroke="#392820"
                strokeWidth="8"
              />
            ) : (
              <>
                <ellipse rx="33" ry="25" fill="white" />
                <circle r="21" fill="#2d5a5e" />
                <circle r="13" fill="#162334" />
                <circle r="6" cy="-6" cx="5" fill="#fff" />
                <path
                  d="M-33 -7Q-13 -37 28 -15M-27 -13l-9 -12M-10 -22l-5 -12M9 -22l2 -13"
                  fill="none"
                  stroke="#392820"
                  strokeWidth="6"
                  strokeLinecap="round"
                />
              </>
            )}
          </g>
        </g>
      ))}
      {m === "round" ? (
        <ellipse cx="200" cy="326" rx="27" ry="31" fill="#773739" />
      ) : (
        <path
          d={
            m === "smile"
              ? "M146 308Q200 329 254 308Q200 391 146 308Z"
              : `M154 323Q200 ${m === "frown" ? 271 : m === "gentle" ? 364 : 323} 246 323`
          }
          stroke="#854438"
          strokeWidth="7"
          strokeLinecap="round"
          fill={m === "smile" ? "#fff" : "none"}
        />
      )}
    </svg>
  );
}
export function FaceParts({ p, round }: { p: Board; round: string }) {
  useQuestion(p, `היכן ה${round}?`);
  const [miss, setMiss] = useState("");
  return (
    <div className="world-face">
      <Face />
      {Object.entries(zones).flatMap(([name, [x, y, w, h]]) =>
        (x === 200 ? [x] : [x, 400 - x]).map((cx) => (
          <button
            type="button"
            key={name + cx}
            aria-label={name}
            data-lit={p.hintActive && round === name}
            data-right={p.solved && round === name}
            style={{
              left: `${cx / 4}%`,
              top: `${y / 4}%`,
              width: `${(w / 2) * (round === name ? 1.18 : 1.08)}%`,
              height: `${(h / 2) * (round === name ? 1.18 : 1.08)}%`,
              zIndex: round === name ? 1 : 0,
              outline:
                !p.solved && name === miss ? "3px solid #b64235" : undefined,
            }}
            onClick={() => {
              setMiss(name);
              p.submitAnswer(round === name, {
                explanation: round,
                completionSpeech: round,
              });
            }}
          />
        )),
      )}
    </div>
  );
}
const shapes = [
  ["flat", "raised", "angry", "worried"],
  ["open", "wide", "smiling", "heavy"],
  ["smile", "line", "gentle", "frown", "round"],
];
export function wrong(m: Mood, face: string[]) {
  return face.flatMap((v, i) => (m.choices[i].includes(v) ? [] : [i]));
}
const simple = ["happy", "sad", "angry", "surprised"];
const poses = [
  ["happy", "excited", "proud", "grateful"],
  ["sad", "disappointed"],
  ["angry", "frustrated"],
  ["afraid", "worried"],
];
type Feeling = {
  names: string[];
  stance?: number;
  trouble?: World["troubles"][number];
  options?: string[];
};
export function emotions(d: World, level: number): Feeling[] {
  const ask = (id: string) => ({ names: [id] });
  if (level === 0) return shuffle(simple).map(ask);
  const stories = shuffle(d.troubles);
  const help = (index: number) => {
    const t = stories[index];
    const extra = shuffle(
      [
        "hammer",
        "scissors",
        "ladder",
        "spoon",
        "key",
        "bandage",
        "umbrella",
        "flashlight",
      ].filter((id) => id !== t.help && id !== t.also),
    ).slice(0, level === 2 ? 4 : 2);
    return {
      names: [t.mood],
      trouble: t,
      options: shuffle([t.help, ...extra]),
    };
  };
  const ids = shuffle(
    level === 1
      ? [...simple, "afraid", "tired", "bored", "excited", "shy", "proud"]
      : [
          "worried",
          "disappointed",
          "proud",
          "frustrated",
          "calm",
          "embarrassed",
          "grateful",
          "jealous",
        ],
  );
  const stance = pick([0, 1, 2, 3]);
  return [
    ask(ids[0]),
    level === 1 ? ask(ids[1]) : { names: poses[stance], stance },
    help(0),
    ask(ids[2]),
    help(1),
  ];
}
function Stance({ i }: { i: number }) {
  const y = [60, 84, 62, 105][i];
  return (
    <svg
      viewBox="0 0 240 280"
      width="36%"
      role="img"
      aria-label={
        ["קופץ בשמחה", "מרכין את הראש", "רוקע ברגליים", "מסתיר את הראש"][i]
      }
    >
      <g strokeWidth="23" strokeLinecap="round" fill="none">
        <path
          stroke="#265786"
          d={
            [
              "M97 153L64 182 40 156M143 153L176 182 200 156",
              "M97 179L87 259M143 179L150 259",
              "M97 165L78 255M143 165L180 213 174 231",
              "M97 187L69 216 100 260M143 187L170 216 140 260",
            ][i]
          }
        />
        <path
          stroke="#db9f71"
          d={
            [
              "M90 97L47 75 23 16M150 97L193 75 217 16",
              "M90 114L81 194M150 114L160 194",
              "M90 104L52 121 67 170M150 104L188 121 173 170",
              "M90 139L56 106 87 75M150 139L184 106 153 75",
            ][i]
          }
        />
      </g>
      <rect x="82" y={y + 22} width="76" height="84" rx="16" fill="#35a698" />
      <circle cx="120" cy={y} r="41" fill="#6b4423" />
      <ellipse cx="120" cy={y - 27} rx="36" ry="17" fill="#133f39" />
    </svg>
  );
}
export function Emotion({ p, round }: { p: Board; round: Feeling }) {
  const { trouble: t, stance, names } = round;
  const moods = p.data.moods;
  const m = moods[names[0]];
  const story = t?.story ?? m.story;
  const pose = (id: string) => moods[id].choices.map((a) => a[0]);
  useQuestion(
    p,
    t
      ? "מה יעזור לו?"
      : stance !== undefined
        ? "הראו את הפנים שלו"
        : m.question,
    undefined,
    stance === undefined ? [story] : [],
  );
  const [cycle] = useState(() => shuffle(simple));
  const [face, set] = useState(() => {
    if (t) return pose(t.mood);
    if (!p.level)
      return pose(pick(simple.filter((s) => wrong(m, pose(s)).length >= 2)));
    let f = shapes.map(pick);
    while (names.some((id) => wrong(moods[id], f).length < 2))
      f = shapes.map(pick);
    return f;
  });
  const { ok, fail, msg } = useFeedback(p);
  function help(id: string) {
    if (id !== t?.help) return fail("נסו שוב");
    set(pose("happy"));
    ok(true, "שמח");
  }
  const shown = cycle.find((id) => pose(id).join() === face.join());
  function move(i: number, delta: number) {
    if (p.solved) return;
    const next = cycle[(cycle.indexOf(shown ?? "") + 1) % cycle.length];
    const f = p.level
      ? face.map((v, j) =>
          j === i
            ? shapes[j][
                (shapes[j].indexOf(v) + delta + shapes[j].length) %
                  shapes[j].length
              ]
            : v,
        )
      : pose(next);
    set(f);
    const found = names.find((id) => !wrong(moods[id], f).length);
    ok(!!found, found ? moods[found].label : undefined);
    if (!p.level && !found) p.reader.speakText(moods[next].label);
  }
  return (
    <>
      {stance === undefined && (
        <button
          type="button"
          className="world-bubble"
          onClick={() => p.reader.speakText(story)}
        >
          {!t && <Art pic={m.picture} size={48} />}
          {story}
        </button>
      )}
      <div className="world-row" style={{ flexWrap: "nowrap" }}>
        {stance !== undefined && <Stance i={stance} />}
        <div className="world-face" data-destination={t ? "friend" : undefined}>
          <Face pose={face} blush={["shy", "embarrassed"].includes(names[0])} />
          {!t &&
            (p.level ? ["גבות", "עיניים", "פה"] : ["פנים"]).map((name, i) => (
              <button
                key={name}
                type="button"
                aria-label={name}
                style={{
                  top: p.level ? `${[32, 50, 80][i]}%` : "50%",
                  left: "50%",
                  width: p.level ? "58%" : "100%",
                  height: p.level ? `${[15, 20, 24][i]}%` : "100%",
                  touchAction: "none",
                }}
                data-lit={
                  p.hintActive && (!p.level || wrong(m, face).includes(i))
                }
                onPointerDown={(e) => {
                  e.currentTarget.dataset.y = String(e.clientY);
                  e.currentTarget.setPointerCapture(e.pointerId);
                }}
                onClick={(e) =>
                  move(
                    i,
                    e.detail &&
                      e.clientY - Number(e.currentTarget.dataset.y) > 12
                      ? -1
                      : 1,
                  )
                }
              />
            ))}
        </div>
      </div>
      {!p.level && shown && <strong>{moods[shown].label}</strong>}
      {t && (
        <div className="world-row">
          {round.options?.map((id) => (
            <button
              type="button"
              key={id}
              {...drag(() => help(id))}
              data-lit={p.hintActive && t.help === id}
              onClick={() => help(id)}
            >
              <Art pic={id} />
              {p.data.helpNames[id]}
            </button>
          ))}
        </div>
      )}
      {msg}
    </>
  );
}
