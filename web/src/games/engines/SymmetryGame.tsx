"use client";

import { ArtImage } from "@/components/ArtImage";
import { DealHistory } from "@/core/dealHistory";
import type { Reading } from "@/core/reading";
import type { GameEngineProps } from "@/games/types";
import { useSpokenControl } from "@/speech/useSpokenControl";
import {
  type PointerEvent,
  useEffect,
  useId,
  useMemo,
  useRef,
  useState,
} from "react";
import { drag } from "./drag";
import {
  type Fold,
  type Half,
  type MirrorRound,
  type Mosaic,
  type Painting,
  type Piece,
  assess,
  colors,
  dealSymmetry,
  nextAxis,
  stroke,
  tryFold,
  words,
} from "./symmetry";
import "./symmetry.css";

const paintingPrompts: Record<Mosaic["way"], [Reading, string]> = {
  side: [words.completeSide, "בוחרים צבע וצובעים באצבע את הצד השני"],
  water: [words.paintWater, "מה שקרוב למים קרוב למים גם בהשתקפות"],
  slant: [words.completeSlant, "קו המראה עובר באלכסון"],
  quarters: [words.completeRug, "כל רבע הוא ההשתקפות של שכניו"],
  halfTurn: [words.completeWheel, "הגלגל נראה אותו הדבר אחרי חצי סיבוב"],
  thirdTurn: [words.completeWheel, "הגלגל נראה אותו הדבר אחרי שליש סיבוב"],
};
function prompt(round: MirrorRound): [Reading, string] {
  switch (round.kind) {
    case "half":
      return [words.findHalf, "שני החצאים נראים כמו משני צדי המראה"];
    case "paint":
      return paintingPrompts[round.way];
    case "fold":
      return round.all
        ? [words.findMirrors, "מסובבים את המראה ומקפלים. יש צורות בלי אף קו"]
        : [words.findMirror, "מסובבים את המראה באצבע ומקפלים"];
  }
}
function signature(round: MirrorRound) {
  switch (round.kind) {
    case "half":
      return round.twin.picture;
    case "paint":
      return round.way + round.want;
    case "fold":
      return round.paper.name;
  }
}

export function SymmetryGame(props: GameEngineProps) {
  const { level, stage, dealNonce, configureStage, solved } = props;
  const rounds = useMemo(
    () =>
      DealHistory.dealFreshRounds(`SYMMETRY:${level}`, signature, () =>
        dealSymmetry(level),
      ),
    [level, dealNonce],
  );
  const round = rounds[stage] ?? rounds[0];
  useEffect(() => {
    const [questionReading, source] = prompt(round);
    configureStage({
      questionReading,
      question: questionReading.text,
      source,
      total: rounds.length,
      hasHint: true,
      hintDurationMs: round.kind === "half" ? 6000 : 12000,
    });
  }, [configureStage, round, rounds.length]);
  return (
    <div
      className="mirror-game"
      key={[level, dealNonce, stage].join("-")}
      data-kind={round.kind}
      data-solved={solved}
      data-drop-board=""
    >
      {round.kind === "half" ? (
        <Halves round={round} {...props} />
      ) : round.kind === "fold" ? (
        <FoldPaper round={round} {...props} />
      ) : (
        <Paint round={round} {...props} />
      )}
    </div>
  );
}

function HalfArt({ twin, reversed }: Piece) {
  return (
    <span className="mirror-piece" data-reversed={reversed}>
      <ArtImage stem={twin.picture} eager />
    </span>
  );
}

