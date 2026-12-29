import { ArtImage } from "@/components/ArtImage";
import { useState } from "react";
import { ChoiceButton } from "../ChoiceButton";
import { drag } from "../drag";
import { type Activity, Prompt } from "./Prompt";
import { type Word, basketMatches } from "./deal";

export function Shop(game: Activity<"shop">) {
  const {
    board: { tray, lines },
    pack,
    reader,
    solved,
    level,
    submitAnswer,
  } = game;
  const [basket, setBasket] = useState<string[]>([]);
  // Leave space for an extra item even when the requested quantities are maximal.
  const full = basket.length >= lines.length * (level + 1) + 1;
  const [miss, setMiss] = useState(false);
  const change = (contents: string[]) => {
    setMiss(false);
    setBasket(contents);
  };
  const add = (word: Word) => {
    if (solved || full) return;
    reader.speakSelection(pack, word.he, word.text);
    change([...basket, word.id]);
  };
  const serve = () => {
    const correct = basketMatches(lines, basket);
    setMiss(!correct);
    submitAnswer(correct);
  };

  return (
    <>
      <div className="shop-customer">
        <ArtImage stem="lang_customer" className="shop-child" eager />
        <div className="shop-request">
          <Prompt game={game} />
          <div className="shop-clarify" dir="ltr" lang={pack.locale}>
            {(["which", "howMany"] as const).map((key) => {
              const label = key === "which" ? "Which item?" : "How many?";
              return (
                <ChoiceButton
                  key={key}
                  label={label}
                  testId={`shop-${key}`}
                  disabled={!reader.soundOn || solved}
                  onSelect={() =>
                    reader.speakLanguage(
                      label,
                      pack,
                      lines.map((line) => line[key]),
                    )
                  }
                  onPreview={() => reader.speakLanguage(label, pack)}
                />
              );
            })}
          </div>
        </div>
      </div>
      <div className="shop-shelf" dir="ltr">
        {tray.map((word) => (
          <ChoiceButton
            key={word.id}
            label={word.he}
            testId={`shop-product-${word.id}`}
            disabled={solved || full}
            dragPiece={drag(() => add(word), "img")}
            onSelect={() => add(word)}
            onPreview={() => reader.speakLanguage(word.text, pack)}
          >
            <ArtImage stem={word.art} />
          </ChoiceButton>
        ))}
      </div>
      <div
        className="shop-basket"
        data-testid="shop-basket"
        data-destination={solved || full ? undefined : "basket"}
        data-wrong={miss}
        data-solved={solved}
        aria-live="polite"
      >
        <div className="shop-count">
          <svg
            viewBox="0 0 40 40"
            aria-hidden="true"
            stroke="currentColor"
            fill="none"
            strokeWidth="3"
            strokeLinejoin="round"
            strokeLinecap="round"
          >
            <path d="M8 17L16 5 M32 17L24 5 M4 19L9 34H31L36 19Z M2 17H38 M15 23L16 29 M25 23L24 29" />
          </svg>
          בסל
        </div>
        {basket.length === 0 && <span>הסל ריק</span>}
        {tray.map((word) => {
          const count = basket.filter((id) => id === word.id).length;
          return (
            count > 0 && (
              <button
                key={word.id}
                type="button"
                className="shop-group"
                aria-label={`${word.he} × ${count}`}
                data-testid={`shop-group-${word.id}`}
                onClick={() => reader.speakLanguage(word.text, pack)}
              >
                <ArtImage stem={word.art} />
                <strong dir="ltr">×{count}</strong>
              </button>
            )
          );
        })}
      </div>
      <div className="adventure-actions">
        <button
          type="button"
          className="chip-btn"
          disabled={solved || !basket.length}
          data-testid="shop-undo"
          onClick={() => change(basket.slice(0, -1))}
        >
          ביטול פריט
        </button>
        <button
          type="button"
          className="chip-btn"
          disabled={solved || !basket.length}
          data-testid="shop-clear"
          onClick={() => change([])}
        >
          ריקון הסל
        </button>
        <button
          type="button"
          className="chip-btn chip-btn--active"
          disabled={solved || !basket.length}
          data-testid="shop-serve"
          onClick={serve}
        >
          הגשה
        </button>
      </div>
    </>
  );
}
