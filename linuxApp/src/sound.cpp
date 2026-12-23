#include "sound.h"

#include <QByteArray>
#include <QtGlobal>

#include <algorithm>
#include <atomic>
#include <cmath>
#include <dlfcn.h>
#include <random>
#include <thread>

namespace reti {

namespace {

constexpr double kPi = 3.14159265358979323846;

inline int16_t toSample(double v) {
    v = std::clamp(v, -1.0, 1.0);
    return static_cast<int16_t>(v * 32767.0);
}

inline void mixSample(std::vector<int16_t> &buf, int idx, double v) {
    if (idx < 0 || idx >= static_cast<int>(buf.size())) return;
    int m = static_cast<int>(buf[idx]) + static_cast<int>(v * 32767.0);
    buf[idx] = static_cast<int16_t>(std::clamp(m, -32768, 32767));
}

std::vector<int16_t> synthTap(double f1, double f2, double durSec, double noise) {
    int n = static_cast<int>(SoundEngine::SAMPLE_RATE * durSec);
    std::vector<int16_t> out(n);
    std::mt19937 rng(static_cast<uint32_t>(static_cast<int>(f1) * 31 + static_cast<int>(f2)));
    std::uniform_real_distribution<double> u(-1.0, 1.0);
    for (int i = 0; i < n; ++i) {
        double t = static_cast<double>(i) / SoundEngine::SAMPLE_RATE;
        double env = std::exp(-t * (6.2 / durSec));
        double clickEnv = std::exp(-t * 140.0);
        double body = 0.65 * std::sin(2.0 * kPi * f1 * t) +
                      0.35 * std::sin(2.0 * kPi * f2 * t) * std::exp(-t * 45.0);
        double nVal = u(rng) * noise * clickEnv;
        out[i] = toSample((body * env + nVal) * 0.78);
    }
    return out;
}

std::vector<int16_t> synthToyPop(double fStart, double fEnd, double durSec) {
    int n = static_cast<int>(SoundEngine::SAMPLE_RATE * durSec);
    std::vector<int16_t> out(n);
    double phase = 0.0;
    for (int i = 0; i < n; ++i) {
        double u = static_cast<double>(i) / n;
        double freq = fStart + (fEnd - fStart) * (1.0 - (1.0 - u) * (1.0 - u));
        phase += 2.0 * kPi * freq / SoundEngine::SAMPLE_RATE;
        double env = std::sin(kPi * u) * std::exp(-u * 2.6);
        out[i] = toSample((std::sin(phase) * 0.8 + std::sin(phase * 2.0) * 0.2) * env * 0.82);
    }
    return out;
}

std::vector<int16_t> synthModernCap() {
    int n = static_cast<int>(SoundEngine::SAMPLE_RATE * 0.48);
    std::vector<int16_t> out(n);
    std::mt19937 rng(1929);
    std::uniform_real_distribution<double> u(-1.0, 1.0);
    constexpr double hitSec = 0.22;
    for (int i = 0; i < n; ++i) {
        double t = static_cast<double>(i) / SoundEngine::SAMPLE_RATE;
        double v = 0.0;
        if (t < hitSec) {
            v += u(rng) * 0.028 * std::sin(kPi * (t / hitSec));
        } else {
            double th = t - hitSec;
            double click = (0.58 * std::sin(2.0 * kPi * 760.0 * th) +
                            0.34 * std::sin(2.0 * kPi * 1840.0 * th)) * std::exp(-th * 78.0);
            double noise = u(rng) * 0.22 * std::exp(-th * 190.0);
            double glint = (0.20 * std::sin(2.0 * kPi * 1174.66 * th) * std::exp(-th * 11.5) +
                            0.09 * std::sin(2.0 * kPi * 2349.32 * th) * std::exp(-th * 16.0)) *
                           (1.0 - std::exp(-th * 90.0));
            v += click + noise + glint;
        }
        out[i] = toSample(v * 0.84);
    }
    return out;
}

std::vector<int16_t> synthWalnutCap() {
    int n = static_cast<int>(SoundEngine::SAMPLE_RATE * 0.64);
    std::vector<int16_t> out(n);
    std::mt19937 rng(1849);
    std::uniform_real_distribution<double> u(-1.0, 1.0);
    for (int i = 0; i < n; ++i) {
        double t = static_cast<double>(i) / SoundEngine::SAMPLE_RATE;
        double v = 0.0;
        if (t < 0.31) v += u(rng) * 0.036 * std::sin(kPi * (t / 0.31));
        if (t >= 0.31) {
            double th = t - 0.31;
            v += 0.64 * std::sin(2.0 * kPi * 196.0 * th) * std::exp(-th * 26.0) +
                 0.34 * std::sin(2.0 * kPi * 515.0 * th) * std::exp(-th * 54.0) +
                 u(rng) * 0.24 * std::exp(-th * 125.0);
        }
        if (t >= 0.39) {
            double tt = t - 0.39;
            v += (0.28 * std::sin(2.0 * kPi * 245.0 * tt) +
                  0.16 * std::sin(2.0 * kPi * 610.0 * tt) * std::exp(-tt * 65.0)) * std::exp(-tt * 34.0);
        }
        out[i] = toSample(v * 0.86);
    }
    return out;
}

std::vector<int16_t> synthWashiCap() {
    int n = static_cast<int>(SoundEngine::SAMPLE_RATE * 1.18);
    std::vector<int16_t> out(n);
    std::mt19937 rng(1921);
    std::uniform_real_distribution<double> u(-1.0, 1.0);
    for (int i = 0; i < n; ++i) {
        double t = static_cast<double>(i) / SoundEngine::SAMPLE_RATE;
        double v = 0.0;
        if (t < 0.38) v += u(rng) * std::sin(kPi * (t / 0.38)) * 0.055;
        if (t >= 0.34) {
            double tw = t - 0.34;
            v += (0.48 * std::sin(2.0 * kPi * 495.0 * tw) +
                  0.22 * std::sin(2.0 * kPi * 1040.0 * tw) * std::exp(-tw * 75.0)) * std::exp(-tw * 42.0);
        }
        if (t >= 0.36) {
            double tb = t - 0.36;
            double attack = 1.0 - std::exp(-tb * 48.0);
            double shimmer = 0.88 + 0.12 * std::sin(2.0 * kPi * 1.8 * tb);
            v += (0.34 * std::sin(2.0 * kPi * 528.0 * tb) * std::exp(-tb * 3.1) * shimmer +
                  0.15 * std::sin(2.0 * kPi * 1058.5 * tb) * std::exp(-tb * 4.4) +
                  0.06 * std::sin(2.0 * kPi * 1589.0 * tb) * std::exp(-tb * 6.8)) * attack;
        }
        out[i] = toSample(v * 0.84);
    }
    return out;
}

std::vector<int16_t> synthFableCap(PieceType type) {
    int n = static_cast<int>(SoundEngine::SAMPLE_RATE * 0.64);
    std::vector<int16_t> out(n, 0);
    std::mt19937 rng(2026 + static_cast<uint32_t>(type) * 37);
    std::uniform_real_distribution<double> u(-1.0, 1.0);

    auto addPulse = [&](double startSec, double lenSec, double fStart, double fEnd, double amp, double noiseAmp) {
        int s0 = static_cast<int>(startSec * SoundEngine::SAMPLE_RATE);
        int len = static_cast<int>(lenSec * SoundEngine::SAMPLE_RATE);
        double ph = 0.0;
        for (int k = 0; k < len; ++k) {
            double t = static_cast<double>(k) / len;
            ph += 2.0 * kPi * (fStart + (fEnd - fStart) * t) / SoundEngine::SAMPLE_RATE;
            double env = std::exp(-t * 4.2) * std::sin(kPi * std::min(t, 0.99));
            mixSample(out, s0 + k, (std::sin(ph) * amp + u(rng) * noiseAmp) * env);
        }
    };

    switch (type) {
    case PieceType::Rook:
        addPulse(0.02, 0.14, 280, 620, 0.34, 0.05);
        addPulse(0.18, 0.12, 560, 140, 0.42, 0.12);
        addPulse(0.29, 0.28, 128, 46, 0.88, 0.32);
        break;
    case PieceType::Knight:
        addPulse(0.03, 0.16, 260, 680, 0.46, 0.06);
        addPulse(0.24, 0.11, 520, 260, 0.62, 0.24);
        addPulse(0.34, 0.11, 580, 310, 0.64, 0.22);
        addPulse(0.46, 0.16, 420, 880, 0.52, 0.05);
        break;
    case PieceType::Bishop:
        addPulse(0.04, 0.12, 660, 988, 0.44, 0.03);
        addPulse(0.14, 0.12, 880, 1318, 0.48, 0.04);
        addPulse(0.24, 0.16, 1175, 1760, 0.52, 0.06);
        break;
    case PieceType::Queen:
        addPulse(0.03, 0.15, 523, 784, 0.42, 0.05);
        addPulse(0.18, 0.16, 784, 1175, 0.50, 0.06);
        addPulse(0.32, 0.18, 1046, 1568, 0.55, 0.05);
        break;
    case PieceType::King:
        addPulse(0.03, 0.10, 220, 260, 0.44, 0.12);
        addPulse(0.27, 0.24, 185, 72, 0.80, 0.26);
        addPulse(0.34, 0.28, 523, 784, 0.52, 0.04);
        break;
    default:
        addPulse(0.02, 0.08, 300, 480, 0.36, 0.10);
        addPulse(0.24, 0.14, 480, 210, 0.68, 0.28);
        addPulse(0.42, 0.18, 380, 740, 0.56, 0.05);
        break;
    }
    return out;
}

std::vector<int16_t> synthRoninCap(PieceType type) {
    int n = static_cast<int>(SoundEngine::SAMPLE_RATE * 1.80);
    std::vector<int16_t> out(n, 0);
    std::mt19937 rng(1921 + static_cast<uint32_t>(type) * 53);
    std::uniform_real_distribution<double> u(-1.0, 1.0);

    auto addParry = [&](double startSec, double baseF, double amp, double lenSec) {
        int s0 = static_cast<int>(startSec * SoundEngine::SAMPLE_RATE);
        int len = static_cast<int>(lenSec * SoundEngine::SAMPLE_RATE);
        for (int k = 0; k < len; ++k) {
            double t = static_cast<double>(k) / SoundEngine::SAMPLE_RATE;
            double env = std::exp(-t * (6.2 / lenSec));
            double spark = u(rng) * std::exp(-t * 135.0) * 0.52;
            double steel = 0.42 * std::sin(2.0 * kPi * baseF * t) +
                           0.34 * std::sin(2.0 * kPi * baseF * 1.49 * t) +
                           0.26 * std::sin(2.0 * kPi * baseF * 2.38 * t) * std::exp(-t * 14.0);
            mixSample(out, s0 + k, (steel * 0.76 + spark) * env * amp);
        }
    };
    auto addSlash = [&](double startSec, double lenSec, double amp, double pitchMul) {
        int s0 = static_cast<int>(startSec * SoundEngine::SAMPLE_RATE);
        int len = static_cast<int>(lenSec * SoundEngine::SAMPLE_RATE);
        for (int k = 0; k < len; ++k) {
            double frac = static_cast<double>(k) / len;
            double env = std::sin(kPi * frac) * amp;
            double f = (240.0 + 540.0 * std::sin(kPi * frac)) * pitchMul;
            mixSample(out, s0 + k, (std::sin(2.0 * kPi * f * k / SoundEngine::SAMPLE_RATE) * 0.35 + u(rng) * 0.65) * env);
        }
    };
    auto addTaiko = [&](double startSec, double lenSec, double fTop, double fFloor, double amp) {
        int b0 = static_cast<int>(startSec * SoundEngine::SAMPLE_RATE);
        int bLen = static_cast<int>(lenSec * SoundEngine::SAMPLE_RATE);
        double ph = 0.0;
        for (int k = 0; k < bLen; ++k) {
            double t = static_cast<double>(k) / SoundEngine::SAMPLE_RATE;
            ph += 2.0 * kPi * (fTop * std::exp(-t * 4.5) + fFloor) / SoundEngine::SAMPLE_RATE;
            double env = std::exp(-t * (5.8 / std::max(lenSec, 0.2)));
            mixSample(out, b0 + k, (std::sin(ph) * 0.8 + std::sin(ph * 1.62) * 0.2) * env * amp);
        }
    };

    switch (type) {
    case PieceType::Knight:
        for (int h = 0; h < 5; ++h) addTaiko(0.14 + h * 0.16, 0.10, 195, 72, 0.52 + h * 0.05);
        addSlash(0.76, 0.26, 0.60, 1.40);
        addParry(1.00, 1560, 0.86, 0.48);
        addTaiko(1.00, 0.52, 138, 46, 0.84);
        break;
    case PieceType::Bishop:
        for (int s = 0; s < 5; ++s) addParry(0.38 + s * 0.10, 1320 + s * 140, 0.34, 0.16);
        addSlash(0.92, 0.46, 0.62, 1.65);
        addTaiko(0.94, 0.72, 340, 148, 0.88);
        break;
    case PieceType::Rook:
        addTaiko(0.20, 0.22, 108, 36, 0.74);
        addTaiko(0.52, 0.22, 104, 34, 0.78);
        addSlash(0.84, 0.20, 0.58, 0.52);
        addParry(1.04, 580, 0.84, 0.44);
        addTaiko(1.03, 0.68, 114, 30, 0.96);
        break;
    case PieceType::Queen:
        addParry(0.14, 1568, 0.34, 0.24);
        addSlash(0.46, 0.28, 0.48, 1.38);
        addSlash(0.74, 0.26, 0.52, 1.52);
        addParry(1.04, 1860, 0.72, 0.20);
        addTaiko(1.26, 0.54, 293.66, 98, 0.80);
        break;
    case PieceType::King:
        addTaiko(0.14, 0.56, 86, 34, 0.52);
        addSlash(0.92, 0.22, 0.62, 0.74);
        addParry(1.02, 1280, 0.88, 0.64);
        addTaiko(1.00, 0.74, 152, 38, 0.96);
        break;
    default:
        addSlash(0.32, 0.22, 0.34, 1.25);
        addSlash(0.58, 0.44, 0.48, 0.92);
        addTaiko(1.14, 0.24, 240, 96, 0.66);
        addParry(1.18, 660, 0.24, 0.42);
        break;
    }
    return out;
}

// Minimal PulseAudio Simple API definitions loaded via dlopen("libpulse-simple.so.0").
struct pa_simple;
struct pa_sample_spec {
    int format;
    uint32_t rate;
    uint8_t channels;
};
constexpr int PA_STREAM_PLAYBACK = 1;
constexpr int PA_SAMPLE_S16LE = 3;

using FnPaSimpleNew = pa_simple *(*)(const char *, const char *, int, const char *, const char *,
                                     const pa_sample_spec *, const void *, const void *, int *);
using FnPaSimpleWrite = int (*)(pa_simple *, const void *, size_t, int *);
using FnPaSimpleDrain = int (*)(pa_simple *, int *);
using FnPaSimpleFree = void (*)(pa_simple *);

} // namespace

struct SoundEngine::Impl {
    void *lib = nullptr;
    FnPaSimpleNew paNew = nullptr;
    FnPaSimpleWrite paWrite = nullptr;
    FnPaSimpleDrain paDrain = nullptr;
    FnPaSimpleFree paFree = nullptr;
    std::atomic<bool> initialized{false};
    std::atomic<bool> headless{false};

