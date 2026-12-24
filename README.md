<div align="center">

# DexTactics

**Offline-first Android Pokémon tactical companion, battle simulator, playable Bag, and procedural 3D TTRPG World Atlas.**

Built with **Kotlin**, **Jetpack Compose**, **Material 3** (Warm Paper Day & Twilight Dark), **OpenGL ES 2.0**, and **Room v14** — strictly offline with zero accounts or logins required.

[![Release](https://img.shields.io/badge/Release-v1.0.0--rc1-DC2626)](https://developer.android.com)
[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose BOM](https://img.shields.io/badge/Compose_BOM-2026.06.01-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Room](https://img.shields.io/badge/Room_DB-v14_(30_Tables)-4CAF50)](https://developer.android.com/training/data-storage/room)
[![SDK](https://img.shields.io/badge/API-23%E2%80%9337-0284C7)](https://developer.android.com/tools/releases/platforms)
[![Tests](https://img.shields.io/badge/Unit_%26_Robolectric-31_Suites-10B981)](#testing)

</div>

---

## Table of Contents

- [Overview](#overview)
- [Core Features](#core-features)
  - [Pokédex, Dossiers & Dex Locator](#pokédex-dossiers--dex-locator)
  - [Team Builder Pro](#team-builder-pro)
  - [Battle Arena, Playable Bag & Dual-Screen Tablets](#battle-arena-playable-bag--dual-screen-tablets)
  - [Planetary World Atlas & Town Districts](#planetary-world-atlas--town-districts)
  - [Tools, Nuzlocke & Campaign Suite](#tools-nuzlocke--campaign-suite)
  - [Type Effectiveness Matrix](#type-effectiveness-matrix)
- [Visual Direction, Accessibility & Performance](#visual-direction-accessibility--performance)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Database Schema & Migrations](#database-schema--migrations)
- [Tech Stack](#tech-stack)
- [Getting Started](#getting-started)
- [Testing](#testing)
- [Release Candidate Status (`v1.0.0-rc1`)](#release-candidate-status-v100-rc1)
- [Attribution & Disclaimer](#attribution--disclaimer)

---

## Overview

DexTactics organizes competitive play, casual campaigns, and tabletop GM workflows across **6 adaptive top-level tabs** (bottom `NavigationBar` on phones, side `NavigationRail` on tablets and foldables `≥ 720.dp`):

| Tab | Purpose |
| --- | --- |
| **Dex** | Cached Pokédex index, dual-type/stat filters, Pokémon Dossiers, **Dex Locator**, and Warm Paper Day / Twilight Dark theme toggle |
| **Teams** | Team Builder with folders, tags, favorites, legality checks, Showdown import/export, QR sharing, and W/L tracking |
| **Battle** | **1v1**, **2v2**, **2-vs-1**, and **2-vs-2 Multi** simulator with pixel turf, move FX, **playable Bag** (Poké Balls with live odds, Potions, Revives), **720.dp+ dual-screen panes**, AI, Undo, and Game Master controls |
| **Atlas** | 3D OpenGL ES pixel planet globe, **Active Session Strip**, Town Districts (Poké Center, Poké Mart, Gyms, Harbor), chunked maps, Fog of War, persistent dungeons, Journal, Groups, Reroll Names, and Map Painter |
| **Tools** | Tactical utilities and offline Campaign Suite: `Calc`, `1vAll`, `Compare`, `Speed`, `Replays`, `Wiki`, `Catch`, **GM Suite** (`DICE` / `INIT` / `CARDS`), **Nuzlocke Runs**, **Shiny Hunts**, **Gym League Bracket**, **PC Box**, **Trainer Card & Badge Case**, **Living Dex**, **Expedition Log**, and Extras |
| **Types** | Interactive 18×18 type matchup matrix and dual-type defensive coverage analyzer |

---

## Core Features

### Pokédex, Dossiers & Dex Locator
- **One-Time PokéAPI Sync & Local Cache**: Fetches the Pokémon roster, species stats, moves, abilities, and evolution chains once via Retrofit/Moshi and persists them locally in **Room v14**.
- **Search & Multi-Filter Grid**: Full-text search (Room **FTS4**), generation filters, dual-type filters, BST/Speed thresholds, sort modes (`#ID`, `A-Z`, `Saved`, `BST`, `Speed`, `Atk`, `SpA`, `HP`), and shiny sprite toggle.
- **Dex Locator** (`DexLocatorSheet`): Reverse habitat lookup straight from a Pokémon's Dossier or the Campaign Hub showing matching regions, biomes, encounter methods (`GRASS`, `SURF`, `OLD`, `GOOD`, `SUPER`), time windows (`MORN` / `DAY` / `NIGHT`), exact `%` slot odds, level bands, and `ENDEMIC` / `MIGR` tags — with **one-tap jump** to the matching Atlas region.
- **DS Pixel UI & Bundled Fonts**: Crisp Gen 4–5 pixel art framing using local `.ttf` fonts (`Silkscreen`, `IBM Plex Sans`, `IBM Plex Mono`, `Rubik`).

### Team Builder Pro
- **Squad Management**: Folders, tags, favorites, duplication, reordering, role balance, **18×N coverage multiplier matrix**, `SynergyGrade` (`S`–`D`), one-tap offline **AUTO-FIX** picks, legality checks, and local W/L tracking.
- **Full Build Editor**: Level, gender, shiny flag, alternate form ID, Nature, Ability, Held Item, IVs, EVs (or **Champions** stat points), Tera Type, and 4 moves.
- **Import / Export / Share**: **Pokémon Showdown** text codec with live line-level validation preview dialog and pure-Kotlin **QR Code** matrix generator (`QrMatrixEncoder`).

### Battle Arena, Playable Bag & Dual-Screen Tablets
- **4 Formats**: `1v1` Singles, `2v2` Doubles, `2-vs-1` Asymmetric (boss raids / tabletop encounters), and `2-vs-2` Multi.
- **Rulesets & Gimmicks**: **Mainline** and **Champions** rulesets with toggles for Mega Evolution, Z-Moves, Dynamax, and Terastallization.
- **Playable Bag Inventory Drawer** (`BagInventoryDrawer` + `BagItemEngine`):
  - **BALLS**: Throw Poké Balls, Great Balls, and Ultra Balls inside Battle with live `CaptureRateEngine` catch percentages, shake checks, and catch-confirm chimes.
  - **MEDICINE**: Apply Potions, Super Potions, and Revives directly to active/bench Battle allies or saved Team members mid-run (with clamping, full-HP/fainted guards, and HP target pickers).
  - **FIELD**: Trigger **Escape Ropes** for fast safe exit inside Dungeons and use **Travel Rations** overworld supplies — backed atomically by `SessionWalletStore`.
- **Dual-Screen Tablet Layout**: Automatically splits `LiveBattleArena` at **`maxWidth >= 720.dp`** into a DS-style dual-pane view (animated Stage + Battle Feed on the left, Speed Order + Command Deck + Bag on the right).
- **Animated Pixel Battle Turf, FX & Chiptune SFX** (`BattleFxEngine` + `BattleStagePixelFx` + `DsChiptuneSynth`): Elliptical DS-style turf platforms matched to active terrain and weather, move-type pixel FX bursts, hit-stop freeze, white damage blink, micro screen-shake, Gen 5-style HP drain pacing, and zero-asset synthesized chiptune SFX (`HEAL_CHIME`, `MART_COIN`, `ENCOUNTER_ALERT`, `CAPTURE_CONFIRM`).
- **Controls & AI**: Seeded deterministic RNG (`BattleRngState`), Skip turn, full Undo snapshot stack, Pass-and-Play local multiplayer, **Offline AI** (Easy / Normal / Hard), and live **Game Master** overrides.

### Planetary World Atlas & Town Districts
A deterministic procedural planet and multi-region TTRPG campaign atlas running completely offline:

- **GPU 3D Pixel Planet Globe** (`PlanetGlEngine` + `HdPlanetTextureBaker`): OpenGL ES 2.0 globe with virtual-pixel FBO blit, hoisted shader uniforms, branch-free Bayer4 dithering, `RGB_888` EGL surface, split-pass baking (albedo, Sobel normals, FBM clouds, ocean mask, night harbor lights), auroras, eclipses, axial rings, orbiting moon, and software fallback when EGL is unavailable.
- **Unified Live-Loop & Active Session Strip** (`ActiveSessionStrip` + `SessionWalletStore`): Collapsible DS pixel field bar showing persistent Poké Dollars, clickable **BAG** shortcut, party HP pips, and active Nuzlocke run status (`caught/lost`, level cap).
- **Town Districts** (`TownInteriorDialog` + `TownDistrictEngine`):
  - **Poké Center**: Instant party healing with synthesized chime.
  - **Poké Mart**: Buy Poké Balls, Potions, Revives, Escape Ropes, and Rations into your persistent Bag.
  - **Town Gym**: Deterministic climate- and level-scaled Gym Leader rosters with badge unlock and prize Poké Dollars upon victory (`BattleSessionResultBar`).
  - **Harbor**: Sail directly between connected world regions.
- **Deep Simulation & Persistence**:
  - **Journal** (`world_chronicle`): Timestamped campaign history logging gym clears, dungeon clears, Nuzlocke catches/losses, discoveries, and custom notes.
  - **Groups** (`faction_states`): 4 local groups (`Route Patrol`, `Woods Keepers`, `Stone Miners`, `Harbor Club`) with strength, capitals, `Reset Group Names`, and `NEUTRAL` / `ALLIED` / `RIVAL` diplomacy toggles.
  - **Persistent Dungeons** (`dungeon_progress`): Multi-floor procedural caves/shrines (`DungeonExplorerDialog`) remembering player floor, keys, unlocked doors, looted chests, switches, and Fog of War — plus an in-dungeon **Bag** button for Potions, Revives, and Escape Rope exit.
  - **Region Painter Overrides** (`region_painter_overrides`): Custom elevation, biome, road, river, fog, and secret-pin edits layered cleanly over deterministic world generation.
- **Every Landmass, Migrations & Encounters**: Navigable continents/archipelagos, stepped pixel-dash seasonal migration arcs, endemic species pins, biome/method/time/weather/season encounter tables, weighted A* travel planning (`WorldTravelPlanner`), 6 naming cultures, and portable `dextactics-atlas-v1` JSON export/import.

### Tools, Nuzlocke & Campaign Suite
- **Tactical Calculators**: Exact 16-roll Damage Calculator (`Calc`) with OHKO/2HKO/3HKO DP, speed-tier matrix + EVs-to-outspeed solver; Meta Gauntlet (`1vAll`); side-by-side `Compare`; `Speed` tracker; deterministic `Replays` with JSON codec; offline `Wiki`; and **Capture Calculator** (`CaptureCalcSection`).
- **TTRPG GM Suite** (`GmSuiteSection`): Polyhedral Dice Roller (`d4`–`d100`, ADV/DIS, DC checks), persistent Room v14 **Initiative Ladder** (Trick Room & turn wrap), and **GM Encounter Cards** (`WILD`/`TRAINER`/`RIVAL`/`BOSS`, CR score, loot/notes, one-tap **SEND TO ARENA**).
- **Challenge & Progression Trackers**:
  - **Nuzlocke Runs & Route Encounters** (`nuzlocke_runs`, `nuzlocke_encounters`): Duplicate clause, Set mode, hardcore level caps, and direct battle result recording (`CAUGHT` / `LOST` / `FLED`).
  - **Shiny Hunt Chains** (`shiny_hunts`): Method odds calculator, Charm toggle, live counter, and catch archive.
  - **Gym League Bracket** (`gym_league_nodes`): Ordered league progression with W/L tracking and arena launch.
- **Offline Campaign Hub** (`CampaignHubSection` + `TrainerLivingDexSection`): **PC Box**, flip-style **DS Trainer Card**, velvet **Interactive Badge Case** with polish scrubbing and chime audio, **Living Dex Tracker** (6-column nearest-neighbor grid synced with PC Box), **Expedition Log**, and **Extras** (Battle Puzzles, Draft Mode, Local Stats, `BackupCodec` JSON export/import).

### Type Effectiveness Matrix
- Interactive 18×18 offense/defense chart with instant dual-type multipliers and color-blind-friendly type badges.

---

## Visual Direction, Accessibility & Performance

- **Warm Paper Day & Twilight Dark**: Semantic `DexColors` / Material 3 palettes verified for **WCAG AA (`≥ 4.5:1`)** primary-ink contrast across backgrounds, surfaces, and recessed panels in both light and dark modes.
- **DS Gen 4–5 Craft & Accessibility**: Double-beveled pixel windows, `Silkscreen` pixel display headers, nearest-neighbor sprite scaling, **`48.dp` minimum touch targets** across interactive controls, TalkBack `contentDescription` semantics, `Modifier.testTag(...)` hooks, Large Text scaling, Color-Blind type tags, and Reduced Motion support.
- **Zero-Quality-Drop Ultra Optimization (Tuned for 2–3 GB RAM Devices)**:
  - **GLES & Texture Baking**: Virtual-pixel FBO blit, hoisted shader uniforms, branch-free Bayer4 dithering, `RGB_888` EGL surface, pooled scratch buffers in `HdPlanetTextureBaker`, direct native `ByteBuffer` reuse, and `glTexSubImage2D` fast path.
  - **Chunk & Sprite Pooling**: Pooled `pinGrid` scratch arrays and targeted `invalidateRegion` in `DsPixelChunkRasterizer`, size-bucketed Coil requests (`SpriteRequestFactory`), and automatic cache trimming on `onTrimMemory` / `onLowMemory`.
  - **Battle & Compose Speed**: Flat O(1) type matchup matrix in `MainlineMechanics`, tightened `BattleAi`, draw-phase deferred weather/terrain VFX, stable Compose compiler config (`app/compose_compiler_config.conf`), and explicit `Lazy*` keys.
  - **SQLite, R8 & Baseline Profile**: Low-RAM adaptive SQLite page cache (4 MB low-RAM / 8 MB standard), WAL mode, `PRAGMA optimize`, unused dependencies stripped (`kotlin-reflect` dropped via KSP Moshi codegen), tightened `app/proguard-rules.pro`, R8 minification & resource shrinking, and expanded `app/src/main/baseline-prof.txt`.
  - **Live Diagnostics HUD** (`PerfDiagnosticsSheet`): Inspects Room v14 entity counts, native/Java heap, `lowMemory` flag, chunk cache budget, DB + WAL bytes, one-tap **Trim Caches**, stress-spin benchmarks, and an optional 2 Hz floating **`PerfMiniHudChip`**.

---

## Architecture

DexTactics uses **MVVM + pure-Kotlin domain separation**. All simulation, ecology, pathfinding, locator indexing, Bag logic, battle FX specs, codecs, and procedural generation live under `domain/` for fast local JVM testing without an emulator.

```mermaid
flowchart TB
    subgraph UI["UI Layer (Jetpack Compose + Material 3)"]
        Screens["6 Adaptive Screens & Dialogs<br/>(35 screen files · 13 shared components)"]
        AtlasGpu["OpenGL ES 2.0 Pixel Globe & Chunked Map<br/>(7 map files · PlanetGlEngine · ChunkedAtlasRenderer)"]
        Fx["Pixel Battle FX · Chiptune Synth · Sprite Factory"]
        Theme["DexTacticsTheme (Warm Paper Day & Twilight Dark)"]
    end

    subgraph State["Presentation State"]
        VM["DexTacticsViewModel<br/>(StateFlow + lifecycle-aware collection)"]
        Wallet["SessionWalletStore<br/>(SharedPrefs Poké Dollars & Bag counts)"]
    end

    subgraph Domain["Pure Kotlin Domain Layer (69 files)"]
        Battle["BattleEngine · BattleAi · BattleFxEngine<br/>Rulesets · RNG · Puzzles · GameMaster"]
        BagLoop["BagItemCatalog · BagUseEngine<br/>TownDistrictEngine · LiveLoopCoordinators"]
        World["PlanetAtlasEngine · PlanetaryWorldEngine<br/>HdPlanetTextureBaker · EncounterTableEngine<br/>DexLocatorEngine · LivingDexAggregator"]
        Sim["WorldTravelPlanner · DungeonGenerator<br/>RegionalQuestEngine · WorldFrontsAndFactionsEngine"]
        Codecs["WorldAtlasCodec · ShowdownCodec<br/>ReplayCodec · BackupCodec · QrMatrixEncoder"]
    end

    subgraph Data["Offline Data Layer"]
        Repo["DexRepository"]
        Room["Room v14 Database<br/>(30 Entities incl. FTS4 · 11 Migrations)"]
        Api["PokeApiService<br/>(One-time Retrofit + Moshi cache sync)"]
    end

    Screens --> VM
    Screens --> AtlasGpu
    Screens --> Fx
    Theme --> Screens
    VM --> Domain
    VM --> Wallet
    VM --> Repo
    Repo --> Room
    Repo --> Api
```

---

## Project Structure

```text
app/src/main/
├── baseline-prof.txt                 # Compose/ART Baseline Profile for hot paths
└── java/com/example/
    ├── DexTacticsApplication.kt      # App startup & memory-trim cache cleanup
    ├── MainActivity.kt               # Edge-to-edge host, adaptive NavBar/NavRail (≥ 720.dp)
    ├── data/
    │   ├── DexRepository.kt          # Offline-first Room & PokéAPI repository
    │   ├── SessionWalletStore.kt     # Lightweight persistent wallet & Bag counts
    │   ├── local/
    │   │   ├── DexDatabase.kt        # Room v14 DB + MIGRATION_3_4 .. MIGRATION_13_14
    │   │   ├── DexDao.kt             # Queries, FTS4, badges, Nuzlocke, Chronicle & indexes
    │   │   └── DexEntities.kt        # 30 @Entity tables
    │   └── remote/
    │       └── PokeApiService.kt     # PokéAPI v2 Retrofit service
    ├── domain/                       # 69 pure-Kotlin engine, ecology, Bag & codec files
    └── ui/
        ├── DexTacticsViewModel.kt    # Central StateFlow holder & background builders
        ├── map/                      # 7 GPU/chunk renderer & perf detection files
        ├── components/               # 13 reusable components (BagDrawer, SessionStrip, FX, etc.)
        ├── screens/                  # 35 screens, dialogs & district overlays
        └── theme/                    # Warm Paper Day / Twilight Dark palettes & bundled fonts
```

---

## Database Schema & Migrations

Room database (`dextactics.db`) is at **version 14** with **30 entities** (including FTS4 virtual search) and **11 explicit non-destructive migrations**, using WAL mode, adaptive page cache sizing, `PRAGMA temp_store = MEMORY`, `PRAGMA synchronous = NORMAL`, and `PRAGMA optimize`.

| Group | Entities |
| --- | --- |
| **Pokédex Cache (8)** | `PokemonIndexEntity`, `PokemonDetailEntity`, `PokemonUserMetaEntity`, `EvolutionChainEntity`, `MoveCacheEntity`, `MoveIndexEntity`, `AbilityIndexEntity`, `AbilityCacheEntity` |
| **Teams & Battles (4)** | `TeamEntity`, `TeamMemberEntity`, `BattleReplayEntity`, `BattleLogEntity` |
| **World Atlas (3)** | `TtrpgWorldEntity`, `TtrpgRegionEntity`, `TtrpgPinEntity` |
| **Campaign & Search (5)** | `PcBoxEntity`, `TrainerProfileEntity`, `BadgeCaseEntity`, `ExpeditionLogEntity`, `SearchIndexFtsEntity` |
| **GM Suite (2)** | `GmEncounterCardEntity`, `InitiativeEntryEntity` |
| **Challenges & League (4)** | `NuzlockeRunEntity`, `NuzlockeEncounterEntity`, `ShinyHuntEntity`, `GymLeagueNodeEntity` |
| **Living World v14 (4)** | `WorldChronicleEntity`, `FactionStateEntity`, `DungeonProgressEntity`, `RegionPainterOverrideEntity` |

| Migration | Summary |
| --- | --- |
| `MIGRATION_3_4` | Enriched move metadata, team folders/tags/W-L, member form/shiny/Champions stats, and deterministic replays |
| `MIGRATION_4_5` | Added `ttrpg_worlds`, `ttrpg_regions`, and `ttrpg_pins` with foreign-key cascades and indexes |
| `MIGRATION_5_6` | Added naming culture, silhouette, and route label columns to `ttrpg_regions` |
| `MIGRATION_6_7` | Added Fog of War, party coordinates, and pin `dossierJson` |
| `MIGRATION_7_8` | Added `pc_box_entries`, `trainer_profile`, and `expedition_log` tables |
| `MIGRATION_8_9` | Added planetary world metadata, archipelago/tier columns, `fogBitsetBlob`, and `dex_search_fts` (FTS4) |
| `MIGRATION_9_10` | Added composite query indexes on `pokemon_index`, `team_members`, `ttrpg_regions`, and `pc_box_entries` |
| `MIGRATION_10_11` | Added Living Dex tracking, extended `trainer_profile` card/stats/polish fields, `badge_case_entries`, and 5 composite indexes |
| `MIGRATION_11_12` | Added `gm_encounter_cards` and `initiative_entries` for persistent tabletop GM tools |
| `MIGRATION_12_13` | Added `nuzlocke_runs`, `nuzlocke_encounters`, `shiny_hunts`, and `gym_league_nodes` |
| `MIGRATION_13_14` | Added `world_chronicle`, `faction_states`, `dungeon_progress`, and `region_painter_overrides` |

---

## Tech Stack

| Category | Library / Version |
| --- | --- |
| **Language & Build** | Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.14`, Java `11` |
| **Android SDK** | `minSdk 23`, `compileSdk 37`, `targetSdk 37` |
| **UI** | Jetpack Compose BOM `2026.06.01`, Material 3, Material Icons Extended, Activity Compose `1.10.1` |
| **Architecture** | Lifecycle / ViewModel Compose `2.8.7`, Kotlin Coroutines `1.10.2` |
| **Persistence** | Room `2.7.0` (`runtime`, `ktx`, `compiler`, FTS4) + SharedPreferences (`SessionWalletStore`) |
| **Networking & Media** | Retrofit `2.12.0`, Moshi KSP codegen `1.15.2`, OkHttp `4.10.0`, Coil Compose `2.7.0` |
| **Release & Optimization** | R8 (`isMinifyEnabled` + `isShrinkResources`), Compose Baseline Profile (`baseline-prof.txt`), compiler stability config |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2`, Compose UI Test |
| **Bundled Fonts** | `silkscreen.ttf`, `ibm_plex_sans.ttf`, `ibm_plex_mono.ttf`, `rubik.ttf` |

---

## Getting Started

1. **Clone the repository**
   ```bash
   git clone <your-repo-url>
   cd DexTactics
   ```
2. **Open in Android Studio** (AGP `9.1.1`, JDK `17+` Gradle runner with Java `11` target) or build from the command line.
3. **No API keys or accounts required**: PokéAPI v2 is public for the optional one-time cache sync; all teams, Bag items, Poké Dollars, PC Box entries, Trainer Card stats, Badges, Living Dex progress, Nuzlocke runs, Chronicle logs, battles, and worlds live strictly offline on-device.
4. **Build the APK**
   ```bash
   ./gradlew assembleDebug
   ```
5. **First-launch sync**: Open the **Dex** tab online once to cache species data and sprites for instant offline lookup across every tab.

---

## Testing

All **31 test suites** run locally on the JVM (unit tests + Robolectric) with no emulator required:

```bash
./gradlew :app:testDebugUnitTest
```

| Area | Suites |
| --- | --- |
| **Core, Optimization & Persistence (8)** | `RoomMigrationTest`, `AuditRegressionTest`, `OptimizationZeroRegressionTest`, `DsExpansionAndPerfTest`, `MainlineMechanicsTest`, `AllOutUpgradeTest`, `ExampleUnitTest`, `ExampleRobolectricTest` |
| **Battle Engine (6)** | `Phase1EngineTest`, `Phase2SkipTest`, `Phase3MultiBattleTest`, `Phase4TeamBuilderTest`, `Phase5ArenaAndGmTest`, `Phase6ExtrasTest` |
| **Live Loop, Bag & Theme (4)** | `PlayableBagAndThemeTest`, `UnifiedLiveLoopTest`, `LiveLoopsAndHitTest`, `NextGenExpansionTest` |
| **World Atlas, Planet & GM (13)** | `WorldAtlasEngineTest`, `PlanetAtlasAndUniversalPerfTest`, `PlanetaryAndEcologyInvariantTest`, `EncounterTableAndLandmassTest`, `HdPlanetEngineTest`, `AtlasEcologyAndStreamingTest`, `AtlasOverhaulTest`, `AtlasPolishAndPhasesTest`, `AtlasSimulationAndPerfTest`, `AtlasV3AndPerfTest`, `DsPixelAtlasAndUltraPerfTest`, `HardwareAndGmSuiteTest`, `NaturalNamingAndRerollTest` |

---

## Release Candidate Status (`v1.0.0-rc1`)

- **Version**: `versionName = "1.0.0-rc1"`, `versionCode = 1`.
- **Database**: Room v14 (30 tables, 11 non-destructive migrations `3→4` … `13→14`).
- **Release Readiness**: R8 code minification and resource shrinking enabled with audited `proguard-rules.pro` and Compose Baseline Profile. Provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables when signing the final upload AAB/APK outside AI Studio.

---

## Documentation

- **[World Atlas & GM Guide](docs/WORLD_ATLAS_GM_GUIDE.md)** — Procedural regions, Fog of War, ecological placement, and `dextactics-atlas-v1` JSON schema.
- **[Battle Mechanics Reference](docs/BATTLE_MECHANICS.md)** — Formats, deterministic turn resolution, outcome/badge tracking, and pixel FX.
- **[Contributing Guide](CONTRIBUTING.md)** — Offline-first conventions, Room migrations, and local test commands.
- **[License](LICENSE)** — MIT License.

---

## Attribution & Disclaimer

- Pokémon data and artwork are fetched from **[PokéAPI](https://pokeapi.co/)**, an open, free-to-use Pokémon data API.
- **Unofficial Fan Project**: DexTactics is an unofficial, non-commercial fan companion app. Pokémon, Pokémon character names, and related trademarks are the property of Nintendo, Game Freak, and The Pokémon Company. This project is not affiliated with, endorsed by, or sponsored by any of them.
