package com.roondapps.aiagent.core.policy

import java.text.NumberFormat
import java.util.Locale

enum class MessageIntent {
    GREETING,
    GENERAL_QUESTION,
    PRICE_INQUIRY,
    ORDER_REQUEST,
    NEGOTIATION,
    COMPLAINT,
    UNKNOWN
}

enum class Handling {
    AUTO_REPLY_ALLOWED,
    OWNER_REVIEW_REQUIRED
}

data class AgentDecision(
    val intent: MessageIntent,
    val handling: Handling,
    val reason: String
)

/**
 * Deterministic guardrails shared by Android and Windows.
 * This is not an LLM: it deliberately errs toward owner review.
 */
object AgentPolicy {
    private val negotiationTerms = listOf(
        "nego", "negosiasi", "diskon", "discount", "potongan harga",
        "lebih murah", "harga khusus", "bisa kurang", "kurangi harga"
    )
    private val complaintTerms = listOf(
        "komplain", "keluhan", "kecewa", "kecewakan", "salah kirim",
        "rusak", "cacat", "terlambat", "tidak sesuai", "refund", "pengembalian"
    )
    private val priceTerms = listOf("harga", "berapa", "biaya", "ongkos", "per pcs", "per potong")
    private val orderTerms = listOf("pesan", "order", "buatkan", "produksi", "pemesanan")
    private val greetingTerms = listOf("halo", "hai", "selamat pagi", "selamat siang", "selamat sore", "selamat malam")

    fun evaluate(message: String, exactManualPriceAvailable: Boolean = false): AgentDecision {
        val text = message.trim().lowercase(Locale.ROOT)
        if (text.isBlank()) {
            return handoff(MessageIntent.UNKNOWN, "Pesan kosong atau tidak dapat dipahami.")
        }
        if (negotiationTerms.any(text::contains)) {
            return handoff(MessageIntent.NEGOTIATION, "Negosiasi dan permintaan diskon harus ditangani pemilik.")
        }
        if (complaintTerms.any(text::contains)) {
            return handoff(MessageIntent.COMPLAINT, "Keluhan pelanggan harus ditinjau pemilik.")
        }
        if (priceTerms.any(text::contains)) {
            return if (exactManualPriceAvailable) {
                AgentDecision(MessageIntent.PRICE_INQUIRY, Handling.AUTO_REPLY_ALLOWED, "Harga tersedia dari daftar harga manual.")
            } else {
                handoff(MessageIntent.PRICE_INQUIRY, "Harga manual belum tersedia; AI dilarang menebak harga.")
            }
        }
        if (orderTerms.any(text::contains)) {
            return handoff(MessageIntent.ORDER_REQUEST, "Permintaan pesanan memerlukan pemeriksaan detail dan persetujuan pemilik.")
        }
        if (greetingTerms.any(text::contains)) {
            return AgentDecision(MessageIntent.GREETING, Handling.AUTO_REPLY_ALLOWED, "Salam umum berisiko rendah.")
        }
        return handoff(MessageIntent.GENERAL_QUESTION, "Pertanyaan belum memiliki jawaban terverifikasi; perlu pemeriksaan.")
    }

    fun priceReply(productName: String, manualPriceRupiah: Long?): String {
        val price = manualPriceRupiah
            ?: return "Maaf, harga $productName belum tersedia dalam daftar harga kami. Saya teruskan pertanyaan ini kepada admin."
        if (price < 0L) {
            return "Harga $productName belum dapat diverifikasi. Saya teruskan pertanyaan ini kepada admin."
        }
        val formatted = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
            .format(price)
            .replace(",00", "")
        return "Harga $productName sesuai daftar harga saat ini adalah $formatted. Untuk konfirmasi spesifikasi dan jumlah, admin kami akan membantu."
    }

    private fun handoff(intent: MessageIntent, reason: String) =
        AgentDecision(intent, Handling.OWNER_REVIEW_REQUIRED, reason)
}
