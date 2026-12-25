package com.roondapps.aiagent

/**
 * Android JNI entry points for the Rust business-safety gate and local llama.cpp inference.
 * Rust classifies business intent; llama.cpp only generates draft text and cannot approve orders.
 */
internal object AgentCoreNative {
    init {
        System.loadLibrary("rondapps_agent_jni")
    }

    external fun evaluateJson(message: String, exactManualPriceAvailable: Boolean): String

    /** Loads a local GGUF model from an app-accessible filesystem path. Returns 0 on success. */
    external fun initializeLocalModel(modelPath: String): Int

    /** Runs local generation. Call from a background dispatcher, never the UI thread. */
    external fun generateLocal(prompt: String): String

    external fun shutdownLocalModel()
}
