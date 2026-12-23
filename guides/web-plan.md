# Ulpan Web Platform Plan (3rd Platform)

> **Status:** Living architectural & implementation plan on branch `third_platform_planning_website` (baseline commit `a8ebf39`, 113 lessons).
> **Scope:** Adding a full-parity **Website / PWA** alongside native Android (Kotlin/Compose) and iOS (SwiftUI), engineered across **mobile, foldable, tablet, and desktop** form factors.

---

## 1. Executive Summary & Non-Negotiable Product Invariants

Ulpan (**אולפן**) already ships two native clients — Android (phones, tablets, and Google Play Games on PC) and iOS (iPhone, iPhone Duo, and iPad) — governed by a single product contract in [`spec.md`](../spec.md) and verified by [`tools/spec_sync.py`](../tools/spec_sync.py). Adding a **Web platform** expands Ulpan to Chromebooks, Windows/macOS/Linux browsers, school computer labs, tablets, foldables, and phones without requiring app store downloads.

The Web platform **must** preserve every product invariant defined in [`AGENTS.md`](../AGENTS.md) and [`spec.md`](../spec.md):

1. **Torah & Rabbinic Accuracy:** Strictly Orthodox Judaism (`תורה שבכתב` and `תורה שבעל פה`), verified against primary sources, preserving all period/custom/opinion qualifications, illustration details (e.g., `ברכת כהנים` finger spacing and hand elevation), Hebrew vocalization/spelling, and contextual IPA pronunciation. No slogans in the UI.
2. **Zero Accounts, Zero Ads, Zero Tracking, Zero Third-Party Runtime Calls:**
   - No sign-in, cookies, analytics, telemetry, error-reporting beacons, or third-party CDNs (including **no Google Fonts CDN** — serve bundled `Assistant` and `Frank Ruhl Libre` self-hosted).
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

Because Ulpan already has 22,152 lines of Kotlin/Compose on Android and 13,446 lines of SwiftUI on iOS, choosing the web stack requires evaluating code reuse honestly against web UX quality, Hebrew RTL/IME fidelity, foldable support, accessibility, and mobile Safari constraints.

### 3.1 Candidate Options Comparison

| Criterion | Option A: Web-Native TypeScript + React + Vite + Canvas/SVG + `onnxruntime-web` (**Recommended**) | Option B: Kotlin / Compose Multiplatform for Web (Wasm/Skiko) | Option C: Hybrid (KMP Kotlin/JS Logic + React/TS UI) |
| --- | --- | --- | --- |
| **Hebrew RTL & IME (`TYPING` prefix-lock)** | Native `<input dir="rtl">` + full `CompositionEvent` control across Android Gboard, iOS Safari, macOS, Windows | Canvas-emulated text input; notorious Hebrew RTL/IME composition & mobile soft-keyboard glitches | Native DOM `<input>`, same as Option A |
| **Accessibility (ARIA, VoiceOver, TalkBack, NVDA)** | First-class semantic HTML, ARIA live regions, selectable text in credits/privacy, roving tabindex | Canvas-rendered UI relies on synthetic accessibility shadow tree; brittle in RTL Hebrew screen readers | First-class DOM accessibility |
| **Foldable Viewport Segments & Responsive CSS** | Native CSS `@media (horizontal-viewport-segments: 2)`, `env(viewport-segment-*)`, `@container` queries, `dvh`, safe-area insets | No native CSS Viewport Segments / Container Queries; manual canvas viewport plumbing | Native CSS, same as Option A |
| **Initial Load & Mobile Memory (iOS Safari)** | **~120–250 KB** gzipped app shell; leaves full RAM headroom for `noa.onnx` (20 MB + runtime tensors) | Adds **5–10 MB** Skiko/Compose Wasm + high Canvas/WebGL heap; risks iOS Safari tab jetsam when combined with `noa.onnx` | Adds Kotlin stdlib JS/Wasm overhead (~150–400 KB) + dual Gradle/Node build chain |
| **iOS Safari Compatibility** | 100% baseline support (iOS 17+ Safari, Chrome, Edge, Firefox) | WasmGC Safari support improved recently, but Skiko WebGL/memory/IME quirks persist on iPhone/iPad | Good, but debugging Kotlin-to-TS interop adds friction |
| **Code Reuse & Parity Maintenance** | Shares 100% of `spec.md`, `catalog.json`, `study.json`, TSV banks, artwork, `noa.onnx`, and deterministic golden test vectors (same proven model as iOS!) | Reuses Compose screens, though Android-specific APIs (`AssetManager`, `AudioTrack`, `MediaCodec`, `android.icu`, `LocalContext`) still require abstraction/rewrites | Reuses pure Kotlin models, but requires refactoring 31 Android packages into `commonMain` before shipping anything |
| **Playwright E2E & Visual Testing** | Native DOM/ARIA selectors (`data-testid`, roles), zero-flake visual & layout-shift checks | Opaque `<canvas>` requires coordinate-based testing; cannot assert DOM text/layout bounds easily | Native DOM testing |
| **Contributor Velocity & CI Speed** | Fast Vite builds (<15s), Vitest (<5s), pure Linux CI without Gradle/Xcode | Requires full JDK + Gradle + Wasm toolchain in Web CI | Requires Gradle + Node/Vite in every Web CI run |

### 3.2 Recommended Architecture (Option A)

Adopt a **Web-Native TypeScript + React 19 + Vite PWA** in a new top-level `web/` directory, mirroring the proven architectural boundary already used by `ios/`:

