# Ulpan Web Platform Plan (3rd Platform)

The website exports all 136 games, 39 topics and 28 series in the shared catalog. The [specification](../spec.md) defines the player experience. The original planning estimates below describe earlier snapshots.

## Verify the website

From the repository root run `python tools/spec_sync.py`. In `web/`, run `bun install --frozen-lockfile`, `bun run build`, `bun x biome check src tests`, `bun test tests/unit` and `bun x playwright test`. Install Chromium with `bun x playwright install chromium` on a new machine. The build exports Android artwork, the Hebrew speech model, and shared lesson banks, including the Swift data read by `tools/web_words.py` and `tools/web_world.py`.

Every catalog ID must have a registered engine and appear in a home row or series. The browser suite waits for the game's question and its board, checks phone and tablet sizes, and exercises scoring, hints and navigation on representative boards. A launch check alone does not validate every stage. For manual checks use `bun run dev`. To check offline behavior use the built export with `node tests/e2e/serve-out.mjs` on port 3140.

---

## 1. Executive Summary & Non-Negotiable Product Invariants

Ulpan (**אולפן**) already ships two native clients — Android (phones, tablets, and Google Play Games on PC) and iOS (iPhone, iPhone Duo, and iPad) — governed by a single product contract in [`spec.md`](../spec.md) and verified by [`tools/spec_sync.py`](../tools/spec_sync.py). Adding a **Web platform** expands Ulpan to Chromebooks, Windows/macOS/Linux browsers, school computer labs, tablets, foldables, and phones without requiring app store downloads.

The Web platform **must** preserve every product invariant defined in [`AGENTS.md`](../AGENTS.md) and [`spec.md`](../spec.md):

1. **Torah & Rabbinic Accuracy:** Strictly Orthodox Judaism (`תורה שבכתב` and `תורה שבעל פה`), verified against primary sources, preserving all period/custom/opinion qualifications, illustration details (e.g., `ברכת כהנים` finger spacing and hand elevation), Hebrew vocalization/spelling, and contextual IPA pronunciation. No slogans in the UI.
2. **Zero Accounts, Zero Ads, Zero Tracking, One Third-Party Runtime Call:**
   - The only outside service is Google Analytics, for the anonymous events under Play counts in `spec.md`. Google's tag runs without cookies or stored identifiers, with ads and Google signals off, and only in builds with `NEXT_PUBLIC_GA_ID` opened at `ulpan.games`. Local and preview copies send nothing. No sign-in, cookies, error-reporting beacons, or third-party CDNs (including **no Google Fonts CDN** — serve bundled `Assistant` and `Frank Ruhl Libre` self-hosted).
   - Local multiplayer player names in `MEMORY` stay strictly in memory (never written to `localStorage`, `sessionStorage`, `IndexedDB`, or URLs), matching `spec.md`.
3. **Offline-First After First Visit (PWA):**
   - Once visited/cached, all gameplay, Hebrew calendar/parasha calculations, `study.json` units, fonts, artwork, sound effects, and local Hebrew voice synthesis (`noa.onnx`) work completely offline.
4. **Right-to-Left + Physical Orientation Invariant:**
   - Document root is `<html lang="he" dir="rtl">`.
   - Arithmetic expressions, fractions, chemical symbols, signed temperatures (`°C`), IUPAC periodic table groups, clock dials, compass roses, maps (`REFUGE`, `TOUR`, `TEMPLE`, `CONTINENTS`, `CAPITALS`), photographs, anatomy diagrams, articulation side-profile, circuits, and logic gates **always** remain in physical LTR/true spatial orientation (`dir="ltr"` / physical top-left coordinates).
5. **Visual Identity & Accessibility Parity:**
   - Warm paper (`#FFFAF1`), deep ink (`#133F39`), deep teal (`#126558`), pastel card surfaces, `Frank Ruhl Libre` headings, `Assistant` body, dark lettering free of text-shadows, 40–48 px touch targets, full keyboard & screen-reader (ARIA) support, and zero layout shift during syllable/word read-along highlighting.
6. **Backward-Compatible Legal/Privacy URL Continuity:**
   - [`docs/index.html`](../docs/index.html) is currently served via GitHub Pages at `https://doradsoft.github.io/Ulpan/` and linked from Google Play, App Store, and `README.md` as the Hebrew Privacy Policy & Terms of Use. Adding the website **must never break** existing privacy-policy links (detailed in Section 6).

---

## 2. Baseline Codebase & Asset Audit (`a8ebf39`)

Before choosing a stack or delivery order, we audited the exact current repository footprint:

### 2.1 Code & Curriculum Footprint

| Metric | Current Count / Size | Source of Truth |
| --- | --- | --- |
| Lessons (Games) | **113** | [`spec.md`](../spec.md) (`Lesson catalog`) |
| Topics (Subcategories) | **36** (including 4 planned `לימוד שפות` topics) | [`spec.md`](../spec.md) (`Topics`) |
| Home Series Groups | **22** | [`spec.md`](../spec.md) (`Series`) |
| In-Game Study Units (`לימוד`) | **48** games | [`study.json`](../android/app/src/main/assets/study.json) + `StudyUnit.kt` |
| Android Main Source | **154** `.kt` files (**22,152** lines) across 31 feature packages | `android/app/src/main/java/com/doradsoft/ulpan/` |
| iOS Main Source | **61** `.swift` files (**13,446** lines) across 7 screen folders | `ios/Ulpan/` |

### 2.2 Lesson Distribution by Screen Family

| Screen Family (`spec.md`) | Game Count | Share of Catalog | Core Reusable Mechanics |
| --- | ---: | ---: | --- |
| `Quiz` | **36** | 31.9% | Single data-driven TSV/JSON multiple-choice & visual quiz engine |
| `Math` | **27** | 23.9% | Moving Shelves (7), Line Matching (5), Number Logic (4), Story Problems (3), Fractions Bespoke (3), Sequences (2), Addition (1), Clock (1), Mark Angles (1) |
| `Visual` | **26** | 23.0% | Visual Patterns (6), Anatomy Cutouts (5), Paintings (4: Difference/Hidden/Jigsaw/Memory), Drop Boards (3), Placement Boards (3), Line Matching (2), Gate/Temple Tour (2), Size Compare (1) |
| `Science` | **12** | 10.6% | Classification Drop Board (7), Elements Placement (1), Paint Mixing (1), Fluid Temperature Slider (1), Low-Voltage Circuit (1), Logic Gates (1) |
| `Hebrew` | **6** | 5.3% | Typing w/ Prefix Lock (1), Trace Handwriting (1), Niqqud Draw (1), Niqqud Words (1), Niqqud Line Match (1), Articulation Pins (1) |
| `Sacred` | **5** | 4.4% | Sanctity 10-ring + Map + Tour (1), Camps (1), Tribes (1), First Zion & Chief Rabbis Timelines (2) |
| `Continents` | **1** | 0.9% | 3-slot country-to-continent drag/tap sorting board |
| **Total** | **113** | **100%** | **~19 reusable interaction engines** cover all 113 games |

> **Key Leverage Finding:** All 113 games collapse into **~19 reusable UI/game engines**. Building the shared shell + **Quiz** engine alone unlocks **36 games (31.9%)** immediately; adding **Line Matching** (8 games), **Drop/Classification** (10 games), **Moving Shelves** (7 games), and **Patterns** (6 games) brings coverage to **67 games (59.3%)** from just 5 engines.

### 2.3 Asset & Runtime Payload Budget

| Asset Group | Location | File Count | Raw Size | Web Delivery Implication |
| --- | --- | ---: | ---: | --- |
| Local Hebrew Neural Voice | `assets/noa.onnx` + `noa.json` | 2 | **19.86 MB** | Must **never** block First Contentful Paint; stream in background & persist in Cache API / IndexedDB |
| Pre-rendered Common Prompts | `android/app/src/main/noa-prompts.zip` | 1 archive | **2.57 MB** | Valuable for instant speech before `noa.onnx` finishes downloading, but Ogg Vorbis needs Safari-safe encoding (Opus/M4A/MP3 or WASM decode) |
| Audio Cues (`applause.pcm`, `uh_oh.pcm`) | `assets/*.pcm` | 2 | **0.11 MB** | Trivial; decode directly into `AudioBuffer` (22,050 Hz mono s16le) |
| Game Data (TSV, JSON, TXT, Licenses) | `assets/*.tsv`, `*.json`, `licenses/` | ~65 | **~1.2 MB** | Small & highly compressible (Brotli ~200 KB); lazy-load per game family |
| Pattern & World WebP Art (in `assets/`) | `assets/pattern_*.webp`, `world_*.webp`, etc. | ~140 | **~5.2 MB** | Lazy-load strictly when those games open |
| Drawable Nodpi WebP Art (in `res/`) | `res/drawable-nodpi/*.webp` | 258 | **15.71 MB** | Lazy-load per carousel viewport & per open game; Home needs only `ulpan.webp`, `landscape.webp`, and visible logos |
| Vector Card Logos (`logo_*.xml`) | `res/drawable/logo_*.xml` | 46 | **0.15 MB** | Convert directly to clean inline/external **SVG** (crisp at every DPI, ~40 KB Brotli total — much lighter than iOS rasterized WebP!) |
| Bundled Fonts | `res/font/assistant.ttf`, `frankruhllibre.ttf` | 2 | **0.27 MB** | Convert to **WOFF2** (~90–120 KB combined) preserving SIL OFL licenses |
| **Total Raw App Data** | All assets + res | **515+** | **~45.1 MB** | **Target initial Home load < 600 KB transferred**; full offline bundle cached progressively |

---

## 3. Architecture & Technology Stack Decision

