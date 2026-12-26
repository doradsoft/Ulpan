import { useEffect, useState } from "react";
import {
  Art,
  type Board,
  type Junction,
  Sort,
  type Sorting,
  type World,
  drag,
  pick,
  shuffle,
  useFeedback,
  useQuestion,
} from "./shared";
type CallTask = { id: string; talk: boolean; choose: boolean };
type ShelterTask = { id: string; rooms: string[] };
export function emergency(d: World, level: number) {
  const call = (from: string, talk = false, choose = false): CallTask => ({
    id: pick(from.split(" ")),
    talk,
    choose,
  });
  const shelter = (from: string): ShelterTask => {
    const id = pick(from.split(" "));
    return { id, rooms: shuffle(d.shelters[id].rooms) };
  };
  if (level === 3) {
    const home = shuffle([shelter("homeSiren"), shelter("highQuake")]);
    return [
      call("gas wire", true),
      home[0],
      call("lamp bin abroad"),
      home[1],
      shelter("streetQuake tableQuake stairsQuake"),
      shelter("innerSiren fieldSiren"),
    ];
  }
  if (level === 2)
    return [
      call("burning hurt sick snake thief wallet", true, true),
      shelter("stairsSiren"),
      call("dark wire shelter"),
      shelter("groundQuake highQuake"),
      call("homework ball teddy", false, true),
      shelter("innerSiren fieldSiren"),
    ];
  const calls = shuffle([
    call("burning"),
    call("hurt sick snake"),
    call("thief wallet bag"),
  ]);
  return [
    calls[0],
    shelter("homeSiren"),
    calls[1],
    shelter("stairsSiren"),
    calls[2],
  ];
}
function Phone({ p, task }: { p: Board; task: CallTask }) {
  const { numbers, story, picture } = p.data.calls[task.id];
  const lines = p.data.lines;
  const [dial, setDial] = useState("");
  const [telling, tell] = useState(false);
  const [said, say] = useState<string[]>([]);
  const [words] = useState(() =>
    shuffle([story, "אנחנו ברחוב הזית", "מה אוכלים היום?", "להתראות!"]),
  );
  const { msg, ok, fail } = useFeedback(p);
  useQuestion(
    p,
    telling
      ? "מה מספרים למוקד?"
      : task.choose
        ? "מתקשרים או שואלים מבוגר?"
        : "למי מתקשרים?",
    "זה טלפון של משחק, והוא לא מתקשר באמת. למספרי חירום מתקשרים רק במקרה חירום אמיתי",
    [story],
  );
  const best = numbers.find((n) => n.startsWith(dial)) ?? numbers[0];
  const hint = !best
    ? "adult"
    : best === dial
      ? "call"
      : best.startsWith(dial)
        ? best[dial.length]
        : "erase";
  function press(key: string) {
    if (key === "erase") return setDial(dial.slice(0, -1));
    if (key === "adult")
      return numbers.length
        ? fail("זה חירום אמיתי")
        : ok(true, "מבוגר עוזר לנו");
    if (key !== "call") {
      if (dial.length < 4) {
        setDial(dial + key);
        p.reader.speakText(key);
      }
      return;
    }
    if (!numbers.includes(dial)) {
      setDial("");
      return fail(
        !numbers.length
          ? "זה לא מקרה חירום"
          : (lines[dial]?.name ?? "זה לא המספר שצריך"),
      );
    }
    ok(!task.talk, "עזרה בדרך");
    if (task.talk) tell(true);
  }
  function speak(word: string) {
    if (word === "להתראות!") return fail("לא מנתקים עדיין");
    if (word === "מה אוכלים היום?") return fail("זה לא חשוב עכשיו");
    say([...said, word]);
    ok(said.length === 1, "עזרה בדרך");
  }
  return (
    <div className="world-row">
      <div className="world-street world-call">
        <div>{story}</div>
        {task.id === "abroad" && <small>באיחוד האירופי</small>}
        <div>
          <Art pic={telling ? "dispatcher" : picture} size={100} />
          {p.solved && numbers.length > 0 && (
            <Art pic={lines[dial].vehicle} size={100} />
          )}
        </div>
        {p.level === 1 && (
          <div className="world-row">
            {["100", "101", "102"].map((n) => (
              <span key={n}>
                <Art pic={lines[n].vehicle} size={50} />
                <br />
                {n}
              </span>
            ))}
          </div>
        )}
        {msg}
      </div>
      {!p.solved &&
        (telling ? (
          <div className="world-column">
            {words.map((word) => (
              <button
                type="button"
                key={word}
                data-lit={
                  p.hintActive &&
                  !said.includes(word) &&
                  [story, "אנחנו ברחוב הזית"].includes(word)
                }
                data-right={said.includes(word)}
                disabled={said.includes(word)}
                onClick={() => speak(word)}
              >
                {word}
              </button>
            ))}
          </div>
        ) : (
          <div className="world-phone" dir="ltr">
            <output aria-live="polite">{dial || "· · ·"}</output>
            {[
              "1",
              "2",
              "3",
              "4",
              "5",
              "6",
              "7",
              "8",
              "9",
              "erase",
              "0",
              "call",
              ...(task.choose ? ["adult"] : []),
            ].map((k) => (
              <button
                type="button"
                key={k}
                data-lit={p.hintActive && hint === k}
                style={{
                  gridColumn: k === "adult" ? "1/-1" : undefined,
                  background: k === "call" ? "#b8f4bc" : undefined,
                }}
                onClick={() => press(k)}
              >
                {{ erase: "מחיקה", call: "מתקשרים", adult: "שואלים מבוגר" }[
                  k
                ] ?? k}
              </button>
            ))}
          </div>
        ))}
    </div>
  );
}
export const doorFits = (quake: boolean, close: boolean) => close !== quake;
function Shelter({ p, task }: { p: Board; task: ShelterTask }) {
  const [atDoor, door] = useState(false);
  const s = p.data.shelters[task.id];
  const best = s.rooms[0];
  const quake = task.id.endsWith("Quake");
  const story = [quake ? "האדמה רועדת" : "נשמעת אזעקה", s.story];
  useQuestion(
    p,
    atDoor ? "מה עושים עם הדלת?" : "לאן הולכים?",
    "לפי הנחיות פיקוד העורף. המשחק לא מחליף את ההנחיות העדכניות",
    story,
  );
  const { ok, fail, msg } = useFeedback(p);
  const success = quake ? "כאן בטוח" : "נשארים עד שפיקוד העורף מודיע";
  function go(id: string) {
    if (atDoor) return;
    if (id !== best) {
      const why: Record<string, string> = {
        elevator: "לא נכנסים למעלית",
        window: "מתרחקים מחלונות",
        balcony: "מתרחקים מחלונות",
        car: "יוצאים מהמכונית",
        yard: "נכנסים למקום מוגן",
      };
      return fail(
        why[id] ??
          (quake && ["tree", "pole"].includes(id)
            ? "מתרחקים מעצים ומעמודים"
            : "יש מקום בטוח יותר"),
      );
    }
    ok(id !== "mamad", success);
    door(id === "mamad");
  }
  return (
    <>
      <strong>{story.join(" · ")}</strong>
      <div className="world-rooms">
        {task.rooms.map((id) => (
          <button
            key={id}
            type="button"
            disabled={atDoor}
            data-destination={id}
            onClick={() => go(id)}
            data-lit={p.hintActive && !atDoor && id === best}
            data-right={(p.solved || atDoor) && id === best}
          >
            <Art
              pic={`room_${id}${id === "mamad" && p.solved && !quake ? "_closed" : ""}`}
              size={110}
            />
            {id === "stairs" && !quake
              ? "חדר מדרגות פנימי ללא חלונות"
              : p.data.rooms[id]}
          </button>
        ))}
      </div>
      {atDoor ? (
        <div className="world-row">
          {[true, false].map((close) => (
            <button
              key={String(close)}
              type="button"
              data-lit={p.hintActive && doorFits(quake, close)}
              onClick={() =>
                doorFits(quake, close)
                  ? ok(true, success)
                  : fail(close ? "הדלת עלולה להיתקע" : "באזעקה סוגרים את הדלת")
              }
            >
              {close ? "סוגרים את הדלת" : "משאירים פתוחה"}
            </button>
          ))}
        </div>
      ) : (
        <button
          type="button"
          {...drag(go)}
          aria-label="המשפחה"
          onClick={() => p.reader.speakText(story[0])}
        >
          <Art pic="family" />
        </button>
      )}
      {msg}
    </>
  );
}
export function Emergency({
  p,
  round,
}: { p: Board; round: CallTask | ShelterTask }) {
  return "talk" in round ? (
    <Phone p={p} task={round} />
  ) : (
    <Shelter p={p} task={round} />
  );
}

