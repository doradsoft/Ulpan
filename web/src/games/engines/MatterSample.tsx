import samples from "../../../public/generated/data/samples.json";
import "./matter.css";

const specimens: Record<string, { image: string; description: string }> =
  samples;

export function SampleContext() {
  return (
    <span className="sample-context" dir="rtl">
      דוגמה ב־<bdi dir="ltr">20 °C</bdi> בלחץ של אטמוספרה אחת
    </span>
  );
}

interface SampleProps {
  name: string;
  symbol: string;
  number?: number;
  reveal?: boolean;
}

export function MatterSample({
  name,
  symbol,
  number,
  reveal = true,
}: SampleProps) {
  // Keep both the image and its accessible description out of an unanswered state card.
  const sample = reveal ? specimens[symbol] : null;
  return (
    <span className="matter-sample" dir="rtl" data-symbol={symbol}>
      {sample && (
        <img
          src={`/generated/${sample.image}`}
          draggable={false}
          alt={sample.description}
          title={sample.description}
        />
      )}
      <span className="sample-label">
        <bdi dir="ltr" className="sample-formula">
          {number !== undefined && <small>{number}</small>}
          {symbol}
        </bdi>
        <strong>{name}</strong>
      </span>
    </span>
  );
}
