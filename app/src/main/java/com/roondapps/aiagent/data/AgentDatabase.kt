package com.roondapps.aiagent.data

import android.content.Context
import androidx.room.Database
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyName: String,
    val contactName: String = "",
    val phoneNumber: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productName: String,
    val description: String = "",
    val manualPrice: Long? = null,
    val isActive: Boolean = true
)

@Entity(tableName = "conversation_messages")
data class MessageEntity(
    @PrimaryKey val messageId: String,
    val customerPhone: String,
    val messageText: String,
    val direction: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface AgentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCustomer(customer: CustomerEntity)

    @Query("SELECT * FROM customers ORDER BY companyName COLLATE NOCASE")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE phoneNumber = :phone LIMIT 1")
    suspend fun findCustomerByPhone(phone: String): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customers WHERE phoneNumber = :phone AND id != :excludeId")
    suspend fun countCustomerPhoneConflicts(phone: String, excludeId: Long): Int

    @Query("DELETE FROM customers WHERE id = :customerId")
    suspend fun deleteCustomer(customerId: Long)

    @Query("SELECT COUNT(*) FROM products WHERE lower(trim(productName)) = lower(trim(:productName)) AND id != :excludeId")
    suspend fun countProductNameConflicts(productName: String, excludeId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProduct(product: ProductEntity)

    @Query("SELECT * FROM products WHERE isActive = 1 ORDER BY productName COLLATE NOCASE")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProduct(productId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun saveMessage(message: MessageEntity)

    @Query("SELECT * FROM conversation_messages WHERE customerPhone = :phone ORDER BY createdAt")
    fun observeConversation(phone: String): Flow<List<MessageEntity>>
}

@Database(
    entities = [CustomerEntity::class, ProductEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AgentDatabase : RoomDatabase() {
    abstract fun agentDao(): AgentDao

    companion object {
        @Volatile private var INSTANCE: AgentDatabase? = null

        fun getInstance(context: Context): AgentDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AgentDatabase::class.java,
                    "rondapps_agent.db"
                ).build().also { INSTANCE = it }
            }
    }
}
