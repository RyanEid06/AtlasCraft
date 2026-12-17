# AtlasCraft - World Geography

AtlasCraft 2.3.1 Hybrid is an offline Android geography game (Android 7.0/API 24 and later). Home, Atlas, Practice and Progress cover **197 country entries**, World and Pacific maps, **42 ordinary practice modes** plus guided daily challenge, daily puzzle, daily replay and skill review. It keeps practice, preferences and learning evidence locally. It contains no account, analytics or network permission.

The Hybrid redesign keeps Home, Atlas, Practice and Progress familiar. Daily Learning opens with a real flag and place details; Browse Countries pairs each flag with the country and capital. Atlas keeps the map first, with searchable map layers and a list for named places. The Atlas also has flashcards, two-country comparison and physical geography reference views. The Rivers collection pairs its directory with projected river courses. Saved sets, set history, daily learning and local reminders remain available. Progress includes a mastery map, mistake notebook, learning paths and measured recall summaries. The learning track puts the next recommended level first and keeps practice levels available independently. Optional English pronunciation uses an installed offline Android voice only.

**Study first.** Use a guided lesson or mark material studied in Atlas to
unlock practice. Home's **Review what I've learned** uses all recorded study,
not just this week's activity. The correct answer has to be from studied
material; multiple-choice decoys can be unfamiliar. Ranking and comparison
rounds require that every fact needed to solve them has been studied. The
daily puzzle opens once you have studied a country on the map.

The **Daily Puzzle** gives you up to five map guesses and its own solve streak. Three optional practice challenges draw on studied material without affecting that streak. The learning track leads from orientation through map, flag, capital and mixed recall. The home-screen widget has one action and resumes available play.

Zoom into the Atlas to reveal landmarks and physical features. Guides cover all 197 countries and 11 detailed offline 3D expeditions. Thousands of other reference points use coarse measured regional terrain, not individual landmark models. See the [expedition sources and build notes](native/expedition/README.md).

### Build, test and update

Build with JDK 21 and Android SDK/Build Tools 36. For the full game, use the [pinned Godot integration](native/expedition/README.md) and the ARM64 phone or x86-64 emulator target.

```powershell
.\android\gradlew.bat -p native :app:testDebugUnitTest :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest
```

`native/app/build/outputs/apk/debug/app-debug.apk` is a developer test build. The release output `native/app/build/outputs/apk/release/app-release-unsigned.apk` is not installable until signed. An existing install needs the same authorized signing certificate for an in-place upgrade. If certificates differ, do not uninstall before exporting and verifying a native backup. Debug APKs and legacy browser exports are not permanent native upgrade paths.

Automatic backups are optional and use your chosen folder. Backup files are checksummed, not encrypted. The app does not choose a cloud provider; a cloud-backed folder may be synced by its own provider. See [native build and data notes](native/README.md) and the [verification report](native/VERIFICATION.md) for sources, restore details, test evidence and release limitations.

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
