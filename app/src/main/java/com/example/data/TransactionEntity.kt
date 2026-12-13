package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType(val code: String) {
    CREDIT("CREDIT"),
    PAYMENT("PAYMENT");

    companion object {
        fun fromCode(code: String): TransactionType {
            return entries.firstOrNull { it.code == code } ?: CREDIT
        }
    }
}

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["customerId"]), Index(value = ["dateMillis"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val customerId: Long,
    val type: String,
    val amount: Double,
    val dateMillis: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val transactionType: TransactionType
        get() = TransactionType.fromCode(type)
}
