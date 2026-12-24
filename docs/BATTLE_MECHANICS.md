# Battle Mechanics Reference

DexTactics includes a deterministic, offline tactical battle simulator supporting solo, doubles, multi-battles, Gym challenges, and replay export.

## Formats & Rulesets

- **Formats**: `1v1 Singles`, `2v2 Doubles`, `Multi` (shared-side trainers with independent benches), and custom GM encounters.
- **Rulesets**: Supports main-series damage formulas, STAB, type effectiveness, weather/terrain multipliers, grounding checks, entry hazards (e.g. Stealth Rock), ability triggers, status conditions, and Terastallization.
- **Turn Resolution**: Moves are queued per active slot (`A1`, `A2`, `B1`, `B2`), ordered by priority and computed Speed, and resolved deterministically via `BattleEngine.resolveTurn`.

## Determinism, RNG & Undo

- **Seeded RNG**: Each live match tracks its deterministic RNG state across turns and Undo snapshots. Saved replays exported via `ReplayCodec` persist flattened turn-by-turn event logs (`dextactics-replay-v1`) rather than full state snapshots.
- **Undo**: Stepping back restores the prior turn snapshot cleanly before committing further actions.
- **Outcome Tracking**: `MatchOutcomeTracker` commits W/L and KO deltas to the offline Trainer Card **exactly once** per completed battle. Starting a rematch resets the tracker so repeated wins are counted accurately without double-counting the previous finish.
- **Automatic Badge Unlocks**: Battles initiated from an Atlas `GYM` or `LEAGUE` pin carry a `PendingGymBadge`. Defeating the leader unlocks that badge in the Badge Case on the first victory.

## Pixel Turf, FX & Accessibility

- **Animated Pixel Battle Turf**: Arena backdrops shift with active biome and weather using crisp pixel-art geometry (`FilterQuality.None`).
- **Move FX & Hit-Stop**: Moves trigger type-colored pixel bursts, brief lunge/recoil offsets, screen shake, and impact hit-stop frames via `BattleFxEngine`.
- **Reduced Motion**: Enabling **Reduced Motion** suppresses shake, particle bursts, and looping ambient motion while keeping HP bars, status badges, and turn feedback readable.
- **Battle Result Banner**: When a match finishes, `BattleVictoryBanner` displays the winner, turn count, KO tally for both sides, and `48.dp` **REMATCH** / **REPLAY** actions.

## Replays

Completed battles can be saved to the local Room database and inspected later without network access.
