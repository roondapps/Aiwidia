package com.roondapps.aiagent

/**
 * Android bridge to the Rust safety gate.
 * This does not invoke a language model; it only classifies messages and applies business rules.
 */
internal object AgentCoreNative {
    init {
        System.loadLibrary("rondapps_agent_jni")
    }

    external fun evaluateJson(message: String, exactManualPriceAvailable: Boolean): String
}
