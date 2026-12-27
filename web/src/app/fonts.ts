import localFont from "next/font/local";

/** Al HaPerek, the lettering of Bible On Site. tools/heperek_font.py brings new releases. */
export const alHeperek = localFont({
  src: [
    { path: "./fonts/AlHeperekUI-Regular.woff2", weight: "400" },
    { path: "./fonts/AlHeperekUI-SemiBold.woff2", weight: "600" },
    { path: "./fonts/AlHeperekUI-Bold.woff2", weight: "700" },
  ],
  variable: "--font-hebrew",
  display: "swap",
});