- **UI Framework:** **React 19 + TypeScript (strict)** + **Vite** — tiny runtime, mature pointer/drag/accessibility primitives, effortless code-splitting per game family (`React.lazy`).
- **Styling:** **Modern CSS (CSS Modules + Design Token Custom Properties)** — leveraging native logical properties (`margin-inline-start`, `padding-inline`), CSS Container Queries (`@container`), CSS Viewport Segments (`horizontal-viewport-segments`, `vertical-viewport-segments`), and `prefers-reduced-motion` / `forced-colors` without runtime CSS-in-JS overhead.
- **2D Graphics & Interactive Boards:**
  - **SVG** for crisp vector UI, card logos (`logo_*.xml` → `.svg`), line-matching connectors, geometry diagrams (`TRIANGLES`, `ANGLES`, `MARK_ANGLES`), clock face (`CLOCK`), compass (`COMPASS`), circuits (`CIRCUIT`), logic gates (`LOGIC_GATES`), sacred concentric diagrams (`SANCTITY`, `CAMPS`, `TRIBES`), maps (`REFUGE`, `TEMPLE` overlay), and articulation pins.
  - **HTML5 2D Canvas (`OffscreenCanvas` where supported)** for pixel-accurate painting edits (`DIFFERENCE` copy/scale/mirror/tint with feathered masks), `HIDDEN` 2.25× zoom loupe, `JIGSAW` clipped Bezier pieces, and high-frequency 120 Hz ink rendering (`TRACE`, `NIQQUD_DRAW`).
- **Offline Speech & Audio:** Dedicated **Web Worker** hosting **`onnxruntime-web`** (WASM SIMD + optional multi-thread when cross-origin isolated) driving the exact bundled `noa.onnx` + `noa.json`, synchronized against **Web Audio API (`AudioContext.currentTime`)** for 60 fps syllable/word highlighting.
- **Shared Data & Contract Layer:** Refactor the existing `ios/tools/*.py` exporters into a platform-neutral **`tools/export_shared.py`** (or `tools/shared_data/`) module consumed by **both** `ios/setup.sh` and `web/scripts/prepare.mjs`, while extending `tools/spec_sync.py` to validate all three platforms (`Android`, `iOS`, `Web`).

### 3.3 High-Level Three-Platform System Architecture

```mermaid
flowchart TD
    Spec["spec.md (Single Product Contract)"] --> Sync["tools/spec_sync.py (3-Platform Validator)"]
    AndroidSrc["android/ (Kotlin Sources, Assets, Drawables, noa.onnx)"] --> Export["tools/export_shared.py (Shared Data & Art Pipeline)"]
    Spec --> Export

    Export --> AndroidApp["Android App (Kotlin + Jetpack Compose)"]
    Export --> iOSApp["iOS App (SwiftUI + ONNX Runtime ObjC)"]
    Export --> WebApp["Web PWA (TypeScript + React + Vite)"]

    Sync --> AndroidApp
    Sync --> iOSApp
    Sync --> WebApp

    subgraph WebRuntime ["Web Client Runtime (web/)"]
        Shell["Responsive Shell (Mobile / Foldable / Tablet / Desktop)"]
        Engines["~19 Reusable Game Engines (Lazy-Loaded Chunks)"]
        SpeechWorker["Speech Web Worker (onnxruntime-web + noa.onnx)"]
        AudioEngine["Web Audio Clock & Syllable Highlighter"]
        SW["Service Worker + Cache API (Offline PWA)"]
        Shell --> Engines
        Engines --> AudioEngine
        AudioEngine <--> SpeechWorker
        SW -.-> Shell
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
└── web/                          # New 3rd platform (TypeScript + React + Vite PWA)
    ├── package.json
    ├── vite.config.ts
    ├── scripts/prepare.mjs       # Runs tools/shared_export + XML->SVG + TTF->WOFF2 + manifest
    ├── public/                   # Generated ignored assets/ or static PWA icons & SW assets
    ├── src/
    │   ├── app/                  # Router, URL state, Home, Series, Filters, InfoDialogs, StudyUnit
    │   ├── core/                 # HebrewDay calendar, DealHistory, RNG, Spec types, Responsive hooks
    │   ├── speech/               # BoardReader, WebAudio clock, Worker bridge, noa.worker.ts, PreRecorded fallback
    │   ├── components/           # GameToolbar, AdvanceButton (1.8s fill), SpokenText, DragDrop, ZoomLoupe
    │   └── games/                # ~19 lazy-loaded game engine families (quiz, matching, shelves, ...)
    └── tests/
        ├── unit/                 # Vitest parity tests + cross-platform golden vectors
        └── e2e/                  # Playwright multi-form-factor & 113-game launch suite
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

## Upcoming Plan Sections (In Progress)

- [x] **Section 1–3:** Foundation, Inventory & Architecture Decision
- [x] **Section 4:** Responsive & Multi-Form-Factor UX Architecture (Mobile, Foldable, Tablet, Desktop)
- [ ] **Section 5:** Offline Hebrew Speech (`noa.onnx`), Web Audio & Asset Delivery Strategy
- [ ] **Section 6:** Shared Data Pipeline, 113-Game Rollout Roadmap & 3-Platform Spec Parity
- [ ] **Section 7:** Hosting, URLs, PWA/Offline Lifecycle, Privacy/Legal, Testing & CI/CD
- [ ] **Section 8:** Risk Register, Owner Decisions & Execution Checklist
