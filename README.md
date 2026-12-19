# <img src="assets/reti-logo.svg" width="32" height="32" align="absmiddle" alt="Reti Chess logo" /> Reti Chess

[![CI](https://github.com/z1d0v/reti-chess/actions/workflows/android-ci.yml/badge.svg)](https://github.com/z1d0v/reti-chess/actions/workflows/android-ci.yml)
[![iOS CI](https://github.com/z1d0v/reti-chess/actions/workflows/ios-ci.yml/badge.svg)](https://github.com/z1d0v/reti-chess/actions/workflows/ios-ci.yml)
[![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-C5A164.svg)](LICENSE)
[![Version](https://img.shields.io/badge/version-1.1.0-C5A164.svg)](CHANGELOG.md)
[![Android API 26+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84.svg)](app/build.gradle.kts)
[![iOS 16+](https://img.shields.io/badge/iOS-16.0%2B-000000.svg)](iosApp/README.md)
[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin%20Multiplatform-2.0-7F52FF.svg)](shared/build.gradle.kts)

**Chess, distilled.** A handcrafted, 100% offline **Android & iOS** chess app (*Reti* on your phone) blending quiet tabletop craft with lively character — five bespoke tables, animated piece duels and victory finales, local tournaments, natural move commentary, and human-like AI, with **no accounts, no `INTERNET` permission, no ads, and zero clutter**. In the quiet studio lineage of [Koanoto](https://github.com/z1d0v/koanoto) and [Capstan](https://github.com/z1d0v/capstan).

<p align="center">
  <img src="assets/screenshots/reti-overview.jpg" alt="Reti Chess — Coaching Hint, Play Hub, Local Tournament, and Settings with Dual AI" width="100%" />
</p>

---

## Philosophy

Reti is built to feel like a fine chessboard set on a quiet table rather than an online lobby competing for your attention:

- **Board first, always.** Launch straight onto an edge-to-edge 8×8 board with corner-tucked coordinates, crisp drag-and-tap controls, and zero clutter.
- **Honest rules where they count.** Undo and Coaching Hints exist only in casual play against the computer — strictly disabled in **Pass & Play**, **Tabletop**, **Tournaments**, and **Puzzles**.
- **100% offline, zero network footprint.** Both chess engines (a native Kotlin search engine and a bundled FP16 **Maia-3** Chessformer), move commentary, 20 tactical puzzles, and procedural acoustics run entirely on-device.

---

## Five Tables, One Quiet Board

Switch live mid-game from the top of **Settings** — each table styles the app chrome, board, custom vector chessmen, slide cadence, synthesized acoustics, end-of-game & tournament animations, and Android home-screen Knight icon:

<p align="center">
  <img src="assets/screenshots/reti-tables.jpg" alt="Reti Chess — Modern, Washi, Walnut, Ronin, and Fable tables" width="100%" />
</p>

| Table | Palette | Piece Craft | Character |
| --- | --- | --- | --- |
| **Modern** | Pure obsidian `#000000`, alabaster & champagne gold `#C5A164` | Flat Minimalist Architectural | Crisp slate tap |
| **Washi** | Warm paper `#F4EFE6`, *urushi* lacquer & vermilion | Kyoto Zen Lacquer & *Hinoki* Woodblock | Dry hinoki woodblock |
| **Walnut** | Satin maple & roasted walnut | Lathe-Turned 1849 Collector Staunton | Velvety hardwood knock |
| **Ronin** *(Teens)* | Sunlit ivory & emerald courtyard | Imperial Filigree *(Imperial Collector–inspired)* | ~1.85 s widescreen manga clash duels (6×6) + spectator pieces |
| **Fable** *(Kids)* | Sunlit cream & storybook meadow | Expressive Wooden Characters | ~0.68 s matchup-reactive storybook fights (6×6) + spectator reactions |

---

## Modes & Features

- **Unified `+ Play` Hub & Contextual Navbar:** One focal **`+ Play`** pill opens **Computer**, **Pass & Play**, **Tabletop**, **Tournament**, and **Puzzles**. **Long-press `+ Play`** to immediately restart your current mode without opening the menu. **Standings** appears only while a tournament exists (long-press to end); **Undo** and opt-in **Hint** appear only when legal.
- **Dual Offline AI Engines:**
  - **Built-in Kotlin Engine (default):** Iterative-deepening Negamax with Alpha-Beta, Quiescence, Transposition Table, MVV-LVA/Killer ordering, tapered PeSTO evaluation, and an ~82-line opening book across 5 tiers (*Sprout ~600 · Casual ~1000 · Club ~1400 · Strong ~1800 · Master ~2200*).
  - **Maia-3 (`5M` FP16, optional in Settings):** Bundled offline human-like Chessformer (`~10.5 MB`) — running via **ONNX Runtime** on Android (`maia3-5m.fp16.onnx`) and native **Apple CoreML** on iOS (`maia3-5m.mlpackage` on the Apple Neural Engine), matching human play cleanly to your chosen Elo tier.
- **Local 2-Player (`Pass & Play` & `Tabletop`):** Auto-flipping turns in **Pass & Play**, or lay the phone flat in **Tabletop** where Black's pieces, top clock, material strip, and promotion picker rotate 180° — strict **no undo**.
- **Cinematic Feudal-Japan Manga Duels & Spectator Pieces (`Ronin` & `Fable`):** On every capture in **Ronin**, nearby chessboard pieces physically step back, lean inward to watch, and flinch on impact while a slanted ~1.85 s **widescreen *sumi-e* manga cut-in panel** unfolds across the board — with **six unmistakable Feudal Japanese samurai archetypes** and **six completely different animation styles** depending on who wins: bare-handed **Aikidō** off-line *tenkan* pivot, circular *Ki* redirection & effortless *ukemi* breakfall roll (*Pawn*), **mounted armored warhorse & cavalry *yari* spear** full-gallop impale (*Knight*), **levitating *Onmyōji* shrine sorcerer** locking 6 *ofuda* talismans into a sky-to-earth spirit lightning pillar (*Bishop*), **colossal *Ō-yoroi* Siege Titan** dropping a spiked *kanabō* into an earthquake crater (*Rook*), ***Onna-Bugeisha* Empress** soaring across a moonlit twilight sky in an acrobatic crimson-and-gold silk ribbon dance that blooms into an 8-petal Crimson Lotus supernova (*Queen*), and **Supreme Shogun** unleashing a coiling Golden Sky Dragon in a single horizon-splitting panel cut (*King*). **Fable** brings playful 6 × 6 storybook wards, bubble pops, flying bricks, and bouncing crowns.
- **Local Tournaments, Dramatic Checkmates & Themed Ceremonies:** Mix 1–6 humans and any number of computer tiers (3–8 players) across **Round Robin**, **Double Round Robin**, and **Knockout** (4 or 8 players, with automatic color-swapped draw tiebreaks), optional clocks, FIDE + Sonneborn-Berger standings, and real background bot-vs-bot games. Every **Checkmate** triggers an extended **4.2 s dramatic widescreen climax** unique to your active table (including Ronin's full *Shōbu Ari / 勝負あり* Shogun Golden-Dragon impact-frame finale, Walnut's tipping Staunton King, and Modern's architectural eclipse), timeouts & draws resolve in **2.8 s**, and finishing **1st**, **2nd**, **3rd**, or **Last** in a tournament unlocks a **4.4 s finale ceremony**.
- **20 Offline Puzzles & Studies:** Curated *Beginner · Intermediate · Advanced · Studies* sets (Morphy's Opera Game, Philidor's Legacy, Saavedra's 1895 underpromotion, Réti's 1921 study, and more) with animated square hints, auto-replies, and persistent solved progress.
- **Balanced Move Commentary & Opt-In Coaching Hints:** Natural 1–2 sentence chess insights centered below the board (including in Zen mode) with balanced line wrapping and **swipe-right recall** for the previous move. Enable **Settings → Coaching hints** (casual vs Computer only) for an animated corner-bracket focus reticle, curved Knight / light-comet trajectory, and strategic explanation.
- **Quiet Craft:** **Long-press your King** (with a subtle hold ring and confirmation prompt, plus a backup inside `+ Play`) to tip the King and resign any live game or tournament match; optional OTB clocks (`Untimed`, `3+2`, `5+0`, `10+0`, `15+10`), Zen mode, instant per-ply auto-save, procedural audio & haptics, dynamic per-table home-screen icons, and the interactive **1921 Réti Study** inside *Settings → About*.

---

## What the Name Means

**Reti** is named for **Richard Réti (1889–1929)** — grandmaster, pioneer of hypermodern chess, and composer of the famous **1921 four-piece endgame study** (`7K/8/k1P5/7p/8/8/8/8 w - - 0 1`).

At first glance White's king on `h8` looks hopelessly too far behind Black's `h5` pawn and too far from supporting `c6`. Yet one quiet diagonal walk (`1. Kg7!`) closes on both goals simultaneously — economy of motion distilled into poetry.

---

## Install

### Download from GitHub Releases

Download the build for your device and `SHA256SUMS.txt` from [Releases](../../releases):
- **Android:** `reti-v<version>-arm64-v8a.apk` (modern Android phones, `~25 MB`) or `reti-v<version>-armeabi-v7a.apk` (older 32-bit devices).
- **iOS (Sideload):** `reti-v<version>-ios-unsigned.ipa` (iOS 16+, ready to sign and install via **SideStore**, **AltStore**, or Xcode).

```bash
# Optional: verify checksum
sha256sum -c SHA256SUMS.txt --ignore-missing

# Install on Android over USB (ADB) — or tap the APK directly on your phone
adb install -r reti-v*-arm64-v8a.apk
```

### Build From Source

Requires **JDK 17** and **Android SDK 36** (plus **Xcode 16+** on macOS for iOS):

```bash
# Verify KMP commonMain metadata + run all shared & Android unit tests
./gradlew :shared:compileCommonMainKotlinMetadata :shared:jvmTest testDebugUnitTest

# Build R8-minified per-ABI Android release APKs -> app/build/outputs/apk/release/reti-v1.1.0-*.apk
./gradlew :app:assembleRelease
```

For iOS, open [`iosApp/Reti.xcodeproj`](iosApp/README.md) in Xcode 16+ and press **⌘R** (Gradle automatically builds `RetiShared.framework`). Optional Android release signing via environment variables (`RETI_KEYSTORE_PATH`, `RETI_KEYSTORE_PASSWORD`, `RETI_KEY_ALIAS`, `RETI_KEY_PASSWORD`) or `~/.config/reti/keystore.env`.

---

## Documentation & License

- [Architecture](docs/ARCHITECTURE.md) · [Privacy Policy](PRIVACY.md) · [Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Third-Party Notices](NOTICE)

Copyright (c) 2026 **z1d0v**. Licensed under the [GNU Affero General Public License v3.0](LICENSE) (matching the bundled `Maia3-5M` Chessformer weights). Bundled `Inter` and `JetBrains Mono` typefaces are licensed under the SIL Open Font License 1.1 ([LICENSES/SIL-OFL-1.1.txt](LICENSES/SIL-OFL-1.1.txt)); see [NOTICE](NOTICE) for third-party attributions.
