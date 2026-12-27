import { numericGuide } from "./thermal";
import "./numericGuide.css";

export function NumericGuide({
  value,
  target,
}: { value: number | null; target: number }) {
  const guide = numericGuide(value, target);
  if (!guide) return null;
  return (
    <span
      className="numeric-guide"
      dir="rtl"
      data-testid="numeric-guide"
      role="status"
    >
      <span role="img" aria-label={guide.action}>
        {guide.arrow}
      </span>{" "}
      {guide.label}
    </span>
  );
}
