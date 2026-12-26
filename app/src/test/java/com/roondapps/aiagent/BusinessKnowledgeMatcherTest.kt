package com.roondapps.aiagent

import com.roondapps.aiagent.data.BusinessKnowledgeEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessKnowledgeMatcherTest {
    private val pricing = BusinessKnowledgeEntity(
        id = 1,
        title = "Harga kain drill",
        category = "Produk",
        content = "Harga kain drill mengikuti ketebalan dan warna. Hubungi admin untuk penawaran."
    )
    private val shipping = BusinessKnowledgeEntity(
        id = 2,
        title = "Pengiriman pesanan",
        category = "Layanan",
        content = "Pengiriman dilakukan setelah pembayaran dan konfirmasi stok."
    )

    @Test
    fun retrievesRelevantIndonesianKnowledge() {
        val result = BusinessKnowledgeMatcher.retrieve("Berapa harga kain drill?", listOf(pricing, shipping))
        assertTrue(result.contains("Harga kain drill"))
        assertFalse(result.contains("Pengiriman pesanan"))
    }

    @Test
    fun excludesInactiveKnowledge() {
        val result = BusinessKnowledgeMatcher.retrieve(
            "harga kain drill",
            listOf(pricing.copy(isActive = false))
        )
        assertEquals("", result)
    }

    @Test
    fun returnsEmptyWhenNoTermsMatch() {
        assertEquals("", BusinessKnowledgeMatcher.retrieve("jadwal rapat", listOf(pricing, shipping)))
    }

    @Test
    fun respectsMaximumDocumentCount() {
        val docs = (1..6).map { index ->
            BusinessKnowledgeEntity(
                id = index.toLong(),
                title = "Kain drill $index",
                category = "Produk",
                content = "Informasi kain drill nomor $index"
            )
        }
        val result = BusinessKnowledgeMatcher.retrieve("kain drill", docs, maxDocuments = 2)
        assertTrue(result.contains("Kain drill 1"))
        assertTrue(result.contains("Kain drill 2"))
        assertFalse(result.contains("Kain drill 3"))
    }

    @Test
    fun respectsMaximumCharacterLimit() {
        val longNote = pricing.copy(content = "x".repeat(500))
        val result = BusinessKnowledgeMatcher.retrieve("harga kain drill", listOf(longNote), maxCharacters = 80)
        assertTrue(result.length <= 80)
    }
}
