# Changelog

All notable changes to **Reti Chess** are documented here.

## [1.2.3] - 2026-12-19

### Improved
- **Tap-to-Skip Capture & Fight Animations:** Tapping anywhere on the board during an active capture choreography (*Ronin* duels, *Washi* slow-motion ink captures, *Fable* scuffles, *Modern*, or *Walnut*) immediately snaps the animation to completion without mis-selecting a piece underneath, and instantly wakes any pending AI reply, puzzle reply, checkmate overlay, or Ascent finale delay.
- **Pixel-Locked Move Commentary:** Locked `MoveCommentaryZone` to a fixed three-band vertical layout (tag line, 4-line body container, and timeline nav row) with atomic state updates so the `‹ Previous  ● ○  Latest ›` row and move tag stay pinned at the exact same vertical coordinates across moves of every length.
- **Smarter Post-Hint Commentary:** When you request a Coaching Hint and follow the suggested move, Reti skips the redundant commentary card for the hinted move and flows directly into the AI's reply commentary instead.

## [1.2.2] - 2026-12-19

### Improved
- **Redesigned Visual `+ Play` Hub:**
  - **Full-width Ascent hero banner** at the top of `+ Play` featuring a rising 5-step Elo staircase graphic, your live earned `AscentRankBadge` medal (or summit King emblem on a fresh profile), live climb / Personal Best kicker, and a prominent `Climb ›` / `Continue ›` button.
  - **Live theme-rendered match cards** for **vs Computer** (*Single match*) and **2 Players** (*Human vs Human*) using your active table's actual pieces, plus **visual piece-side chips** (*White / Random / Black*), **rising 5-bar AI strength meters**, and a **side-by-side 4×4 mini-board layout picker** making *Pass & play* (auto-flipping) vs *Tabletop* (180°-rotated face-to-face) immediately obvious.
  - **Quiet collapsible Puzzles & Studies strip** tucked cleanly below the three main match modes.

## [1.2.1] - 2026-12-19

### Improved
- **Tables & Sets order in Settings:** Ordered tables cleanly as **Ronin → Washi → Fable → Modern → Walnut**, placing the default **Ronin** table first (`1 / 5`) followed by the sunlit light tables and dark classics.

## [1.2.0] - 2026-12-19

Major feature & visual craft release introducing **Ascent** (replacing local tournaments), gallery-grade 60–120 FPS signature animations across all five tables, and **Ronin** as the default table & home-screen icon.

### Added
- **Ascent Elo Ladder (replaces Tournament):** Chase your Elo against continuously scaled bots (`600–2400`) on both the built-in Kotlin engine and Maia-3 — wins climb `+100` (`+200` on dominant wins below `1800`), draws survive `+50`, colors alternate White & Black, and one loss (or conquering `2400`) finishes the run. Strict fair play disables Undo and Coaching Hints throughout every climb.
- **Dual Elo Rating, Persistent Personal Best & Classical Rank Badges:** Every completed Ascent reports both your **Run Elo** (honest win/draw/loss ladder performance) and **Play Quality Elo + Accuracy %** (computed offline from per-move centipawn loss via a dedicated single-threaded background probe, including mid-game backfill on app restart). Your all-time Personal Best and earned chess rank medal (*Novice* Pawn → *Apprentice* Knight → *Club* Bishop → *Candidate* Rook → *Master* Queen → *Grandmaster* King) persist locally across **Ascent**, **`+ Play`**, and **Settings → About**, paired with a 4.4 s table-themed finale ceremony (*New Record*, *Milestone*, or *Early Fall*).
- **Gallery-Grade 60–120 FPS Signature Animations on Every Table:**
  - **Washi:** Unhurried `420 ms` slow-motion Zen glide with dry-brush ink whisper & *kare-sansui* sand ripples, `1.32 s` slow-motion *sumi-e* *ensō* bloom + vermilion *hanko* impression + ink-into-paper dissolution + drifting *momiji* petals, slower Zen endgames (`3.3 s` / `4.8 s`), and a synthesized Kyoto *rin* temple singing-bowl capture chime.
  - **Modern:** Surgical `220 ms` horological glide with retracting champagne-gold blueprint thread (chamfered orthogonal L-path for Knights) and Leica-style corner brackets, plus `640 ms` gold aperture captures with 45° diamond facets & titanium harmonic glint sound.
  - **Walnut:** Weighted `280 ms` 1849 Staunton physical lift with separated drop-shadow & candlelight wood sheen, plus `860 ms` over-the-board tip-and-sweep captures with rising candlelight dust motes & resonant hardwood knock acoustics.
