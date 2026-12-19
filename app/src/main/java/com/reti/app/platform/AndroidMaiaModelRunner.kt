package com.reti.app.platform

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import com.reti.app.chess.Maia3Engine
import com.reti.app.chess.MaiaModelRunner
import com.reti.app.chess.MaiaRawOutput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer

/**
 * Android ONNX Runtime backend for Maia-3 (`5M` FP16 ONNX loaded lazily from APK assets).
 * Keeps cold startup zero-cost when using the default Built-in Kotlin engine.
 */
class AndroidMaiaModelRunner(
    private val appContext: Context,
    private val assetModelPath: String = Maia3Engine.ASSET_MODEL_PATH,
) : MaiaModelRunner {

    private val loadMutex = Mutex()
    private var env: OrtEnvironment? = null
    private var session: OrtSession? = null
    private var loadFailed = false

    private suspend fun ensureSession(): Pair<OrtEnvironment, OrtSession>? {
        session?.let { s -> env?.let { e -> return e to s } }
        if (loadFailed) return null
        return loadMutex.withLock {
            session?.let { s -> env?.let { e -> return@withLock e to s } }
            if (loadFailed) return@withLock null
            withContext(Dispatchers.IO) {
                try {
                    val ortEnv = OrtEnvironment.getEnvironment()
                    val opts = OrtSession.SessionOptions().apply {
                        // Required per bqrio/maia3-onnx: avoids SimplifiedLayerNormFusion bug on fp16 casts.
                        setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
                        setIntraOpNumThreads(2)
                    }
                    val modelBytes = appContext.assets.open(assetModelPath).use { it.readBytes() }
                    val ortSession = ortEnv.createSession(modelBytes, opts)
                    env = ortEnv
                    session = ortSession
                    ortEnv to ortSession
                } catch (_: Throwable) {
                    loadFailed = true
                    null
                }
            }
        }
    }

    override suspend fun runInference(
        tokens: FloatArray,
        eloSelf: Float,
        eloOppo: Float,
    ): MaiaRawOutput? {
        val (ortEnv, ortSession) = ensureSession() ?: return null
        return withContext(Dispatchers.Default) {
            try {
                val tokensTensor = OnnxTensor.createTensor(
                    ortEnv,
                    FloatBuffer.wrap(tokens),
                    longArrayOf(1L, 64L, 12L),
                )
                val eloSelfTensor = OnnxTensor.createTensor(
                    ortEnv,
                    FloatBuffer.wrap(floatArrayOf(eloSelf)),
                    longArrayOf(1L),
                )
                val eloOppoTensor = OnnxTensor.createTensor(
                    ortEnv,
                    FloatBuffer.wrap(floatArrayOf(eloOppo)),
                    longArrayOf(1L),
                )

                tokensTensor.use { tTok ->
                    eloSelfTensor.use { tSelf ->
                        eloOppoTensor.use { tOppo ->
                            val inputs = mapOf(
                                "tokens" to tTok,
                                "elo_self" to tSelf,
                                "elo_oppo" to tOppo,
                            )
                            ortSession.run(inputs).use { results ->
                                val raw = results[0].value
                                val logits: FloatArray = when (raw) {
                                    is Array<*> -> raw[0] as FloatArray
                                    is FloatArray -> raw
                                    else -> return@withContext null
                                }
                                MaiaRawOutput(policyLogits = logits)
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                null
            }
        }
    }

    override fun close() {
        runCatching { session?.close() }
        session = null
    }
}
