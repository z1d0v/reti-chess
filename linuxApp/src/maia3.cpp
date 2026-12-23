#include "maia3.h"

#include <QCoreApplication>
#include <QDir>
#include <QFileInfo>
#include <QStandardPaths>

#include <algorithm>
#include <cmath>
#include <dlfcn.h>
#include <mutex>
#include <random>

namespace reti {

namespace Maia3Codec {

std::array<float, TOKEN_ELEMENTS> tokenizeBoard(const BoardState &state) {
    std::array<float, TOKEN_ELEMENTS> tokens{};
    const bool mirror = (state.turn == Side::Black);
    for (int sq = 0; sq < 64; ++sq) {
        uint8_t code = state.squares[sq];
        if (code == 0) continue;
        PieceType pt = decodeType(code);
        Side s = decodeSide(code);
        int outSq = mirror ? mirrorSq(sq) : sq;
        int channel = (static_cast<int>(pt) - 1) + (s == state.turn ? 0 : 6);
        tokens[outSq * 12 + channel] = 1.0f;
    }
    return tokens;
}

int moveToPolicyIndex(const ChessMove &move, Side sideToMove) {
    const bool mirror = (sideToMove == Side::Black);
    int fromSq = mirror ? mirrorSq(move.from) : move.from;
    int toSq = mirror ? mirrorSq(move.to) : move.to;
    if (move.promotion == PieceType::None) {
        return fromSq * 64 + toSq;
    }
    int fromFile = fileOf(fromSq);
    int toFile = fileOf(toSq);
    int promoIdx = 0;
    if (move.promotion == PieceType::Rook) promoIdx = 1;
    else if (move.promotion == PieceType::Bishop) promoIdx = 2;
    else if (move.promotion == PieceType::Knight) promoIdx = 3;
    return 4096 + (fromFile * 8 + toFile) * 4 + promoIdx;
}

ChessMove selectMoveFromLogits(const std::vector<float> &logits,
                               const std::vector<ChessMove> &legalMoves,
                               Side sideToMove,
                               float temperature,
                               float topP) {
    if (legalMoves.size() <= 1) return legalMoves.front();

    std::vector<std::pair<ChessMove, float>> scored;
    scored.reserve(legalMoves.size());
    float maxLogit = -1e30f;
    for (const auto &m : legalMoves) {
        int idx = moveToPolicyIndex(m, sideToMove);
        float v = (idx >= 0 && idx < static_cast<int>(logits.size())) ? logits[idx] : -1e9f;
        if (v > maxLogit) maxLogit = v;
        scored.push_back({m, v});
    }
    std::sort(scored.begin(), scored.end(),
              [](const auto &a, const auto &b) { return a.second > b.second; });
    if (temperature <= 0.01f) return scored.front().first;

    double invTemp = 1.0 / temperature;
    std::vector<double> probs(scored.size());
    double sum = 0.0;
    for (size_t i = 0; i < scored.size(); ++i) {
        probs[i] = std::exp((scored[i].second - maxLogit) * invTemp);
        sum += probs[i];
    }
    for (double &p : probs) p /= sum;

    double cum = 0.0;
    size_t cutoff = probs.size();
    for (size_t i = 0; i < probs.size(); ++i) {
        cum += probs[i];
        if (cum >= topP) { cutoff = i + 1; break; }
    }
    double renorm = 0.0;
    for (size_t i = 0; i < cutoff; ++i) renorm += probs[i];

    static thread_local std::mt19937_64 rng{std::random_device{}()};
    std::uniform_real_distribution<double> dist(0.0, renorm);
    double roll = dist(rng);
    for (size_t i = 0; i < cutoff; ++i) {
        roll -= probs[i];
        if (roll <= 0.0) return scored[i].first;
    }
    return scored.front().first;
}

float temperatureForElo(int elo) {
    static constexpr int anchors[6] = {600, 1000, 1400, 1800, 2200, 2400};
    static constexpr float temps[6] = {0.85f, 0.60f, 0.42f, 0.24f, 0.12f, 0.08f};
    if (elo <= anchors[0]) return temps[0];
    if (elo >= anchors[5]) return temps[5];
    for (int i = 0; i < 5; ++i) {
        if (elo >= anchors[i] && elo <= anchors[i + 1]) {
            float t = static_cast<float>(elo - anchors[i]) / static_cast<float>(anchors[i + 1] - anchors[i]);
            return temps[i] + (temps[i + 1] - temps[i]) * t;
        }
    }
    return 0.42f;
}

} // namespace Maia3Codec

// Minimal stable ONNX Runtime C API v17+ ABI definitions so we can dlopen libonnxruntime.so
// without requiring onnxruntime headers at build time.
namespace {

struct OrtEnv;
struct OrtStatus;
struct OrtMemoryInfo;
struct OrtSession;
struct OrtSessionOptions;
struct OrtRunOptions;
struct OrtValue;
struct OrtApi;

enum OrtLoggingLevel { ORT_LOGGING_LEVEL_WARNING = 2 };
enum GraphOptimizationLevel { ORT_ENABLE_BASIC = 1 };
enum ONNXTensorElementDataType { ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT = 1 };
enum OrtAllocatorType { OrtArenaAllocator = 0 };
enum OrtMemType { OrtMemTypeDefault = 0 };

// Function-pointer table indices from upstream onnxruntime_c_api.h (stable since ORT 1.10+).
struct OrtApiBase {
    const OrtApi *(*GetApi)(uint32_t version);
    const char *(*GetVersionString)();
};

std::string findModelPath() {
    const QString appDir = QCoreApplication::applicationDirPath();
    const QStringList candidates = {
        QStandardPaths::writableLocation(QStandardPaths::GenericDataLocation) + "/reti/maia3-5m.fp16.onnx",
        "/usr/share/reti/maia3-5m.fp16.onnx",
        "/usr/local/share/reti/maia3-5m.fp16.onnx",
        appDir + "/../share/reti/maia3-5m.fp16.onnx",
        appDir + "/../../app/src/main/assets/maia3-5m.fp16.onnx",
        QDir::currentPath() + "/../app/src/main/assets/maia3-5m.fp16.onnx",
    };
    for (const QString &p : candidates) {
        if (QFileInfo::exists(p)) return p.toStdString();
    }
    return {};
}

// We call ORT via exact pointer-slot access verified against onnxruntime C API v1.
// To remain ABI-safe across ORT 1.18..1.32+, we look up the small subset of slots by exact
// index from OrtApi struct layout (indices 0..95 are frozen forever by ORT ABI stability contract).
constexpr int IDX_ReleaseStatus = 92;
constexpr int IDX_CreateEnv = 3;
constexpr int IDX_CreateSession = 7;
constexpr int IDX_Run = 9;
constexpr int IDX_CreateSessionOptions = 10;
constexpr int IDX_SetIntraOpNumThreads = 24;
constexpr int IDX_SetSessionGraphOptimizationLevel = 23;
constexpr int IDX_CreateTensorWithDataAsOrtValue = 49;
constexpr int IDX_GetTensorMutableData = 51;
constexpr int IDX_CreateCpuMemoryInfo = 69;
constexpr int IDX_ReleaseEnv = 93;
constexpr int IDX_ReleaseMemoryInfo = 94;
constexpr int IDX_ReleaseSession = 95;
constexpr int IDX_ReleaseValue = 96;
constexpr int IDX_ReleaseSessionOptions = 98;

using FnReleaseStatus = void (*)(OrtStatus *);
using FnCreateEnv = OrtStatus *(*)(OrtLoggingLevel, const char *, OrtEnv **);
using FnCreateSession = OrtStatus *(*)(const OrtEnv *, const char *, const OrtSessionOptions *, OrtSession **);
using FnRun = OrtStatus *(*)(OrtSession *, const OrtRunOptions *, const char *const *, const OrtValue *const *,
                             size_t, const char *const *, size_t, OrtValue **);
using FnCreateSessionOptions = OrtStatus *(*)(OrtSessionOptions **);
using FnSetIntraOpNumThreads = OrtStatus *(*)(OrtSessionOptions *, int);
using FnSetGraphOptLevel = OrtStatus *(*)(OrtSessionOptions *, GraphOptimizationLevel);
using FnCreateTensorWithData = OrtStatus *(*)(const OrtMemoryInfo *, void *, size_t, const int64_t *, size_t,
                                              ONNXTensorElementDataType, OrtValue **);
using FnGetTensorMutableData = OrtStatus *(*)(OrtValue *, void **);
using FnCreateCpuMemoryInfo = OrtStatus *(*)(OrtAllocatorType, OrtMemType, OrtMemoryInfo **);
using FnReleaseEnv = void (*)(OrtEnv *);
using FnReleaseMemoryInfo = void (*)(OrtMemoryInfo *);
using FnReleaseSession = void (*)(OrtSession *);
using FnReleaseValue = void (*)(OrtValue *);
using FnReleaseSessionOptions = void (*)(OrtSessionOptions *);

} // namespace

struct Maia3Runner::Impl {
    void *lib = nullptr;
    const void *const *api = nullptr;
    OrtEnv *env = nullptr;
    OrtSessionOptions *opts = nullptr;
    OrtSession *session = nullptr;
    OrtMemoryInfo *memInfo = nullptr;
    std::string modelPath;
    std::string status = "Install onnxruntime-cpu to enable Maia-3 neural AI";
    bool ready = false;
    std::mutex mutex;

