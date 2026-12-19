# Reti Architecture

Reti is a **Kotlin Multiplatform + Compose Multiplatform** chess app targeting **Android (API 26–36)** and **iOS (iOS 16+)**, with zero DI frameworks, zero network permissions, and a strict boundary between pure shared code (`:shared`) and thin platform shells (`:app` and `iosApp`).

## Module Layout

- **`:shared` (`shared/src/commonMain`)** — 100% pure Kotlin & Compose Multiplatform (zero `android.*`, `java.*`, `org.json.*`, or `UIKit` imports):
  - `com.reti.app.chess` — Pure domain logic with zero upward dependencies: `BoardState`, `MoveGen` (FIDE legal moves, Zobrist hashing, FEN/SAN/UCI, `perft`), `GameConfig` (`GameMode`, `ClockPreset`), `GameRules`, `OpeningBook`, `KotlinChessEngine` (Negamax + Alpha-Beta + Quiescence + TT + tapered PeSTO + continuous Elo & centipawn-loss probe), `Maia3Codec` + `Maia3Engine` (backed by platform `MaiaModelRunner`), `MoveCommentator` (move commentary & coaching hints), `AscentModels` + `AscentEngine` (Elo ladder, dual rating estimator & persistent rank badges), and `PuzzleCatalog` (20 offline puzzles & studies).
  - `com.reti.app.data` — `KeyValueStorage` interface, `RetiModels`, and `RetiGameStore` (`kotlinx.serialization` DTOs preserving backward compatibility with `reti_store_v1` saves).
  - `com.reti.app.audio` — `SoundPlayer` & `HapticsController` interfaces plus `RetiSoundSynth` (pure-Kotlin 16-bit mono PCM & RIFF WAV byte synthesizer shared identically between Android and iOS).
  - `com.reti.app.theme` — Five `ChessSetSpec` palettes (`Modern`, `Washi`, `Walnut`, `Ronin`, `Fable`), Compose Multiplatform Resources typography (`Res.font.*` for `Inter` & `JetBrains Mono`), `AppIconController` / `AppIconAliases`, and vector piece renderers (`theme/pieces/`).
  - `com.reti.app.ui` — Pure-Kotlin state holder (`RetiGameController`), `GameUiState`, `AscentCoordinator`, `PuzzleController`, `RetiScreen`, 6-layer 120 FPS `ChessBoard` + duel/hint overlays (`ui/board/`), reusable components (`ui/components/`), and modal sheets (`ui/sheets/`).
- **`:shared` (`shared/src/iosMain`)** — iOS native services (`IosKeyValueStorage`, dedicated-thread in-memory `IosSoundPlayer`, `IosHapticsController`, `IosAppIconController`, `IosMaiaBridge`) and `MainViewController()` exported as static `RetiShared.framework`.
- **`:app` (`app/`)** — Thin Android shell (`MainActivity`, `RetiViewModel`, `AndroidKeyValueStorage`, `AndroidSoundPlayer`, `AndroidHapticsController`, `AndroidMaiaModelRunner` via ONNX Runtime over `maia3-5m.fp16.onnx`, `AndroidAppIconController`, `<activity-alias>` icons, signing, and ABI splits).
- **`iosApp/`** — Thin SwiftUI Xcode project (`RetiApp`, `ContentView`, `IosCoreMLMaiaBridge` over bundled FLOAT16 `maia3-5m.mlpackage`, `AppIcon`, `Info.plist`).

## Key Engineering Decisions

- **Strict commonMain purity enforced in CI:** `:shared:compileCommonMainKotlinMetadata`, `:shared:jvmTest`, `:shared:testDebugUnitTest`, and `:shared:iosSimulatorArm64Test` run automatically across Linux and macOS CI so platform leaks are caught immediately.
- **6-layer 120 FPS Compose chessboard:** `ChessBoard` isolates floating drag translation inside a draw-phase `graphicsLayer` lambda and mounts `BoardHintOverlay` only when active, avoiding root recompositions on both Android and iOS ProMotion displays.
- **Off-main-thread procedural audio:** `RetiSoundSynth` synthesizes all material taps, piece-specific Ronin/Fable combat cues, game-end chords, and Ascent ceremony fanfares in pure Kotlin; Android preloads cached WAVs into `SoundPool`, while iOS synthesizes and plays in-memory WAV buffers via `AVAudioPlayer` on a dedicated single-threaded coroutine dispatcher so UIKit touches never block.
- **Native neural AI per platform:** Both platforms run the same `Maia-3 5M` Chessformer through `Maia3Codec` — Android via ONNX Runtime (`BASIC_OPT`) and iOS via Apple CoreML (`FLOAT16` `mlprogram` on the Neural Engine) with zero third-party iOS dependencies.