type Crossing = { spots: string[]; bike: boolean };
type Press = { order: string; symbols: string[] };
type Traffic = { junction: Junction; turn: number };
export function road(
  d: World,
  level: number,
): (Sorting | Crossing | Press | Traffic)[] {
  const cross = (spots: string, bike = false): Crossing => ({
    spots: shuffle(spots.split(" ")),
    bike,
  });
  const signs = (ids: string[]): Sorting => ({
    question: "הציבו את התמרורים",
    tiles: shuffle(ids).map((id) => ({
      id,
      pic: d.signs[id].picture,
      name: d.signs[id].name,
      to: id,
    })),
    places: ids.map((id) => ({
      id,
      name: d.signs[id].street,
      view: (here) => (
        <div className="world-post">
          <Art pic={d.signs[id].place} size={110} />
          {!!here.length && (
            <span>
              <Art pic={d.signs[id].picture} size={48} />
            </span>
          )}
        </div>
      ),
    })),
  });
  if (!level)
    return ["light", "light parked", "light bus", "light parked bus"].map((s) =>
      cross(s),
    );
  const keys = Object.keys(d.signs);
  if (level === 1) {
    const pool = shuffle(keys.slice(0, 6));
    return [
      cross("light parked"),
      signs(pool.slice(0, 3)),
      cross("zebra bus"),
      signs(pool.slice(3)),
      cross("zebra parked bus"),
    ];
  }
  if (level === 2) {
    const boards = shuffle(Object.keys(d.shapes))
      .slice(0, 3)
      .map((shape) => {
        const order = pick(
          Object.keys(d.orders).filter((id) => d.orders[id].shape === shape),
        );
        const symbol = d.orders[order].symbol;
        return {
          order,
          symbols: shuffle([
            symbol,
            ...shuffle(
              Object.keys(d.symbols).filter((id) => id !== symbol),
            ).slice(0, 3),
          ]),
        };
      });
    return [
      boards[0],
      cross("zebra parked bus", true),
      boards[1],
      signs(shuffle(keys.slice(0, -1)).slice(0, 4)),
      boards[2],
    ];
  }
  const junctions = shuffle(d.junctions).map((junction) => ({
    junction,
    turn: pick([0, 1, 2, 3]),
  }));
  return [
    junctions[0],
    junctions[1],
    signs(shuffle(keys.slice(4)).slice(0, 6)),
    junctions[2],
    junctions[3],
  ];
}
export function nextLook(count: number, left: boolean) {
  return count < 3 && left === (count % 2 === 0) ? count + 1 : left ? 1 : 0;
}
export function crossingClear(ms: number) {
  return ms % 9000 >= 4700 && ms % 9000 <= 8000;
}
function Walk({ p, round }: { p: Board; round: Crossing }) {
  const { bike, spots } = round;
  const light = spots.includes("light");
  const [chosen, choose] = useState(spots.length === 1);
  const [walking, down] = useState(!bike);
  const [looks, look] = useState(0);
  const [start] = useState(() => performance.now());
  const [time, tick] = useState(0);
  const { ok, fail, msg } = useFeedback(p);
  useEffect(() => {
    if (p.solved) return;
    const timer = setInterval(
      () => tick((performance.now() - start) % 9000),
      80,
    );
    return () => clearInterval(timer);
  }, [p.solved]);
  useQuestion(
    p,
    "חוצים בבטחה",
    !chosen
      ? "איפה הכי בטוח לחצות? הקישו על המקום"
      : light
        ? "חכו לאיש הירוק והקישו על חוצים"
        : "מסתכלים שמאלה, ימינה ושוב שמאלה",
  );
  const clear = crossingClear(time);
  const ready = walking && (light || looks === 3);
  function go() {
    if (!walking) return fail("יורדים מהאופניים");
    if (!ready) return fail("מסתכלים שמאלה, ימינה ושוב שמאלה");
    if (!clear || !crossingClear(performance.now() - start))
      return fail(light ? "באדום עומדים" : "מחכים שהכביש יתפנה");
    ok(true, "הגענו בשלום");
  }
  const titles: Record<string, string> = {
    parked: "בין מכוניות חונות",
    bus: "ליד אוטובוס",
    light: "מעבר עם רמזור",
    zebra: "מעבר חצייה",
  };
  return (
    <>
      <div className="world-road" dir="ltr">
        {spots.map((id) => {
          const safe = id === "light" || id === "zebra";
          return (
            <button
              key={id}
              type="button"
              aria-label={
                id === "light"
                  ? titles[id] + (clear ? " ירוק" : " אדום")
                  : titles[id]
              }
              className={safe ? "world-zebra" : ""}
              data-lit={p.hintActive && safe && !chosen}
              onClick={() =>
                safe ? choose(true) : fail("הנהגים לא רואים אותנו כאן")
              }
            >
              {id === "light" && (
                <span
                  className="world-lightsign"
                  style={{ color: clear ? "#54fa97" : "#ff554f" }}
                >
                  <svg
                    width="32"
                    height="42"
                    viewBox="0 0 32 42"
                    aria-hidden="true"
                  >
                    <circle fill="currentColor" cx="16" cy="6" r="5" />
                    <path
                      d={
                        clear
                          ? "M14 14l-10 8M14 14l12 5M14 14l4 11M18 25L7 38M18 25l10 13"
                          : "M7 25V15h18v10M16 15v10M12 25v13M20 25v13"
                      }
                      fill="none"
                      stroke="currentColor"
                      strokeWidth="5"
                      strokeLinecap="round"
                    />
                  </svg>
                  {clear ? "ירוק" : "אדום"}
                </span>
              )}
              {safe && chosen ? (
                <span
                  className="world-walk"
                  style={{ bottom: p.solved ? "74%" : "1%" }}
                >
                  <Art pic={bike ? "boy_back_0" : "pair_back_0"} size={64} />
                  {bike && <Art pic="bicycle" size={walking ? 40 : 63} />}
                </span>
              ) : !safe ? (
                <Art pic={id === "bus" ? "bus_side" : "taxi"} size={102} />
              ) : null}
            </button>
          );
        })}
        {!light && !p.solved && (
          <>
            <div
              className="world-shade"
              style={{ left: 0, opacity: looks >= 1 ? 0 : 1 }}
            />
            <div
              className="world-shade"
              style={{ right: 0, opacity: looks >= 2 ? 0 : 1 }}
            />
          </>
        )}
        {!clear && !p.solved && (
          <div
            style={{
              position: "absolute",
              pointerEvents: "none",
              left: `${time >= 8000 ? -5 : (time / 4700) * 125 - 15}%`,
              top: "26%",
            }}
          >
            <Art pic="car" size={92} />
          </div>
        )}
      </div>
      {chosen && (
        <div className="world-row" dir="ltr">
          {!walking && (
            <button
              type="button"
              data-lit={p.hintActive}
              onClick={() => down(true)}
            >
              יורדים
            </button>
          )}
          {!light && walking && (
            <button
              type="button"
              data-lit={p.hintActive && looks % 2 === 0}
              onClick={() => look(nextLook(looks, true))}
            >
              ← שמאלה
            </button>
          )}
          <button
            type="button"
            data-lit={p.hintActive && ready && clear}
            onClick={go}
          >
            חוצים!
          </button>
          {!light && walking && (
            <button
              type="button"
              data-lit={p.hintActive && looks === 1}
              onClick={() => look(nextLook(looks, false))}
            >
              ימינה →
            </button>
          )}
        </div>
      )}
      {!light && chosen && walking && (
        <div dir="ltr">{"← → ←".slice(0, looks * 2)}</div>
      )}
      {msg}
    </>
  );
}
function Factory({ p, round }: { p: Board; round: Press }) {
  const order = p.data.orders[round.order];
  const [shape, setShape] = useState("");
  const [symbol, setSymbol] = useState("");
  const { ok, fail, msg } = useFeedback(p);
  useQuestion(
    p,
    order.text,
    p.stage === 0
      ? "משולש מזהיר, עיגול אדום אוסר, עיגול כחול מורה, ריבוע כחול מודיע"
      : "בחרו צורה, ואז סמל",
  );
  function press(a: string, b: string) {
    const pair = a && b;
    setShape(!pair || a === order.shape ? a : "");
    setSymbol(!pair || b === order.symbol ? b : "");
    if (!pair) return;
    if (a === order.shape && b === order.symbol) ok(true);
    else fail(a !== order.shape ? p.data.shapes[a].name : "נסו שוב");
  }
  return (
    <>
      <div className="world-row">
        {Object.entries(p.data.shapes).map(([id, s]) => (
          <button
            key={id}
            type="button"
            aria-pressed={shape === id}
            aria-label={s.name}
            data-lit={p.hintActive && order.shape === id}
            onClick={() => press(id, symbol)}
          >
            <Art pic={s.picture} />
          </button>
        ))}
      </div>
      <div>
        {p.solved ? (
          <Art pic={order.picture} size={124} />
        ) : (
          <>
            {shape ? <Art pic={p.data.shapes[shape].picture} /> : "?"} +{" "}
            {symbol ? <Art pic={p.data.symbols[symbol].picture} /> : "?"}
          </>
        )}
      </div>
      <div className="world-row">
        {round.symbols.map((id) => (
          <button
            key={id}
            type="button"
            aria-pressed={symbol === id}
            aria-label={p.data.symbols[id].word}
            data-lit={p.hintActive && order.symbol === id}
            onClick={() => press(shape, id)}
          >
            <Art pic={p.data.symbols[id].picture} />
          </button>
        ))}
      </div>
      {msg}
    </>
  );
}
export const blocker = (j: Junction, gone: string[], user: string) =>
  j.before.find(([a, b]) => b === user && !gone.includes(a))?.[2];
