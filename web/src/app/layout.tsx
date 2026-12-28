import { SITE_URL } from "@/core/seo";
import { UlpanSessionProvider } from "@/core/sessionContext";
import type { Metadata, Viewport } from "next";
import { alHeperek } from "./fonts";
import "./globals.css";

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  viewportFit: "cover",
  themeColor: "#126558",
};

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: { default: "אולפן", template: "%s | אולפן" },
  applicationName: "אולפן",
  manifest: "/manifest.webmanifest",
  icons: {
    icon: "/generated/icons/icon-192.png",
    apple: "/generated/icons/apple-touch-icon.png",
  },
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
      className={alHeperek.variable}
      suppressHydrationWarning
    >
      <head>
        <link rel="privacy-policy" href="/privacy/" />
      </head>
      <body>
        <UlpanSessionProvider>
          <div className="ulpan-shell">{children}</div>
        </UlpanSessionProvider>
      </body>
    </html>
  );
}
