#pragma once

#include "chess.h"
#include "tables.h"

#include <cstdint>
#include <memory>
#include <vector>

namespace reti {

// Procedural 16-bit mono PCM synthesizer + non-blocking PipeWire/PulseAudio playback
// (loaded dynamically via dlopen("libpulse-simple.so.0") so startup has zero multimedia overhead).
class SoundEngine {
public:
    static constexpr int SAMPLE_RATE = 22050;

    SoundEngine();
    ~SoundEngine();

    void playMove(SoundProfile profile, bool enabled);
    void playCapture(SoundProfile profile, bool enabled, PieceType attackerType = PieceType::Pawn);
    void playCastle(bool enabled);
    void playCheck(bool enabled);
    void playGameOver(bool isDraw, bool enabled, SoundProfile profile, bool isDefeat, bool isCheckmate);
    void playLowTimeTick(bool enabled);
    void playCeremony(SoundProfile profile, bool isChampion, bool isLastPlace, bool enabled);

    // Exposed for unit testing pure PCM synthesis without touching audio hardware.
    static std::vector<int16_t> synthMovePcm(SoundProfile profile);
    static std::vector<int16_t> synthCapturePcm(SoundProfile profile, PieceType attackerType);
    static std::vector<int16_t> synthCastlePcm();
    static std::vector<int16_t> synthCheckPcm();
    static std::vector<int16_t> synthCheckmatePcm(SoundProfile profile);
    static std::vector<int16_t> synthGameEndPcm(SoundProfile profile, int kind);
    static std::vector<int16_t> synthCeremonyPcm(SoundProfile profile, bool isChampion, bool isLastPlace);
    static std::vector<int16_t> synthLowTimeTickPcm();

private:
    void playAsync(std::vector<int16_t> pcm);

    struct Impl;
    std::unique_ptr<Impl> impl_;
};

} // namespace reti
