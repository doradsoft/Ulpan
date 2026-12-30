export type FlipAxis = "horizontal" | "vertical";

// Positive travel advances a leaf. A Hebrew page moves right, a month moves up.
export function turnDistance(axis: FlipAxis, dx: number, dy: number) {
  const [travel, across] = axis === "vertical" ? [-dy, dx] : [dx, dy];
  return Math.abs(travel) > Math.abs(across) ? travel : 0;
}

export function pageAfterDrag(
  page: number,
  pageCount: number,
  dx: number,
  dy: number,
  axis: FlipAxis = "horizontal",
): number {
  const travel = turnDistance(axis, dx, dy);
  if (Math.abs(travel) < 36) return page;
  const target = page + Math.sign(travel);
  return target >= 0 && target < pageCount ? target : page;
}
