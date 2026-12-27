import os from "node:os";
import { PHASE_PRODUCTION_BUILD } from "next/constants.js";

/** @type {import('next').NextConfig} */
const baseConfig = {
  output: "export",
  trailingSlash: true,
  reactStrictMode: true,
  poweredByHeader: false,
  // Coverage runs need them. postbuild.mjs moves them out of the published site.
  productionBrowserSourceMaps: process.env.COVERAGE === "1",
  images: {
    unoptimized: true,
  },
  // Keep browser-only Web Worker WASM inference runtime external to SSR/SSG
  // (same pattern as bible-on-site #3259 so parent pages stay pure SSG for SEO).
  serverExternalPackages: ["onnxruntime-web"],
};

export default function config(phase) {
  if (phase !== PHASE_PRODUCTION_BUILD) {
    return baseConfig;
  }
  return {
    ...baseConfig,
    experimental: {
      ...(process.platform === "win32"
        ? { staticGenerationMaxConcurrency: 1 }
        : {}),
      cpus: Math.max(1, Math.min(4, os.availableParallelism())),
    },
  };
}
