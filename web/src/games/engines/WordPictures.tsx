import { ArtImage } from "@/components/ArtImage";
import { wordPictures } from "@/core/wordArt";
import "./wordPictures.css";

export function WordPictures({ text }: { text: string }) {
  const stems = wordPictures(text);
  if (stems.length === 0) return null;
  return (
    <span
      className="word-pictures"
      data-testid="word-pictures"
      aria-hidden="true"
    >
      {stems.map((stem) => (
        <ArtImage key={stem} stem={stem} eager />
      ))}
    </span>
  );
}

/** Rows of five, starting on the right like the Hebrew story. */
export function ObjectCounters({
  stem,
  result,
  start = result,
}: { stem: string; result: number; start?: number }) {
  const count = Math.max(start, result);
  return (
    <span
      className="story-counters"
      data-testid="story-counters"
      dir="rtl"
      aria-hidden="true"
      style={{
        gridTemplateColumns: `repeat(${Math.min(count, 5)}, minmax(0, var(--counter-size)))`,
      }}
    >
      {Array.from({ length: count }, (_, i) => (
        <span
          key={i}
          data-change={
            i >= result ? "removed" : i >= start ? "added" : undefined
          }
        >
          <ArtImage stem={stem} eager />
        </span>
      ))}
    </span>
  );
}
