package com.reti.app.platform

import com.reti.app.chess.MaiaModelRunner
import com.reti.app.chess.MaiaRawOutput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Swift-friendly neural inference bridge implemented in `iosApp` (backed by Apple CoreML
 * or ONNX Runtime Objective-C). Returning `null` falls back seamlessly to `KotlinChessEngine`.
 */
interface IosMaiaBridge {
    fun runPolicyInference(
        tokens: FloatArray,
        eloSelf: Float,
        eloOppo: Float,
    ): FloatArray?

    fun close()
}

/** Adapts an optional Swift [IosMaiaBridge] onto [MaiaModelRunner] off the main thread. */
class BridgedIosMaiaModelRunner(
    private val bridge: IosMaiaBridge?,
) : MaiaModelRunner {

    override suspend fun runInference(
        tokens: FloatArray,
        eloSelf: Float,
        eloOppo: Float,
    ): MaiaRawOutput? {
        val b = bridge ?: return null
        return withContext(Dispatchers.Default) {
            runCatching { b.runPolicyInference(tokens, eloSelf, eloOppo) }
                .getOrNull()
                ?.let { MaiaRawOutput(policyLogits = it) }
        }
    }

    override fun close() {
        runCatching { bridge?.close() }
    }
}