    Impl() {
        const QByteArray qpa = qgetenv("QT_QPA_PLATFORM");
        if (qpa == "offscreen" || qEnvironmentVariableIsSet("OMARCHY_LOOK_SCREENSHOT")) {
            headless.store(true);
        }
    }

    ~Impl() {
        // Intentionally leave lib handle resident if detached threads could still be draining.
    }

    void ensureLoaded() {
        if (headless.load() || initialized.exchange(true)) return;
        lib = dlopen("libpulse-simple.so.0", RTLD_LAZY | RTLD_LOCAL);
        if (!lib) return;
        paNew = reinterpret_cast<FnPaSimpleNew>(dlsym(lib, "pa_simple_new"));
        paWrite = reinterpret_cast<FnPaSimpleWrite>(dlsym(lib, "pa_simple_write"));
        paDrain = reinterpret_cast<FnPaSimpleDrain>(dlsym(lib, "pa_simple_drain"));
        paFree = reinterpret_cast<FnPaSimpleFree>(dlsym(lib, "pa_simple_free"));
    }
};

SoundEngine::SoundEngine() : impl_(std::make_unique<Impl>()) {}
SoundEngine::~SoundEngine() = default;

void SoundEngine::playAsync(std::vector<int16_t> pcm) {
    if (pcm.empty() || !impl_ || impl_->headless.load()) return;
    impl_->ensureLoaded();
    if (!impl_->paNew || !impl_->paWrite || !impl_->paDrain || !impl_->paFree) return;

    auto paNew = impl_->paNew;
    auto paWrite = impl_->paWrite;
    auto paDrain = impl_->paDrain;
    auto paFree = impl_->paFree;

    std::thread([pcm = std::move(pcm), paNew, paWrite, paDrain, paFree]() {
        pa_sample_spec ss{PA_SAMPLE_S16LE, static_cast<uint32_t>(SAMPLE_RATE), 1};
        int err = 0;
        pa_simple *s = paNew(nullptr, "Reti", PA_STREAM_PLAYBACK, nullptr, "board", &ss, nullptr, nullptr, &err);
        if (!s) return;
        paWrite(s, pcm.data(), pcm.size() * sizeof(int16_t), &err);
        paDrain(s, &err);
        paFree(s);
    }).detach();
}

std::vector<int16_t> SoundEngine::synthMovePcm(SoundProfile profile) {
    switch (profile) {
    case SoundProfile::Slate:     return synthTap(640.0, 1450.0, 0.048, 0.25);
    case SoundProfile::Woodblock: return synthTap(540.0, 1180.0, 0.075, 0.12);
    case SoundProfile::Hardwood:  return synthTap(215.0, 620.0, 0.082, 0.18);
    case SoundProfile::Ronin:     return synthTap(310.0, 1280.0, 0.070, 0.20);
    case SoundProfile::Storybook: return synthToyPop(340.0, 560.0, 0.065);
    }
    return synthTap(310.0, 1280.0, 0.070, 0.20);
}

std::vector<int16_t> SoundEngine::synthCapturePcm(SoundProfile profile, PieceType attackerType) {
    switch (profile) {
    case SoundProfile::Slate:     return synthModernCap();
    case SoundProfile::Woodblock: return synthWashiCap();
    case SoundProfile::Hardwood:  return synthWalnutCap();
    case SoundProfile::Ronin:     return synthRoninCap(attackerType);
    case SoundProfile::Storybook: return synthFableCap(attackerType);
    }
    return synthModernCap();
}

std::vector<int16_t> SoundEngine::synthCastlePcm() {
    auto t1 = synthTap(300.0, 820.0, 0.065, 0.22);
    auto t2 = synthTap(360.0, 940.0, 0.065, 0.20);
    int gap = static_cast<int>(SAMPLE_RATE * 0.095);
    std::vector<int16_t> out(gap + t2.size(), 0);
    for (size_t i = 0; i < t1.size() && i < out.size(); ++i) out[i] = t1[i];
    for (size_t i = 0; i < t2.size(); ++i) {
        int m = static_cast<int>(out[gap + i]) + static_cast<int>(t2[i]);
        out[gap + i] = static_cast<int16_t>(std::clamp(m, -32768, 32767));
    }
    return out;
}

std::vector<int16_t> SoundEngine::synthCheckPcm() {
    int n = static_cast<int>(SAMPLE_RATE * 0.22);
    std::vector<int16_t> out(n);
    for (int i = 0; i < n; ++i) {
        double t = static_cast<double>(i) / SAMPLE_RATE;
        double env = std::min(t / 0.008, 1.0) * std::exp(-t * 11.0);
        out[i] = toSample((0.68 * std::sin(2.0 * kPi * 660.0 * t) + 0.32 * std::sin(2.0 * kPi * 990.0 * t)) * env * 0.62);
    }
    return out;
}

std::vector<int16_t> SoundEngine::synthCheckmatePcm(SoundProfile profile) {
    int n = static_cast<int>(SAMPLE_RATE * 1.75);
    std::vector<int16_t> out(n, 0);
    std::vector<double> notes = (profile == SoundProfile::Woodblock || profile == SoundProfile::Ronin)
                                    ? std::vector<double>{293.66, 392.00, 440.00, 587.33}
                                    : (profile == SoundProfile::Storybook
                                           ? std::vector<double>{523.25, 659.25, 783.99, 1046.50}
                                           : std::vector<double>{392.00, 493.88, 587.33, 783.99});
    double baseStart = (profile == SoundProfile::Ronin) ? 0.45 : 0.16;
    for (size_t idx = 0; idx < notes.size(); ++idx) {
        int s0 = static_cast<int>((baseStart + idx * 0.16) * SAMPLE_RATE);
        int len = static_cast<int>(((idx + 1 == notes.size()) ? 0.90 : 0.42) * SAMPLE_RATE);
        double decay = (idx + 1 == notes.size()) ? 2.2 : 4.8;
        for (int k = 0; k < len; ++k) {
            double t = static_cast<double>(k) / SAMPLE_RATE;
            double env = std::min(t / 0.015, 1.0) * std::exp(-t * decay);
            mixSample(out, s0 + k, (0.68 * std::sin(2.0 * kPi * notes[idx] * t) +
                                    0.32 * std::sin(2.0 * kPi * notes[idx] * 2.0 * t) * std::exp(-t * 3.8)) * env * 0.44);
        }
    }
    return out;
}

std::vector<int16_t> SoundEngine::synthGameEndPcm(SoundProfile profile, int kind) {
    int n = static_cast<int>(SAMPLE_RATE * 0.94);
    std::vector<int16_t> out(n, 0);
    std::vector<double> notes;
    if (kind == 0) notes = {392.00, 493.88, 783.99};
    else if (kind == 1) notes = {392.00, 349.23, 261.63};
    else notes = {392.00, 440.00, 523.25};
    if (profile == SoundProfile::Ronin || profile == SoundProfile::Woodblock) {
        if (kind == 0) notes = {293.66, 392.00, 587.33};
        else if (kind == 1) notes = {329.63, 293.66, 220.00};
    }
    for (size_t idx = 0; idx < notes.size(); ++idx) {
        int s0 = static_cast<int>(idx * 0.14 * SAMPLE_RATE);
        int len = static_cast<int>(((idx + 1 == notes.size()) ? 0.56 : 0.32) * SAMPLE_RATE);
        double decay = (idx + 1 == notes.size()) ? 3.4 : 6.5;
        for (int k = 0; k < len; ++k) {
            double t = static_cast<double>(k) / SAMPLE_RATE;
            double env = std::min(t / 0.012, 1.0) * std::exp(-t * decay);
            mixSample(out, s0 + k, (0.70 * std::sin(2.0 * kPi * notes[idx] * t) +
                                    0.28 * std::sin(2.0 * kPi * notes[idx] * 2.0 * t) * std::exp(-t * 4.5)) * env * 0.48);
        }
    }
    return out;
}

std::vector<int16_t> SoundEngine::synthCeremonyPcm(SoundProfile profile, bool isChampion, bool isLastPlace) {
    if (isLastPlace) {
        int n = static_cast<int>(SAMPLE_RATE * 1.10);
        std::vector<int16_t> out(n, 0);
        const double steps[4] = {349.23, 329.63, 311.13, 293.66};
        for (int idx = 0; idx < 4; ++idx) {
            int s0 = static_cast<int>(idx * 0.22 * SAMPLE_RATE);
            int len = static_cast<int>((idx == 3 ? 0.44 : 0.20) * SAMPLE_RATE);
            double ph = 0.0;
            for (int k = 0; k < len; ++k) {
                double t = static_cast<double>(k) / SAMPLE_RATE;
                double f = (idx == 3) ? steps[idx] * (1.0 - 0.15 * (static_cast<double>(k) / len)) : steps[idx];
                ph += 2.0 * kPi * f / SAMPLE_RATE;
                double env = std::min(t / 0.014, 1.0) * std::exp(-t * (idx == 3 ? 3.4 : 7.5));
                mixSample(out, s0 + k, (0.72 * std::sin(ph) + 0.25 * std::sin(ph * 2.0)) * env * 0.50);
            }
        }
        return out;
    }
    return synthCheckmatePcm(isChampion ? profile : SoundProfile::Hardwood);
}

std::vector<int16_t> SoundEngine::synthLowTimeTickPcm() {
    return synthTap(880.0, 1760.0, 0.032, 0.10);
}

void SoundEngine::playMove(SoundProfile profile, bool enabled) {
    if (enabled) playAsync(synthMovePcm(profile));
}

void SoundEngine::playCapture(SoundProfile profile, bool enabled, PieceType attackerType) {
    if (enabled) playAsync(synthCapturePcm(profile, attackerType));
}

void SoundEngine::playCastle(bool enabled) {
    if (enabled) playAsync(synthCastlePcm());
}

void SoundEngine::playCheck(bool enabled) {
    if (enabled) playAsync(synthCheckPcm());
}

void SoundEngine::playGameOver(bool isDraw, bool enabled, SoundProfile profile, bool isDefeat, bool isCheckmateFlag) {
    if (!enabled) return;
    if (isCheckmateFlag && !isDraw) playAsync(synthCheckmatePcm(profile));
    else playAsync(synthGameEndPcm(profile, isDraw ? 2 : (isDefeat ? 1 : 0)));
}

void SoundEngine::playLowTimeTick(bool enabled) {
    if (enabled) playAsync(synthLowTimeTickPcm());
}

void SoundEngine::playCeremony(SoundProfile profile, bool isChampion, bool isLastPlace, bool enabled) {
    if (enabled) playAsync(synthCeremonyPcm(profile, isChampion, isLastPlace));
}

} // namespace reti