Because Ulpan already has 22,152 lines of Kotlin/Compose on Android and 13,446 lines of SwiftUI on iOS — and DoradSoft already operates a production Hebrew Next.js 16 SSG + client-interactive web app in [`bible-on-site`](https://github.com/bible-on-site/bible-on-site) — choosing the web stack balances **Hebrew SEO/AIO discoverability**, **offline PWA reliability**, **Hebrew RTL/IME fidelity**, **foldable support**, **accessibility**, and **shared DoradSoft engineering conventions**.

### 3.1 Candidate Options Comparison

| Criterion | Option A: **Next.js 16 (SSG `output: "export"`) + React 19 + Bun + Biome + Canvas/SVG + `onnxruntime-web`** (**Recommended**) | Option B: Vite + React SPA | Option C: Kotlin / Compose Multiplatform for Web (Wasm/Skiko) |
| --- | --- | --- | --- |
| **Hebrew SEO, AIO & Share Previews** | **First-class SSG:** prerenders all 113 games, 22 series, 48 study units, `sitemap.ts`, `robots.txt`, `llms.txt`, JSON-LD, and Open Graph cards out of the box | Requires DIY router, head/meta manager, sitemap generator, and custom static prerender pipeline | Single opaque `<canvas>` — poor SEO/AIO and no per-game HTML |
| **Proven DoradSoft Pattern (`bible-on-site`)** | **Directly mirrors `bible-on-site`:** SSG Server Component pages + `"use client"` interactive shells (`Bookshelf` / `SeferComposite` + `next/dynamic(..., { ssr: false })` flipbook), Bun, Biome, `next/font/local`, Playwright + Monocart coverage | New separate toolchain/conventions to maintain alongside `bible-on-site` | Completely new web toolchain + Gradle/Wasm stack |
| **Hebrew RTL & IME (`TYPING` prefix-lock)** | Native `<input dir="rtl">` + full `CompositionEvent` control across Android Gboard, iOS Safari, macOS, Windows | Same native DOM `<input>` | Canvas-emulated text input; Hebrew RTL/IME & mobile soft-keyboard glitches |
| **Accessibility (ARIA, VoiceOver, TalkBack, NVDA)** | First-class semantic HTML (crawlable even before JS hydrates), ARIA live regions, selectable text in credits/privacy | First-class DOM accessibility (after client hydration) | Synthetic accessibility shadow tree; brittle in RTL Hebrew screen readers |
| **Foldable Viewport Segments & Responsive CSS** | Native CSS `@media (horizontal-viewport-segments: 2)`, `env(viewport-segment-*)`, `@container` queries, `dvh`, safe-area insets | Same native CSS | No native CSS Viewport Segments / Container Queries |
| **Offline PWA & Static Hosting** | `output: "export"` emits pure static files (zero Node server/Docker required); SW caches App Shell + visited static HTML/RSC payloads + opt-in full pack | Simplest single-`index.html` SPA Service Worker fallback | Heavy 5–10 MB Skiko Wasm on top of 20 MB `noa.onnx` (iOS Safari RAM risk) |
| **Web Worker & `onnxruntime-web` WASM** | Cleanly isolated via `serverExternalPackages: ["onnxruntime-web"]` (same pattern `bible-on-site` uses for `mpg123-decoder`/`ogg-opus-decoder`) + `public/` WASM assets | Similar `optimizeDeps` exclude + `public/` WASM copy | Requires custom Kotlin/Wasm-to-ORT-Web JS bridge |
| **Code Reuse & Spec Parity** | Shares 100% of `spec.md`, `catalog.json`, `study.json`, TSV banks, artwork, `noa.onnx`, and deterministic golden test vectors (same proven model as iOS) | Same shared-data model | Still requires abstracting Android APIs (`AssetManager`, `AudioTrack`, `MediaCodec`, `android.icu`) |

### 3.2 Recommended Architecture (Option A — Next.js 16 SSG + Client Interactive Engines)

Adopt **Next.js 16 (App Router, `output: "export"`) + React 19 + TypeScript (strict) + Bun + Biome** in a new top-level `web/` directory, combining the shared-data boundary used by `ios/` with the **SSG + Client Interactive Engine** architecture proven in `bible-on-site` (where the Bookshelf and FlipBook stay fully client-interactive while every page remains statically prerendered for SEO/AIO):

1. **Pure Static SSG Without Server Runtime (`output: "export"` + `dynamicParams = false`):**
   - Unlike `bible-on-site` (which uses `output: "standalone"` for MySQL + on-demand ISR), Ulpan has **zero database and zero server state**. Every route (`/`, `/series/[id]`, `/game/[id]`, `/privacy`, `/credits`) is a closed build-time catalog exported via `generateStaticParams()` directly to static files (and remains compatible with `output: "standalone"` if server features are ever added later).
   - **SSG Preservation Rule (from `bible-on-site`'s `SeferComposite` pattern):** Server Components render strictly deterministic build-time catalog, Torah/source descriptions, `study.json` text, JSON-LD, and Open Graph metadata — never reading runtime `searchParams` or `HebrewDay.today()` on the server, so no route ever downgrades from SSG to dynamic rendering.
2. **Client-Side Interactive Shell & Lazy Game Engines (from `BookshelfPageClient` / `LoadedSefer`):**
   - Home's `page.tsx` statically renders all `36` topics, `22` series, and `113` game cards as semantic crawlable HTML; `HomeClient.tsx` (`"use client"`) hydrates live `HebrewDay` / Israeli `Parasha` calendar filtering (`מעגל השנה`), age/topic filters, 8.5 s carousel auto-advance, and `משחקים` random play.
   - Each `/game/[id]/page.tsx` statically renders the game's Hebrew title, subtitle, age guidance, topics, and (for the `48` study-unit games) crawlable `study.json` source passages, while loading the interactive game engine chunk via `next/dynamic(() => import(...), { ssr: false, loading: ... })` and kicking off client resource warmup at module evaluation (mirroring `bible-on-site`'s `warmSeferBookResources` `#3972` to keep INP `< 200 ms`).
3. **Self-Hosted Fonts & Styling:**
   - Load bundled WOFF2 `Assistant` and `Frank Ruhl Libre` via **`next/font/local`** (mirroring `bible-on-site/src/app/brand-font.ts`) with CSS variables (`--font-heading`, `--font-body`) — zero Google Fonts CDN calls.
   - Use **CSS Modules + Design Token Custom Properties** with logical properties, `@container` queries, CSS Viewport Segments (`horizontal-viewport-segments`, `vertical-viewport-segments`), and `prefers-reduced-motion`.
4. **2D Graphics & Interactive Boards:**
   - **SVG** for crisp vector UI, card logos (`logo_*.xml` → `.svg`), line-matching connectors, geometry diagrams (`TRIANGLES`, `ANGLES`, `MARK_ANGLES`), clock face (`CLOCK`), compass (`COMPASS`), circuits (`CIRCUIT`), logic gates (`LOGIC_GATES`), sacred concentric diagrams (`SANCTITY`, `CAMPS`, `TRIBES`), maps (`REFUGE`, `TEMPLE` overlay), and articulation pins.
   - **HTML5 2D Canvas (`OffscreenCanvas` where supported)** for pixel-accurate painting edits (`DIFFERENCE` copy/scale/mirror/tint with feathered masks), `HIDDEN` 2.25× zoom loupe, `JIGSAW` clipped Bezier pieces, and high-frequency 120 Hz ink rendering (`TRACE`, `NIQQUD_DRAW`).
5. **Offline Speech & Audio in Next.js (`serverExternalPackages`):**
   - Declare `serverExternalPackages: ["onnxruntime-web"]` in `next.config.mjs` (exact pattern `bible-on-site` uses for `mpg123-decoder` and `ogg-opus-decoder` in `#3259`), copy pinned `ort-wasm*.wasm` files into `public/ort/`, and run `noa.onnx` strictly inside a dedicated client **Web Worker** (`noa.worker.ts`) synchronized against **Web Audio API (`AudioContext.currentTime`)** for 60 fps syllable/word highlighting.
   - Include `staticGenerationMaxConcurrency: 1` on `win32` in `next.config.mjs` (avoiding the Windows concurrent prerender deadline issue already solved in `bible-on-site`).
6. **Shared Data & Contract Layer:**
   - Refactor the existing `ios/tools/*.py` exporters into a platform-neutral **`tools/shared_export/`** module consumed by **both** `ios/setup.sh` and `web/scripts/prepare.mjs`, while extending `tools/spec_sync.py` to validate all three platforms (`Android`, `iOS`, `Web`).

### 3.3 High-Level Three-Platform System Architecture

```mermaid
flowchart TD
    Spec["spec.md (Single Product Contract)"] --> Sync["tools/spec_sync.py (3-Platform Validator)"]
    AndroidSrc["android/ (Kotlin Sources, Assets, Drawables, noa.onnx)"] --> Export["tools/shared_export/ (Shared Data & Art Pipeline)"]
    Spec --> Export

    Export --> AndroidApp["Android App (Kotlin + Jetpack Compose)"]
    Export --> iOSApp["iOS App (SwiftUI + ONNX Runtime ObjC)"]
    Export --> WebApp["Web SSG + PWA (Next.js 16 + React 19 + Bun)"]

    Sync --> AndroidApp
    Sync --> iOSApp
    Sync --> WebApp

    subgraph WebRuntime ["Web Static SSG + Client Runtime (web/)"]
        SSG["Build-Time SSG Pages (Home, 22 Series, 113 Games, 48 Study Units, SEO/JSON-LD/llms.txt)"]
        Shell["Client Responsive Shell (Mobile / Foldable / Tablet / Desktop)"]
        Engines["~19 Lazy Game Engines (next/dynamic ssr:false)"]
        SpeechWorker["Speech Web Worker (onnxruntime-web + noa.onnx)"]
        AudioEngine["Web Audio Clock & Syllable Highlighter"]
        SW["Service Worker + Cache API (Offline PWA)"]
        SSG --> Shell
        Shell --> Engines
        Engines --> AudioEngine
        AudioEngine <--> SpeechWorker
        SW -.-> SSG
        SW -.-> SpeechWorker
    end

    WebApp --> WebRuntime
```

### 3.4 Proposed Repository Layout

```text
Ulpan/
├── spec.md                       # Shared 3-platform contract (Android, iOS, Web)
├── tools/
│   ├── spec_sync.py              # Extended to verify Android + iOS + Web routes & catalog
│   └── shared_export/            # Refactored from ios/tools/{visual,math,hebrew,sacred,resources}.py
├── android/                      # Existing Android app (unchanged ownership)
├── ios/                          # Existing iOS app (reads from tools/shared_export/)
├── docs/                         # Existing GitHub Pages privacy policy (kept backward-compatible)
├── guides/
│   ├── web-plan.md               # This living plan
│   └── web.md                    # Future developer guide (counterpart to guides/ios.md)
└── web/                          # New 3rd platform (Next.js 16 SSG + React 19 + Bun + Biome)
    ├── package.json
    ├── bun.lock
    ├── biome.json
    ├── next.config.mjs           # output: "export", serverExternalPackages, win32 prerender guard
    ├── playwright.base.config.ts # Asia/Jerusalem TZ, per-worktree ports, Monocart LCOV
    ├── scripts/prepare.mjs       # Runs tools/shared_export + XML->SVG + TTF->WOFF2 + ORT wasm + prompts
    ├── public/                   # Generated ignored assets/, ort/, fonts/, icons/, manifest, SW
    ├── src/
    │   ├── app/
    │   │   ├── layout.tsx        # <html lang="he" dir="rtl">, next/font/local, JsonLd, privacy link
    │   │   ├── fonts.ts          # next/font/local for Assistant & Frank Ruhl Libre WOFF2
    │   │   ├── page.tsx          # SSG Home catalog + HomeClient interactive hydration
    │   │   ├── series/[id]/      # SSG Series pages (22 static routes via generateStaticParams)
    │   │   ├── game/[id]/        # SSG Game pages (113 static routes + dynamic client engine shell)
    │   │   ├── privacy/          # SSG Privacy policy & terms mirror
    │   │   ├── credits/          # SSG Credits & licenses page
    │   │   ├── sitemap.ts        # Static XML sitemap (all 113 games + 22 series)
    │   │   ├── robots.txt/       # Crawler directives
    │   │   └── llms.txt/         # AI/AIO Hebrew curriculum index (matching bible-on-site)
    │   ├── core/                 # HebrewDay calendar, DealHistory, RNG, Spec types, Responsive hooks
    │   ├── speech/               # BoardReader, WebAudio clock, Worker bridge, noa.worker.ts, Tier-0 fallback
    │   ├── components/           # GameToolbar, AdvanceButton (1.8s fill), StudyUnit, SpokenText, ZoomLoupe
    │   └── games/                # ~19 dynamic-imported game engine families + registry.ts
    └── tests/
        ├── unit/                 # Unit parity tests + cross-platform golden vectors
        └── e2e/                  # Playwright multi-form-factor, recitation & 113-game launch suite
```

---

## 4. Responsive & Multi-Form-Factor UX Architecture

Ulpan's website must feel native across **four distinct hardware classes** — **mobile phones**, **foldables**, **tablets**, and **desktops** — including dynamic resizing (rotation, folding/unfolding, iPad Split View/Slide Over, browser window resizing) without ever losing a game's current deal, placements, or handwritten ink.

### 4.1 Core Principle: Capability & Geometry Driven (Never UA Sniffing)

All layout and input behavior is governed by **live CSS geometry, Container Queries, Viewport Segments, and Pointer Media Queries** rather than user-agent strings:

```mermaid
flowchart LR
    Viewport["Live Viewport & Container Geometry"] --> Tier["Layout Tier (Ultra-Narrow / Compact / Medium / Wide / Ultrawide)"]
    Segments["CSS Viewport Segments & Device Posture"] --> PaneMode["Single-Pane vs Dual-Segment (Book / Tabletop)"]
    Pointer["Pointer & Hover Media Queries (coarse / fine / pen)"] --> InputMode["Touch + Long-Press / Stylus Coalesced Ink / Hover + Keyboard"]
    Tier --> Layout["Game & Home Responsive Shell"]
    PaneMode --> Layout
    InputMode --> Layout
```

### 4.2 Form-Factor Breakpoint & Layout Matrix

| Form Factor / State | Viewport Width (CSS px) | Height / Aspect | Home Hero & Margins | Carousel Slot Math (`spec.md`) | Game Stage Layout |
| --- | --- | --- | --- | --- | --- |
| **Foldable Cover / Ultra-Narrow Phone** | `280–359 px` | Tall (`>= 560 px`) | Stacked hero; `10 px` side margin; `landscape` `112–140 px` | Floor `2` slots (`gap: 8–10 px`, fluid `125–156 px` cards); balanced multi-row `40 px` page dots | Single column; compact 2-row toolbar; stacked StudyUnit & side-by-side games |
| **Mobile Portrait** | `360–599 px` | Tall (`>= 560 px`) | Stacked hero (`14 px` margin); `landscape` `158 px` (`tall >= 720`) / `112 px` | `min 156 px`, `gap 10 px`, `max 270 px`, floor `2` slots | Single column; stimulus top, controls/tray bottom, reserved feedback strip below |
| **Mobile Landscape / Short Window** | `>= 560 px` | Short (`< 520 px`) | Compact horizontal hero (`14–20 px` margin); `landscape` `140–180 px` | `min 156 px` (`< 820`) or `210 px` (`>= 820`) | **Height-constrained split:** diagram/map left (or right per RTL), choices/mnemonic grouped beside full-height visual (per `ARTICULATION` & `spec.md`) |
| **Foldable Unfolded (Flat Inner)** | `600–900 px` | Near-square (`~0.85–1.25`) | Adaptive hero (`wide` activates at `>= 820 px`; `20–28 px` margin) | `3–4` cards visible; `210 px / 16 px` once `>= 820 px` | 2-column balanced layout (`StudyUnit >= 600 px`, 2-column `LineMatching`, side-by-side `DIFFERENCE`) with strict aspect-locked canvas |
| **Foldable Dual-Segment (Book / Tabletop)** | 2 segments (`horizontal` or `vertical`) | Folded crease active | Hero spans or aligns to primary segment | Carousels span cleanly with hinge-aware padding | **Hinge-aware split:** zero interactive targets, diagrams, or lines of text straddling the fold (see Section 4.4) |
| **Tablet Portrait & Landscape** | `600–1199 px` | `4:3` to `16:10` (or Split View `320+ px`) | `wide` (`>= 820 px`): side-by-side title/Play + `landscape` (`278 px` / `208 px`) | `210 px` min, `16 px` gap, `270 px` max (`3–4` slots) | Generous 2-column stage; stylus-optimized ink pad; comfortable 2–4 player shared table for `MEMORY` |
| **Desktop & Ultrawide** | `1200–2560+ px` | Wide (`16:9` to `21:9`) | Centered container capped at `1260 px` hero; `28 px` min margin | `210 px` min, `16 px` gap, `270 px` max (`4–5` slots inside `1320 px` stage cap) | Centered `max-width: 1320 px` stage; full hover affordances + complete keyboard controls |

### 4.3 Mobile Phones (Portrait & Landscape)

1. **Safe Areas & Dynamic Viewport Units:**
   - Include `<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">`.
   - Apply `padding: env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left)` on the app shell so notches, Dynamic Island, and iOS/Android gesture bars never obscure the toolbar or bottom feedback bar.
   - Use `min-height: 100dvh` (with `100svh` fallback) so collapsing browser address bars never trigger vertical jitter or clip the `AdvanceButton` / reserved feedback slot.
2. **Touch Ergonomics & Unified Tap/Long-Press Narration (`spec.md`):**
   - Enforce minimum `40 × 40 px` tap targets (carousel page dots) and `44–48 px` targets for toolbar icons, difficulty stops, answer tiles, and pins.
   - Implement a shared `useSpokenControl` Pointer Events hook enforcing Ulpan's exact narration rule:
     - **Non-submitting tap** (first side of a matching pair, matched item, empty target bin, `BLESSINGS` card when opposite side unselected) → reads aloud immediately on `pointerup`.
     - **Submitting final choice** (quiz option, second side of matching pair, single-tap answer) → short tap submits; **long press (`450 ms`, canceled if pointer drifts `> 10 px`)** reads aloud without selecting, submitting, penalizing, or advancing — even when muted.
     - Suppress browser OS interference on game tiles (`-webkit-touch-callout: none`, `user-select: none`, `onContextMenu={e => e.preventDefault()}`) while preserving normal text selection (`user-select: text`) inside `מקורות וקריינות`, `מדיניות פרטיות ותנאי שימוש`, and `לימוד` study passages.
3. **Scroll Isolation During Drag & Drawing:**
   - Apply `touch-action: none` exclusively to active drag sources, drop boards, clock hands, temperature sliders, circuit terminals, and ink canvases (`TRACE`, `NIQQUD_DRAW`), leaving Home carousels (`touch-action: pan-y` / native horizontal scroll snap) and modals smoothly scrollable.
4. **Virtual Keyboard Management (`TYPING`):**
   - Subscribe to `window.visualViewport` (`resize` / `scroll`) while `TYPING` is active so the prompt, letter check-boxes, RTL input field, and `בדיקה` button automatically stay inside the visible area above Android Gboard / iOS Hebrew keyboards.
   - Keep `autocorrect="off"`, `autocapitalize="off"`, `spellcheck={false}`, `autoComplete="off"`, `dir="rtl"`, and `lang="he"` on the input.

### 4.4 Foldable Devices (Cover, Unfolded Inner, Book & Tabletop Flex Modes)

Foldables (Galaxy Z Fold, Pixel Fold, Surface Duo / iPhone Duo, clamshell flips) present **three unique web engineering challenges** that standard mobile/desktop breakpoints miss:

1. **Ultra-Narrow Cover Screens (`280–359 px`):**
   - At `280 px` width, the standard `156 px` card width × 2 + `10 px` gap (`322 px`) exceeds the viewport.
   - **Rule:** Preserve `spec.md`'s minimum of `2` carousel slots by allowing `cardWidth` to scale down smoothly (`min(270px, (usableWidth - (slots - 1) * gap) / slots)`), scaling logo icons (`clamp(44px, 14vw, 84px)`) and card typography (`clamp(13px, 3.8vw, 18px)`) cleanly with zero horizontal overflow.
   - Wrap carousel page dots below the full topic title in balanced rows (`max-items-per-row = ceil(buttonCount / rowCount)`), keeping every dot at `40 × 40 px`.
2. **Unfolded Near-Square Canvases (`~670–884 px`, ~1:1 aspect):**
   - Standard `wide` desktop layouts assume wide horizontal headroom (`16:9`), whereas an unfolded foldable is nearly square.
   - Use **2D container queries** (`@container game-stage (min-width: 640px) and (min-height: 540px)`) so 2-column boards (`StudyUnit`, `TOUR`, `TEMPLE`, `ARTICULATION`, `SANCTITY` 10-ring) allocate balanced square/vertical budgets to diagrams without clipping the bottom feedback region.
3. **Hinge & Crease Avoidance via CSS Viewport Segments API:**
   - Detect dual-screen / folded postures using standard CSS Media Queries Level 5 & `window.viewport.segments` (Chromium/Edge/Samsung Internet foldables, with safe single-pane fallback everywhere else):
     - **Book Mode (`@media (horizontal-viewport-segments: 2)` — vertical crease):**
       - Bind left and right panes directly to `env(viewport-segment-width 0 0)` and `env(viewport-segment-width 1 0)` with explicit hinge gutter `calc(env(viewport-segment-left 1 0) - env(viewport-segment-right 0 0))`.
       - **Pane mapping (respecting RTL):**
         - `StudyUnit`: Hebrew sources & explanation in the **right segment**; complete labeled diagram / reference cards in the **left segment**.
         - `DIFFERENCE`: Unchanged painting in one segment, variant painting in the other — zero crease distortion.
         - `LineMatching` (8 games): Right cards (`1–4`) in right segment, left cards (`א–ד`) in left segment; SVG matching lines span across the hinge gap while every card target stays clear of the crease.
         - `TOUR`, `TEMPLE`, `ARTICULATION`, `REFUGE`: Interactive photo/map/diagram in one segment; answer buttons or piece tray in the opposite segment.
         - `TRACE` / `NIQQUD_DRAW`: RTL word strip & replay prompt in one segment; 100×100 drawing canvas in the other.
     - **Tabletop / Flex Mode (`@media (vertical-viewport-segments: 2)` — horizontal crease):**
       - Bind top pane to `env(viewport-segment-height 0 0)` and bottom pane to `env(viewport-segment-height 0 1)` with crease clearance.
       - **Pane mapping:** Top half = passive/visual display (prompt, painting, aerial map, moving shelves, clock face, circuit diagram, anatomy target); bottom half = tactile control deck (answer choices, piece tray, handwriting pad, temperature sliders, keyboard/step controls).
4. **Zero-Reset Continuity Across Fold / Unfold / Rotation:**
   - Keep session state (`activeGame`, `activeSeries`, `level`, `soundOn`, frozen `HebrewDay`, `dealSeed`, solved placements, normalized `0–100` strokes, `MEMORY` turn/scores/seat names, `Home` scroll position & carousel page indices) lifted above responsive layout switches so folding mid-stroke or unfolding mid-round **never resets a board or restarts auto-speech**.
   - Recompute SVG connector anchor coordinates (`LineMatching`, `CIRCUIT`) via `ResizeObserver` immediately after fold/unfold transitions complete.

### 4.5 Tablets (iPadOS & Android Tablets)

1. **Multitasking First (Split View, Slide Over, Stage Manager, Samsung DeX):**
   - Never gate layouts on "isTablet" detection. A `13"` iPad running Ulpan in `1/3` Split View or Slide Over (`~320–375 px`) seamlessly renders the Compact Mobile layout via `@container` queries, while full-screen landscape (`1024–1366 px`) renders the Wide layout (`>= 820 px`, `210 px` min card width, `16 px` gap, `270 px` cap).
2. **Stylus Support (Apple Pencil & S-Pen):**
   - In `TRACE` and `NIQQUD_DRAW`, handle `PointerEvent` with `e.pointerType === 'pen'`:
     - Read `e.getCoalescedEvents?.()` to capture high-frequency (`120–240 Hz`) pen samples before applying Ulpan's `0.65`-unit motion filter and `512`-point cap.
     - Implement **palm rejection**: once an active `pen` pointer is down on the canvas, ignore concurrent `touch` pointers until `pointerup`/`pointercancel`.
     - Disable iPadOS Scribble interference on non-text canvases (`touch-action: none` on `<canvas>`).
3. **Shared-Table Play (`MEMORY` 2–4 Players):**
   - Scale the `MEMORY` card grid cleanly from `2×2` (BABY) up to `5×4` (TEEN, 10 pairs) within the available tablet height without scrolling the scoreboard off-screen; keep seat-name edit dialogs compact and touch-friendly.

### 4.6 Desktop & Large Displays (Laptops, Monitors, Chromebooks, Ultrawides)

1. **Ergonomic Max-Width & Aspect Protection:**
   - Cap Home hero at `1260 px` and carousel/game stage container at `1320 px`, centered on `#FFFAF1` warm paper background so 27" / ultrawide monitors (`1920–3440 px`) never stretch game boards awkwardly or force excessive eye travel across line-matching columns.
   - Lock geometric/map/painting canvases (`CLOCK`, `COMPASS`, `REFUGE`, `TOUR`, `TEMPLE`, `ANATOMY`, `ARTICULATION`, `DIFFERENCE`, `HIDDEN`, `JIGSAW`, `SANCTITY` 10-ring) to their exact physical aspect ratios.
2. **Mouse & Fine-Pointer Ergonomics (`@media (hover: hover) and (pointer: fine)`):**
   - Pause Home carousel 8.5 s auto-advance on mouse hover (`onPointerEnter`/`onPointerLeave`) or keyboard focus (`onFocus`/`onBlur`), honoring `prefers-reduced-motion: reduce` (disables auto-advance timer or honors extended accessibility timeout).
   - Provide crisp hover outlines and drag cursors (`grab` / `grabbing`), keeping dark text strictly shadow-free per `spec.md`.
   - Support **both** drag-and-drop and click-piece-then-click-target on every placement/drop/line/circuit game.
   - In `DIFFERENCE`, `HIDDEN`, `TOUR`, and `TEMPLE`, support hold-to-zoom (`2.25×` synchronized loupe) **plus** accessible zoom toggle button / mouse wheel / `+/-` keys on desktop.
3. **Complete Keyboard & Screen-Reader Contract (`spec.md` parity):**
   - **Home Screen:**
     - Zero keyboard shortcut badges on game cards.
     - Pressing any letter, digit, or function key on Home **never** opens a specific lesson.
     - `Enter` starts a random eligible game (unless focus is on a specific interactive button/card/filter control, which activates that control naturally).
     - `Tab` / `Shift+Tab` traverses filters, carousel page buttons, cards, and info links with visible high-contrast focus rings (`3 px solid #A15400`, offset `2 px`, matching `docs/index.html`).
   - **Inside Games:**
     - `Escape` closes the topmost modal (`StudyUnit`, `InfoDialog`, enlargement overlay) or returns from Game → Series → Home.
     - `Enter` advances a completed stage immediately (canceling the 1.8 s `AdvanceButton` fill timer) or submits in `TYPING`.
     - Game-specific keys active only when no text input has focus: `1–4` & `A–D` (`LineMatching`), `1–9` & `A–C` (`Moving Shelves`), `1–8` (`MARK_ANGLES` mapped to permuted displayed badge), `1–5` (`ARTICULATION` pins), `1–6` (Quiz / `TOUR` / `TEMPLE` / `ADDITION` / `SIZE_COMPARE`), `Arrow` keys (`CLOCK` hands, `TEMPERATURE` dividers, `SHELF_*` step buttons).
     - Focused `TYPING` input owns all typing keys; shortcuts stay strictly outside the field.
   - **ARIA & Read-Along Stability:**
     - Reserve maximum highlighted text bounds up front (using identical font-size/line-height placeholder or CSS `transform: scale(1.3)` / pre-reserved line-height `1.75` + horizontal safe spacing) so the `1.3×` bold amber syllable/word highlight **never shifts surrounding controls, formulas, or answer rows**.
     - Announce retry/completion feedback via `aria-live="polite"` in a fixed-height footer region beneath the playing area.

### 4.7 Per-Engine Responsive Adaptation Matrix

| Game Archetype | Mobile Portrait (`360×800`) | Mobile Landscape (`844×390`) | Foldable Book (`2×H`) / Tabletop (`2×V`) | Tablet & Desktop (`>= 820 px`) |
| --- | --- | --- | --- | --- |
| **Home + Carousels + Series** | Stacked hero, 2-slot carousels, wrapped balanced page dots | Compact horizontal hero, 3–4 slots | Clean margin alignment across crease; 2–4 slots | Side-by-side hero (`<= 1260 px`), 3–5 slots (`<= 270 px` card cap) |
| **Quiz (36 games)** | Question top, optional illustration/map center, 2–4 stacked/2×2 choices | Visual left, question + choices right | Book: stimulus / choices; Tabletop: prompt+art top / choices bottom | Centered card (`<= 960 px`), 2×2 or 1×4 choice grid, `1–4` keys |
| **Line Matching (8 games)** | 2 side-by-side columns (`1–4` right, `א–ד` left), compact cards | Wider gap between columns, compact vertical height | Book: right cards in right pane, left cards in left pane, SVG bridges hinge | Generous 2-column board (`<= 900 px`), drag line + click-pair + `1–4`/`A–D` |
| **Drop & Classification (10 games)** | Piece tray top (2 rows if >4), target bins below | Bins left, piece tray right | Book: pieces / bins; Tabletop: bins top / tray bottom | Wide horizontal bins row + tray above/beside, drag or tap-tap |
| **Moving Shelves (7 games)** | Instructor thought-bubble top, 2-column counter-scrolling shelves, controls below | Instructor compact side strip, 3-column shelves (`lane >= 510 px`) | Tabletop: instructor+shelves top / pause-align-step controls bottom | 3-column wide lanes (`>= 510 px`), full `1–9`/`A–C` key badges |
| **Paintings: `DIFFERENCE` & `HIDDEN`** | Stacked paintings (`DIFFERENCE`) / full-width + crop tray (`HIDDEN`); hold for 2.25× zoom | Side-by-side paintings (`DIFFERENCE`) / image + side crop tray | Book: original vs variant on opposite halves! Tabletop: image top / crops bottom | Side-by-side paintings (`<= 1280 px`), hold + wheel/button zoom |
| **Placement, Anatomy, `JIGSAW`, `ELEMENTS`, `REFUGE`, `COMPASS`** | Diagram/map top, horizontal/grid piece tray below | Diagram left (full height), scrollable tray right | Book: diagram / tray; Tabletop: diagram top / tray bottom | Side-by-side diagram + tray without mirroring physical orientation |
| **Sacred (`SANCTITY` 10-ring, `CAMPS`, `TRIBES`, Timelines)** | Vertical nested rings / 3-slot stack + tray below; full-width source caption | 2-column diagram + tray | Book: diagram / piece tray | Spacious side-by-side 10-ring / map / tour layout |
| **Handwriting (`TRACE`, `NIQQUD_DRAW`)** | RTL word strip top, large centered `100×100` square pad, undo/demo below | Strip + controls beside full-height square pad | Book: word strip / pad; Tabletop: word strip top / flat pad bottom | Large centered pad (`320–420 px`), stylus/mouse/touch coalesced ink |
| **Typing (`TYPING`)** | Compact word display + RTL input pinned above `visualViewport` keyboard | Compact single-row word + input above keyboard | Tabletop: word+speaker top / input bottom | Centered word cards + large RTL input + `Enter` submit |
| **Study Unit (`לימוד`, 48 games)** | Single column: sources & explanation top, diagram/cards below | 2 columns (`>= 600 px`): sources right, diagram left | Book: sources in right segment, diagram in left segment | 2-column modal (`max-width: 1100 px`), sticky close button (`חזרה למשחק`) |

---

## 5. Offline Hebrew Speech (`noa.onnx`), Web Audio & Asset Delivery Strategy

Local Hebrew speech with zero-jitter syllable/word highlighting is Ulpan's signature differentiator and the single biggest technical challenge on the web. The web client must reproduce the exact behavior of [`NoaVoice.kt`](../android/app/src/main/java/com/doradsoft/ulpan/speech/NoaVoice.kt) and [`BoardReader.kt`](../android/app/src/main/java/com/doradsoft/ulpan/speech/BoardReader.kt) across mobile Safari, Android Chrome, and desktop browsers.

### 5.1 Running `noa.onnx` in the Browser (`onnxruntime-web`)

Ulpan's bundled model (`android/app/src/main/assets/noa.onnx`, 19.86 MB) is a Piper/VITS Hebrew model processed by [`tools/prepare_voice.py`](../tools/prepare_voice.py) with int8 per-channel weight packing (`Cast` + `Mul` unpacked via constant folding) and an exposed `frame_ends` duration output.

1. **Exact Tensor & Post-Processing Parity:**
   - **Tokenization:** Prepend one leading `" "` word boundary + stressed IPA (with `|` stripped) + trailing `"?"` or `"."`; wrap with `^`, interleaved `_` blanks, and `$`. Map characters via `noa.json` (`phoneme_id_map`). Syllable endpoint lookup uses `frameIndex(i) = 2 * (1 + i)`.
   - **Model Inputs:** `input` (`BigInt64Array`, `[1, T]`), `input_lengths` (`BigInt64Array`, `[1]`), `sid` (`BigInt64Array`, `[0n]`), `scales` (`Float32Array`, `[0.45, 1.5, 0.35]`).
   - **Outputs & Normalization:** Read `output` (`Float32Array`, `22,050 Hz` mono) and `frame_ends` (`Float32Array`, length `T`). Normalize waveform peak to `29,500 / 32,768` (`≈ 0.9003`), prepend `uh_oh.pcm` samples when `reading.cue` is present (shifting syllable sample ranges by `cue.length`), and apply the `boostHums()` pass (`≤ 2.55×` gain with `10 ms` edge fades) on `___` blank spans for `COMPLETE_SENTENCE`.
2. **Dedicated Speech Web Worker & Memory Discipline:**
   - Run `onnxruntime-web` exclusively inside a **single dedicated Web Worker** (`noa.worker.ts`) so synthesis never blocks UI rendering, animations, or `TRACE` ink input.
   - Serialize all inference requests through one priority queue (immediately prioritizing a user-tapped item or preview request ahead of background board pre-warming, matching `BoardReader.kt`).
   - **iOS Safari RAM Guardrail:** Unpacking int8 weights to float32 inside WASM linear memory uses ~70–90 MB peak RAM. Maintain **strictly one** `InferenceSession` at a time, transfer synthesized `Float32Array` buffers back to the main thread as zero-copy `Transferable` objects, and release idle sessions (`session.release()`) after board preparation or on memory pressure / Home idle (`> 60 s`) so mobile Safari never jetsams the tab.
3. **WASM SIMD & Threading (`COOP`/`COEP` Graceful Degradation):**
   - Always self-host the pinned `onnxruntime-web` `.wasm` binaries (and bundle its MIT license + `ThirdPartyNotices.txt` for the exact web version in `מקורות וקריינות`, per `spec.md`).
   - Feature-detect `self.crossOriginIsolated` at startup:
     - **Cross-Origin Isolated (`COOP: same-origin` + `COEP: require-corp`, configured natively on the AWS EC2 Nginx/Caddy vhost and CloudFront Response Headers Policy):** Enable WASM SIMD + `numThreads = Math.min(4, navigator.hardwareConcurrency || 2)` (`SharedArrayBuffer`).
     - **Non-Isolated fallback (e.g., local preview without isolation headers):** Automatically use WASM SIMD single-threaded (`numThreads = 1`). Still 100% local and deterministic with no reload hacks.
   - Default to the **WASM CPU Execution Provider** across all browsers for deterministic `frame_ends` alignment (benchmark WebGPU only as a future opt-in experiment once verified byte-equivalent).

### 5.2 Two-Tier Progressive Speech Loading (Instant First-Visit Speech)

Forcing a first-time visitor on cellular data to wait for a 19.86 MB ONNX model before hearing the first question would feel broken. We adapt Ulpan's existing ARM32 fast-start architecture ([`tools/prepare_prompts.py`](../tools/prepare_prompts.py)) for the web:

```mermaid
sequenceDiagram
    participant Child as Player (UI Thread)
    participant Reader as WebBoardReader
    participant Cache as Cache API / SW
    participant Worker as noa.worker.ts (ORT-Web)
    participant Audio as Web AudioContext (22,050 Hz)

    Child->>Reader: Opens game (user gesture unlocks AudioContext)
    par Instant Tier-0 Prompt
        Reader->>Cache: Request individual pre-rendered prompt (AAC/MP3 + timings JSON)
        Cache-->>Reader: ~15–30 KB clip (<150 ms)
        Reader->>Audio: Play prompt + 60 fps syllable highlights
    and Background Tier-1 Neural Model
        Reader->>Worker: Warm up Noa session
        Worker->>Cache: Fetch noa.onnx (streamed once, cached permanently)
        Cache-->>Worker: Cached ArrayBuffer (0 B network on repeat visits)
        Worker-->>Reader: Synthesize remaining board clips & tap previews
    end
```

- **Tier 0 — Cold-Start Bridge Only (Bypassed Permanently Once `noa.onnx` Is Cached):**
  - **Critical Safari Catch:** Android's `noa-prompts.zip` uses Ogg Vorbis (`.ogg`), which iOS Safari / WebKit does **not** natively decode in `AudioContext.decodeAudioData()`.
  - **Bandwidth-First Web Solution:** During `web/scripts/prepare.mjs`, transcode the common prompt set into **individual** small **AAC-in-MP4 (`.m4a`) or MP3** files (`22,050 Hz` mono, ~15–35 KB per prompt) alongside `prompts/index.json`. Fetch **only** the 1 opening prompt needed if `noa.onnx` is not yet cached locally; once `noa.onnx` finishes downloading into Cache Storage, **bypass Tier-0 network fetches permanently** and synthesize 100% of speech locally on the client (0 bytes egress forever).
- **Tier 1 — Client-First `noa.onnx` Download & Content-Addressed Permanent Cache:**
  - Start streaming `noa.onnx` (~15–17 MB pre-compressed Brotli-11) into persistent Cache Storage as soon as the user enters their first unmuted game (or during idle after first user interaction on non-`saveData` connections), and request `navigator.storage.persist?.()` so the browser retains the model across visits.
  - Because the voice cache is keyed by content hash (`noa.<sha8>.onnx`), subsequent app deployments **never** re-download `noa.onnx` unless the model itself changes.
  - Subsequent visits and offline sessions load `noa.onnx` straight from local Cache Storage with **0 bytes of AWS egress**.
- **Tier 2 — Graceful Audio Degradation (`spec.md`):**
  - If `noa.onnx` is unavailable (e.g., offline before first cache or restricted browser environment), games stay 100% playable and show `ההקראה אינה זמינה` in the reserved feedback area.

### 5.3 Web Audio Clock, Autoplay Unlock & Read-Along Highlighting

1. **Sample-Accurate Highlighting Without Layout Shift:**
   - Play every clip via `AudioBufferSourceNode` (`22,050 Hz`) routed through a master `GainNode`.
   - Track exact playback head on every `requestAnimationFrame`: `sample = Math.floor((audioCtx.currentTime - startTime) * 22050)`.
   - Resolve active syllable index against `clip.spans`, then group by **syllable** (`BABY`/`LITTLE`), **whole spoken word** (`BIG`/`TEEN`), or **single letter** (spelling in `TYPING`/`TRACE`).
   - **Zero Layout Shift Guarantee:** Render highlighted spans using a pre-reserved height container + `font-weight: 800`, amber pill background, and CSS `transform: scale(1.22)` (or pre-measured hidden bold-1.3× ghost layer matching Compose/SwiftUI sizing) so adjacent buttons, formulas, and answer rows never shift by even `1 px`.
2. **Applause & Retry Cues (`spec.md` exact timing):**
   - Decode `applause.pcm` (`101 KB`) and `uh_oh.pcm` (`s16le`, `22,050 Hz` mono) once into `AudioBuffer`s.
   - Non-final stage completion: play first `760 ms` (`16,758` samples) of `applause.pcm` at `0.80` gain with a `160 ms` linear fade-out **before** any answer narration.
   - Final stage completion: play the full `2.35 s` `applause.pcm` **after** answer narration. Never reward a solved stage twice.
3. **Browser Autoplay Unlock Policy:**
   - Clicking `משחקים`, a game card, or a Series card is a trusted user activation → call `audioCtx.resume()` synchronously inside the pointer/click handler before navigating so the new board's automatic stage-load prompt speaks immediately.
   - If a player opens a game directly via deep link or page reload (`audioCtx.state === 'suspended'`), display a subtle accessible pulse on the speaker replay button (no blocking popup) and resume `AudioContext` on the first interaction.
4. **Lifecycle & Mute Semantics:**
   - Toggling mute silences voice, `uh_oh`, and applause together, stops active playback, clears highlights, skips new synthesis preparation while muted, and **preserves already-prepared clips** when unmuting.
   - `document.visibilitychange` (`hidden`), navigation, or a new user tap immediately cancels active playback and clears highlights.

### 5.4 Asset Pipeline & Progressive Delivery Budget

All web assets are generated deterministically from the repository's existing Android/shared sources via `tools/shared_export/` + `web/scripts/prepare.mjs` (never duplicated by hand):

| Asset Category | Source | Web Build Transform | Delivery & Caching Policy | Budget Target |
| --- | --- | --- | --- | --- |
| **App Shell & Core UI** | `web/src/app`, `core`, `components` | Next.js 16 SSG (`output: "export"`) + `next/dynamic` chunks per game family | Precached by Service Worker (`ulpan-shell-vN`) | **< 260 KB** Brotli |
| **Bundled Hebrew Fonts** | `assistant.ttf`, `frankruhllibre.ttf` | Convert to **WOFF2** + `next/font/local` (retaining full Hebrew + niqqud + cantillation + math symbols + SIL OFL licenses) | Precached in App Shell; `display: "swap"` + automatic metric fallback | **~110 KB** WOFF2 |
| **46 Card Vector Logos** | `res/drawable/logo_*.xml` | Direct **Android VectorDrawable XML → minified SVG** (sharp at any DPI, no rasterization!) | Precached / lazy SVG sprites; replaces iOS's 384 px WebP rasterization | **~45 KB** Brotli |
| **Home Art & Audio Cues** | `ulpan.webp`, `landscape.webp`, `applause.pcm`, `uh_oh.pcm` | Direct copy (plus responsive `srcset` for `landscape.webp`) | Precached in App Shell | **~220 KB** |
| **Catalog & Study Metadata** | `spec.md`, `study.json`, `gates.txt`, `docs/index.html` | Exported `catalog.json` + lazy `study.json` chunk | `catalog.json` in App Shell (~20 KB); `study.json` lazy-loaded on `לימוד` | **~20 KB** shell |
| **Per-Game Data & Artwork** | `quiz_*.tsv`, `visual.json`, `math.json`, `hebrew.json`, `sacred.json`, 258 WebPs (`res/`), 140 WebPs (`assets/`) | Content-hashed filenames, responsive WebP widths for large paintings/hero, Brotli-11 `.br` pre-compression for JSON/TSV/SVG | **Client-cached permanently by content hash** (`ulpan-media`, diff-pruned per file so deploys never evict unchanged art) | **50 KB–1.2 MB** per game (1× only) |
| **Neural Voice Runtime** | `noa.onnx`, `noa.json`, `ort-wasm*.wasm` | Content-hashed static files + Brotli-11 `.br` pre-compression | Streamed once into content-addressed `ulpan-voice` cache (zero server TTS egress forever) | **~16–17 MB** Brotli (1× only) |

> **Client-First Bandwidth Result:** Every game engine, Hebrew calendar calculation, procedural vector diagram, Canvas painting edit (`DIFFERENCE`), jigsaw slice (`JIGSAW`), and neural Hebrew voice synthesis (`noa.onnx`) runs **100% on the client**. First visit to Ulpan Home transfers **~600 KB**; each asset is downloaded **at most once per content hash** across app updates; repeat and offline sessions consume **0 bytes of AWS egress**.

---

## 6. Shared Data Pipeline, 113-Game Rollout Roadmap & 3-Platform Spec Parity

### 6.1 Unifying the Shared Data Pipeline (`tools/shared_export/`)

Today, [`ios/setup.sh`](../ios/setup.sh) runs four Python extractors (`ios/tools/{visual,math,hebrew,sacred}.py`) plus `ios/tools/resources.py` and `tools/spec_sync.py` to compile Android's Kotlin tables, assets, and `spec.md` into `catalog.json`, `visual.json`, `math.json`, `hebrew.json`, and `sacred.json`.

To avoid creating a third copy of curriculum data for the web:

1. **Promote `ios/tools/{visual,math,hebrew,sacred}.py` into `tools/shared_export/`** so Android stays the single authored source of reviewed Torah citations, IPA pronunciations, painting detail coordinates, anatomy cutout rectangles, and stroke models, while **both** `ios/setup.sh` and `web/scripts/prepare.mjs` consume identical JSON schemas (`catalog.json`, `visual.json`, `math.json`, `hebrew.json`, `sacred.json`).
2. **Keep platform-specific resource steps separate:**
   - `ios/tools/resources.py` continues rasterizing `logo_*.xml` to `384×384` WebP + 1024 px opaque `AppIcon.png` for Xcode.
   - `web/scripts/prepare.mjs` converts `logo_*.xml` directly to minified **SVG**, converts `assistant.ttf` & `frankruhllibre.ttf` to **WOFF2**, generates PWA manifest icons (`192×192`, `512×512`, `maskable`, `apple-touch-icon` `180×180`) from `ulpan.webp`, and builds the Safari-safe Tier-0 prompt audio files.
3. **Export Deterministic Parity Test Fixtures (`tools/export_vectors.py`):**
   - Generate JSON golden test vectors from Kotlin/spec rules for:
     - `HebrewDay` & Israeli `Parasha` calendar (including `25 Adar 5786` → `ויקהל־פקודי`, `27 Adar I 5787` → `ויקהל`, `29 Elul 5786` → none, `3 Tevet` after short Kislev yielding simultaneous `חנוכה` + `עשרה בטבת`, and leap-year Adar I/II rules).
     - `TRACE` / `NIQQUD_DRAW` stroke-acceptance and rejection cases.
     - `TYPING` prefix-lock, niqqud-stripping, and 48-UTF-16-unit guard cases.
     - `MARK_ANGLES` XOR partner sectors and `FRACTIONS` cross-product comparisons.

### 6.2 Incremental 5-Wave Rollout Roadmap (All 113 Games Accounted For)

Rather than hiding the website until all 113 games are finished, deliver in **five high-leverage waves** where every wave ships a self-contained, tested, playable slice (verified end-to-end across mobile, foldable, tablet, and desktop):

| Wave | Scope & Engines Built | Games Added | Cumulative Parity | Key Deliverables |
| --- | --- | ---: | ---: | --- |
| **Wave 0: Platform Shell & Speech Spike** | App shell, `tools/shared_export/`, Home, `22` Series, `HebrewDay` calendar, Filters (`מעגל השנה`, `קטגוריות נבחרות`, `לימוד שפות`, Age radio), `StudyUnit` (`48` units), `InfoDialog` (Credits & Privacy), `AdvanceButton` (1.8 s), `WebBoardReader` + `noa.worker.ts` + Tier-0 prompts | 0 | **0 / 113** (Foundation) | Proves `noa.onnx` WASM speed/RAM on iPhone Safari + Android Chrome + desktop, foldable viewport segments, and < 600 KB Home first-load |
| **Wave 1: High-Leverage Core Engines** | **Quiz** (`36`), **Line Matching** (`8`), **Sequences** (`2`) | **+46** | **46 / 113 (40.7%)** | Unlocks nearly half the catalog from 3 engines (`WORD_RELATIONS`, `COMPLETE_SENTENCE` w/ hum boost, `CAPITALS`, all 30+ Torah/Science/Hebrew/Safety/Economy quizzes; `GATES`, `BLESSINGS`, `FRACTIONS`, `NUMBERS`, `COLORS`, `TRIANGLES`, `ANGLES`, `NIQQUD_NAMES`; `SYMBOL_SERIES`, `ARITHMETIC_SERIES`) |
| **Wave 2: Sorting, Reasoning, Logic & Stories** | **Drop & Classification** (`10`), **Visual Patterns** (`6`), **Number Logic** (`4`), **Story Problems** (`3`), **Size Compare & Paint Mixing** (`2`) | **+25** | **71 / 113 (62.8%)** | Adds `PLATES`, `ARK` (spread animation), `ROLES`, `HORMONES`, `STATES`, `MAGNETS`, `DOMAINS`, `KINGDOMS`, `PHYLA`, `CLASSES`; `ODD_ONE`, `MOTION_PATTERNS`, `VISUAL_MATRIX`, `SHAPE_ANALOGY`, `PATTERN_PATCH`, `PAPER_FOLDING`; `NUMBER_FIGURES`, `PICTURE_EQUATIONS`, `HIDDEN_DIGIT`, `INEQUALITIES`; `WORD_PROBLEMS`, `TRAVEL`, `ELECTRIC_POWER` (scratch tables); `SIZE_COMPARE`, `MIX_COLORS` |
| **Wave 3: Spatial Maps, Paintings, Multiplayer & Sacred** | **Placement & Anatomy Cutouts** (`9`), **Paintings Suite** (`4`), **Continents** (`1`), **Tours** (`2`), **Sacred & Timelines** (`5`) | **+21** | **92 / 113 (81.4%)** | Adds `REFUGE`, `ANIMAL_SILHOUETTES`, `COMPASS`, `ELEMENTS`, 5 Anatomy boards (`CIRCULATION`, `DIGESTION`, `NERVES`, `RESPIRATION`, `SKELETON`); `DIFFERENCE` (Canvas edits + 2.25× zoom), `HIDDEN`, `JIGSAW`, `MEMORY` (1–4 local multiplayer); `CONTINENTS`; `TOUR`, `TEMPLE`; `SANCTITY` (3 stages: 10-ring, map, tour), `CAMPS`, `TRIBES`, `FIRST_ZION`, `CHIEF_RABBIS` |
| **Wave 4: Precision Canvas, Simulations & Hebrew Writing** | **Moving Shelves** (`7`), **Fractions Bespoke & Addition** (`4`), **Clock & Mark Angles** (`2`), **Science Sims** (`3`), **Hebrew Writing/Niqqud/Articulation** (`5`) | **+21** | **113 / 113 (100%)** | Completes full parity: 7 `SHELF_*` games; `SLICES`, `BASKET`, `SCALES`, `ADDITION`; `CLOCK`, `MARK_ANGLES`; `TEMPERATURE`, `CIRCUIT`, `LOGIC_GATES`; `TYPING`, `TRACE`, `NIQQUD_DRAW`, `NIQQUD_WORDS`, `ARTICULATION` |

> **Full Inventory Check:** `46 + 25 + 21 + 21 = 113` lessons (36 Quiz + 27 Math + 26 Visual + 12 Science + 6 Hebrew + 5 Sacred + 1 Continents = **113**). Zero gaps, zero duplicates.

### 6.3 Deep Technical Notes on the 5 Trickiest Browser Engines

1. **`TYPING` (Prefix-Locked Hebrew IME Input):**
   - Mobile Hebrew IMEs (Android Gboard, Samsung Keyboard, iOS Hebrew keyboard) fire `compositionstart` / `compositionupdate` / `compositionend` and can attempt bulk replacement or auto-correction.
   - **Solution:** Treat the controlled input as a deterministic reducer over `(lockedPrefix, wrongChar)`:
     - On `beforeinput` / `input` (and finalized at `compositionend`), strip niqqud (`\u0591-\u05C7`), LRM/RLM (`\u200E\u200F`), and leading/trailing spaces; reject pasted/proposed inputs exceeding `48` UTF-16 code units.
     - Re-anchor `selectionStart = selectionEnd = value.length` whenever a user tries to delete inside `lockedPrefix` (preventing selection-delete from erasing locked green letters).
     - Retain at most one wrong Unicode scalar after `lockedPrefix`, underline it red with an accessible cross (`שגוי`), and block further character insertion until that scalar is deleted.
2. **`TRACE` & `NIQQUD_DRAW` (100×100 Stroke Grader & Stylus/Touch Ink):**
   - Port the exact Kotlin/Swift `TraceLetters` model (`27` forms, `5/20/50/80/95` guides, `10/16/none` dash spacing) and grading thresholds (`512`-point cap, `0.65`-unit minimum step, `55–170%` length ratio, `12`-unit endpoint radius, `65` arc-length-resampled points with mean error `≤ 9` and max error `≤ 17`).
   - Use HTML5 `<canvas>` scaled by `window.devicePixelRatio` with `touch-action: none`, `setPointerCapture()`, `getCoalescedEvents()`, and pen palm rejection. Store accepted strokes strictly in normalized `0–100` notebook coordinates so folding/unfolding or toggling `אותיות סמוכות` preserves every stroke sharply.
3. **`DIFFERENCE` & `HIDDEN` (Texture-Preserving Canvas Edits + Synchronized 2.25× Zoom):**
   - Render the `800×450` / `750×500` base painting into an offscreen 2D `<canvas>` and execute the exact region edits exported in `visual.json` (`copyFrom`, `scaleBy`, `mirror`, `tint` with polygon/feathered radial-gradient masks) so no pre-baked variant images are needed and pixel coordinates match Android/iOS identically.
   - Convert the `14`-logical-unit touch tolerance into painting coordinates clamped to `10–45` painting units. Implement synchronized `2.25×` hold-to-zoom loupe (touch long-press + desktop mouse hold/wheel/button).
4. **`MEMORY` (1–4 Local Multiplayer Without Persistence):**
   - Implement the exact revision-guarded turn state machine (`board`, `player`, `revision`) to ignore stale `1.25 s` mismatch concealment timers after quick resets/difficulty changes.
   - Store edited display names (`≤ 12` chars, trimmed single line, clearing restores `שחקן N`) strictly in React memory (never persisted to `localStorage`/`sessionStorage`), honoring `spec.md`.
5. **Offline `HebrewDay` & Israeli Parasha Engine:**
   - Port `HebrewDay.kt` / `Parasha.kt` directly to pure TypeScript (`web/src/core/hebrewCalendar.ts`) with **zero** reliance on browser `Intl.DateTimeFormat` Hebrew-calendar quirks (some older browsers/ICU builds diverge on leap years or Israeli vs Diaspora readings); use pure astronomical/molad arithmetic verified against the entire Android `ParashaTest` vector suite, rechecking on `visibilitychange` (Home visible) and every `30 s`, and freezing `HebrewDay` on game entry.

### 6.4 Extending `tools/spec_sync.py` & `AGENTS.md` to 3-Platform Parity

Introduce 3-platform enforcement cleanly in two stages so ongoing Android/iOS PRs are never blocked prematurely:

- **Stage A (Waves 1–3, Public Incremental Rollout — Approved `D2`):**
  - Add a web route manifest (`web/src/games/registry.ts`) listing implemented game IDs and their lazy screen family.
  - Extend `tools/spec_sync.py` with a `--web-partial` check (run by `.github/workflows/web.yml`): every ID registered in `web/` must match `spec.md`, every `web/src/` product change must reference `spec.md` (or a web-only infrastructure change), and `web/public/generated/catalog.json` must match `spec.md`.
  - **Public live launch starts at Wave 1 (46 full-parity games)** and grows live wave-by-wave (`46 → 71 → 92 → 113`). `generateStaticParams()`, `sitemap.ts`, Home carousels, and Series cards read strictly from the implemented registry so **zero broken cards or "coming soon" stubs** ever appear (Ulpan's built-in 3-state Series filter automatically omits 0-match series and promotes 1-match series to regular single cards).
- **Stage B (Post-Wave 4, Full 113/113 Parity):**
  - Update `tools/spec_sync.py` so **all 113 routes** are validated across Android (`Ulpan.kt`), iOS (`*Game.swift`), **and** Web (`web/src/games/registry.ts`).
  - Update `check_diff(base)` to require changes across all three platforms (`Android`, `iOS`, `Web`) for shared feature changes unless explicitly documented with `Platform exception (Android|iOS|Web) ...` in `spec.md`.
  - Update [`AGENTS.md`](../AGENTS.md) and add `guides/web.md` alongside [`guides/ios.md`](ios.md).

---

## 7. Hosting, URLs, PWA/Offline Lifecycle, Privacy/Legal, Testing & CI/CD

### 7.1 AWS Hosting, Bandwidth Shield & URL Architecture (Approved `D1`)

Today, [`docs/index.html`](../docs/index.html) is published at `https://doradsoft.github.io/Ulpan/` and referenced by Google Play Console, App Store Connect, and [`README.md`](../README.md) as the Hebrew Privacy Policy & Terms of Use. Keeping that GitHub Pages root intact ensures store listings never break while Ulpan's website runs on DoradSoft's existing **AWS (`il-central-1`, Tel Aviv)** infrastructure.

| Layer | Design on AWS (`il-central-1`) | Why It Fits Ulpan (`D1` + `D4`) |
| --- | --- | --- |
| **Day-1 Origin (Shared `t4g.micro` ARM64 EC2)** | Serve the static Next.js export (`web/out/`) directly from disk via the existing reverse proxy (Nginx/Caddy) as a dedicated virtual host / subdomain — **zero Node.js server process** | Uses **< 5 MB RAM** on the 1 GB `t4g.micro` (no competing Node container beside the personal site); native full header control (`COOP`/`COEP`, CSP, immutable `Cache-Control`); serves CI pre-compressed `.br`/`.gz` files with near-zero CPU |
| **Bandwidth Shield (AWS CloudFront + optional S3 static origin)** | Place **CloudFront** in front of the static site (or serve `web/out/` directly from a private **S3 bucket in `il-central-1`** via CloudFront OAC + Response Headers Policy) | AWS CloudFront includes **1 TB/month egress + 10M requests/month always free** (vs. EC2 egress billing after 100 GB/mo), absorbs repeated downloads of `noa.onnx` (16–17 MB) and artwork at edge PoPs, and insulates `t4g.micro` from traffic spikes |
| **Zero-Secret CI Deployment** | GitHub Actions **OIDC → AWS IAM Role** (matching `bible-on-site`'s `cd-aws.yml`) deploys atomically via S3 sync / SSM release swap (blue-green symlink switch on EC2) + selective CloudFront invalidation of only HTML/manifest/SW (leaving hashed assets immutable) | Zero static AWS keys in GitHub secrets; atomic zero-downtime updates; respects `[skip distribution]` |
| **Store Privacy URL Continuity** | Keep `https://doradsoft.github.io/Ulpan/` (`docs/index.html`) untouched for Google Play & App Store; also serve `/privacy/` on the Ulpan website from the exact same source file | Zero app-store compliance risk |

**Routing, SSG & History Rules:**
- Every implemented public route (`/` Home, `/series/[id]` for active series, `/game/[id]` for implemented games, `/privacy`, `/credits`) is statically prerendered (`output: "export"`, `dynamicParams = false`, `trailingSlash: true` for clean Nginx/Caddy/S3 directory indexes without rewrite hacks).
- Map browser Back/Forward cleanly onto `Modal -> Game -> Series -> Home`, preserving Home vertical scroll and carousel page positions on return.
- Emit `sitemap.xml`, `robots.txt`, `llms.txt`, `<link rel="privacy-policy">`, JSON-LD (`EducationalApplication` / `LearningResource`), and Open Graph metadata at build time (mirroring `bible-on-site`'s SEO/AIO contract).
- Never place PII or `MEMORY` local-multiplayer player names in URLs, query strings, or browser history state.

### 7.2 Client-First PWA, Content-Addressed Caching & Bandwidth Minimization (Approved `D4`)

To push maximum work and storage onto the client and minimize recurring AWS egress:

1. **Web App Manifest (`manifest.webmanifest`):**
   - `lang: "he"`, `dir: "rtl"`, `name: "אולפן · Ulpan"`, `short_name: "אולפן"`, `display: "standalone"`, `theme_color: "#126558"`, `background_color: "#FFFAF1"`.
   - Generated icons from `ulpan.webp`: `192×192`, `512×512`, `maskable-512×512` (opaque `#FFFAF1` padding), and `apple-touch-icon` (`180×180`) for iOS Add-to-Home-Screen.
2. **Content-Addressed Manifest-Diffing Service Worker (Zero Re-Download Across Deploys):**
   - **Critical Bandwidth Rule:** Never wipe an entire `ulpan-voice` or `ulpan-media` cache when shipping a code update! Key every static binary/image/model/font by content hash (`noa.<sha8>.onnx`, `animal_camel.<sha8>.webp`, `_next/static/...`) and, on SW activation, diff against the new build's `asset-manifest.json` to evict **only** obsolete hashes. Shipping a bugfix or adding Wave 2 games downloads only the delta (~50–200 KB) — **0 bytes re-downloaded for `noa.onnx` or unchanged artwork**.
   - **Cache Tiers (all `Cache-Control: public, max-age=31536000, immutable` for hashed assets):**
     - `ulpan-shell` (**Precached on install, ~650 KB**): Home HTML + RSC payload, Next.js runtime/shared chunks, WOFF2 fonts, `catalog.json`, `ulpan.webp`, `landscape.webp`, `applause.pcm`, `uh_oh.pcm`, `logo_*.svg`.
     - `ulpan-routes` (**Cache-first on navigation**): each visited `/game/[id]/` & `/series/[id]/` static `index.html` + matching RSC `.txt` payload + lazy game engine chunk — cached together so both client `<Link>` transitions and hard reloads work offline.
     - `ulpan-voice` (**Cache-first, persistent, ~16–17 MB Brotli-11**): `noa.<hash>.onnx`, `noa.json`, pinned `ort-wasm*.wasm` — fetched once on first unmuted game (or idle on non-`saveData` connections), eliminating 100% of server speech egress forever.
     - `ulpan-media` (**Cache-first, persistent**): per-game WebPs (right-sized responsive widths for large scenes), TSV/JSON banks, `study.json`.
3. **Aggressive Client Persistence & Opt-In Full Offline Pack (`שמירה למשחק אופליין`):**
   - Request `navigator.storage.persist?.()` (especially when installed as a PWA) to reduce iOS/Chromium cache eviction — preventing unnecessary repeat downloads from AWS.
   - Provide an unobtrusive "שמירה למשחק אופליין" control in the Home footer (beside `מקורות וקריינות` and `מדיניות פרטיות ותנאי שימוש`) for parents/teachers to pre-cache the entire catalog (~45 MB across all 113 games, static HTML/RSC route pairs, artwork, and `noa.onnx`) on Wi-Fi, with `navigator.storage.estimate()` check, cancelable progress bar, and one-tap "ניקוי מטמון אופליין" reset.
   - Honor `navigator.connection?.saveData` so metered Save-Data clients never trigger unsolicited background prefetching.
4. **Build-Time Pre-Compression & Zero-CPU Serving:**
   - Pre-compress all `.html`, `.txt`, `.js`, `.css`, `.json`, `.tsv`, `.svg`, `.wasm`, and `.onnx` files into `.br` (Brotli level 11) and `.gz` at CI build time so the shared `t4g.micro` EC2 / CloudFront serves maximally compressed bytes with zero runtime CPU overhead.
5. **Safe Service Worker Updates:**
   - Never force-reload while a child is mid-game; activate waiting SW updates smoothly on the next return to Home or fresh tab load.

### 7.3 Security, Privacy & Legal Compliance

1. **Strict Content Security Policy (Limiting Outside Calls to Google Analytics):**
   ```http
   Content-Security-Policy: default-src 'self'; script-src 'self' 'wasm-unsafe-eval' https://www.googletagmanager.com; worker-src 'self'; style-src 'self'; img-src 'self' data: blob: https://*.google-analytics.com; font-src 'self'; connect-src 'self' https://www.googletagmanager.com https://*.google-analytics.com https://*.analytics.google.com; media-src 'self' blob:; object-src 'none'; base-uri 'self'; frame-ancestors 'none'
   Cross-Origin-Opener-Policy: same-origin
   Cross-Origin-Embedder-Policy: require-corp
   Referrer-Policy: no-referrer
   Permissions-Policy: camera=(), microphone=(), geolocation=(), interest-cohort=()
   ```
   - `connect-src` allows no beacon or CDN other than Google Analytics.
   - `Permissions-Policy` explicitly disables camera, microphone, and geolocation, matching `docs/index.html` ("אינה מקליטה קול ואינה ניגשת למיקרופון או למצלמה ... אינה משתמשת ב־GPS").
2. **Privacy Policy & Credits Parity:**
   - Update [`docs/index.html`](../docs/index.html) (`התקדמות ואיפוס`) to explain browser cache / offline PWA storage clearing alongside Android and iOS.
   - Render `מקורות וקריינות` in a scrollable, selectable dialog bundling `gates.txt`, `Assistant` OFL, `Frank Ruhl Libre` OFL, and the exact `onnxruntime-web` MIT license + `ThirdPartyNotices.txt` matching the installed web runtime version.

### 7.4 Automated Testing & Multi-Form-Factor Verification Strategy

Mirror Ulpan's rigorous Android & iOS test discipline across four layers:

1. **Layer 1 — Unit & Cross-Platform Parity Suite (`bun test` / Jest, runs in `< 5 s`):**
   - Validate `hebrewCalendar.ts` against all exported Android `ParashaTest` vectors.
   - Validate catalog & Series 3-state filtering (`0` omit, `1` single card, `2+` Series card), `DealHistory` anti-repeat variety, seasonal preference ordering (`#73`), `TYPING` prefix-lock & IME normalization, `TRACE`/`NIQQUD_DRAW` 65-sample path grader, `FRACTIONS` cross-product scoring, `CLOCK` modulo-720 carry, `MARK_ANGLES` XOR partner sectors, `CIRCUIT` graph connectivity, `LOGIC_GATES` solvability, `MEMORY` revision-guarded turns, and Web Audio post-processing (`NoaInput`, `boostHums`, `applause` 760 ms fade).
2. **Layer 2 — Playwright Multi-Form-Factor & Browser Matrix (Adopting `bible-on-site` Conventions):**
   - Configure `timezoneId: "Asia/Jerusalem"` (critical for Israeli Hebrew calendar & Parasha parity), per-worktree isolated dev ports (so parallel checkouts never collide), and Monocart LCOV coverage merging unit + E2E coverage.
   - **WebKit Web Audio CI Note (learned from `bible-on-site/playwright.recitation.config.ts`):** Playwright's Windows and Linux WebKit builds omit full Web Audio output; run Chromium + Firefox audio/speech E2E tests on Linux (`ubuntu-24.04`) and run the dedicated **WebKit recitation/speech verification job on macOS**.
   - Test across **Chromium**, **WebKit** (Safari engine), and **Firefox** across **7 explicit device profiles**:

   | Profile | Viewport (CSS px) | Input / Modality | Key Assertions |
   | --- | --- | --- | --- |
   | **Foldable Cover** | `280 × 653` | Coarse touch | Zero horizontal overflow; 2-slot carousels; balanced `40 px` page dots; compact toolbar |
   | **Mobile Portrait** | `390 × 844` (WebKit + Chromium) | Coarse touch + safe-area insets | Long-press reads without submitting or opening context menu; `visualViewport` keyboard clearance in `TYPING` |
   | **Mobile Landscape** | `844 × 390` | Coarse touch | Short-window side-by-side split (`ARTICULATION`, `StudyUnit`, `DIFFERENCE`, `CLOCK`) with all targets reachable |
   | **Foldable Flat Inner** | `717 × 512` & `840 × 840` | Coarse touch | Near-square aspect balance; dynamic fold/unfold resize preserves active deal, placements, and ink |
   | **Foldable Dual-Segment** | `2×H` Book (`350 + 16 + 350 × 700`) & `2×V` Tabletop (`700 × 342 + 16 + 342`) | Emulated Viewport Segments | **Zero interactive targets, diagrams, or cards intersect the hinge rectangle** |
   | **Tablet (Full + Split View)** | `768 × 1024`, `1194 × 834`, `375 × 1024` (WebKit + Chromium) | Touch + simulated `pointerType: 'pen'` | Container-query adaptation in Split View; stylus coalesced ink + palm rejection; `MEMORY` 4-player board |
   | **Desktop & Ultrawide** | `1440 × 900` & `2560 × 1080` | Fine mouse + keyboard | Max-width containment (`1260/1320 px`); carousel pauses on hover/focus; Home rejects letter/digit shortcuts; in-game keys + `Escape` + `Enter` |

3. **Layer 3 — Hosted 113-Game Launch, Accessibility & Layout-Shift Gates:**
   - **All-Games Launch Check (`spec.md` parity):** Open every implemented game (all `113` at Wave 4) on muted first launch across Mobile, Tablet, and Desktop; verify nonempty Hebrew question with zero extra taps, zero console/page errors, zero external network requests, and `scrollWidth <= clientWidth`.
   - **Speech Highlight Zero-Shift Check:** Measure `getBoundingClientRect()` of neighboring buttons, formulas, and answer rows before, during, and after `1.3×` bold amber syllable/word highlight — assert `0 px` layout shift.
   - **Accessibility (`@axe-core/playwright`):** Automated WCAG AA contrast, heading hierarchy, ARIA live feedback announcements, disabled difficulty stop exposure, and keyboard-only playability checks.
4. **Layer 4 — Performance & Payload Regression Guardrail (`spec.md` 15% rule):**
   - Measure compressed App Shell transfer size (target `< 600 KB`), `CLS === 0`, First Contentful Paint, and Web Worker `noa.onnx` cold/warm synthesis time in CI; flag any regression `> 15%` against `main`.

### 7.5 CI/CD Workflow Design (`.github/workflows/web.yml`)

Run primarily on fast Linux (`ubuntu-24.04`) runners (with one lightweight macOS job for WebKit Web Audio verification), parallel to existing [`android.yml`](../.github/workflows/android.yml) and [`ios.yml`](../.github/workflows/ios.yml):

```mermaid
flowchart LR
    Trigger["PR / Push to main / Manual"] --> Spec["spec: tools/spec_sync.py"]
    Trigger --> Build["build-unit: shared_export + prepare + tsc + biome lint + unit tests + next build (SSG export) + size & CSP audit"]
    Build --> E2E1["e2e-mobile-foldable (Linux Chromium + WebKit layout)"]
    Build --> E2E2["e2e-tablet-desktop-a11y (Linux Chromium + Firefox)"]
    Build --> E2E3["e2e-launch-suite (All implemented / 113 games + SEO checks)"]
    Build --> Recite["e2e-webkit-speech (macOS WebKit Web Audio + noa.onnx)"]
    Spec --> Gate["verify: All checks green + Monocart LCOV"]
    E2E1 --> Gate
    E2E2 --> Gate
    E2E3 --> Gate
    Recite --> Gate
    Gate -->|"PR"| Preview["Upload Static Preview Artifact / Optional AWS Staging Prefix"]
    Gate -->|"main (unless [skip distribution])"| Prod["Deploy to AWS il-central-1 via OIDC (EC2 Static Vhost / S3 + CloudFront)"]
```

- **Affected-Test Speedup (mirroring `bible-on-site`'s `e2e-impact` & Ulpan's `tools/dirty_tests.py`):** Maintain an E2E impact map so PRs touching only a single game folder (`web/src/games/<family>/`) run that family's unit + Playwright specs (plus fast Home smoke); PRs touching `core/`, `speech/`, `app/`, `components/`, or `main` run the complete multi-browser & 113-game matrix.
- **Release Discipline:** Honor `[skip distribution]` in squash commit messages on `main` (skipping production deploy while keeping all CI tests green), matching Android and iOS conventions.

---

## 8. Risk Register, Owner Decisions & Execution Checklist

### 8.1 Technical Risk Register & Mitigations

| ID | Risk | Impact | Likelihood | Concrete Mitigation |
| --- | --- | --- | --- | --- |
| **R1** | **iOS Safari WASM RAM pressure** when unpacking int8 `noa.onnx` (~70–90 MB peak linear memory) | Tab reload / speech fallback on older iPhones | Medium | Validate on real iPhone in Wave 0 spike; strictly 1 Worker + 1 `InferenceSession`; transfer `Float32Array` zero-copy; call `session.release()` on Home/idle; graceful `ההקראה אינה זמינה` fallback |
| **R2** | **Safari/WebKit lacks native Ogg Vorbis decoding** in `AudioContext.decodeAudioData()` | Broken Tier-0 fast prompts on iOS/macOS | High (if unaddressed) | Transcode web Tier-0 prompts to individual **M4A (AAC-LC) or MP3** files at build time instead of reusing Android's `.ogg` zip |
| **R3** | **iOS Safari 7-day cache eviction** for unvisited non-installed sites | Re-download of `noa.onnx` after a week of inactivity | Medium | Keep Home shell ~600 KB + Tier-0 prompts instant; request `navigator.storage.persist?.()`; provide clear Add-to-Home-Screen PWA instructions for frequent offline users |
| **R4** | **Missing `COOP`/`COEP` headers** in local dev or proxy misconfiguration | `SharedArrayBuffer` unavailable (no multi-threaded WASM) | Low (controlled on AWS) | Configure `COOP`/`COEP` natively on the AWS EC2 Nginx/Caddy vhost (and CloudFront Response Headers Policy); verify headers in E2E; auto-fallback to `numThreads = 1` if non-isolated |
| **R5** | **Hebrew IME composition bugs in `TYPING`** across Gboard, Samsung Keyboard, iOS Safari | Broken prefix-locking or double-typed Hebrew letters | Medium | Isolate prefix-lock reducer with full `compositionstart`/`update`/`end` & `beforeinput` handling; test on physical Android, iOS, Windows, and macOS Hebrew keyboards before Wave 4 sign-off |
| **R6** | **Foldable Viewport Segments browser fragmentation** | Dual-segment CSS ignored on some foldable browsers | Medium | Treat single-pane Container Query layouts (including ultra-narrow `280 px` cover & near-square `717–840 px` inner views) as universal baseline; layer `@media (horizontal/vertical-viewport-segments: 2)` cleanly as progressive enhancement |
| **R7** | **3-platform feature drift** (Android + iOS + Web diverging over time) | Inconsistent Torah sources, scoring, or missing games | Medium | Unify `tools/shared_export/` immediately in Wave 0; export deterministic golden test vectors; enforce 3-platform checks in `tools/spec_sync.py` once Wave 4 completes |
| **R8** | **Breaking store privacy policy URL** (`https://doradsoft.github.io/Ulpan/`) | Google Play / App Store compliance issue | Low (with guardrail) | Keep `docs/index.html` intact at root unless Play Console & App Store Connect privacy URLs are updated in coordination |
| **R9** | **Next.js App Router offline RSC payload gaps** (missing `.txt` payloads when navigating offline via `<Link>`) | Client transitions fail offline even if HTML cached | Medium | Cache each route's `index.html` + RSC `.txt` payload pair together in `ulpan-routes`; verify both `<Link>` navigation and hard reload offline in Playwright; include all active static route pairs in the opt-in offline pack |
| **R10** | **AWS EC2 egress & `t4g.micro` burst limits** under viral traffic or repeated `noa.onnx` downloads | Unexpected egress charges or CPU credit drain | Medium (if unmitigated) | Serve pre-compressed `.br`/`.gz` static files (zero Node process, zero runtime compression); content-addressed manifest-diffing SW cache (zero re-downloads across deploys); add CloudFront (`1 TB/mo` always-free tier) in front of EC2 or S3 origin before high traffic |

### 8.2 Locked Architectural Decisions (`D1–D4`)

All four pre-Wave-0 owner decisions are confirmed:

1. **D1 — Hosting (`AWS il-central-1`):** Host the static Next.js export (`web/out/`) on DoradSoft's existing **AWS (`il-central-1`, Tel Aviv)** infrastructure — starting on the shared **`t4g.micro` (ARM64) EC2** via static Nginx/Caddy vhost (zero Node server RAM overhead, full `COOP`/`COEP`/CSP header control, pre-compressed Brotli-11/gzip files), with a drop-in **CloudFront (1 TB/month always-free egress) + optional S3 static origin** bandwidth shield, deployed via GitHub Actions OIDC. Keep `https://doradsoft.github.io/Ulpan/` (`docs/index.html`) untouched for store privacy links.
2. **D2 — Public Launch Timing (`Ship Immediately at Wave 1`):** Do **not** wait for all 113 games. Publish live starting at **Wave 1 (46 full-parity games)** and expand incrementally on `main` (`46 → 71 → 92 → 113`), exposing only implemented games in `generateStaticParams()`, `sitemap.ts`, Home carousels, and Series cards so every live screen is 100% polished with zero stubs.
3. **D3 — Stack (`Next.js 16 SSG + React 19 + Bun + Biome`):** Aligned with `bible-on-site`'s proven Next.js 16 SSG architecture (`output: "export"`, `generateStaticParams`, `next/dynamic(..., { ssr: false })` client game engines, `serverExternalPackages: ["onnxruntime-web"]`, `next/font/local`, Playwright + Monocart LCOV, unified `tools/shared_export/`).
4. **D4 — Client-First Compute & Bandwidth Minimization:** Push all possible compute and storage onto the client — 100% local `noa.onnx` synthesis, client-side Canvas/SVG rendering & painting edits, content-addressed manifest-diffing Service Worker caches (so deploys never evict unchanged `noa.onnx` or 21 MB WebPs), Brotli-11 pre-compression, responsive WebP widths, `navigator.storage.persist?.()`, Tier-0 bypassed permanently once `noa.onnx` is cached, and opt-in full offline pack ("שמירה למשחק אופליין").

### 8.3 Concrete Execution Checklist

#### Phase 0 — Shared Pipeline & Web Spike (`Wave 0`)
- [ ] Refactor `ios/tools/{visual,math,hebrew,sacred}.py` into `tools/shared_export/` and verify `ios/setup.sh` produces byte-identical output.
- [ ] Add `tools/export_vectors.py` for Hebrew calendar (`ParashaTest`), `TYPING`, `TRACE`, `MARK_ANGLES`, and `FRACTIONS` golden parity vectors.
- [ ] Scaffold `web/` (Next.js 16 `output: "export"` + React 19 + TypeScript strict + Bun + Biome + Playwright w/ `Asia/Jerusalem` TZ + `.github/workflows/web.yml`).
- [ ] Implement `web/scripts/prepare.mjs` (shared JSON export, `logo_*.xml` → SVG, TTF → WOFF2, `ort-wasm*.wasm` staging into `public/ort/`, PWA manifest icons, Safari-safe Tier-0 prompts, Brotli-11 + gzip pre-compression, and `asset-manifest.json` content hashes).
- [ ] Build & benchmark `noa.worker.ts` (`onnxruntime-web` in `serverExternalPackages`) + `WebBoardReader` + `AudioContext` 60 fps syllable highlighting on physical iPhone Safari, Android Chrome, foldable emulator, and desktop.
- [ ] Implement SSG routes (`/`, active `/series/[id]`, implemented `/game/[id]`, `/privacy`, `/credits`, `sitemap.ts`, `robots.txt`, `llms.txt`, JSON-LD), content-addressed manifest-diffing Service Worker, and responsive client App Shell (`mobile`, `foldable cover/inner/dual-segment`, `tablet`, `desktop`), `HebrewDay` calendar, Home, `StudyUnit` (`48` units), `InfoDialog`, `AdvanceButton`, and `useSpokenControl`.
- [ ] Provision AWS deployment path on `il-central-1` (static Nginx/Caddy vhost on shared `t4g.micro` with `COOP`/`COEP`/CSP/Brotli-static + optional CloudFront `1 TB/mo` free-tier distribution + GitHub Actions OIDC IAM role).

#### Phase 1 — Public Launch: Core Reusable Engines (`Wave 1`: 46 / 113 games — Live on AWS!)
- [ ] Implement **Quiz** engine (`36` games, including `COMPLETE_SENTENCE` hum boost and `CAPITALS` regional/world map toggle).
- [ ] Implement **Line Matching** engine (`8` games: `GATES`, `BLESSINGS`, `FRACTIONS`, `NUMBERS`, `COLORS`, `TRIANGLES`, `ANGLES`, `NIQQUD_NAMES`) with ResizeObserver anchors & foldable Book-mode hinge bridging.
- [ ] Implement **Sequence** engine (`2` games: `SYMBOL_SERIES`, `ARITHMETIC_SERIES`).
- [ ] Run Playwright multi-form-factor + `@axe-core` + zero-layout-shift highlight + offline SW cache-diff verification across all 46 games, and publish Wave 1 live!

#### Phase 2 — Sorting, Reasoning, Logic & Stories (`Wave 2`: 71 / 113 games)
- [ ] Implement **Drop & Classification** engine (`10` games: `PLATES`, `ARK`, `ROLES`, `HORMONES`, `STATES`, `MAGNETS`, `DOMAINS`, `KINGDOMS`, `PHYLA`, `CLASSES`).
- [ ] Implement **Visual Patterns** (`6`), **Number Logic** (`4`), **Story Problems** (`3` w/ editable scratch tables), and **Size Compare / Mix Colors** (`2`).
- [ ] Verify Torah/rabbinic artwork details (including `ברכת כהנים` at actual display sizes across mobile/desktop) and scoring regression tests.

#### Phase 3 — Spatial Placement, Maps, Paintings, Multiplayer & Sacred (`Wave 3`: 92 / 113 games)
- [ ] Implement **Placement & Anatomy Cutouts** (`9` games: `REFUGE`, `ANIMAL_SILHOUETTES`, `COMPASS`, `ELEMENTS`, 5 Anatomy boards).
- [ ] Implement **Paintings Suite** (`4` games: `DIFFERENCE` Canvas edits + 2.25× zoom, `HIDDEN`, `JIGSAW`, `MEMORY` 1–4 local multiplayer).
- [ ] Implement **Continents** (`1`), **Tours** (`2`: `TOUR`, `TEMPLE`), and **Sacred & Timelines** (`5`: unified 3-stage `SANCTITY`, `CAMPS`, `TRIBES`, `FIRST_ZION`, `CHIEF_RABBIS`).

#### Phase 4 — Precision Canvas, Simulations, Hebrew Writing & Full Parity (`Wave 4`: 113 / 113 games)
- [ ] Implement **Moving Shelves** (`7` games) with 60 fps lanes and 2/3-column responsive threshold (`510 px`).
- [ ] Implement **Fractions Bespoke & Addition** (`4`: `SLICES`, `BASKET`, `SCALES`, `ADDITION`), **Clock** (`1`), and **Mark Angles** (`1`).
- [ ] Implement **Science Simulations** (`3`: `TEMPERATURE`, `CIRCUIT`, `LOGIC_GATES`).
- [ ] Implement **Hebrew Writing, Niqqud & Articulation** (`5`: `TYPING`, `TRACE`, `NIQQUD_DRAW`, `NIQQUD_WORDS`, `ARTICULATION`) and test stylus + mobile Hebrew IMEs on physical devices.
- [ ] Enable PWA Service Worker, optional full offline cache download, and updated [`docs/index.html`](../docs/index.html) browser-storage notice.
- [ ] Promote Web to a mandatory 3rd platform in [`tools/spec_sync.py`](../tools/spec_sync.py), update [`AGENTS.md`](../AGENTS.md) & [`README.md`](../README.md), add `guides/web.md`, and pass the full 113-game multi-form-factor CI launch suite.