function Choice({
  piece,
  lit,
  place,
  disabled,
  reader,
}: {
  piece: Piece;
  lit: boolean;
  place: () => void;
  disabled: boolean;
  reader: GameEngineProps["reader"];
}) {
  const control = useSpokenControl({
    submitsOnTap: true,
    disabled,
    onTap: place,
    onPreview: () => reader.speakReading(piece.twin.reading),
  });
  const lift = drag(place, ".mirror-piece");
  return (
    <button
      type="button"
      disabled={disabled}
      data-lit={lit}
      aria-label={
        piece.twin.reading.text +
        (piece.reversed ? " – חצי ימני" : " – חצי שמאלי")
      }
      {...control}
      {...lift}
      onPointerDown={(e) => {
        control.onPointerDown(e);
        lift.onPointerDown(e);
      }}
      onPointerMove={(e) => {
        control.onPointerMove(e);
        lift.onPointerMove(e);
      }}
      onPointerUp={(e) => {
        control.onPointerUp();
        lift.onPointerUp(e);
      }}
      onPointerCancel={(e) => {
        control.onPointerCancel();
        lift.onPointerCancel(e);
      }}
    >
      <HalfArt {...piece} />
    </button>
  );
}
function Halves({
  round,
  reader,
  hintActive,
  solved,
  submitAnswer,
}: GameEngineProps & { round: Half }) {
  const [tried, setTried] = useState<Piece | null>(null);
  useEffect(() => {
    if (!tried || solved) return;
    const id = setTimeout(() => setTried(null), 1300);
    return () => clearTimeout(id);
  }, [tried, solved]);
  return (
    <>
      <div className="mirror-sky">
        <div className="mirror-pair" data-destination="right" dir="ltr">
          <HalfArt twin={round.twin} reversed={false} />
          {tried ? (
            <HalfArt {...tried} />
          ) : (
            <span className="mirror-blank">?</span>
          )}
        </div>
      </div>
      <div className="mirror-tools mirror-tray">
        {round.pieces.map((piece) => {
          const right = piece.twin === round.twin && piece.reversed;
          return (
            <Choice
              key={piece.twin.picture + piece.reversed}
              piece={piece}
              lit={right && (hintActive || solved)}
              reader={reader}
              disabled={solved}
              place={() => {
                setTried({ ...piece });
                submitAnswer(right, {
                  retryWord: words.notThatHalf,
                  completionSpeech: words.likeMirror,
                });
              }}
            />
          );
        })}
      </div>
    </>
  );
}

type PaintingStroke = {
  id: number;
  erase: boolean;
  put: Painting;
  last: number;
};

function Paint({
  round,
  reader,
  hintActive,
  dismissHint,
  submitAnswer,
  solved,
}: GameEngineProps & { round: Mosaic }) {
  const palette = Object.keys(colors).filter((c) => round.want.includes(c));
  const [brush, setBrush] = useState(palette[0]);
  const [paint, setPaint] = useState<Painting>({});
  const [wrong, setWrong] = useState<number[]>([]);
  const gesture = useRef<PaintingStroke | null>(null);
  const help = hintActive && !solved ? assess(round, paint).next : undefined;
  const wheel = round.way === "halfTurn" || round.way === "thirdTurn";

  function finish(put: Painting, erase: boolean) {
    const result = assess(round, put);
    if (result.done)
      submitAnswer(true, {
        completionSpeech: wheel ? words.wheelTurns : words.likeMirror,
      });
    else if (result.full && !erase) {
      setWrong(result.wrong);
      submitAnswer(false, { retryWord: words.notDone });
    } else submitAnswer(true, { partial: true });
  }
  function cellAt(e: PointerEvent<SVGSVGElement>) {
    const path = document
      .elementFromPoint(e.clientX, e.clientY)
      ?.closest("[data-cell]");
    if (path && e.currentTarget.contains(path))
      return Number(path.getAttribute("data-cell"));
  }
  function begin(e: PointerEvent<SVGSVGElement>) {
    if (solved || !e.isPrimary || e.button !== 0) return;
    const first = cellAt(e);
    if (first === undefined || first === round.source[first]) return;
    e.currentTarget.setPointerCapture(e.pointerId);
    dismissHint();
    setWrong([]);
    const put = stroke(round, paint, [first], brush);
    gesture.current = {
      id: e.pointerId,
      erase: paint[first] === brush,
      put,
      last: first,
    };
    setPaint(put);
  }
  function move(e: PointerEvent<SVGSVGElement>) {
    const g = gesture.current;
    if (g?.id !== e.pointerId || assess(round, g.put).done) return;
    const i = cellAt(e);
    if (i === undefined || i === g.last || i === round.source[i]) return;
    g.last = i;
    g.put = stroke(round, g.put, [i], brush, g.erase);
    setPaint(g.put);
  }
  function end(e: PointerEvent<SVGSVGElement>) {
    const g = gesture.current;
    if (g?.id !== e.pointerId) return;
    gesture.current = null;
    finish(g.put, g.erase);
  }
  return (
    <>
      <div className="mirror-sky" data-way={round.way}>
        <svg
          className="mirror-surface"
          viewBox="-1.11 -1.11 2.22 2.22"
          onPointerDown={begin}
          onPointerMove={move}
          onPointerUp={end}
          onLostPointerCapture={end}
        >
          <title>{paintingPrompts[round.way][0].text}</title>
          <g className="mirror-art">
            {round.cells.map((d, i) => {
              const fixed = round.source[i] === i;
              const color = fixed ? round.want[i] : paint[i];
              if (solved && !colors[color]) return null;
              const lit =
                help !== undefined && (help === i || round.source[help] === i);
              return (
                <path
                  key={d}
                  d={d}
                  data-cell={i}
                  data-fixed={fixed}
                  data-wrong={wrong.includes(i)}
                  data-lit={lit}
                  fill={
                    colors[color]?.fill ?? (fixed ? "#ffffff14" : "#ffffff35")
                  }
                  role={fixed || solved ? "img" : "button"}
                  tabIndex={fixed || solved ? undefined : 0}
                  aria-label={`${fixed ? "דוגמה" : "משבצת"} ${i + 1}, ${colors[color]?.reading.text ?? "ללא צבע"}`}
                  onKeyDown={(e) => {
                    if (
                      solved ||
                      fixed ||
                      e.repeat ||
                      (e.key !== "Enter" && e.key !== " ")
                    )
                      return;
                    e.preventDefault();
                    dismissHint();
                    setWrong([]);
                    const put = stroke(round, paint, [i], brush);
                    setPaint(put);
                    finish(put, paint[i] === brush);
                  }}
                />
              );
            })}
          </g>
          {!solved &&
            round.mirrors.map(([a, b]) => (
              <line
                className="mirror-light"
                key={a.join(",") + b.join(",")}
                x1={a[0]}
                y1={a[1]}
                x2={b[0]}
                y2={b[1]}
              />
            ))}
        </svg>
      </div>
      <div className="mirror-tools">
        {palette.map((c) => (
          <button
            type="button"
            key={c}
            className="mirror-pot"
            style={{ backgroundColor: colors[c].fill }}
            aria-pressed={brush === c}
            aria-label={colors[c].reading.text}
            disabled={solved}
            data-lit={help !== undefined && round.want[help] === c}
            onClick={() => {
              setBrush(c);
              reader.speakReading(colors[c].reading);
            }}
          />
        ))}
        <button
          type="button"
          disabled={solved || !Object.keys(paint).length}
          onClick={() => {
            dismissHint();
            setPaint({});
            setWrong([]);
            reader.speakReading(words.restart);
          }}
        >
          {words.restart.text}
        </button>
      </div>
    </>
  );
}

