# Contributing to Reti Chess

Bug reports, FIDE edge-case tests, tactical puzzles, and clean pull requests are welcome.

## Design Guardrails

Reti is intentionally quiet, tactile, and 100% offline. Before proposing a feature, check that it fits these principles:

- **Zero network permissions, zero accounts, zero bloat.** Reti must never add `INTERNET`, analytics, ads, or heavy icon packs (keep custom hairline vectors in `RetiIcons.kt`).
- **Board first, minimal chrome.** Keep the main screen uncluttered, the commentary centered and balanced (`LineBreak.Strategy.Balanced`), and contextual navbar buttons visible only when relevant.
- **Fair play where it counts.** Never enable Undo or Coaching Hints in **Pass & Play**, **Tabletop**, **Ascent**, or **Puzzles**.
- **Five cohesive tables.** Visual changes should harmonize across all five themes (both dark and light surfaces).
- **AGPL-3.0 compliance.** All contributions are licensed under AGPL-3.0; do not import incompatible proprietary assets or code.

## Development Setup

Requires **JDK 17** and **Android SDK 36**:

```bash
# Verify commonMain purity & run all shared + Android unit tests (FIDE perft, engines, Maia-3, commentary, hints, puzzles, Ascent)
./gradlew :shared:compileCommonMainKotlinMetadata :shared:jvmTest testDebugUnitTest

# Build debug APKs
./gradlew :app:assembleDebug

# Build R8-minified per-ABI release APKs + release lint
./gradlew :app:assembleRelease
```

## Pull Request Checklist

- Unit tests pass (`./gradlew :shared:compileCommonMainKotlinMetadata :shared:jvmTest testDebugUnitTest`), and new chess, puzzle, commentary, or Ascent logic includes pure-Kotlin tests under `shared/src/commonTest/kotlin/com/reti/app/`.
- Release build and lint pass with zero warnings or errors (`./gradlew :app:assembleRelease`).
- UI changes look balanced across both dark (`Modern`, `Walnut`) and light (`Washi`, `Ronin`, `Fable`) tables.
- Keep commits focused and update `CHANGELOG.md` for user-visible changes.
