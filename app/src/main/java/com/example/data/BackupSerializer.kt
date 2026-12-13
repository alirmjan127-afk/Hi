package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val customers: List<CustomerEntity>,
    val transactions: List<TransactionEntity>,
    val exportedAtMillis: Long
)

object BackupSerializer {
    private const val APP_IDENTIFIER = "bakir_khata"
    private const val FORMAT_VERSION = 1

    fun toJson(
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject().apply {
            put("app", APP_IDENTIFIER)
            put("version", FORMAT_VERSION)
            put("exportedAt", exportedAtMillis)
            put(
                "customers",
                JSONArray().apply {
                    customers.forEach { customer ->
                        put(
                            JSONObject().apply {
                                put("id", customer.id)
                                put("name", customer.name)
                                put("phone", customer.phone)
                                put("createdAt", customer.createdAt)
                            }
                        )
                    }
                }
            )
            put(
                "transactions",
                JSONArray().apply {
                    transactions.forEach { tx ->
                        put(
                            JSONObject().apply {
                                put("id", tx.id)
                                put("customerId", tx.customerId)
                                put("type", tx.type)
                                put("amount", tx.amount)
                                put("dateMillis", tx.dateMillis)
                                put("note", tx.note)
                                put("createdAt", tx.createdAt)
                            }
                        )
                    }
                }
            )
        }
        return root.toString(2)
    }

    fun fromJson(rawJson: String): BackupPayload? {
        return try {
            val root = JSONObject(rawJson)
            if (root.optString("app") != APP_IDENTIFIER) return null

            val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())
            val customersArray = root.optJSONArray("customers") ?: return null
            val transactionsArray = root.optJSONArray("transactions") ?: return null

            val customers = mutableListOf<CustomerEntity>()
            val validCustomerIds = mutableSetOf<Long>()

            for (i in 0 until customersArray.length()) {
                val obj = customersArray.getJSONObject(i)
                val id = obj.optLong("id", 0L)
                val name = obj.optString("name", "").trim()
                val phone = obj.optString("phone", "").trim()
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                if (id <= 0L || name.isBlank()) return null
                validCustomerIds.add(id)
                customers.add(
                    CustomerEntity(
                        id = id,
                        name = name,
                        phone = phone,
                        createdAt = createdAt
                    )
                )
            }

            val transactions = mutableListOf<TransactionEntity>()
            for (i in 0 until transactionsArray.length()) {
                val obj = transactionsArray.getJSONObject(i)
                val id = obj.optLong("id", 0L)
                val customerId = obj.optLong("customerId", 0L)
                val type = obj.optString("type", "")
                val amount = obj.optDouble("amount", -1.0)
                val dateMillis = obj.optLong("dateMillis", System.currentTimeMillis())
                val note = obj.optString("note", "")
                val createdAt = obj.optLong("createdAt", dateMillis)

                val validType = type == TransactionType.CREDIT.code || type == TransactionType.PAYMENT.code
                if (id <= 0L || !validCustomerIds.contains(customerId) || !validType || amount <= 0.0) {
                    return null
                }
                transactions.add(
                    TransactionEntity(
                        id = id,
                        customerId = customerId,
                        type = type,
                        amount = amount,
                        dateMillis = dateMillis,
                        note = note,
                        createdAt = createdAt
                    )
                )
            }

            BackupPayload(
                customers = customers,
                transactions = transactions,
                exportedAtMillis = exportedAt
            )
        } catch (_: Exception) {
            null
        }
    }
}
