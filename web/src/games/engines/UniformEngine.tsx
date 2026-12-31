"use client";

import { ArtImage } from "@/components/ArtImage";
import { SpokenText } from "@/components/SpokenText";
import { DealHistory } from "@/core/dealHistory";
import type { GameEngineProps } from "@/games/types";
import { type CSSProperties, useEffect, useMemo, useState } from "react";
import { ChoiceButton } from "./ChoiceButton";
import styles from "./Uniform.module.css";
import { drag } from "./drag";
import type { Service } from "./services";
import {
  type Spot,
  type Uniform,
  type UniformRound,
  completes,
  dealUniform,
  uniformSets,
} from "./uniforms";

const percent = (part: number) => `${part * 100}%`;
const placeStyle = ([x, y, width, height, turn]: Spot): CSSProperties => ({
  left: percent(x),
  top: percent(y),
  width: percent(width),
  height: percent(height),
  transform: `translate(-50%, -50%) rotate(${turn}deg)`,
});

export default function UniformEngine(
  props: GameEngineProps & { service: Service },
) {
  const { card, level, dealNonce, stage, service } = props;
  const key = `${card.id}:${level}`;
  const rounds = useMemo(() => {
    // Both levels share the cycles, so a set or a unit comes back after all the others.
    const [set] = DealHistory.pickSubjects(
      card.id,
      uniformSets(service, level),
      (set) => set.name,
      1,
    );
    const [kit] = DealHistory.pickSubjects(
      `${card.id}:kits`,
      service.uniform!.kits,
      (kit) => kit.name,
      1,
    );
    return DealHistory.dealFresh(
      key,
      (deal) => JSON.stringify(deal.map((round) => round.items)),
      () => dealUniform(service, level, Math.random, set, kit),
    );
  }, [key, card.id, service, level, dealNonce]);
  return (
    <UniformBoard
      {...props}
      key={`${key}:${dealNonce}:${stage}`}
      round={rounds[stage]}
      total={rounds.length}
      uniform={service.uniform!}
    />
  );
}

