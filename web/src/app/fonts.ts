import localFont from "next/font/local";

export const headingFont = localFont({
  src: "../../public/generated/fonts/frankruhllibre.ttf",
  variable: "--font-heading",
  display: "swap",
});

export const bodyFont = localFont({
  src: "../../public/generated/fonts/assistant.ttf",
  variable: "--font-body",
  display: "swap",
});
