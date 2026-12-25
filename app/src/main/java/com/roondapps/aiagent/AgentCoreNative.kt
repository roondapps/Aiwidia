package com.roondapps.aiagent

/**
 * Safe JNI facade. A missing or unloadable native dependency must never crash app startup.
 * The Android screens can remain usable while native features report unavailable.
 */
internal object AgentCoreNative {
    val isAvailable: Boolean = runCatching {
        System.loadLibrary("rondapps_agent_jni")
    }.isSuccess

    private external fun nativeEvaluateJson(message: String, exactManualPriceAvailable: Boolean): String
    private external fun nativeInitializeLocalModel(modelPath: String): Int
    private external fun nativeGenerateLocal(prompt: String): String
    private external fun nativeShutdownLocalModel()

    fun evaluateJson(message: String, exactManualPriceAvailable: Boolean): String =
        if (isAvailable) runCatching { nativeEvaluateJson(message, exactManualPriceAvailable) }
            .getOrElse { "{\"error\":\"Native Agent Core tidak tersedia: ${it.message ?: "gagal memanggil JNI"}\"}" }
        else "{\"error\":\"Library native Agent Core tidak tersedia pada perangkat ini.\"}"

    fun initializeLocalModel(modelPath: String): Int =
        if (isAvailable) runCatching { nativeInitializeLocalModel(modelPath) }.getOrElse { -100 }
        else -100

    fun generateLocal(prompt: String): String =
        if (isAvailable) runCatching { nativeGenerateLocal(prompt) }
            .getOrElse { "Mesin AI lokal tidak tersedia: ${it.message ?: "gagal memanggil JNI"}" }
        else "Library native AI lokal tidak tersedia pada perangkat ini."

    fun shutdownLocalModel() {
        if (isAvailable) runCatching { nativeShutdownLocalModel() }
    }
}
