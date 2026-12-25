package com.roondapps.aiagent.core.model

data class Customer(
    val id: String,
    val companyName: String,
    val contactName: String = "",
    val phoneNumber: String,
    val notes: String = ""
)

data class Product(
    val id: String,
    val name: String,
    val description: String = "",
    /**
     * Price in whole rupiah, entered and maintained by the business owner.
     * Null means the price is unknown and must never be guessed by the agent.
     */
    val manualPriceRupiah: Long? = null,
    val isActive: Boolean = true
)

enum class MessageDirection { INBOUND, OUTBOUND }

data class ConversationMessage(
    val id: String,
    val customerPhone: String,
    val text: String,
    val direction: MessageDirection,
    val createdAtEpochMillis: Long
)