    template <typename Fn>
    Fn slot(int idx) const {
        return reinterpret_cast<Fn>(const_cast<void *>(api[idx]));
    }

    void init() {
        modelPath = findModelPath();
        if (modelPath.empty()) {
            status = "maia3-5m.fp16.onnx model file not found";
            return;
        }
        lib = dlopen("libonnxruntime.so", RTLD_LAZY | RTLD_LOCAL);
        if (!lib) lib = dlopen("libonnxruntime.so.1", RTLD_LAZY | RTLD_LOCAL);
        if (!lib) {
            status = "Install onnxruntime-cpu to run Maia-3 neural AI (using C++ engine)";
            return;
        }
        auto getBase = reinterpret_cast<const OrtApiBase *(*)()>(dlsym(lib, "OrtGetApiBase"));
        if (!getBase) {
            status = "Incompatible libonnxruntime.so";
            return;
        }
        const OrtApiBase *base = getBase();
        const OrtApi *rawApi = base ? base->GetApi(17) : nullptr;
        if (!rawApi) rawApi = base ? base->GetApi(14) : nullptr;
        if (!rawApi) {
            status = "Unsupported ONNX Runtime API version";
            return;
        }
        api = reinterpret_cast<const void *const *>(rawApi);

        auto check = [&](OrtStatus *st) -> bool {
            if (!st) return true;
            slot<FnReleaseStatus>(IDX_ReleaseStatus)(st);
            return false;
        };

        if (!check(slot<FnCreateEnv>(IDX_CreateEnv)(ORT_LOGGING_LEVEL_WARNING, "reti", &env)) ||
            !check(slot<FnCreateSessionOptions>(IDX_CreateSessionOptions)(&opts)) ||
            !check(slot<FnSetIntraOpNumThreads>(IDX_SetIntraOpNumThreads)(opts, 2)) ||
            !check(slot<FnSetGraphOptLevel>(IDX_SetSessionGraphOptimizationLevel)(opts, ORT_ENABLE_BASIC)) ||
            !check(slot<FnCreateCpuMemoryInfo>(IDX_CreateCpuMemoryInfo)(OrtArenaAllocator, OrtMemTypeDefault, &memInfo)) ||
            !check(slot<FnCreateSession>(IDX_CreateSession)(env, modelPath.c_str(), opts, &session))) {
            status = "Could not initialize Maia-3 ONNX session";
            cleanup();
            return;
        }

        ready = true;
        status = std::string("Maia-3 ready (ONNX Runtime ") + (base->GetVersionString ? base->GetVersionString() : "") + ")";
    }

