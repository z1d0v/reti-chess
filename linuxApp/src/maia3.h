#pragma once

#include "chess.h"

#include <array>
#include <memory>
#include <optional>
#include <string>
#include <vector>

namespace reti {

// Bit-exact Maia-3 (5M FP16 Chessformer) board tokenizer & 4,352-move policy decoder.
namespace Maia3Codec {
constexpr int TOKEN_ELEMENTS = 64 * 12;
constexpr int POLICY_SIZE = 4352;

std::array<float, TOKEN_ELEMENTS> tokenizeBoard(const BoardState &state);
int moveToPolicyIndex(const ChessMove &move, Side sideToMove);
ChessMove selectMoveFromLogits(const std::vector<float> &logits,
                               const std::vector<ChessMove> &legalMoves,
                               Side sideToMove,
                               float temperature,
                               float topP = 0.90f);
float temperatureForElo(int elo);
} // namespace Maia3Codec

// Optional native ONNX Runtime C API runner loaded via dlopen("libonnxruntime.so").
// Compiles with zero extra dependencies; when libonnxruntime.so and maia3-5m.fp16.onnx
// are present, runs Maia-3 natively on CPU, otherwise falls back cleanly to NativeChessEngine.
class Maia3Runner {
public:
    Maia3Runner();
    ~Maia3Runner();

    bool isAvailable() const;
    std::string statusNote() const;

    std::optional<ChessMove> chooseMove(const BoardState &state, int targetElo);

private:
    struct Impl;
    std::unique_ptr<Impl> impl_;
};

} // namespace reti
