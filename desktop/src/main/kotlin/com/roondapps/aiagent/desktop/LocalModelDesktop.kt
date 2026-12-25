package com.roondapps.aiagent.desktop

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import java.nio.file.Files

/** Windows JNA bridge to the local llama.cpp runtime. */
internal object LocalModelDesktop {
    private interface LlamaNative : Library {
        fun rondapps_llm_initialize(modelPath: String): Int
        fun rondapps_llm_generate(prompt: String, output: Pointer, outputCapacity: Long): Int
        fun rondapps_llm_shutdown()
    }

    private val native: LlamaNative? by lazy {
        runCatching {
            val stream = LocalModelDesktop::class.java.getResourceAsStream(
                "/native/windows-x64/rondapps_llm_native.dll"
            ) ?: return@runCatching null
            val dll = Files.createTempFile("rondapps_llm_native", ".dll")
            stream.use { Files.copy(it, dll, java.nio.file.StandardCopyOption.REPLACE_EXISTING) }
            dll.toFile().deleteOnExit()
            Native.load(dll.toAbsolutePath().toString(), LlamaNative::class.java) as LlamaNative
        }.getOrNull()
    }

    fun initialize(modelPath: String): String {
        val lib = native ?: return "Runtime llama.cpp belum tersedia pada paket Windows."
        val result = runCatching { lib.rondapps_llm_initialize(modelPath) }
            .getOrElse { return "Gagal memuat runtime: ${it.message}" }
        return if (result == 0) "Model GGUF berhasil dimuat." else "Gagal memuat model (kode $result)."
    }

    fun generate(prompt: String): String {
        val lib = native ?: return "Runtime llama.cpp belum tersedia."
        return runCatching {
            Memory(256 * 1024L).use { output ->
                val result = lib.rondapps_llm_generate(prompt, output, 256 * 1024L)
                if (result == 0) output.getString(0, "UTF-8")
                else "Inferensi lokal gagal (kode $result)."
            }
        }.getOrElse { "Gagal menjalankan model: ${it.message}" }
    }

    fun shutdown() {
        runCatching { native?.rondapps_llm_shutdown() }
    }
}
