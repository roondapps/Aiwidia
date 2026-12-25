package com.roondapps.aiagent.core.policy

import com.roondapps.aiagent.core.policy.AgentPolicy.evaluate
import com.roondapps.aiagent.core.policy.AgentPolicy.priceReply
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentPolicyTest {
    @Test
    fun greetingMayBeAnsweredAutomatically() {
        val result = evaluate("Halo, selamat pagi")
        assertEquals(MessageIntent.GREETING, result.intent)
        assertEquals(Handling.AUTO_REPLY_ALLOWED, result.handling)
    }

    @Test
    fun priceQuestionWithoutManualPriceMustGoToOwner() {
        val result = evaluate("Berapa harga seragam ini?", exactManualPriceAvailable = false)
        assertEquals(MessageIntent.PRICE_INQUIRY, result.intent)
        assertEquals(Handling.OWNER_REVIEW_REQUIRED, result.handling)
    }

    @Test
    fun priceQuestionWithManualPriceMayBeAnswered() {
        val result = evaluate("Berapa harga produk ini?", exactManualPriceAvailable = true)
        assertEquals(Handling.AUTO_REPLY_ALLOWED, result.handling)
    }

    @Test
    fun discountRequestMustGoToOwnerEvenIfPriceExists() {
        val result = evaluate("Bisa kurang harganya? Minta diskon.", exactManualPriceAvailable = true)
        assertEquals(MessageIntent.NEGOTIATION, result.intent)
        assertEquals(Handling.OWNER_REVIEW_REQUIRED, result.handling)
    }

    @Test
    fun complaintMustGoToOwner() {
        val result = evaluate("Saya komplain barang cacat")
        assertEquals(MessageIntent.COMPLAINT, result.intent)
        assertEquals(Handling.OWNER_REVIEW_REQUIRED, result.handling)
    }

    @Test
    fun orderRequestMustGoToOwnerForConfirmation() {
        val result = evaluate("Saya mau pesan 100 pcs")
        assertEquals(MessageIntent.ORDER_REQUEST, result.intent)
        assertEquals(Handling.OWNER_REVIEW_REQUIRED, result.handling)
    }

    @Test
    fun missingManualPriceNeverProducesAnInventedNumber() {
        val reply = priceReply("Kemeja custom", null)
        assertTrue(reply.contains("belum tersedia"))
        assertTrue(reply.contains("admin"))
    }

    @Test
    fun negativePriceIsRejected() {
        assertTrue(priceReply("Kemeja", -1L).contains("belum dapat diverifikasi"))
    }
}
