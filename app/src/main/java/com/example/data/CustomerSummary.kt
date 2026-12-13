package com.example.data

data class CustomerSummary(
    val id: Long,
    val name: String,
    val phone: String,
    val createdAt: Long,
    val totalCredit: Double,
    val totalPayment: Double,
    val totalDue: Double,
    val lastActivityMillis: Long?
)
