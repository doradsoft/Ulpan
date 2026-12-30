"use client";

import { ArtImage } from "@/components/ArtImage";
import { SpokenText } from "@/components/SpokenText";
import { DealHistory } from "@/core/dealHistory";
import { spokenNumber } from "@/core/reading";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useMemo, useState } from "react";
import { ChoiceButton } from "./ChoiceButton";
import styles from "./Services.module.css";
import WarehouseEngine from "./WarehouseEngine";
import { drag } from "./drag";
import {
  type Service,
  type ServiceRound,
  type ServiceSlot,
  dealService,
  serviceGroups,
} from "./services";

export default function ServicesEngine(props: GameEngineProps) {
  const { card, level, dealNonce } = props;
  const [data, setData] = useState<Record<string, Service>>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    loadGeneratedJson<Record<string, Service>>("services.json")
      .then(setData)
      .catch(() => setFailed(true));
  }, []);
  const topic = card.topics[0];
  const service = data?.[topic];
  const ranks = card.id.endsWith("_RANKS");
  const depot = card.id.endsWith("_DEPOT");
  const key = `${card.id}:${level}`;
  const round = useMemo(() => {
    if (!service || depot) return null;
    // Both levels share the cycle, so a track or a set comes back after all the others.
    const [group] = DealHistory.pickSubjects(
      card.id,
      serviceGroups(service, ranks, level),
      (name) => name,
      1,
    );
    return DealHistory.dealFresh(
      key,
      (board) => JSON.stringify([board.slots, board.tray]),
      () => dealService(service, ranks, level, Math.random, group),
    );
  }, [key, card.id, service, ranks, depot, level, dealNonce]);
  if (failed || (data && !service))
    return <p role="alert">לא ניתן לטעון את המשחק. נסו לרענן את הדף.</p>;
  if (!service) return <p role="status">טוענים…</p>;
  if (depot)
    return <WarehouseEngine {...props} equipment={service.equipment} />;
  return (
    round && (
      <MatchingBoard {...props} key={`${key}:${dealNonce}`} round={round} />
    )
  );
}

function MatchingBoard({
  round,
  configureStage,
  solved,
  paused,
  submitAnswer,
  hintActive,
  reader,
}: GameEngineProps & {
  round: ServiceRound;
}) {
  const { slots, tray, ordered, question, title, wear } = round;
  const [placed, setPlaced] = useState<ServiceSlot[]>([]);
  const [selected, select] = useState<ServiceSlot>();
  const [target, setTarget] = useState<number>();
  const [wrong, setWrong] = useState<number>();
  useEffect(() => {
    configureStage({
      total: 1,
      question,
      source: "גררו כרטיס למקום המתאים או לחצו על כרטיס ואז על המקום",
      hasHint: true,
    });
  }, [configureStage, question]);
  const hint = hintActive
    ? slots.includes(selected!)
      ? selected
      : slots.find((item) => !placed.includes(item))
    : undefined;
  function place(piece: ServiceSlot, index: number) {
    if (
      solved ||
      paused ||
      placed.includes(piece) ||
      placed.includes(slots[index])
    )
      return;
    setTarget(undefined);
    if (piece !== slots[index]) {
      setWrong(index);
      select(piece);
      submitAnswer(false);
      return;
    }
    select(undefined);
    setWrong(undefined);
    const next = [...placed, piece];
    setPlaced(next);
    if (next.length === slots.length) {
      submitAnswer(true, { completionSpeech: piece.name });
    } else {
      submitAnswer(true, { partial: true });
      reader.speakText(piece.name);
    }
  }
  const text = (name: string) => (
    <SpokenText text={name} highlight={reader.highlightFor(name)} />
  );
  return (
    <div
      className={styles.board}
      data-testid="service-board"
      data-drop-board
      data-wear={wear ? tray.length : undefined}
      data-ordered={ordered || undefined}
    >
      <button
        type="button"
        className={styles.heading}
        onClick={() => reader.speakText(title)}
      >
        {text(title)}
      </button>
      <div className={styles.slots} data-drop-tolerance="0.08">
        {slots.map((slot, index) => {
          const filled = placed.includes(slot);
          const prompt = ordered
            ? String(index + 1)
            : wear
              ? slot.name
              : undefined;
          const label = filled
            ? [prompt, wear ? slot.look : slot.name].filter(Boolean).join(", ")
            : (prompt ?? `סמל דרגה ${index + 1}`);
          // Reading the name of an unlabelled insignia would give away the answer.
          const preview =
            filled || wear
              ? () => reader.speakText(slot.name)
              : ordered
                ? () => reader.speakReading(spokenNumber(index + 1))
                : reader.stop;
          return (
            <div
              className={styles.branch}
              key={slot.name}
              data-hint={hint === slot || undefined}
            >
              <ChoiceButton
                label={label}
                testId={`service-slot-${index}`}
                destination={filled ? undefined : String(index)}
                correct={filled}
                selected={target === index}
                wrong={wrong === index}
                disabled={paused}
                submitsOnTap={!!selected && !filled}
                onPreview={preview}
                onSelect={() => {
                  if (filled) return;
                  if (selected) place(selected, index);
                  else setTarget(target === index ? undefined : index);
                }}
              >
                {ordered ? (
                  <span className={styles.step}>{index + 1}</span>
                ) : wear ? (
                  <span className={styles.figure}>
                    <ArtImage stem={wear.figure} eager />
                    {filled && (
                      <span
                        style={{
                          left: `${wear.x * 100}%`,
                          top: `${wear.y * 100}%`,
                          width: `${wear.size * 100}%`,
                        }}
                      >
                        <ArtImage stem={slot.art} eager />
                      </span>
                    )}
                  </span>
                ) : (
                  <ArtImage stem={slot.art} className={styles.badge} eager />
                )}
                <span className={styles.answer}>
                  {wear ? (
                    text(slot.name)
                  ) : filled ? (
                    <>
                      {ordered && (
                        <ArtImage stem={slot.art} className={styles.badge} />
                      )}
                      {text(slot.name)}
                    </>
                  ) : (
                    "?"
                  )}
                </span>
              </ChoiceButton>
            </div>
          );
        })}
      </div>
      <div className={styles.tray}>
        {tray.map((item) => (
          <div key={item.name} data-hint={hint === item || undefined}>
            {!placed.includes(item) && (
              <ChoiceButton
                label={item.look ?? item.name}
                className={styles.piece}
                selected={selected === item}
                pressed={selected === item}
                disabled={paused || solved}
                submitsOnTap={target !== undefined}
                onPreview={() => reader.speakText(item.look ?? item.name)}
                onSelect={() => {
                  if (target !== undefined) return place(item, target);
                  setWrong(undefined);
                  select(selected === item ? undefined : item);
                }}
                dragPiece={drag(
                  (target) => place(item, Number(target)),
                  wear && "img",
                )}
              >
                {(ordered || wear) && (
                  <ArtImage stem={item.art} className={styles.badge} eager />
                )}
                {!wear && text(item.name)}
              </ChoiceButton>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
