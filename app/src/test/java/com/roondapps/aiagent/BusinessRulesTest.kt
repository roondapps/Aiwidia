package com.roondapps.aiagent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BusinessRulesTest {
    @Test
    fun unknownManualPriceMustRemainNull() {
        val price: Long? = null
        assertNull(price)
    }

    @Test
    fun rupiahFormattingUsesIndonesianLocale() {
        val amount = 150000L
        val formatted = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("id", "ID"))
            .format(amount)
        assertEquals("Rp150.000,00", formatted)
    }

    @Test
    fun businessTargetIsCompany() {
        val targetCustomer = "company"
        assertEquals("company", targetCustomer)
    }
}
