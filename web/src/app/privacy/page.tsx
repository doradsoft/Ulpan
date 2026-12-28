import { pageMetadata } from "@/core/seo";
import { getServerPrivacySections } from "@/core/serverData";
import Link from "next/link";

export const metadata = pageMetadata({
  title: "מדיניות פרטיות ותנאי שימוש",
  description:
    "מדיניות הפרטיות, תנאי השימוש והסתייגויות האחריות של אולפן מבית DoradSoft.",
  path: "/privacy/",
});

export default function PrivacyPage() {
  const sections = getServerPrivacySections();
  return (
    <main
      className="home-container selectable-prose"
      style={{ maxWidth: 720, paddingBlock: 16 }}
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
          <div>
            <strong>אולפן · Ulpan</strong>
            <h1
              style={{
                margin: "2px 0 0",
                fontSize: "clamp(1.6rem, 5vw, 2.2rem)",
              }}
            >
              מדיניות פרטיות ותנאי שימוש
            </h1>
          </div>
        </div>
        <Link href="/" className="chip-btn">
          חזרה לבית
        </Link>
      </header>

      {sections.map((sec, idx) => (
        <section
          key={`${sec.heading}-${idx}`}
          style={{
            background: idx === 0 && !sec.heading ? "#e1f0e9" : "#ffffff",
            padding: "14px 18px",
            borderRadius: 16,
            border: "1px solid var(--border-warm)",
          }}
        >
          {sec.heading && (
            <h2
              style={{
                margin: "0 0 8px",
                color: "var(--teal)",
                fontSize: "1.3rem",
              }}
            >
              {sec.heading}
            </h2>
          )}
          {sec.paragraphs.map((p, i) => (
            <p
              key={i}
              style={{ margin: "0 0 8px", lineHeight: 1.7 }}
              // biome-ignore lint/security/noDangerouslySetInnerHtml: built from docs/index.html
              dangerouslySetInnerHTML={{ __html: p }}
            />
          ))}
        </section>
      ))}
    </main>
  );
}
