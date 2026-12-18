# Reti Architecture

Reti is a single-module Android app written in **Kotlin 2.0 + Jetpack Compose** (targeting **Android 16 / API 36**, min API 26), with zero dependency-injection frameworks, zero network permissions, and a clean separation between pure-JVM chess logic and Android UI/platform layers.

## Package Map

- `com.reti.app.chess` — Pure JVM domain logic (zero Android imports, fast JUnit coverage):
  - `BoardState` & `MoveGen` — Mailbox `a1=0..h8=63` board representation (aligned with Maia-3), Zobrist hashing, FEN parsing/serialization, legal FIDE move generation (castling, en passant, promotions), SAN/UCI codecs, and `perft`.
  - `GameRules` & `OpeningBook` — Terminal outcomes (checkmate, stalemate, threefold repetition, 50-move rule, insufficient material), material balance, PGN export, and an ~82-line opening book with 2-sentence positional notes.
  - `KotlinChessEngine` — Iterative-deepening Negamax + Alpha-Beta + Quiescence + 64K-entry Transposition Table + MVV-LVA/Killer move ordering + tapered PeSTO piece-square evaluation, plus a fast background profile for tournament bot-vs-bot matches.
  - `Maia3Codec` & `Maia3Engine` — Bit-exact `CSSLab/maia3` board tokenizer (`float32[1,64,12]`, rank-mirrored and color-swapped when Black to move) and 4,352-action policy decoder backed by ONNX Runtime (`BASIC_OPT`) over the bundled `maia3-5m.fp16.onnx` asset.
  - `MoveCommentator` — Offline commentary & coaching engine combining opening theory, a shallow 2-ply tactical probe, and 18 geometric/positional detectors (`commentOnMove` and `explainHint`).
  - `TournamentModels` & `TournamentEngine` — Round Robin, Double Round Robin (circle-method color balancing), and 4/8-player Knockout scheduling (automatic color-swapped draw tiebreaks), FIDE + Sonneborn-Berger standings, and real background bot-vs-bot game execution.
  - `PuzzleCatalog` — 20 verified offline tactical puzzles and classical endgame studies across 4 tiers.
- `com.reti.app.data` — Local persistence (`RetiModels`, `GameStore`) using `SharedPreferences` + JSON snapshots for settings, instant per-ply game resume, active tournaments, and solved puzzle IDs.
- `com.reti.app.audio` — Zero-asset procedural audio (`SoundEngine`, generating 16-bit PCM WAV cues into cache for `SoundPool` — including per-table move/capture timbres, piece-specific Fable comic fights and Ronin martial-arts duels, per-table game-end chords, and tournament finale fanfares) and tactile `BoardHaptics`.
- `com.reti.app.theme` — Five cohesive `ChessSetSpec` definitions (`ChessSet`), balanced `Inter` + tabular `JetBrains Mono` typography (`ChessTheme`), dynamic `<activity-alias>` launcher icon switching (`AppIconManager`), and modular vector piece rendering:
  - `PieceRenderer` — 100×100 normalized coordinate facade.
  - `theme/pieces/ClassicStauntonPieces` — Museum-grade lathe-turned Walnut 1849 Collector Staunton chessmen.
  - `theme/pieces/SculptedModernPieces` — Modern dual-facet sculpture & Kyoto Zen *urushi*/*hinoki* Washi pieces.
  - `theme/pieces/CharacterPieces` — Ronin Imperial Collector filigree & Fable expressive storybook characters.
- `com.reti.app.ui` — Thin state owner (`GameViewModel`), immutable state & placement resolver (`GameUiState`), delegated coordinators (`TournamentCoordinator`, `PuzzleController`), high-FPS board & capture animations (`ui/board/`), reusable components (`ui/components/`), and modal sheets (`ui/sheets/`).

## Key Engineering Decisions

- **Strict single-responsibility UI decomposition:** `GameViewModel` delegates tournament lifecycle/bot execution to `TournamentCoordinator` and puzzle sessions to `PuzzleController`, while `RetiScreen` composes focused `PlayerStrip`, `MoveCommentaryZone`, `RetiFooterBar`, `GameEndOverlay`, and `TournamentCeremonyOverlay` components.
- **6-layer 120 FPS Compose chessboard:** `ChessBoard` isolates floating drag translation inside a draw-phase `graphicsLayer` lambda and mounts `BoardHintOverlay` only when a hint is active, so neither dragging nor pulsing hint animations ever recompose the board or root screen.
- **Zero-bloat icon & binary footprint:** Custom geometric hairline vectors (`RetiIcons`) replace the 50 MB `material-icons-extended` dependency, and per-ABI splits (`arm64-v8a` / `armeabi-v7a`) with `useLegacyPackaging = true` keep the release APK at `~25 MB` even with ONNX Runtime and the `10.8 MB` Maia-3 neural network bundled offline.
- **Non-disruptive dynamic launcher icons:** Switching tables mid-game never kills or restarts the activity; `AppIconManager.syncLauncherIcon` runs quietly in `MainActivity.onStop()` with `DONT_KILL_APP`.
