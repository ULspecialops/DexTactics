# World Atlas & GM Guide

DexTactics ships a procedural planetary atlas built for tabletop RPG campaigns and solo exploration. Every continent, island chain, and archipelago generated on the globe becomes a playable region with layered maps, Fog of War, ecological habitats, and deterministic encounter tables.

## Core Concepts

### Planetary Globe & Regions
- **Seeded world generation**: Each world seed produces tectonic landmasses, elevation, moisture, and climate zones. Major landmasses become standalone regions; small nearby islets are grouped into named archipelagos.
- **GPU & fallback rendering**: The 3D globe uses OpenGL ES (`PlanetGlEngine`) with split-bake texture reuse and a crisp software pixel fallback on constrained devices.
- **Live overlays**: Enable **Migration Arcs** and **Endemic Pins** in the globe Layers sheet. Tapping an endemic pin opens the regional exclusive roster dialog; tapping a migration arc inspects the route and records it on your Trainer Card sighting counter.

### Layered Regional Maps
- **Surface / Sky / Underground**: Regions support multi-layer exploration linked by portal diamonds.
- **Fog of War**: Stored compactly as a `fogBitsetBlob` per region. Toggle **GM View** to reveal hidden routes, shrines, and roaming legendaries without altering player fog state.
- **Travel Planner**: A* pathfinding computes routes across roads, terrain, and sea lanes with time-of-day and supply estimates.
- **Atmospheric & Season Simulation**: Seasons (`SPRING`, `SUMMER`, `AUTUMN`, `WINTER`), time-of-day, and regional weather (`CLEAR`, `RAIN`, `STORM`, `SNOW`, `SAND`) feed directly into pixel palettes and encounter rolls.

### Ecological Encounter Placement
- **Biome & Guild Tables**: Species placement respects main-series habitats, time-of-day windows, weather modifiers, rarity tiers, and starter-route protection.
- **Dex Locator**: From a species dossier, jump straight to matching habitat tiles on the regional map. Selecting a habitat focus pans to `(tileX, tileY)` and opens the `TileInspectorDialog` with slot odds and encounter actions.
- **Dynamic Events**: Mass Outbreaks and roaming legendaries patrol valid habitat waypoints and surface live cues on the map overlay.

### Gym Leaders & Automatic Badges
- Challenging a `GYM` or `LEAGUE` pin launches the Battle Arena with that leader's signature roster and regional weather.
- Winning the match for the first time automatically unlocks the corresponding entry in the **Badge Case** and increments your Trainer Card W/L and KO totals.

## `dextactics-atlas-v2` / `v1` JSON Schema Summary

Worlds are exported by default using the compressed `dextactics-atlas-v2` envelope (`DEFLATE` + `Base64`), while imports remain backward-compatible with uncompressed `dextactics-atlas-v1` JSON:

| Field (`v2` envelope) | Type | Notes |
| --- | --- | --- |
| `format` | `String` | `"dextactics-atlas-v2"` |
| `encoding` | `String` | `"deflate-b64"` |
| `rawBytes` | `Int` | Uncompressed UTF-8 JSON byte count |
| `data` | `String` | Base64-encoded DEFLATE payload (decompression capped at 16 MB) |

Inside the uncompressed `dextactics-atlas-v1` payload (flat top-level structure):

| Field (`v1` payload) | Type | Notes |
| --- | --- | --- |
| `id` / `name` / `seed` | `String` / `String` / `Long` | World identity and deterministic seed |
| `sizePreset` / `allowedGenerations` / `gmNotes` | `String` / `Array<Int>` / `String` | World configuration and GM notes |
| `regions[]` | `Array` | Playable regions with `id`, `name`, `width`, `height`, `minLevel`, `maxLevel`, `namingCulture`, `routeLabels`, `fogOfWar`, encoded terrain grids |
| `links[]` | `Array` | Sea lanes & connections (`fromRegionId`, `toRegionId`, `linkType`) |
| `pins[]` | `Array` | Settlements, Gyms, League, Dungeons, Shrines with `tileX`, `tileY`, `category`, `discovered`, and optional nested `dossier` object |

> Keep `format` unchanged when sharing campaign JSON files so imports validate cleanly across devices.