    void cleanup() {
        if (api) {
            if (session) { slot<FnReleaseSession>(IDX_ReleaseSession)(session); session = nullptr; }
            if (memInfo) { slot<FnReleaseMemoryInfo>(IDX_ReleaseMemoryInfo)(memInfo); memInfo = nullptr; }
            if (opts) { slot<FnReleaseSessionOptions>(IDX_ReleaseSessionOptions)(opts); opts = nullptr; }
            if (env) { slot<FnReleaseEnv>(IDX_ReleaseEnv)(env); env = nullptr; }
        }
        if (lib) { dlclose(lib); lib = nullptr; }
        api = nullptr;
        ready = false;
    }

    ~Impl() { cleanup(); }
};

Maia3Runner::Maia3Runner() : impl_(std::make_unique<Impl>()) {
    impl_->init();
}

Maia3Runner::~Maia3Runner() = default;

bool Maia3Runner::isAvailable() const { return impl_ && impl_->ready; }
std::string Maia3Runner::statusNote() const { return impl_ ? impl_->status : std::string(); }

std::optional<ChessMove> Maia3Runner::chooseMove(const BoardState &state, int targetElo) {
    if (!isAvailable()) return std::nullopt;
    auto legal = MoveGen::legalMoves(state);
    if (legal.empty()) return std::nullopt;
    if (legal.size() == 1) return legal.front();

    std::lock_guard<std::mutex> lock(impl_->mutex);
    auto tokens = Maia3Codec::tokenizeBoard(state);
    float eloSelf = static_cast<float>(targetElo);
    float eloOppo = static_cast<float>(targetElo);

    const int64_t tokShape[3] = {1, 64, 12};
    const int64_t eloShape[1] = {1};
    OrtValue *tTokens = nullptr;
    OrtValue *tSelf = nullptr;
    OrtValue *tOppo = nullptr;
    OrtValue *tOut = nullptr;

    auto releaseAll = [&]() {
        auto relVal = impl_->slot<FnReleaseValue>(IDX_ReleaseValue);
        if (tOut) relVal(tOut);
        if (tOppo) relVal(tOppo);
        if (tSelf) relVal(tSelf);
        if (tTokens) relVal(tTokens);
    };
    auto check = [&](OrtStatus *st) -> bool {
        if (!st) return true;
        impl_->slot<FnReleaseStatus>(IDX_ReleaseStatus)(st);
        return false;
    };

    auto createTensor = impl_->slot<FnCreateTensorWithData>(IDX_CreateTensorWithDataAsOrtValue);
    if (!check(createTensor(impl_->memInfo, tokens.data(), tokens.size() * sizeof(float), tokShape, 3,
                            ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT, &tTokens)) ||
        !check(createTensor(impl_->memInfo, &eloSelf, sizeof(float), eloShape, 1,
                            ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT, &tSelf)) ||
        !check(createTensor(impl_->memInfo, &eloOppo, sizeof(float), eloShape, 1,
                            ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT, &tOppo))) {
        releaseAll();
        return std::nullopt;
    }

    const char *inputNames[3] = {"tokens", "elo_self", "elo_oppo"};
    const OrtValue *inputs[3] = {tTokens, tSelf, tOppo};
    const char *outputNames[1] = {"logits_move"};

    if (!check(impl_->slot<FnRun>(IDX_Run)(impl_->session, nullptr, inputNames, inputs, 3, outputNames, 1, &tOut)) || !tOut) {
        releaseAll();
        return std::nullopt;
    }

    void *rawData = nullptr;
    if (!check(impl_->slot<FnGetTensorMutableData>(IDX_GetTensorMutableData)(tOut, &rawData)) || !rawData) {
        releaseAll();
        return std::nullopt;
    }

    const float *fPtr = static_cast<const float *>(rawData);
    std::vector<float> logits(fPtr, fPtr + Maia3Codec::POLICY_SIZE);
    releaseAll();

    return Maia3Codec::selectMoveFromLogits(logits, legal, state.turn, Maia3Codec::temperatureForElo(targetElo));
}

} // namespace reti
