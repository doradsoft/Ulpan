import { pageMetadata } from "@/core/seo";
import { getServerCreditsData } from "@/core/serverData";
import Link from "next/link";

export const metadata = pageMetadata({
  title: "מקורות וקריינות",
  description:
    "מקורות התוכן, האיורים, הרישיונות ומודל הקריינות העברי של אולפן.",
  path: "/credits/",
});

export default function CreditsPage() {
  const sections = getServerCreditsData();
  return (
    <main
      className="home-container selectable-prose"
      style={{ maxWidth: 820, paddingBlock: 16 }}
    >
      <header
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          gap: 12,
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <img src="/generated/art/ulpan.webp" alt="" width={56} height={56} />
          <h1 style={{ margin: 0, fontSize: "clamp(1.6rem, 5vw, 2.2rem)" }}>
            מקורות וקריינות
          </h1>
        </div>
        <Link href="/" className="chip-btn">
          חזרה לבית
        </Link>
      </header>
      {sections.map((sec, idx) => (
        <section
          key={`${sec.title}-${idx}`}
          style={{
            background: "#ffffff",
            padding: 16,
            borderRadius: 16,
            border: "1px solid var(--border-warm)",
          }}
        >
          <h2
            style={{
              margin: "0 0 8px",
              color: "var(--teal)",
              fontSize: "1.22rem",
            }}
          >
            {sec.title}
          </h2>
          <pre
            style={{
              whiteSpace: "pre-wrap",
              fontFamily: "inherit",
              fontSize: "0.96rem",
              lineHeight: 1.55,
              margin: 0,
            }}
          >
            {sec.text}
          </pre>
        </section>
      ))}
    </main>
  );
}
