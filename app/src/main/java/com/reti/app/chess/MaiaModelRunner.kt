package com.reti.app.chess

/** Policy output returned by a platform Maia-3 neural runtime (ONNX Runtime or CoreML). */
class MaiaRawOutput(
    val policyLogits: FloatArray,
)

/**
 * Platform neural inference backend for Maia-3 (`5M` FP16).
 * Keeps board tokenization, move sampling, and Kotlin-engine fallback 100% shared.
 */
interface MaiaModelRunner {
    suspend fun runInference(
        tokens: FloatArray,
        eloSelf: Float,
        eloOppo: Float,
    ): MaiaRawOutput?

    fun close()
}