function FoldControl({
  reader,
  command,
  act,
  lit = false,
  disabled,
}: {
  reader: GameEngineProps["reader"];
  command: Reading;
  act: () => void;
  lit?: boolean;
  disabled: boolean;
}) {
  const control = useSpokenControl({
    submitsOnTap: true,
    onPreview: () => reader.speakReading(command),
    onTap: act,
    disabled,
  });
  return (
    <button type="button" data-lit={lit} disabled={disabled} {...control}>
      {command.text}
    </button>
  );
}

function FoldPaper({
  round,
  reader,
  hintActive,
  dismissHint,
  submitAnswer,
  solved,
}: GameEngineProps & { round: Fold }) {
  const [angle, setAngle] = useState(round.start);
  const [found, setFound] = useState<number[]>([]);
  const [folding, setFolding] = useState<"miss" | "match" | null>(null);
  const timers = useRef<number[]>([]);
  const moving = useRef<number | null>(null);
  const clip = useId();
  const next = nextAxis(round, found);
  const points = round.paper.outline.join(" ");
  const disabled = solved || folding !== null;
  useEffect(
    () => () => {
      for (const t of timers.current) window.clearTimeout(t);
    },
    [],
  );

  function turn(e: PointerEvent<SVGSVGElement>) {
    if (disabled || moving.current !== e.pointerId) return;
    const rect = e.currentTarget.getBoundingClientRect();
    const x = e.clientX - rect.left - rect.width / 2;
    const y = e.clientY - rect.top - rect.height / 2;
    if (Math.hypot(x, y) > Math.min(rect.width, rect.height) * 0.08)
      setAngle(((Math.atan2(y, x) * 180) / Math.PI + 360) % 180);
  }

  function fold() {
    if (disabled) return;
    dismissHint();
    const result = tryFold(round, angle, found);
    setAngle(result.axis ?? angle);
    setFolding(result.axis === undefined ? "miss" : "match");
    timers.current = [
      window.setTimeout(() => {
        setFound(result.found);
        if (result.axis === undefined)
          submitAnswer(false, { retryWord: words.noMatch });
        else if (result.solved)
          submitAnswer(true, { completionSpeech: words.matches });
        else if (result.found.length > found.length) {
          submitAnswer(true, { partial: true });
          reader.speakReading(words.matches);
        }
      }, 650),
      window.setTimeout(() => setFolding(null), 1800),
    ];
  }

  return (
    <>
      <div
        className="mirror-sky"
        role="slider"
        aria-label="כיוון קו המראה"
        aria-valuemin={0}
        aria-valuemax={180}
        aria-valuenow={Math.round(angle)}
        tabIndex={disabled ? -1 : 0}
        onKeyDown={(e) => {
          if (disabled) return;
          const direction = ["ArrowRight", "ArrowUp"].includes(e.key)
            ? 1
            : ["ArrowLeft", "ArrowDown"].includes(e.key)
              ? -1
              : 0;
          if (direction === 0) return;
          e.preventDefault();
          dismissHint();
          setAngle((a) => (a + direction * (e.shiftKey ? 1 : 5) + 180) % 180);
        }}
      >
        <svg
          className="mirror-surface"
          viewBox="-1.31 -1.31 2.62 2.62"
          onPointerDown={(e) => {
            if (disabled || !e.isPrimary || e.button !== 0) return;
            moving.current = e.pointerId;
            e.currentTarget.setPointerCapture(e.pointerId);
            dismissHint();
            turn(e);
          }}
          onPointerMove={turn}
          onLostPointerCapture={() => {
            moving.current = null;
          }}
        >
          <title>סובבו את הקו באצבע או בחצים וקפלו את הנייר</title>
          <circle r="1.16" fill="none" stroke="#ffffff35" strokeWidth=".012" />
          {folding ? (
            <>
              <polygon points={points} fill="#ffffff25" />
              {/* Work in coordinates aligned with the hinge. Clip before reflecting
              so a concave sheet can fold in several disconnected flaps. */}
              <g transform={`rotate(${angle})`}>
                <defs>
                  <clipPath id={`${clip}-top`}>
                    <rect x="-1.2" y="-1.2" width="2.4" height="1.2" />
                  </clipPath>
                  <clipPath id={`${clip}-bottom`}>
                    <rect x="-1.2" y="0" width="2.4" height="1.2" />
                  </clipPath>
                </defs>
                <g clipPath={`url(#${clip}-top)`}>
                  <polygon
                    points={points}
                    transform={`rotate(${-angle})`}
                    fill="#ffb347"
                  />
                </g>
                <g className="mirror-flap" data-result={folding}>
                  <g clipPath={`url(#${clip}-bottom)`}>
                    <polygon points={points} transform={`rotate(${-angle})`} />
                  </g>
                </g>
              </g>
            </>
          ) : (
            <g className="mirror-paper">
              <polygon
                points={points}
                transform="translate(0 0.03)"
                fill="#ab6e26"
              />
              <polygon points={points} fill="#ffb347" />
              <polygon points={points} transform="scale(.88)" fill="#ffc974" />
            </g>
          )}
          {found.map((axis) => (
            <line
              key={axis}
              x1="-1.1"
              x2="1.1"
              stroke="#ffe08a"
              strokeWidth=".029"
              strokeLinecap="round"
              transform={`rotate(${axis})`}
            />
          ))}
          {hintActive && next !== undefined && !solved && (
            <g
              data-testid="mirror-hint"
              transform={`rotate(${next})`}
              fill="#ffcf3a"
            >
              <circle cx="-1.16" r=".11" />
              <circle cx="1.16" r=".11" />
            </g>
          )}
          {(!solved || folding) && (
            <g
              transform={`rotate(${angle})`}
              fill="#3fa9c9"
              stroke="white"
              strokeWidth=".025"
            >
              <line className="mirror-light" x1="-1.16" x2="1.16" />
              <circle cx="-1.16" r=".074" />
              <circle cx="1.16" r=".074" />
            </g>
          )}
        </svg>
      </div>
      <div className="mirror-tools">
        {round.all && <span role="status">קווי מראה: {found.length}</span>}
        <FoldControl
          command={words.foldIt}
          reader={reader}
          disabled={disabled}
          act={fold}
        />
        {round.all && (
          <FoldControl
            command={words.noMore}
            reader={reader}
            disabled={disabled}
            lit={hintActive && next === undefined}
            act={() =>
              submitAnswer(next === undefined, {
                retryWord: words.notDone,
                completionSpeech: words.foundAll,
              })
            }
          />
        )}
      </div>
    </>
  );
}
