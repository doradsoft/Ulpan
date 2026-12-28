// Physical pointer coordinates. In a Hebrew book the next leaf turns to the right.
export function pageAfterDrag(
  page: number,
  pageCount: number,
  dx: number,
  dy: number,
): number {
  if (Math.abs(dx) < 36 || Math.abs(dx) <= Math.abs(dy)) return page;
  const target = page + Math.sign(dx);
  return target >= 0 && target < pageCount ? target : page;
}
