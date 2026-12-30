"use client";

import { DealHistory } from "@/core/dealHistory";
import { Reading } from "@/core/reading";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { synthesizeReading, unlockWebAudio } from "@/speech/WebBoardReader";
import {
  type CSSProperties,
  type PointerEvent,
  useCallback,
  useEffect,
  useLayoutEffect,
  useMemo,
  useReducer,
  useRef,
  useState,
} from "react";
import styles from "./Listening.module.css";
import {
  CallRun,
  type ListeningData,
  type ListeningRound,
  type Place,
  Rattle,
  dealHaman,
  dealSea,
} from "./listening";

const SEA_QUESTION = new Reading(
  "קפ|צו ל|צד ש|תש|מ|עו",
  "kif|tsˈu la|tsˈad ʃe|tiʃ|mˈe|ʔu",
);
const HAMAN_QUESTION = new Reading(
  "הר|עי|שו רק כש|שומ|עים ה|מן",
  "haʁ|ʔˈi|ʃu ʁˈak kʃe|ʃom|ʔˈim ha|mˈan",
);
const readingOf = (call: { spoken: [string, string] }) =>
  new Reading(...call.spoken);
const art = (name: string) => `/generated/art/${name}.webp`;

const effects = new Map<string, Promise<AudioBuffer>>();
/** Plays a bundled sound and returns a function that stops it. */
function play(name: string, loop = false): () => void {
  let source: AudioBufferSourceNode | undefined;
  let stopped = false;
  void (async () => {
    const ctx = await unlockWebAudio();
    if (!ctx) return;
    let clip = effects.get(name);
    if (!clip) {
      clip = fetch(`/generated/audio/${name}.wav`)
        .then((response) => response.arrayBuffer())
        .then((bytes) => ctx.decodeAudioData(bytes));
      effects.set(name, clip);
      clip.catch(() => effects.delete(name));
    }
    const buffer = await clip;
    if (stopped || document.hidden) return;
    source = ctx.createBufferSource();
    source.buffer = buffer;
    source.loop = loop;
    source.connect(ctx.destination);
    source.start();
  })().catch(() => {}); // The game works without an audio device.
  return () => {
    stopped = true;
    source?.stop();
    source?.disconnect();
  };
}

/** iOS asks before it lets a page feel the phone move, and only after a tap. */
function askForMotion() {
  const sensor =
    typeof DeviceMotionEvent === "undefined"
      ? undefined
      : (DeviceMotionEvent as unknown as {
          requestPermission?: () => Promise<string>;
        });
  sensor?.requestPermission?.().catch(() => {});
}

export default function ListeningEngine(props: GameEngineProps) {
  const [data, setData] = useState<ListeningData | null>(null);
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    loadGeneratedJson<ListeningData>("listening.json")
      .then(setData)
      .catch(() => setFailed(true));
  }, []);
  if (!data)
    return failed ? <p role="alert">המשחק לא נטען. בדקו את החיבור.</p> : null;
  return <Deal {...props} data={data} />;
}

function Deal(props: GameEngineProps & { data: ListeningData }) {
  const { card, level, dealNonce, stage, data } = props;
  const rounds = useMemo(
    () =>
      DealHistory.dealFreshRounds(
        `${card.id}:${level}`,
        (round: ListeningRound) =>
          round.calls.map((call) => call.spoken[0]).join(" "),
        () =>
          card.id === "HAMAN"
            ? dealHaman(data.haman, level)
            : [0, 1, 2].map((s) => dealSea(data.sea, level, s)),
      ),
    [card.id, level, dealNonce, data],
  );
  return (
    <Board
      key={`${level}:${dealNonce}:${stage}`}
      {...props}
      round={rounds[stage]}
      total={rounds.length}
    />
  );
}