- **Settings → Table animations toggle:** Switch off anytime for pure simple mode (crisp `115 ms` calm glides, short tactile taps, fast `280 ms` engine replies, and quiet end-of-game banners without full-screen overlays).
- **Clickable `z1d0v` profile link in Settings → About:** Tapping `Developed by · z1d0v` opens `https://github.com/z1d0v` directly in the system browser while preserving zero `INTERNET` permission.

### Improved
- **Ronin default table & launcher icon:** Fresh installs on Android and iOS now launch seamlessly onto the sunlit emerald **Ronin** table with the matching Ronin Imperial Knight launcher icon by default.
- **Larger About Knight emblem:** Scaled the in-app Knight mark inside *Settings → About* (`40 dp` inside `46 dp`) to match the generous optical framing of the launcher icon.
- **Automated iOS Release IPA upload:** `ios-ci.yml` now attaches `reti-v<version>-ios-unsigned.ipa` directly to tagged GitHub Releases alongside the signed Android APKs.

## [1.1.1] - 2026-12-19

### Improved
- **Pixel-locked commentary alignment:** Both **Previous** (`Your move · Nf3`) and **Latest** (`Reti · d5` / `Maia-3 · c5`) now always display their move tag on the exact same line above the commentary body, with locked block height and fixed dot wrappers so neither the text lines nor the `‹ Previous  ● ○  Latest ›` row ever shift vertically or horizontally when toggling.
- **Stay on your move's commentary vs Computer:** When the computer replies, Reti now keeps your move's comment calmly on screen (with `● ○  Latest ›` ready below whenever you want to inspect the computer's move) instead of jumping away before you finish reading.

## [1.1.0] - 2026-12-19

First **iOS & Kotlin Multiplatform** release of **Reti Chess** — sharing 100% of the chess engine, five bespoke tables, Ronin & Fable animations, tournaments, puzzles, commentary, and procedural audio synthesis across Android and iOS.

### Added
- **Native iOS App (`iosApp/Reti.xcodeproj`, iOS 16+):** Full Compose Multiplatform iOS port with 120Hz ProMotion smoothness (`CADisableMinimumFrameDurationOnPhone`), edge-to-edge safe-area layout with dynamic dark/light status bar, `NSUserDefaults` persistence, Taptic Engine board & duel haptics, in-memory `AVAudioPlayer` playback on a dedicated background audio thread (zero Simulator/UIKit main-thread blocking), and automated `macos-15` CI building a sideload-ready unsigned `.ipa`.
- **On-Device Maia-3 via Apple CoreML (`maia3-5m.mlpackage`):** Bundled FLOAT16 CoreML conversion of Reti's `Maia-3 5M` Chessformer (`~10.2 MiB`) running natively on the Apple Neural Engine via `IosCoreMLMaiaBridge` with zero external iOS dependencies, verified against ONNX Runtime via `scripts/convert_maia3_coreml.py --check` (with fast native `Float16` logit readout and seamless Kotlin-engine fallback).

### Architecture
- **Kotlin Multiplatform + Compose Multiplatform (`:shared`):** Decoupled pure domain logic (`chess/`), `kotlinx.serialization` persistence (`data/` with lossless migration of legacy Android saves), pure-Kotlin PCM/WAV procedural audio synthesis (`RetiSoundSynth`), Compose Multiplatform Resources fonts (`Res.font.*`), and platform-agnostic `RetiGameController` into `:shared`, keeping `:app` and `iosApp` as thin platform shells.
- **Cross-platform `commonTest` suite:** Migrated all 6 core test suites to `kotlin.test` + `kotlinx.coroutines.test` executing across JVM, Android, and iOS Simulator ARM64, while keeping Android's ONNX Runtime asset verification in `:app`.

## [1.0.1] - 2026-12-18

### Added
- **Long-press King to resign:** Hold your own King stationary (~550 ms) on your turn to tip the King and resign — complete with a subtle circular hold ring, tactile confirmation click, and safe *"Resign game?"* prompt that integrates cleanly with **Computer**, **Pass & Play**, **Tabletop**, **Tournaments**, persistence, and end-of-game animations. Also available as a quiet `Resign current game` action inside **`+ Play`** once a game is underway.

### Improved
- **Natural Western commentary timeline & clean color hierarchy:** Ordered the commentary dots chronologically left-to-right (`● ○` Past ← → `○ ●` Latest) so **swiping right** pulls the previous move's comment in from the left and **swiping left** returns to the latest move. Kept passive move metadata (`Your move · Nf3`) in calm neutral muted ink centered above the text, locked the timeline dots dead-center, and reserved accent color strictly for the clickable `‹ Previous` / `Latest ›` controls and active dot.
- **Next-level Ronin Queen animation (*Guren Ōbu* — Moonlit Crimson Lotus Dance):** Upgraded the *Onna-Bugeisha* Empress with articulated dancer knees, billowing twin crimson *furisode* sleeves, and gilded crescent diadem, set against an exclusive velvet moonlit twilight sky & giant pale-gold full moon — soaring in a continuous 360° acrobatic spiral weaving intertwining *ukiyo-e* crimson & gold silk-blade ribbons over the defender, hitting a dramatic Moonlit Eclipse Impact Frame, sheathing both katanas, and detonating an 8-petal Crimson Lotus supernova with 42 swirling blossoms and bespoke audio.

## [1.0.0] - 2026-12-18

First stable public release of **Reti Chess** (*Reti* on your phone) — a handcrafted, 100% offline Android chess app crafted by **z1d0v**.

### Highlights
- **Five cohesive tables & dynamic home-screen icons:** **Modern** (flat minimalist alabaster & obsidian silhouettes with champagne-gold inlays), **Washi** (Kyoto Zen *urushi* lacquer & *hinoki* woodblock), **Walnut** (lathe-turned 1849 Collector Staunton), **Ronin** (sunlit emerald courtyard with Feudal Japanese manga clash duels), and **Fable** (sunlit meadow wooden characters with playful storybook fights) — switchable live in Settings with per-table procedural acoustics, haptics, and matching adaptive launcher icons.
- **Cinematic Feudal-Japan Manga Duels & Spectator Pieces (`Ronin` & `Fable`):** On captures in **Ronin**, nearby resting pieces step back and lean inward to watch while a ~1.85 s slanted widescreen *sumi-e* manga panel unfolds with six unmistakable Feudal Japanese archetypes and six completely distinct winner-driven fight animations: bare-handed **Aikidō** off-line *tenkan* pivot, *Ki* redirection & *ukemi* breakfall roll (*Pawn*), **mounted armored warhorse & *Jūmonji-yari* cavalry charge** (*Knight*), **levitating *Onmyōji* shrine sorcerer** locking 6 *ofuda* talismans into a sky-to-earth spirit pillar (*Bishop*), **colossal *Ō-yoroi* Siege Titan** meteor *kanabō* earthquake crater (*Rook*), ***Onna-Bugeisha* Empress** 5-point cherry-blossom teleport blitz (*Queen*), and **Supreme Shogun** Golden Sky Dragon single-stroke horizon panel split (*King*). **Fable** delivers 6 × 6 matchup-reactive storybook braces, bubble pops, flying bricks, and bouncing crowns.
- **Dual offline AI engines:** Built-in native Kotlin search engine (default, 5 tiers from *Sprout ~600* to *Master ~2200* with ~82-line opening book) plus bundled **Maia-3 (`5M` FP16 ONNX)** human-like neural engine, selectable in Settings.
- **Five play modes & quick restart:** Unified **`+ Play`** hub (**Computer**, **Pass & Play**, **Tabletop** with 180° opposite-player pieces & clocks, **Tournament**, and **Puzzles**) with long-press `+ Play` instant restart and strict no-undo fair play outside casual vs-Computer games.
- **Local tournaments, dramatic 4.2 s Checkmates & 4.4 s tournament ceremonies:** 3–8 player **Round Robin**, **Double Round Robin**, and **Knockout** brackets mixing local humans and bot tiers with real background bot games, FIDE + Sonneborn-Berger standings, extended **4.2 s cinema-letterboxed Checkmate climaxes** (including Ronin's *Shōbu Ari / 勝負あり* Shogun Golden-Dragon impact-frame finale), **2.8 s** draw/timeout endings, and **4.4 s** podium/last-place tournament ceremonies.
- **20 offline puzzles, balanced move commentary & opt-in coaching hints:** Curated tactical puzzles and studies (plus the interactive **1921 Réti Study** in *Settings → About*), centered move commentary with **swipe-left recall**, and opt-in **Coaching hints** featuring animated corner-bracket reticles, curved Knight trajectories, and strategic explanations.
- **Zero-bloat offline packaging:** Per-ABI R8-minified persistently-signed release APKs (`arm64-v8a` ~25 MB, `armeabi-v7a` ~24 MB), zero `INTERNET` permission, instant per-ply auto-save, and optional OTB clocks.
