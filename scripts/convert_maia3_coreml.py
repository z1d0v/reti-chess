#!/usr/bin/env python3
"""Convert Reti's Maia-3 5M ONNX model to a CoreML mlprogram.

coremltools 9 no longer imports ONNX. This script loads the graph with
onnx2torch, upcasts parameters to float32 (the ONNX weights are float16, and
coremltools rejects a matmul whose weight is fp16 while the activation is
fp32 — `linear` op `m/model/token_projection/MatMul`), then exports an
mlprogram with ``compute_precision=FLOAT16``.

Inputs stay float32 so they match ``IosCoreMLMaiaBridge``:

    tokens   [1, 64, 12]
    elo_self [1]
    elo_oppo [1]
    logits_move [1, 4352]   (float16 storage)

``--check`` runs the three reference positions from
``Maia3OnnxInferenceTest`` through ONNX Runtime (``ORT_ENABLE_BASIC``, the
same level Android uses) and this CoreML model.

Python 3.10–3.12::

    python3.12 -m venv .venv && source .venv/bin/activate
    pip install 'torch==2.7.0' 'torchvision==0.22.0' \\
        coremltools onnx2torch onnx onnxruntime numpy chess
    python scripts/convert_maia3_coreml.py --check
"""

from __future__ import annotations

import argparse
import shutil
import sys
import warnings
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_ONNX = ROOT / "app/src/main/assets/maia3-5m.fp16.onnx"
DEFAULT_OUT = ROOT / "iosApp/Reti/Resources/maia3-5m.mlpackage"

# Piece channels match Maia3Codec: P,N,B,R,Q,K then the opponent's six.
_PIECE_CHANNEL = {
    1: 0,  # pawn
    2: 1,  # knight
    3: 2,  # bishop
    4: 3,  # rook
    5: 4,  # queen
    6: 5,  # king
}


def _tokenize(board) -> np.ndarray:
    import chess

    tokens = np.zeros((1, 64, 12), np.float32)
    mirror = board.turn == chess.BLACK
    for square, piece in board.piece_map().items():
        out_sq = square ^ 56 if mirror else square
        own = piece.color == board.turn
        channel = _PIECE_CHANNEL[piece.piece_type] + (0 if own else 6)
        tokens[0, out_sq, channel] = 1.0
    return tokens


def _policy_index(move, turn) -> int:
    import chess

    mirror = turn == chess.BLACK
    origin = move.from_square ^ 56 if mirror else move.from_square
    target = move.to_square ^ 56 if mirror else move.to_square
    if move.promotion is None:
        return origin * 64 + target
    promo = {
        chess.QUEEN: 0,
        chess.ROOK: 1,
        chess.BISHOP: 2,
        chess.KNIGHT: 3,
    }[move.promotion]
    file_from = origin & 7
    file_to = target & 7
    return 4096 + (file_from * 8 + file_to) * 4 + promo


def _top_legal(board, logits: np.ndarray) -> str:
    best_move = None
    best_value = -1e30
    for move in board.legal_moves:
        value = float(logits[_policy_index(move, board.turn)])
        if value > best_value:
            best_move = move
            best_value = value
    if best_move is None:
        raise RuntimeError("position has no legal moves")
    return best_move.uci()


def _reference_positions():
    import chess

    opening = chess.Board()
    after_e4 = chess.Board()
    after_e4.push_uci("e2e4")
    promotion = chess.Board("8/4P3/8/8/8/5k2/8/4K3 w - - 0 1")
    return (
        ("opening_white", opening, {"e2e4", "d2d4", "c2c4", "g1f3"}),
        ("after_e4_black", after_e4, {"e7e5", "c7c5", "e7e6", "c7c6", "d7d5", "g8f6", "d7d6"}),
        ("promotion", promotion, {"e7e8q"}),
    )


