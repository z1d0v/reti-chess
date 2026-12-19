# Privacy Policy — Reti Chess

**Effective date:** December 18, 2026  
**Developer:** z1d0v  
**Repository:** https://github.com/z1d0v/reti-chess

## Summary

**Reti does not collect, transmit, store externally, sell, or share any personal data.**

The app requests **no `INTERNET` permission** at all. It has no user accounts, no cloud sync, no analytics, no advertising SDKs, no crash-reporting telemetry, and no backend servers. Every chess move, AI calculation, Maia-3 neural inference, puzzle, Ascent ladder run, and commentary line executes 100% locally on your device.

## Data Stored on Your Device

All app data stays strictly inside your device's private sandboxed storage (`SharedPreferences` on Android / `NSUserDefaults` on iOS):

- Active game state, Ascent ladder progress & personal best record, solved puzzle IDs, and app preferences.
- Procedurally synthesized short `.wav` sound effects generated locally into your app cache directory.

You can delete all local data anytime by clearing app storage in Android settings or uninstalling Reti.

## Permissions

- **Vibrate (`VIBRATE`):** Used solely for optional tactile board haptics (toggleable in **Settings**).

No other Android permissions are requested.

## Children's Privacy

Because Reti operates entirely offline with zero network permissions and collects no personal information whatsoever, it is safe for players of all ages — including younger players using the **Ronin** and **Fable** tables.

## Contact

Questions or privacy inquiries can be opened via GitHub Issues at https://github.com/z1d0v/reti-chess/issues.
