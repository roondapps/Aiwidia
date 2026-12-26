package com.roondapps.aiagent.desktop

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.nio.file.Path
import java.util.concurrent.Executors

/**
 * Headless local adapter for the WhatsApp bridge.
 * Binds loopback only; the public webhook must never expose this service.
 */
internal object WhatsAppAgentServer {
    private val gson = Gson()

    fun run() {
        val token = System.getenv("AIWIDIA_AGENT_TOKEN")?.takeIf { it.length >= 32 }
            ?: error("AIWIDIA_AGENT_TOKEN wajib diisi dengan token acak minimal 32 karakter.")
        val modelPath = System.getenv("AIWIDIA_GGUF_PATH")?.takeIf { it.isNotBlank() }
            ?: error("AIWIDIA_GGUF_PATH wajib menunjuk file model GGUF.")
        val port = (System.getenv("AIWIDIA_AGENT_PORT")?.toIntOrNull() ?: 8765)
            .takeIf { it in 1024..65535 } ?: error("AIWIDIA_AGENT_PORT tidak valid.")

        val loaded = LocalModelDesktop.initialize(modelPath)
        check(loaded == "Model GGUF berhasil dimuat.") { loaded }

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", port), 32)
        server.executor = Executors.newFixedThreadPool(2)
        server.createContext("/health") { exchange ->
            val body = gson.toJson(mapOf("ok" to true, "service" to "aiwidia-local-agent"))
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(200, body.toByteArray(StandardCharsets.UTF_8).size.toLong())
            exchange.responseBody.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
        }
        server.createContext("/v1/whatsapp/reply") { exchange ->
            try {
                if (exchange.requestMethod != "POST") {
                    respond(exchange, 405, mapOf("safeToSend" to false, "reason" to "Method not allowed"))
                    return@createContext
                }
                val authorization = exchange.requestHeaders.getFirst("Authorization") ?: ""
                if (!constantTimeEquals("Bearer $token", authorization)) {
                    respond(exchange, 401, mapOf("safeToSend" to false, "reason" to "Unauthorized"))
                    return@createContext
                }
                val raw = exchange.requestBody.use { it.readNBytes(64 * 1024 + 1) }
                if (raw.size > 64 * 1024) {
                    respond(exchange, 413, mapOf("safeToSend" to false, "reason" to "Payload too large"))
                    return@createContext
                }
                val request = gson.fromJson(String(raw, StandardCharsets.UTF_8), JsonObject::class.java)
                val message = request?.get("message")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                if (message.isBlank()) {
                    respond(exchange, 400, mapOf("safeToSend" to false, "reason" to "Message required"))
                    return@createContext
                }

                // Rust policy is authoritative. Only a plain greeting is currently auto-replied.
                val decision = AgentCoreDesktop.evaluate(message)
                val allowed = decision.contains("\"intent\":\"greeting\"") &&
                    decision.contains("\"handling\":\"auto_reply_allowed\"")
                if (!allowed) {
                    respond(exchange, 200, mapOf(
                        "safeToSend" to false,
                        "reply" to "",
                        "handoff" to true,
                        "reason" to decision
                    ))
                    return@createContext
                }

                val prompt = """
                    Anda adalah petugas penerima pesan RONDAPPS. Balas salam pelanggan dengan
                    satu kalimat Bahasa Indonesia yang sopan, singkat, netral. Jangan menawarkan
                    harga, diskon, stok, janji waktu, atau menyatakan pesanan diterima.
                    Hanya balas salam dan arahkan pertanyaan bisnis kepada admin.
                    Keluarkan teks balasan saja tanpa tanda kutip.
                    Pesan pelanggan: $message
                """.trimIndent()
                val generated = LocalModelDesktop.generate(prompt).trim()
                val reply = generated.lineSequence().firstOrNull().orEmpty()
                    .take(500).takeIf { it.isNotBlank() && !it.contains("Inferensi lokal gagal") }
                if (reply == null) {
                    respond(exchange, 200, mapOf("safeToSend" to false, "reply" to "", "handoff" to true))
                } else {
                    respond(exchange, 200, mapOf("safeToSend" to true, "reply" to reply, "handoff" to false))
                }
            } catch (error: Exception) {
                System.err.println("Aiwidia adapter request failed: ${error.message}")
                runCatching { respond(exchange, 500, mapOf("safeToSend" to false, "reason" to "Internal error")) }
            }
        }
        Runtime.getRuntime().addShutdownHook(Thread {
            runCatching { server.stop(1) }
            LocalModelDesktop.shutdown()
        })
        server.start()
        println("Aiwidia local agent active at http://127.0.0.1:$port")
    }

    private fun respond(exchange: com.sun.net.httpserver.HttpExchange, status: Int, value: Any) {
        val bytes = gson.toJson(value).toByteArray(StandardCharsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun constantTimeEquals(expected: String, actual: String): Boolean {
        val a = expected.toByteArray(StandardCharsets.UTF_8)
        val b = actual.toByteArray(StandardCharsets.UTF_8)
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
        return diff == 0
    }
}