function Board({
  card,
  level,
  stage,
  round,
  total,
  data,
  solved,
  paused = false,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps & {
  round: ListeningRound;
  total: number;
  data: ListeningData;
}) {
  const haman = card.id === "HAMAN";
  const [run] = useState(() => new CallRun(round));
  const [rattle] = useState(() => new Rattle());
  const [, redraw] = useReducer((n: number) => n + 1, 0);
  const [started, setStarted] = useState(stage > 0);
  const [syllable, setSyllable] = useState(-1);
  const [hidden, setHidden] = useState(false);
  const active = started && !paused && !solved && !hidden;
  const { phase, attempt } = run;
  const soundOn = reader.soundOn;
  const readerRef = useRef(reader);
  readerRef.current = reader;

  useEffect(() => {
    configureStage({
      total,
      question: haman ? HAMAN_QUESTION.text : SEA_QUESTION.text,
      questionReading: haman ? HAMAN_QUESTION : SEA_QUESTION,
      autoReadQuestion: stage === 0,
      source: haman
        ? (round.source ?? "מרעישים, ואז משתתקים ומקשיבים")
        : !level
          ? "מקשיבים וקופצים"
          : round.calls.some((call) => call.decoy)
            ? "לא כל מילה מקפיצה, ומי שטועה חוזר להתחלה"
            : "מי שטועה חוזר להתחלה",
      hasHint: !haman || level > 0,
      hintDurationMs: 5000,
    });
  }, [configureStage, total, haman, stage, round, level]);

  useEffect(() => {
    const change = () => setHidden(document.hidden);
    document.addEventListener("visibilitychange", change);
    return () => document.removeEventListener("visibilitychange", change);
  }, []);

  useEffect(() => {
    if (!started || !soundOn) return;
    for (const call of round.calls)
      synthesizeReading(readingOf(call)).catch(() => {});
  }, [started, soundOn, round]);

  // The first stage waits for a tap, which also lets the browser play sound.
  useEffect(() => {
    if (!active || run.phase !== "ready") return;
    const timer = window.setTimeout(
      () => {
        run.start();
        redraw();
      },
      stage > 0 ? 700 : 250,
    );
    return () => window.clearTimeout(timer);
  }, [active, run, stage]);

  // Reads the call of now. The run hears when its key word begins and when it ends.
  useEffect(() => {
    if (!active || !attempt) return;
    let cancelled = false;
    let speaking = false;
    const wait = (ms: number) => new Promise((done) => setTimeout(done, ms));
    const going = () => !cancelled && ["listen", "open"].includes(run.phase);
    const reading = readingOf(run.call);
    const reached = (index: number) => {
      if (!going()) return;
      setSyllable(index);
      if (index >= run.call.key) run.open();
      redraw();
    };
    (async () => {
      while (going()) {
        run.rewind();
        setSyllable(-1);
        speaking = true;
        let result = await readerRef.current.narrate(reading, reached);
        speaking = false;
        if (result === "silent") {
          // Without a voice the words still come one after the other.
          for (let i = 0; going() && i < reading.syllables.length; i++) {
            reached(i);
            await wait(210);
          }
          result = "heard";
        }
        if (!going()) return;
        if (result === "heard") {
          run.spoken();
          setSyllable(reading.syllables.length);
          redraw();
          return;
        }
        // The player asked for the question again. The call waits for its end.
        do await wait(200);
        while (
          !cancelled &&
          (readerRef.current.preparing || readerRef.current.activeText)
        );
      }
    })();
    return () => {
      cancelled = true;
      if (speaking) readerRef.current.stop();
    };
  }, [active, attempt, run]);

  const move = useCallback(
    (to: Place) => {
      if (run.phase === "ready" || run.phase === "done") return;
      if (run.phase === "missed" && !haman) return;
      const before = run.place;
      run.move(to);
      if (run.place !== before) redraw();
    },
    [run, haman],
  );

  useEffect(() => {
    if (!active) return;
    let last = performance.now();
    const timer = window.setInterval(() => {
      const now = performance.now();
      const { phase: was, attempt: had } = run;
      const passed = Math.min(120, now - last);
      last = now;
      // The time stands still while the question is read again.
      if (readerRef.current.activeText && run.phase !== "missed") return;
      if (haman) move(rattle.on(now) ? 1 : 0);
      run.tick(passed);
      // Nothing of the next call was heard yet.
      if (run.attempt !== had) setSyllable(-1);
      if (run.phase !== was || run.attempt !== had) redraw();
    }, 40);
    return () => window.clearInterval(timer);
  }, [active, run, rattle, haman, move]);

  useEffect(() => {
    if (phase === "done") submitAnswer(true);
    if (phase === "missed") submitAnswer(false);
  }, [phase]);

  useEffect(() => {
    if (phase !== "missed" || !active) return;
    let timer = 0;
    const again = () => {
      // Whoever still makes noise is not ready to listen.
      if (haman && run.place) {
        timer = window.setTimeout(again, 200);
        return;
      }
      run.retry(haman ? undefined : dealSea(data.sea, level, stage));
      setSyllable(-1);
      redraw();
    };
    timer = window.setTimeout(again, 2500);
    return () => window.clearTimeout(timer);
  }, [phase, active, run, haman, data, level, stage]);

  const noisy = haman && run.place === 1 && !solved;
  useEffect(() => {
    if (noisy && soundOn) return play("gragger", true);
  }, [noisy, soundOn]);

  const swim = !haman && run.place === 0;
  useEffect(() => {
    if (swim && soundOn) play("splash");
  }, [swim, soundOn]);

  // Feel the phone itself.
  useEffect(() => {
    if (!haman || !active) return;
    let last = 0;
    const feel = (event: DeviceMotionEvent) => {
      const own = event.acceleration;
      const all = event.accelerationIncludingGravity;
      const force =
        own?.x != null
          ? Math.hypot(own.x, own.y ?? 0, own.z ?? 0)
          : all?.x != null
            ? Math.abs(Math.hypot(all.x, all.y ?? 0, all.z ?? 0) - 9.8)
            : 0;
      const now = performance.now();
      if (force < 9 || now - last < 80) return;
      last = now;
      rattle.pulse(now);
    };
    window.addEventListener("devicemotion", feel);
    return () => window.removeEventListener("devicemotion", feel);
  }, [haman, active, rattle]);

  useEffect(() => {
    if (!active) return;
    const key = (event: KeyboardEvent) => {
      if (event.ctrlKey || event.metaKey || event.altKey) return;
      if (haman) {
        if (event.key !== " " && event.key !== "Enter") return;
        event.preventDefault();
        rattle.burst(performance.now());
      } else {
        const to = { ArrowLeft: 0, "1": 0, ArrowRight: 1, "2": 1 }[event.key];
        if (to === undefined || event.repeat) return;
        event.preventDefault();
        move(to as Place);
      }
    };
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, [active, haman, rattle, move]);

  const scene = { run, level, solved, hintActive, syllable };
  return (
    <div
      className={styles.board}
      dir="ltr"
      data-testid={haman ? "haman-board" : "sea-board"}
      data-phase={solved ? "done" : phase}
      data-index={run.index}
      data-place={run.place}
      data-target={run.call.target}
    >
      {haman ? (
        <Shul {...scene} rattle={rattle} noisy={noisy} />
      ) : (
        <Shore {...scene} move={move} />
      )}
      {!started && (
        <button
          type="button"
          className={styles.start}
          data-testid="listening-start"
          onClick={() => {
            void unlockWebAudio();
            if (haman) askForMotion();
            reader.stop();
            setStarted(true);
          }}
        >
          מתחילים
        </button>
      )}
    </div>
  );
}

interface Scene {
  run: CallRun;
  level: number;
  solved: boolean;
  hintActive: boolean;
  syllable: number;
}

function Steps({ run, solved }: { run: CallRun; solved: boolean }) {
  return (
    <div className={styles.steps} aria-hidden="true">
      {run.round.calls.map((_, i) => (
        <i
          key={i}
          data-on={solved || (run.phase !== "ready" && i < run.index)}
        />
      ))}
    </div>
  );
}

function Shore({
  run,
  level,
  solved,
  hintActive,
  syllable,
  move,
}: Scene & { move: (to: Place) => void }) {
  const { call, phase, place, attempt } = run;
  const press = useRef<{ x: number; swiped: boolean } | null>(null);
  const calling = !solved && phase !== "ready" && phase !== "missed";
  // What was heard until now, so that reading ahead does not help. After a
  // mistake the whole call stays, to compare it with what was heard.
  const whole = level === 0 || phase === "missed";
  const heard = call.spoken[0]
    .split(/(?=[| ])/)
    .slice(0, whole ? undefined : syllable + 1)
    .join("")
    .replace(/\|/g, "");
  // A friend who shows toddlers the way, and teases the older ones.
  const hop =
    !calling || (level > 0 && !call.trick)
      ? 0
      : (call.target ? 1 : -1) * (call.trick ? -1 : 1);
  const swipe = (event: PointerEvent) => {
    const start = press.current;
    if (!start || start.swiped) return;
    const far = event.clientX - start.x;
    if (Math.abs(far) < 36) return;
    start.swiped = true;
    move(far < 0 ? 0 : 1);
  };
  return (
    <div
      className={styles.scene}
      style={{ backgroundImage: `url(${art("object_shore")})` }}
      onPointerDown={(event) => {
        press.current = { x: event.clientX, swiped: false };
      }}
      onPointerMove={swipe}
    >
      {([0, 1] as const).map((side) => (
        <button
          key={side}
          type="button"
          className={styles.side}
          data-testid={`side-${side}`}
          data-side={side}
          data-hint={hintActive && calling && call.target === side}
          onClick={() => {
            if (!press.current?.swiped) move(side);
            press.current = null;
          }}
        >
          <span>{side ? "יבשה" : "ים"}</span>
        </button>
      ))}
      <div
        key={`caller-${attempt}`}
        className={styles.caller}
        style={{ "--hop": hop } as CSSProperties}
        data-hop={hop !== 0}
      >
        <img src={art("object_kid_girl")} alt="" draggable={false} />
        <img
          src={art("object_megaphone")}
          alt=""
          draggable={false}
          className={styles.megaphone}
        />
      </div>
      {(calling || phase === "missed") && (
        <output
          key={`bubble-${attempt}`}
          className={styles.bubble}
          data-testid="call"
        >
          {call.art && heard && <img src={art(call.art)} alt="" />}
          <b>{heard}</b>
        </output>
      )}
      <div
        className={styles.player}
        data-place={place}
        data-missed={phase === "missed"}
        data-happy={solved}
      >
        <div key={place} className={styles.jump}>
          <img
            src={art(solved ? "object_kid_boy_lift" : "object_kid_boy")}
            alt=""
            draggable={false}
          />
          {place === 0 && <i className={styles.water} />}
        </div>
        {place === 0 && (
          <img
            src={art("object_splash")}
            alt=""
            draggable={false}
            className={styles.splash}
          />
        )}
      </div>
      <Steps run={run} solved={solved} />
    </div>
  );
}

function Shul({
  run,
  level,
  solved,
  hintActive,
  syllable,
  rattle,
  noisy,
}: Scene & { rattle: Rattle; noisy: boolean }) {
  const { call, phase } = run;
  const calling = !solved && phase !== "ready" && phase !== "missed";
  const hush = phase === "hush";
  const follow = (event: PointerEvent) => {
    const now = performance.now();
    const least = event.pointerType === "mouse" && !event.buttons ? 45 : 22;
    rattle.follow("x", event.clientX, least, now);
    rattle.follow("y", event.clientY, least, now);
  };
  return (
    <div
      className={styles.scene}
      style={{ backgroundImage: `url(${art("object_shul")})` }}
      onPointerMove={follow}
      onPointerLeave={() => rattle.lift()}
      onPointerUp={() => rattle.lift()}
    >
      <img
        src={art("object_dad")}
        alt=""
        draggable={false}
        className={styles.reader}
      />
      <div className={styles.scroll} data-back={phase === "missed"}>
        {level === 0 ? (
          <div
            className={styles.name}
            key={run.attempt}
            data-testid="call"
            data-haman={call.target === 1}
          >
            {calling && call.art && (
              <>
                <img src={art(call.art)} alt="" />
                <b>{call.spoken[0].replace(/\|/g, "")}</b>
              </>
            )}
          </div>
        ) : (
          <Verse
            run={run}
            syllable={syllable}
            covered={level === 3 && !solved}
            marked={hintActive}
            solved={solved}
          />
        )}
      </div>
      <div className={styles.kids} data-noisy={noisy || solved}>
        <img src={art("object_kid_boy_lift")} alt="" draggable={false} />
        <img src={art("object_kid_friend")} alt="" draggable={false} />
      </div>
      <button
        type="button"
        className={styles.gragger}
        data-testid="gragger"
        data-noisy={noisy}
        aria-label="רעשן"
        onPointerDown={() => rattle.burst(performance.now())}
      >
        <img src={art("object_gragger")} alt="" draggable={false} />
      </button>
      <div className={styles.gabbai} data-up={hush} aria-hidden={!hush}>
        <img src={art("object_guest")} alt="" draggable={false} />
        <b aria-live="polite" dir="rtl">
          {hush ? "ששש..." : ""}
        </b>
      </div>
      <Steps run={run} solved={solved} />
    </div>
  );
}

/** The verse on the scroll. The word that is read now stands out. */
function Verse({
  run,
  syllable,
  covered,
  marked,
  solved,
}: {
  run: CallRun;
  syllable: number;
  covered: boolean;
  marked: boolean;
  solved: boolean;
}) {
  const box = useRef<HTMLParagraphElement>(null);
  const { calls } = run.round;
  const letters = calls.reduce((sum, call) => sum + call.spoken[0].length, 0);
  useLayoutEffect(() => {
    const sheet = box.current?.parentElement;
    if (!sheet) return;
    const fit = () => {
      const p = box.current;
      if (!p) return;
      const pad = getComputedStyle(sheet);
      const w = sheet.clientWidth - 2 * Number.parseFloat(pad.paddingLeft);
      const h = sheet.clientHeight - 2 * Number.parseFloat(pad.paddingTop);
      let size = Math.min(44, Math.sqrt((w * h) / letters) * 1.5);
      p.style.fontSize = `${size}px`;
      while (size > 12 && (p.scrollHeight > h || p.scrollWidth > w)) {
        size -= 1;
        p.style.fontSize = `${size}px`;
      }
    };
    const observer = new ResizeObserver(fit);
    observer.observe(sheet);
    return () => observer.disconnect();
  }, [letters]);
  const missed = run.phase === "missed" || run.phase === "ready";
  return (
    <p ref={box} dir="rtl" className={styles.verse} data-testid="verse">
      {calls.map((call, c) => {
        const reading = readingOf(call);
        const at =
          c === run.index && !solved ? reading.syllables[syllable]?.start : -1;
        return reading.words.map((word, w) => {
          const past =
            solved ||
            (!missed &&
              (c < run.index ||
                (c === run.index &&
                  (syllable >= reading.syllables.length ||
                    (at !== undefined && at >= word.start)))));
          const now =
            !missed && at !== undefined && at >= word.start && at < word.end;
          return (
            <span
              key={`${c}-${w}`}
              data-now={now}
              data-hidden={covered && !past}
              data-past={past}
              data-marked={
                marked && call.target === 1 && w === reading.words.length - 1
              }
            >
              {reading.text.slice(word.start, word.end)}{" "}
            </span>
          );
        });
      })}
    </p>
  );
}
