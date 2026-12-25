package com.roondapps.aiagent

import com.roondapps.aiagent.data.ProductEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductCatalogMatcherTest {
    private val shirt = ProductEntity(
        id = 1,
        productName = "Kemeja Oxford",
        manualPrice = 175000L
    )

    @Test
    fun acceptsCompleteProductNameAsDistinctPhrase() {
        assertEquals(shirt, findUniqueExactPricedProduct("Berapa harga Kemeja Oxford?", listOf(shirt)))
    }

    @Test
    fun rejectsPartialProductName() {
        assertNull(findUniqueExactPricedProduct("Berapa harga Kemeja?", listOf(shirt)))
    }

    @Test
    fun rejectsProductNameEmbeddedInsideAnotherWord() {
        assertNull(findUniqueExactPricedProduct("Berapa harga superKemeja OxfordX?", listOf(shirt)))
    }

    @Test
    fun rejectsMissingOrNonPositiveManualPrice() {
        val noPrice = shirt.copy(manualPrice = null)
        val zeroPrice = shirt.copy(manualPrice = 0L)
        assertNull(findUniqueExactPricedProduct("Harga Kemeja Oxford berapa?", listOf(noPrice)))
        assertNull(findUniqueExactPricedProduct("Harga Kemeja Oxford berapa?", listOf(zeroPrice)))
    }

    @Test
    fun rejectsAmbiguousMultipleProductMatches() {
        val second = ProductEntity(id = 2, productName = "Celana Chino", manualPrice = 220000L)
        assertNull(
            findUniqueExactPricedProduct(
                "Harga Kemeja Oxford dan Celana Chino berapa?",
                listOf(shirt, second)
            )
        )
    }

    @Test
    fun rejectsDuplicateCatalogNamesAsAmbiguous() {
        val duplicate = shirt.copy(id = 2)
        assertNull(findUniqueExactPricedProduct("Harga Kemeja Oxford?", listOf(shirt, duplicate)))
    }

    @Test
    fun matchingIsCaseInsensitive() {
        assertEquals(shirt, findUniqueExactPricedProduct("HARGA KEMEJA OXFORD?", listOf(shirt)))
    }
}
