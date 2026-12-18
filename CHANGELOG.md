# Changelog

All notable changes to **Reti Chess** are documented here.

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