def convert_model(onnx_path: Path, out_path: Path):
    import coremltools as ct
    import torch
    from onnx2torch import convert

    warnings.filterwarnings("ignore", category=torch.jit.TracerWarning)
    warnings.filterwarnings("ignore", category=UserWarning)

    print(f"loading {onnx_path}")
    inner = convert(str(onnx_path)).float().eval()

    class Maia3(torch.nn.Module):
        def __init__(self, module):
            super().__init__()
            self.module = module

        def forward(self, tokens, elo_self, elo_oppo):
            logits_move, logits_value = self.module(tokens, elo_self, elo_oppo)
            return logits_move, logits_value

    model = Maia3(inner).eval()
    example_tokens = torch.zeros(1, 64, 12)
    example_elo = torch.tensor([1800.0])
    with torch.no_grad():
        traced = torch.jit.trace(model, (example_tokens, example_elo, example_elo))

    print("converting to mlprogram FLOAT16")
    mlmodel = ct.convert(
        traced,
        convert_to="mlprogram",
        compute_precision=ct.precision.FLOAT16,
        minimum_deployment_target=ct.target.iOS16,
        inputs=[
            ct.TensorType(name="tokens", shape=(1, 64, 12), dtype=np.float32),
            ct.TensorType(name="elo_self", shape=(1,), dtype=np.float32),
            ct.TensorType(name="elo_oppo", shape=(1,), dtype=np.float32),
        ],
        outputs=[
            ct.TensorType(name="logits_move"),
            ct.TensorType(name="logits_value"),
        ],
    )
    if out_path.exists():
        shutil.rmtree(out_path)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    mlmodel.save(str(out_path))
    print(f"wrote {out_path}")
    return mlmodel


def _dir_bytes(path: Path) -> int:
    return sum(p.stat().st_size for p in path.rglob("*") if p.is_file())


def check_parity(onnx_path: Path, mlpackage: Path) -> None:
    import coremltools as ct
    import onnxruntime as ort

    options = ort.SessionOptions()
    options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_BASIC
    options.intra_op_num_threads = 2
    session = ort.InferenceSession(str(onnx_path), options, providers=["CPUExecutionProvider"])
    mlmodel = ct.models.MLModel(str(mlpackage))

    print(f"mlpackage {_dir_bytes(mlpackage) / 1_048_576:.2f} MiB")
    failed = False
    for name, board, allowed in _reference_positions():
        tokens = _tokenize(board)
        elo = np.array([1800.0], np.float32)
        feeds = {"tokens": tokens, "elo_self": elo, "elo_oppo": elo}
        onnx_logits = np.asarray(session.run(None, feeds)[0], np.float32).reshape(-1)
        coreml_logits = np.asarray(mlmodel.predict(feeds)["logits_move"], np.float32).reshape(-1)
        if onnx_logits.shape != (4352,) or coreml_logits.shape != (4352,):
            raise SystemExit(f"{name}: unexpected logit shape {onnx_logits.shape} {coreml_logits.shape}")
        if not np.isfinite(onnx_logits).all() or not np.isfinite(coreml_logits).all():
            raise SystemExit(f"{name}: non-finite logits")
        delta = np.abs(coreml_logits - onnx_logits)
        onnx_top = _top_legal(board, onnx_logits)
        coreml_top = _top_legal(board, coreml_logits)
        ok = onnx_top == coreml_top and onnx_top in allowed and coreml_top in allowed
        failed = failed or not ok
        print(
            f"{name}: onnx={onnx_top} coreml={coreml_top} "
            f"max={float(delta.max()):.6f} mean={float(delta.mean()):.6f} "
            f"{'OK' if ok else 'MISMATCH'}"
        )
    if failed:
        raise SystemExit("parity check failed")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--onnx", type=Path, default=DEFAULT_ONNX)
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT)
    parser.add_argument("--check", action="store_true", help="compare CoreML against ONNX Runtime")
    args = parser.parse_args()
    if not args.onnx.is_file():
        raise SystemExit(f"missing ONNX model: {args.onnx}")
    convert_model(args.onnx, args.out)
    if args.check:
        check_parity(args.onnx, args.out)


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        sys.exit(130)
