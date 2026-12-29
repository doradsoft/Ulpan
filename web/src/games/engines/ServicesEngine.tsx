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
  serviceNames,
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
  const round = useMemo(
    () =>
      service && !depot
        ? DealHistory.dealFresh(
            key,
            (board) => JSON.stringify([board.slots, board.tray]),
            () => dealService(service, ranks, level),
          )
        : null,
    [key, service, ranks, depot, level, dealNonce],
  );
  if (failed || (data && !service))
    return <p role="alert">לא ניתן לטעון את המשחק. נסו לרענן את הדף.</p>;
  if (!service) return <p role="status">טוענים…</p>;
  if (depot)
    return <WarehouseEngine {...props} equipment={service.equipment} />;
  return (
    round && (
      <MatchingBoard
        {...props}
        key={`${key}:${dealNonce}`}
        round={round}
        chart={!ranks}
        title={ranks ? service.track : serviceNames[topic]}
      />
    )
  );
}

function MatchingBoard({
  round,
  title,
  chart,
  configureStage,
  solved,
  paused,
  submitAnswer,
  hintActive,
  reader,
}: GameEngineProps & {
  round: ServiceRound;
  title: string;
  chart: boolean;
}) {
  const { slots, tray, ordered, question } = round;
  const [placed, setPlaced] = useState<ServiceSlot[]>([]);
  const [selected, select] = useState<ServiceSlot>();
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
    ? (selected ?? tray.find((item) => !placed.includes(item)))
    : undefined;
  function place(piece: ServiceSlot, index: number) {
    if (
      solved ||
      paused ||
      placed.includes(piece) ||
      placed.includes(slots[index])
    )
      return;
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
      data-chart={chart || undefined}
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
          const prompt = ordered ? String(index + 1) : slot.clue;
          const label = filled
            ? [prompt, slot.name].filter(Boolean).join(", ")
            : (prompt ?? `סמל דרגה ${index + 1}`);
          // Reading the name of an unlabelled insignia would give away the answer.
          const preview = filled
            ? () => reader.speakText(slot.name)
            : ordered
              ? () => reader.speakReading(spokenNumber(index + 1))
              : slot.clue
                ? () => reader.speakText(slot.clue!)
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
                wrong={wrong === index}
                disabled={paused}
                submitsOnTap={!!selected && !filled}
                onPreview={preview}
                onSelect={() => {
                  if (!filled && selected) place(selected, index);
                }}
              >
                {ordered ? (
                  <span className={styles.step}>{index + 1}</span>
                ) : slot.art ? (
                  <ArtImage stem={slot.art} className={styles.badge} eager />
                ) : (
                  <span className={styles.clue}>{text(slot.clue!)}</span>
                )}
                <span className={styles.answer}>
                  {filled ? (
                    <>
                      {ordered && slot.art && (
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
                label={item.name}
                className={styles.piece}
                selected={selected === item}
                pressed={selected === item}
                disabled={paused || solved}
                submitsOnTap={false}
                onPreview={() => reader.speakText(item.name)}
                onSelect={() => {
                  setWrong(undefined);
                  select(selected === item ? undefined : item);
                }}
                dragPiece={drag((target) => place(item, Number(target)))}
              >
                {ordered && item.art && (
                  <ArtImage stem={item.art} className={styles.badge} eager />
                )}
                {text(item.name)}
              </ChoiceButton>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
