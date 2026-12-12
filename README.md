# AtlasCraft — World Geography

AtlasCraft 2.0 is an offline Android geography trainer. The native app covers **197 country entries** with bundled maps and flags, daily challenges and puzzles, saved practice sets, spaced review, local backups and a home-screen widget. Home, Atlas, Practice and Progress are available from first launch.

Build the Android app with JDK 21 and Android SDK 36.

```powershell
.\android\gradlew.bat -p native :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The local debug APK is written to `native/app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions packages separate native and legacy artifacts. See [native build and data notes](native/README.md) and the [verification report](native/VERIFICATION.md).

## Legacy browser and Capacitor project

The original browser trainer and Capacitor Android wrapper remain available for the 195-entry legacy catalog. Their browser SQLite data and exports use the original format.

## Features

- **Three Dedicated Game Modes**
  - **Countries**: *Find on Map* (tap a country border directly) and *Name Highlight* (identify a highlighted country from 4 choices).
  - **Capitals**: *Capital Match* (multiple-choice) and *Locate on Map* (tap the country matching the given capital).
  - **Flags**: *Flag to Country*, *Country to Flag*, and *Flag on Map*.
- **Flexible Continent Filtering**: Practice any single continent, combine two or more continents, choose presets (*All the World*, *Americas*, *Europe + Asia*), and pick round sizes (`10`, `20`, or `All`).
- **Interactive Map**: HiDPI Canvas2D rendering over Natural Earth topology with drag-to-pan, pinch/wheel/button zoom, microstate & island target pins, glowing touch/hover outlines, and green/red answer feedback.
- **Learning Studio**: Study separately from quizzes using the interactive **Map Atlas**, swipeable **Flashcards**, and searchable **List Directory**.
- **Local SQLite Persistence**: Stores attempts, completed rounds, per-country progress, unlocked achievements, custom explorer username/emblem, sound preference, and Light/Dark theme locally in SQLite (`sql.js` WebAssembly persisted to IndexedDB), with `.sqlite` database export.
- **Offline PWA Support**: Workbox precaching stores the app shell, flags, map topology, and SQLite WASM binary for offline play and home-screen installation.

## Tech Stack

- **Frontend**: React 19, TypeScript, Tailwind CSS v4, Lucide icons
- **Cartography & Flags**: `d3-geo`, `topojson-client`, `world-atlas`, `country-flag-icons`
- **Persistence**: `sql.js` (SQLite compiled to WebAssembly) + IndexedDB
- **Build & PWA**: Vite, `vite-plugin-pwa` (Workbox)

## Getting Started

### Installation

```bash
npm install
```

### Development Server

```bash
npm run dev
```

Runs the app on `http://localhost:3000`.

### Run Tests

```bash
npm test
```

### Type Check

```bash
npm run lint
```

### Production Build

```bash
npm run build
```

Preview the production build locally with `npm run preview`.

## Project Structure

```text
public/
  sql-wasm.wasm          # SQLite WASM runtime served for offline persistence
  icon.svg, pwa-*.png    # App icons & maskable PWA icons
src/
  data/                  # 195-country dataset (ISO codes, capitals, coordinates, facts)
  db/                    # sql.js schema, IndexedDB persistence, queries & export
  game/                  # Quiz generation, scoring, achievements, and pauseable timers
  components/            # WorldMap, PlayHub, QuizArena, LearnMode, HistoryView, ProfileView
  hooks/                 # Swipe navigation, online status, and PWA install prompt hooks
  utils/                 # Web Audio feedback synthesizer
```

## Offline & Data Notes

- All geography data, SVG flags, map geometry, and the SQLite WASM binary are precached by the service worker for offline usage.
- All user data stays strictly on the device inside browser IndexedDB; you can export a `.sqlite` backup or reset progress anytime from **Profile**.
