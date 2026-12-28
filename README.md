# DexTactics

An offline-first Android companion for Pokémon fans, competitive players, and tabletop GMs. It packs a cached Pokédex, team builder, turn-based battle simulator, playable Bag, and a procedural 3D world atlas into one app — with no accounts, no logins, and no backend required.

Built with Kotlin, Jetpack Compose, Material 3 (day and twilight dark themes), OpenGL ES 2.0, and Room v14.

## What's inside

The app is split into six main tabs (bottom bar on phones, side rail on tablets and foldables):

- **Dex** — One-time PokéAPI cache sync with fast offline search, generation/type/stat filters, shiny sprites, full dossiers, and a **Dex Locator** that shows where a Pokémon spawns across your generated atlas regions.
- **Teams** — Team builder with folders, tags, legality checks, Showdown import/export, QR sharing, HP/PP/XP squad vitals, evolution & move-learning prompts, and a coverage matrix.
- **Battle** — Play 1v1, 2v2, 2-vs-1 boss raids, or 2-vs-2 Multi battles with offline AI, Undo, playable Bag items (Poké Balls with live catch odds, Potions, Revives), battle music with SFX ducking, and post-battle XP bars, loot, and faint status. Splits into a DS-style dual-pane view on wider screens.
- **Atlas** — Procedural 3D pixel planet globe and multi-region TTRPG maps with town districts (Poké Center, Poké Mart, Gyms, Harbor), roaming wild sprites and route trainers, persistent multi-floor dungeons, fog of war, faction states, campaign journal, and a map painter.
- **Tools** — Damage/capture/speed calculators, replays, GM suite (dice roller, initiative tracker, encounter cards), Nuzlocke runs (with optional auto-enforcement for fainting, dupes, and shiny clauses), Casual/Standard/Hardcore difficulty presets, shiny hunt chains, gym league bracket, PC Box, trainer card, badge case, living dex, audio mixer, and unified v2 backup/restore.
- **Types** — Interactive 18×18 type chart and dual-type defensive matchup checker.

## Running it locally

1. Clone the repo and open it in Android Studio (AGP `9.1.1`, Java `11` target).
2. No API keys or accounts are needed. PokéAPI v2 is public for the optional first sync.
3. Build a debug APK from the terminal:
   ```bash
   ./gradlew assembleDebug
   ```
4. Open the **Dex** tab online once to cache Pokémon data and sprites. After that, everything stays on your device.

## Tests

There are 41 local unit and Robolectric test suites — no emulator needed:

```bash
./gradlew :app:testDebugUnitTest
```

## GitHub Actions APK builds

Pushing to `main`/`master`, tagging `v*`, opening a PR, or triggering the workflow manually runs `.github/workflows/build.yml`, which uploads both:

- `dextactics-debug-apk`
- `dextactics-release-apk`

By default, release builds use a temporary CI keystore so you can test and sideload right away. If you want release APKs signed with your own key, add these repository secrets for a keystore using the alias `upload`:

- `KEYSTORE_BASE64` — base64-encoded `.jks` file
- `STORE_PASSWORD`
- `KEY_PASSWORD`

When building a release APK locally outside AI Studio, set `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` in your environment.

## More docs

- [World Atlas & GM Guide](docs/WORLD_ATLAS_GM_GUIDE.md)
- [Battle Mechanics Reference](docs/BATTLE_MECHANICS.md)
- [Contributing Guide](CONTRIBUTING.md)
- [License (MIT)](LICENSE)

## Note

Pokémon data and sprites come from [PokéAPI](https://pokeapi.co/). DexTactics is an unofficial, non-commercial fan project and isn't affiliated with Nintendo, Game Freak, or The Pokémon Company.
