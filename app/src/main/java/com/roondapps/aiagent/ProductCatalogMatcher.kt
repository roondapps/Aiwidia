package com.roondapps.aiagent

import com.roondapps.aiagent.data.ProductEntity
import java.util.Locale

/**
 * A price is eligible only when the complete product name occurs as a
 * distinct phrase and exactly one active, positively priced product matches.
 * Partial names, duplicate names and ambiguous messages are rejected.
 */
internal fun findUniqueExactPricedProduct(
    message: String,
    products: List<ProductEntity>
): ProductEntity? {
    val normalizedMessage = message.trim().lowercase(Locale.ROOT)
    if (normalizedMessage.isBlank()) return null
    val matches = products.filter { product ->
        val productName = product.productName.trim()
        val price = product.manualPrice
        if (price == null || price <= 0L || productName.isBlank()) {
            false
        } else {
            val pattern = Regex(
                "(?<![\\\\p{L}\\\\p{N}])" +
                    Regex.escape(productName.lowercase(Locale.ROOT)) +
                    "(?![\\\\p{L}\\\\p{N}])"
            )
            pattern.containsMatchIn(normalizedMessage)
        }
    }
    return matches.singleOrNull()
}
