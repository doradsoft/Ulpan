import { UlpanSessionProvider } from "@/core/sessionContext";
import type { Metadata, Viewport } from "next";
import { bodyFont, headingFont } from "./fonts";
import "./globals.css";

const SITE_URL = process.env.NEXT_PUBLIC_SITE_URL || "https://ulpan.dorad.fyi";

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  viewportFit: "cover",
  themeColor: "#126558",
};

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: {
    default: "אולפן · Ulpan — משחקי למידה בעברית",
    template: "%s | אולפן · Ulpan",
  },
  applicationName: "אולפן · Ulpan",
  description:
    "משחקי למידה בעברית עם קריינות מקומית: תורה, פרשת שבוע, עברית, חשבון, הנדסה, מדעים, אנטומיה וגאוגרפיה — ללא חשבון, ללא פרסומות וללא מעקב.",
  manifest: "/manifest.webmanifest",
  icons: {
    icon: "/generated/icons/icon-192.png",
    apple: "/generated/icons/apple-touch-icon.png",
  },
  openGraph: {
    type: "website",
    locale: "he_IL",
    siteName: "אולפן · Ulpan",
    title: "אולפן · Ulpan — משחקי למידה בעברית",
    description:
      "משחקי למידה בעברית לילדים ולנוער עם קריינות מקומית במכשיר, ללא פרסומות וללא מעקב.",
    images: ["/generated/art/landscape.webp"],
  },
};

const siteJsonLd = {
  "@context": "https://schema.org",
  "@type": "EducationalApplication",
  name: "אולפן · Ulpan",
  inLanguage: "he",
  applicationCategory: "EducationalApplication",
  operatingSystem: "Web, Android, iOS",
  offers: { "@type": "Offer", price: "0", priceCurrency: "ILS" },
  author: { "@type": "Organization", name: "DoradSoft" },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="he"
      dir="rtl"
      className={`${headingFont.variable} ${bodyFont.variable}`}
      suppressHydrationWarning
    >
      <head>
        <link rel="privacy-policy" href="/privacy/" />
        <script
          type="application/ld+json"
          // biome-ignore lint/security/noDangerouslySetInnerHtml: deterministic static JSON-LD
          dangerouslySetInnerHTML={{ __html: JSON.stringify(siteJsonLd) }}
        />
      </head>
      <body>
        <UlpanSessionProvider>
          <div className="ulpan-shell">{children}</div>
        </UlpanSessionProvider>
      </body>
    </html>
  );
}
