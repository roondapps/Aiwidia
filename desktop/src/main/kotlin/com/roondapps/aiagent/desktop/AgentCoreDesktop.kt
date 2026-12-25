package com.roondapps.aiagent.desktop

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import java.nio.file.Files

/**
 * Loads the Rust safety gate packaged with the Windows desktop application.
 * This is deterministic message classification, not local language-model inference.
 */
internal object AgentCoreDesktop {
    private interface RustAgent : Library {
        fun rondapps_agent_evaluate_json(
            message: String,
            exactManualPriceAvailable: Byte,
            output: com.sun.jna.Pointer?,
            outputCapacity: Long
        ): Long
    }

    private val agent: RustAgent? by lazy {
        runCatching {
            val stream = AgentCoreDesktop::class.java.getResourceAsStream(
                "/native/windows-x64/rondapps_agent_core.dll"
            ) ?: return@runCatching null
            val dll = Files.createTempFile("rondapps_agent_core", ".dll")
            stream.use { Files.copy(it, dll, java.nio.file.StandardCopyOption.REPLACE_EXISTING) }
            dll.toFile().deleteOnExit()
            Native.load(
                dll.toAbsolutePath().toString(),
                RustAgent::class.java,
                mapOf(Library.OPTION_STRING_ENCODING to "UTF-8")
            )
        }.getOrNull()
    }

    fun evaluate(message: String): String {
        val nativeAgent = agent
            ?: return "Rust Agent Core belum tersedia pada paket desktop ini."
        return runCatching {
            val required = nativeAgent.rondapps_agent_evaluate_json(message, 0, null, 0)
            require(required in 2..65536) { "Ukuran hasil Rust tidak valid: $required" }
            Memory(required).use { output ->
                val written = nativeAgent.rondapps_agent_evaluate_json(message, 0, output, required)
                require(written in 2..required) { "Rust gagal menulis hasil." }
                output.getString(0, "UTF-8")
            }
        }.getOrElse { "Gagal menjalankan Rust Agent Core: ${it.message}" }
    }
}
