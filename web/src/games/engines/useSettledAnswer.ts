import { useEffect, useRef } from "react";

// Mirror native OnRest. Timer ownership belongs to this board and this value,
// not the identity of the render callback. Ignore the initially dealt value.
export function useSettledAnswer(
  board: unknown,
  value: number,
  correct: boolean,
  accept: () => void,
) {
  const latest = useRef(accept);
  const last = useRef({ board, value });
  useEffect(() => {
    latest.current = accept;
  });
  useEffect(() => {
    const changed =
      last.current.board === board && last.current.value !== value;
    last.current = { board, value };
    if (!correct || !changed) return;
    const timer = setTimeout(() => latest.current(), 900);
    return () => clearTimeout(timer);
  }, [board, value, correct]);
}
