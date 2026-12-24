# Contributing to DexTactics

Thank you for helping improve DexTactics. This project is strictly offline-first, zero-login, and built with Kotlin, Jetpack Compose, Material 3, Room, and OpenGL ES.

## Ground Rules

- **Offline-first & zero logins**: All Trainer Card stats, Badges, Living Dex progress, teams, battles, and worlds stay on-device in Room. Do not introduce cloud auth or mandatory accounts.
- **DS Gen 4–5 visual discipline**: Keep UI crisp and game-authentic (`Silkscreen`, `IBM Plex Sans`, `IBM Plex Mono`, `Rubik`), sharp `2.dp`–`4.dp` beveled frames, zero emoji/sparkle filler, and terse labels.
- **Accessibility**: Maintain `48.dp` minimum touch targets on interactive controls, meaningful `contentDescription` labels, and honor the Reduced Motion toggle for animations, shake, and hit-stop.
- **Modular files**: Prefer focused domain coordinators and sub-view files over growing large screen files.

## Room Database Migrations

DexTactics is currently on **Room schema v14** (30 entities, including FTS4 search).

1. Never use destructive fallback migrations for user data.
2. Add an explicit `Migration(from, to)` object in `DexDatabase.kt` and register it in the builder.
3. Add or update assertions in `RoomMigrationTest.kt` to verify column defaults, indexes, and preserved rows.

## Verification

Run local JVM and Robolectric tests before opening a pull request:

```bash
./gradlew :app:testDebugUnitTest
```

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

Optional release shrink check:

```bash
./gradlew :app:minifyReleaseWithR8
```

## Pull Request Checklist

- Unit tests cover new domain engines or coordinators.
- No hardcoded API keys, `local.properties`, or signing config edits.
- New user-facing copy follows terse DS game style and includes TalkBack semantics.
- Documentation in `README.md` or `docs/` is updated if schemas, formats, or public controls change.
