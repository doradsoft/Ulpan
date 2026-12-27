import type { MetadataRoute } from "next";

export const dynamic = "force-static";

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "אולפן · Ulpan",
    short_name: "אולפן",
    description:
      "משחקי למידה בעברית עם קריינות מקומית במכשיר, ללא חשבון וללא פרסומות.",
    start_url: "/",
    display: "standalone",
    dir: "rtl",
    lang: "he",
    background_color: "#fffaf1",
    theme_color: "#126558",
    icons: [
      {
        src: "/generated/icons/icon-192.png",
        sizes: "192x192",
        type: "image/png",
      },
      {
        src: "/generated/icons/icon-512.png",
        sizes: "512x512",
        type: "image/png",
      },
      {
        src: "/generated/icons/icon-maskable-512.png",
        sizes: "512x512",
        type: "image/png",
        purpose: "maskable",
      },
    ],
  };
}
