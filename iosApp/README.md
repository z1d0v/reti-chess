# Reti for iOS

Thin SwiftUI shell embedding `:shared` (`RetiShared.framework` via Compose Multiplatform).

## Run in Xcode Simulator

Requirements on macOS: **Xcode 16+**, **JDK 17** (`brew install temurin@17`).

1. Open `iosApp/Reti.xcodeproj` in Xcode.
2. Choose any iPhone Simulator target (e.g., iPhone 16 Pro) and press **⌘R**.
   - Xcode's `"Compile RetiShared Kotlin Framework"` build phase automatically runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode` before compiling Swift.
3. To run on a physical iPhone, select your Apple ID / Team under **Reti target → Signing & Capabilities** (or set `TEAM_ID` in `iosApp/Configuration/Config.xcconfig`).

## Maia-3 CoreML Model

`iosApp/Reti/Resources/maia3-5m.mlpackage` is the FLOAT16 CoreML build of `maia3-5m.fp16.onnx`. Xcode compiles it to `maia3-5m.mlmodelc`. `IosCoreMLMaiaBridge` loads that resource (`tokens [1,64,12]`, `elo_self [1]`, `elo_oppo [1]` → `logits_move [1,4352]`). If the resource is missing, Maia-3 falls back to the pure-Kotlin engine. Regenerate it with `python scripts/convert_maia3_coreml.py --check`.
