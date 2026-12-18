# Changelog

All notable changes to **Reti Chess** are documented here.

## [1.0.0rc] - 2026-12-18

Initial release candidate of **Reti Chess** (*Reti* on your phone) — a calm, 100% offline Android chess app crafted by **z1d0v**.

### Added
- **Five cohesive tables & dynamic launcher icons:** **Modern** (OLED obsidian & champagne gold), **Washi** (Kyoto Zen *urushi* lacquer & *hinoki* woodblock), **Walnut** (lathe-turned 1849 Collector Staunton), **Ronin** (sunlit emerald courtyard with 6 piece-specific martial-arts & weapon duels), and **Fable** (sunlit meadow wooden characters with 6 piece-specific storybook fights) — switchable live in Settings with per-table procedural acoustics, haptics, and matching home-screen Knight icons.
- **Dual offline AI engines:** Built-in native Kotlin search engine (default, 5 tiers from *Sprout ~600* to *Master ~2200* with ~82-line opening book) plus bundled **Maia-3 (`5M` FP16 ONNX)** human-like neural engine, selectable in Settings.
- **Five play modes & quick restart:** Unified **`+ Play`** hub (**Computer**, **Pass & Play**, **Tabletop** with 180° opposite-player pieces & clocks, **Tournament**, and **Puzzles**) with long-press `+ Play` instant restart and strict no-undo fair play outside casual vs-Computer games.
- **Local tournaments & themed animations:** 3–8 player **Round Robin**, **Double Round Robin**, and **Knockout** brackets mixing local humans and bot tiers with real background bot games, FIDE + Sonneborn-Berger standings, bespoke **2.8 s end-of-game animations**, and **4.4 s tournament finale ceremonies** (1st, 2nd, 3rd, and Last place).
- **20 offline puzzles & balanced move commentary:** Curated tactical puzzles and studies (plus the interactive **1921 Réti Study** in Settings → About), centered balanced move commentary with **swipe-left recall**, and opt-in **Coaching hints** featuring animated corner-bracket reticles, curved Knight trajectories, and strategic explanations.
- **Zero-bloat offline packaging:** Per-ABI R8-minified release APKs (`arm64-v8a` ~25 MB, `armeabi-v7a` ~23 MB), zero `INTERNET` permission, instant per-ply auto-save, and optional OTB clocks.