function UniformBoard({
  round,
  total,
  uniform,
  configureStage,
  solved,
  paused,
  submitAnswer,
  hintActive,
  dismissHint,
  reader,
}: GameEngineProps & {
  round: UniformRound;
  total: number;
  uniform: Uniform;
}) {
  const { kind, question, figures, items } = round;
  const places = kind === "places";
  const view = uniform.views[round.view];
  const [placed, setPlaced] = useState<number[]>([]);
  const [selected, select] = useState<number>();
  const [target, setTarget] = useState<number>();
  const [wrong, setWrong] = useState<number>();
  useEffect(() => {
    configureStage({
      total,
      question,
      source: places
        ? "גררו כל דבר למקומו על המדים, או געו בו ואז במקום"
        : "גררו כל דבר למי שעונד אותו, או געו בשניהם",
      hasHint: true,
      foundation: places,
    });
  }, [configureStage, total, question, places]);

  const waiting = items.findIndex(
    (item, i) => item.home !== undefined && !placed.includes(i),
  );
  const hinted = !hintActive
    ? undefined
    : selected !== undefined && items[selected].home !== undefined
      ? selected
      : waiting;

  function place(index: number, home: number) {
    if (solved || paused || placed.includes(index)) return;
    setTarget(undefined);
    if (items[index].home !== home) {
      select(index);
      setWrong(home);
      submitAnswer(false);
      return;
    }
    dismissHint();
    select(undefined);
    setWrong(undefined);
    const next = [...placed, index];
    setPlaced(next);
    const { label } = items[index];
    const name = figures[places ? 0 : home].name ?? label;
    if (completes(round, next)) submitAnswer(true, { completionSpeech: name });
    else {
      submitAnswer(true, { partial: true });
      reader.speakText(name);
    }
  }
  function tapTarget(home: number, name?: string) {
    if (selected !== undefined) return place(selected, home);
    setTarget(target === home ? undefined : home);
    if (name) reader.speakText(name);
  }
  const text = (name: string) => (
    <SpokenText text={name} highlight={reader.highlightFor(name)} />
  );

  function scene(figure: number) {
    const { art, worn } = figures[figure];
    const mine = items
      .map((item, i) => ({ ...item, i }))
      .filter(({ home }) => home !== undefined && (places || home === figure));
    const [x, y, width, height] = view;
    return (
      <span
        className={styles.scene}
        style={
          {
            "--ratio": (width * 400) / (height * 440),
          } as CSSProperties
        }
      >
        <span
          className={styles.whole}
          style={{
            width: percent(1 / width),
            height: percent(1 / height),
            left: percent(-x / width),
            top: percent(-y / height),
          }}
          data-drop-tolerance={places ? 0.7 : undefined}
        >
          <ArtImage stem={art} className={styles.person} eager />
          {worn && (
            <span
              className={styles.worn}
              style={placeStyle(uniform.spots[worn.spot][0])}
            >
              <ArtImage stem={worn.art} eager />
            </span>
          )}
          {mine.map(({ spot, art, label, i }, order) =>
            uniform.spots[spot].map((at, side) => {
              const done = placed.includes(i);
              if (done)
                return (
                  <span
                    key={`${label}-${side}`}
                    className={styles.worn}
                    data-worn={side ? undefined : label}
                    style={placeStyle(at)}
                  >
                    <ArtImage stem={art} eager />
                  </span>
                );
              const hint = hinted === i || undefined;
              return places ? (
                <button
                  key={`${label}-${side}`}
                  type="button"
                  className={styles.place}
                  data-testid={side ? undefined : `uniform-place-${i}`}
                  data-destination={i}
                  data-hint={hint}
                  data-selected={target === i || undefined}
                  data-wrong={wrong === i || undefined}
                  aria-label={`מקום ${order + 1}`}
                  aria-hidden={side ? true : undefined}
                  tabIndex={side ? -1 : undefined}
                  disabled={paused}
                  style={placeStyle(at)}
                  onClick={() => tapTarget(i)}
                />
              ) : (
                <span
                  key={`${label}-${side}`}
                  className={styles.place}
                  data-hint={hint}
                  style={placeStyle(at)}
                />
              );
            }),
          )}
        </span>
      </span>
    );
  }

  return (
    <div
      className={styles.board}
      data-testid="uniform-board"
      data-kind={kind}
      data-drop-board
    >
      <div className={styles.figures}>
        {figures.map(({ name, art }, i) => {
          if (places)
            return (
              <div key={art} className={styles.stand}>
                {scene(i)}
              </div>
            );
          const dressed = items.every(
            (item, k) => item.home !== i || placed.includes(k),
          );
          return (
            <ChoiceButton
              key={art}
              className={styles.stand}
              label={name ?? "החייל"}
              testId={`uniform-figure-${i}`}
              destination={dressed ? undefined : String(i)}
              correct={dressed}
              selected={target === i}
              wrong={wrong === i}
              disabled={paused}
              submitsOnTap={selected !== undefined && !dressed}
              onPreview={() => name && reader.speakText(name)}
              onSelect={() =>
                dressed ? name && reader.speakText(name) : tapTarget(i, name)
              }
            >
              {scene(i)}
              {name && <span className={styles.name}>{text(name)}</span>}
            </ChoiceButton>
          );
        })}
      </div>
      <div
        className={styles.tray}
        style={
          {
            // Small insignia need wide cards. Only the first stage has a large figure and no room for two rows.
            "--columns": places ? items.length : Math.min(items.length, 3),
            "--wide": items.length,
          } as CSSProperties
        }
      >
        {items.map((item, i) => (
          <div key={item.art} data-hint={hinted === i || undefined}>
            {!placed.includes(i) && (
              <ChoiceButton
                label={item.label}
                className={styles.piece}
                selected={selected === i}
                pressed={selected === i}
                disabled={paused || solved}
                submitsOnTap={target !== undefined}
                onPreview={() => reader.speakText(item.label)}
                onSelect={() => {
                  if (target !== undefined) return place(i, target);
                  setWrong(undefined);
                  select(selected === i ? undefined : i);
                  reader.speakText(item.label);
                }}
                dragPiece={drag(
                  (home) => reader.drop(() => place(i, Number(home))),
                  "img",
                  () => reader.lift(item.label),
                )}
              >
                <ArtImage stem={item.art} eager />
                {places && text(item.label)}
              </ChoiceButton>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