function Intersection({ p, round }: { p: Board; round: Traffic }) {
  const { junction: j, turn } = round;
  const [gone, send] = useState<string[]>([]);
  const { ok, fail, msg } = useFeedback(p);
  useQuestion(
    p,
    "מי עובר ראשון?",
    j.users.some((x) => x.user === "ambulance")
      ? "אמבולנס עם סירנה"
      : undefined,
  );
  function pass(user: string) {
    const rule = blocker(j, gone, user);
    if (rule) return fail(rule);
    send([...gone, user]);
    ok(gone.length + 1 === j.users.length);
  }
  return (
    <>
      <div dir="ltr" className="world-junction">
        {j.circle && <div className="world-roundabout" />}
        {j.users.map(({ user, arm, way }) => {
          const walk = way === "walk";
          const turnAngle = -90 * (arm + turn);
          return (
            <div
              key={user}
              className="world-arm"
              style={{ transform: `rotate(${turnAngle}deg)` }}
            >
              {walk && <span className="world-crosswalk" />}
              {j.signs[arm] && (
                <span className="world-stop">
                  <Art pic={j.signs[arm]} size="100%" />
                </span>
              )}
              {!gone.includes(user) && (
                <button
                  type="button"
                  aria-label={p.data.drivers[user].name}
                  data-lit={p.hintActive && !blocker(j, gone, user)}
                  style={{
                    top: walk ? "61%" : way === "inside" ? "59%" : "79%",
                    left: walk ? "66%" : way === "inside" ? "42%" : "50%",
                    transform: way === "inside" ? "rotate(90deg)" : undefined,
                  }}
                  onClick={() => pass(user)}
                >
                  <Art pic={p.data.drivers[user].picture} size="100%" />
                  {!walk && (
                    <b>{way === "left" ? "↰" : way === "right" ? "↱" : "↑"}</b>
                  )}
                </button>
              )}
            </div>
          );
        })}
      </div>
      {msg}
    </>
  );
}
export function Road({
  p,
  round,
}: { p: Board; round: ReturnType<typeof road>[number] }) {
  if ("order" in round) return <Factory p={p} round={round} />;
  if ("junction" in round) return <Intersection p={p} round={round} />;
  if ("spots" in round) return <Walk p={p} round={round} />;
  return <Sort p={p} round={round} />;
}
