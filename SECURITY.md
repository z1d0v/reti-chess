# Security Policy

## Strictly Offline Security Boundary

Reti is a 100% offline Android application:

- **No `INTERNET` permission** is declared in `AndroidManifest.xml`.
- **No accounts, telemetry, remote models, or external web views.**
- The bundled `maia3-5m.fp16.onnx` weights are loaded read-only from signed APK assets via ONNX Runtime; user data consists strictly of local chess state and preferences stored inside Android's private app sandbox.

## Reporting a Vulnerability

If you discover a security issue (for example, a native ONNX Runtime crash vector, malformed FEN/JSON parser issue, or unsafe Android intent export), please report it privately via GitHub Security Advisories on this repository rather than opening a public issue.

Include the Reti version, reproduction steps (or sample FEN/PGN input), and expected impact. We will acknowledge reports promptly and release a fix before public disclosure.
