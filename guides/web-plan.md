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

## Upcoming Plan Sections (In Progress)

- [ ] **Section 4:** Responsive & Multi-Form-Factor UX Architecture (Mobile, Foldable, Tablet, Desktop)
- [ ] **Section 5:** Offline Hebrew Speech (`noa.onnx`), Web Audio & Asset Delivery Strategy
- [ ] **Section 6:** Shared Data Pipeline, 113-Game Rollout Roadmap & 3-Platform Spec Parity
- [ ] **Section 7:** Hosting, URLs, PWA/Offline Lifecycle, Privacy/Legal, Testing & CI/CD
- [ ] **Section 8:** Risk Register, Owner Decisions & Execution Checklist
