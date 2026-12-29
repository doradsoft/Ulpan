import { ArtImage } from "@/components/ArtImage";
import { useSpokenControl } from "@/speech/useSpokenControl";
import { type PointerEvent, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { type Activity, Prompt } from "./Prompt";
import { type Place, type Word, placementMatches } from "./deal";

const places: Place[] = ["on", "under", "next"];
const names = { on: "על השולחן", under: "מתחת לשולחן", next: "ליד השולחן" };

export function Room(game: Activity<"room">) {
  const {
    board: { tray, lines },
    pack,
    reader,
    level,
    solved,
    submitAnswer,
  } = game;
  const [step, setStep] = useState(0);
  const [selected, setSelected] = useState<Word>();
  const [miss, setMiss] = useState<Place>();
  const done = lines.slice(0, solved ? lines.length : step);
  const speak = (word: Word) => reader.speakLanguage(word.text, pack);
  const choose = (word: Word) => {
    if (word !== selected) reader.speakSelection(pack, word.he, word.text);
    setSelected(selected === word ? undefined : word);
    setMiss(undefined);
  };
  function place(word: Word, where: Place) {
    const id = word.id;
    if (solved || done.some((line) => line.item === id || line.place === where))
      return;
    // A direct drag skips the tap that normally reads the selected item.
    if (word !== selected || miss)
      reader.speakSelection(pack, word.he, word.text);
    if (!placementMatches(lines[step], id, where)) {
      setSelected(word);
      setMiss(where);
      submitAnswer(false);
      return;
    }
    setSelected(undefined);
    setMiss(undefined);
    if (step + 1 === lines.length) submitAnswer(true);
    else {
      submitAnswer(true, { partial: true });
      setStep(step + 1);
    }
  }
  return (
    <>
      <Prompt game={game} step={step} />
      <div className="language-room" dir="ltr">
        <ArtImage stem="lang_room_bg" className="room-backdrop" eager />
        <ArtImage stem="lang_table" className="room-table" eager />
        {lines.length > 1 && (
          <span className="room-steps">
            {step + 1} / {lines.length}
          </span>
        )}
        {places.slice(0, level === 1 ? 2 : 3).map((where) => {
          const item = done.find((line) => line.place === where)?.item;
          const placed = tray.find((word) => word.id === item);
          const preview = () =>
            placed
              ? speak(placed)
              : reader.speakLanguage(
                  where === "next" ? "next to" : where,
                  pack,
                );
          return (
            <Destination
              key={where}
              where={where}
              placed={placed}
              wrong={miss === where}
              preview={preview}
              tap={() => {
                if (placed || !selected) preview();
                else place(selected, where);
              }}
            />
          );
        })}
      </div>
      <div className="room-tray" dir="ltr">
        {tray.map((word) =>
          done.some((line) => line.item === word.id) ? (
            <span className="room-placed" key={word.id} aria-hidden="true">
              ✓
            </span>
          ) : (
            <RoomItem
              key={word.id}
              word={word}
              disabled={solved}
              active={selected === word}
              preview={() => speak(word)}
              select={() => choose(word)}
              drop={(where) => place(word, where)}
            />
          ),
        )}
      </div>
    </>
  );
}

function Destination({
  where,
  placed,
  wrong,
  preview,
  tap,
}: {
  where: Place;
  placed?: Word;
  wrong: boolean;
  preview: () => void;
  tap: () => void;
}) {
  const controls = useSpokenControl({
    submitsOnTap: true,
    onTap: tap,
    onPreview: preview,
  });
  return (
    <button
      type="button"
      className={`room-zone zone-${where}`}
      aria-label={placed ? `${placed.he} ${names[where]}` : names[where]}
      data-testid={`room-zone-${where}`}
      data-place={placed ? undefined : where}
      data-wrong={wrong}
      {...controls}
    >
      {placed && <ArtImage stem={placed.art} />}
    </button>
  );
}

function RoomItem({
  word,
  disabled,
  active,
  preview,
  select,
  drop,
}: {
  word: Word;
  disabled: boolean;
  active: boolean;
  preview: () => void;
  select: () => void;
  drop: (where: Place) => void;
}) {
  const origin = useRef<{ x: number; y: number; pointer: number } | null>(null);
  const moved = useRef(false);
  const [ghost, setGhost] = useState<{ x: number; y: number }>();
  const controls = useSpokenControl({
    disabled,
    submitsOnTap: true,
    onTap: select,
    onPreview: preview,
  });
  const end = (e: PointerEvent<HTMLButtonElement>) => {
    if (origin.current?.pointer !== e.pointerId) return;
    controls.onPointerUp();
    origin.current = null;
    setGhost(undefined);
    if (!moved.current || e.type !== "pointerup") return;
    const hit = document
      .elementFromPoint(e.clientX, e.clientY)
      ?.closest<HTMLElement>("[data-place]");
    const where = places.find((p) => hit?.dataset.place === p);
    if (where) drop(where);
  };
  return (
    <button
      type="button"
      className="room-item spoken-control"
      data-testid={`room-item-${word.id}`}
      disabled={disabled}
      aria-pressed={active}
      aria-label={word.he}
      onContextMenu={controls.onContextMenu}
      onPointerDown={(e) => {
        if (e.button !== 0 || !e.isPrimary || disabled) return;
        origin.current = { x: e.clientX, y: e.clientY, pointer: e.pointerId };
        moved.current = false;
        e.currentTarget.setPointerCapture(e.pointerId);
        controls.onPointerDown(e);
      }}
      onPointerMove={(e) => {
        const start = origin.current;
        if (start?.pointer !== e.pointerId) return;
        if (controls.onPointerMove(e)) return;
        if (
          !moved.current &&
          Math.hypot(start.x - e.clientX, start.y - e.clientY) <= 10
        )
          return;
        moved.current = true;
        setGhost({ x: e.clientX, y: e.clientY });
      }}
      onPointerUp={end}
      onPointerCancel={end}
      onLostPointerCapture={end}
      onClick={(e) => {
        if (moved.current && e.detail) return;
        controls.onClick(e);
      }}
    >
      <ArtImage stem={word.art} />
      {ghost &&
        createPortal(
          <ArtImage
            stem={word.art}
            className="room-ghost"
            style={{ left: ghost.x, top: ghost.y }}
            eager
          />,
          document.body,
        )}
    </button>
  );
}
