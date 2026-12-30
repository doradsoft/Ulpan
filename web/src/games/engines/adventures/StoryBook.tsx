import { ArtImage } from "@/components/ArtImage";
import { useState } from "react";
import { ChoiceButton } from "../ChoiceButton";
import { drag } from "../drag";
import { type Activity, Prompt } from "./Prompt";
import { type Scene, storyMatches } from "./deal";

export function StoryBook(game: Activity<"story">) {
  const {
    board: { story, options, tiles },
    pack,
    reader,
    solved,
    level,
    submitAnswer,
  } = game;
  const [ordering, setOrdering] = useState(false);
  const [order, setOrder] = useState<string[]>([]);
  const [mistake, setMistake] = useState<string>();
  const read = (scene: Scene) => reader.speakLanguage(scene.text, pack);
  function choose(scene: Scene) {
    if (solved || order.includes(scene.item)) return;
    reader.speakSelection(pack, scene.he, ordering ? scene.text : undefined);
    setMistake(undefined);
    if (ordering) {
      const next = [...order, scene.item];
      setOrder(next);
      if (storyMatches(story, next)) submitAnswer(true);
    } else if (scene.item !== story.answer) {
      setMistake(scene.item);
      submitAnswer(false);
    } else if (level === 1) {
      submitAnswer(true);
    } else {
      submitAnswer(true, { partial: true });
      setOrdering(true);
    }
  }
  const check = () => {
    const correct = storyMatches(story, order);
    setMistake(correct ? undefined : "order");
    submitAnswer(correct);
  };

  return (
    <>
      <div className="story-book">
        <strong className="story-title" lang={pack.locale} dir="ltr">
          {story.title}
        </strong>
        <Prompt game={game} ordering={ordering} />
      </div>
      {ordering && (
        <div
          className="story-strip"
          data-testid="story-strip"
          data-wrong={mistake === "order"}
          data-solved={solved}
          dir="ltr"
        >
          {story.scenes.map((_, i) => {
            const picked = tiles.find((scene) => scene.item === order[i]);
            return (
              <div
                key={i}
                data-destination={
                  !solved && i === order.length ? "next" : undefined
                }
              >
                <button
                  type="button"
                  data-testid={`story-slot-${i}`}
                  disabled={!picked}
                  aria-label={picked ? picked.he : `תמונה ${i + 1}`}
                  onClick={() => picked && read(picked)}
                >
                  {picked && <ArtImage stem={picked.art} />}
                  <span>{i + 1}</span>
                </button>
              </div>
            );
          })}
        </div>
      )}
      <div className="story-cards" dir="ltr" data-ordering={ordering}>
        {(ordering ? tiles : options).map((scene) => {
          const used = order.includes(scene.item);
          return (
            <ChoiceButton
              key={scene.item}
              label={scene.he}
              testId={`story-card-${scene.item}`}
              dragPiece={
                ordering && !solved && !used
                  ? drag(() => choose(scene), "img")
                  : undefined
              }
              onSelect={() => choose(scene)}
              onPreview={() => read(scene)}
              disabled={solved || used}
              wrong={!ordering && mistake === scene.item}
              correct={!ordering && solved && scene.item === story.answer}
            >
              <ArtImage stem={scene.art} />
            </ChoiceButton>
          );
        })}
      </div>
      {ordering && (
        <div className="adventure-actions">
          <button
            type="button"
            className="chip-btn"
            disabled={solved || !order.length}
            data-testid="story-undo"
            onClick={() => {
              setOrder(order.slice(0, -1));
              setMistake(undefined);
            }}
          >
            ביטול תמונה
          </button>
          <button
            type="button"
            className="chip-btn chip-btn--active"
            disabled={solved || order.length < story.scenes.length}
            data-testid="story-check"
            onClick={check}
          >
            בדיקה
          </button>
        </div>
      )}
    </>
  );
}
