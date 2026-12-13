package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar

class LedgerRepository(
    private val dao: LedgerDao,
    context: Context
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val customerSummaries: Flow<List<CustomerSummary>> = dao.observeCustomerSummaries()
    val allTransactions: Flow<List<TransactionEntity>> = dao.observeAllTransactions()

    fun observeCustomerSummary(customerId: Long): Flow<CustomerSummary?> =
        dao.observeCustomerSummary(customerId)

    fun observeTransactionsForCustomer(customerId: Long): Flow<List<TransactionEntity>> =
        dao.observeTransactionsForCustomer(customerId)

    suspend fun seedSampleDataIfNeeded() = withContext(Dispatchers.IO) {
        val alreadySeeded = prefs.getBoolean(KEY_SEEDED, false)
        if (alreadySeeded) return@withContext
        if (dao.getCustomerCount() > 0) {
            prefs.edit().putBoolean(KEY_SEEDED, true).apply()
            return@withContext
        }

        val now = System.currentTimeMillis()
        fun daysAgo(days: Int, hour: Int = 11): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -days)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, 15)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        val c1 = dao.insertCustomer(
            CustomerEntity(
                name = "মোঃ আব্দুর রহিম",
                phone = "০১৭১২-৩৪৫৬৭৮",
                createdAt = daysAgo(15)
            )
        )
        val c2 = dao.insertCustomer(
            CustomerEntity(
                name = "মোছাঃ আমেনা বেগম",
                phone = "০১৮১৯-৮৭৬৫৪৩",
                createdAt = daysAgo(12)
            )
        )
        val c3 = dao.insertCustomer(
            CustomerEntity(
                name = "মোঃ কামাল হোসেন",
                phone = "০১৯১১-২২৩৩৪৪",
                createdAt = daysAgo(10)
            )
        )
        val c4 = dao.insertCustomer(
            CustomerEntity(
                name = "হাজী সেলিম উদ্দিন",
                phone = "০১৬৭৫-৯৯৮৮৭৭",
                createdAt = daysAgo(8)
            )
        )
        val c5 = dao.insertCustomer(
            CustomerEntity(
                name = "রফিকুল ইসলাম",
                phone = "০১৭৫৫-৬৬৪৪২২",
                createdAt = daysAgo(4)
            )
        )

        val sampleTransactions = listOf(
            // মোঃ আব্দুর রহিম -> মোট বাকি ৳ ৩,৪৫০
            TransactionEntity(
                customerId = c1,
                type = TransactionType.CREDIT.code,
                amount = 2200.0,
                dateMillis = daysAgo(5, 10),
                note = "মিনিকেট চাল ২৫ কেজি ও সয়াবিন তেল ৫ লিটার",
                createdAt = daysAgo(5, 10)
            ),
            TransactionEntity(
                customerId = c1,
                type = TransactionType.PAYMENT.code,
                amount = 500.0,
                dateMillis = daysAgo(2, 16),
                note = "আংশিক নগদ জমা",
                createdAt = daysAgo(2, 16)
            ),
            TransactionEntity(
                customerId = c1,
                type = TransactionType.CREDIT.code,
                amount = 1750.0,
                dateMillis = daysAgo(0, 9),
                note = "মসুর ডাল, চিনি, আটা ও সাবান",
                createdAt = daysAgo(0, 9)
            ),

            // মোছাঃ আমেনা বেগম -> মোট বাকি ৳ ২,১০০
            TransactionEntity(
                customerId = c2,
                type = TransactionType.CREDIT.code,
                amount = 2900.0,
                dateMillis = daysAgo(6, 11),
                note = "মাসের মুদি বাজার ও গুঁড়ো দুধ",
                createdAt = daysAgo(6, 11)
            ),
            TransactionEntity(
                customerId = c2,
                type = TransactionType.PAYMENT.code,
                amount = 800.0,
                dateMillis = daysAgo(0, 10),
                note = "নগদ পরিশোধ",
                createdAt = daysAgo(0, 10)
            ),

            // মোঃ কামাল হোসেন -> মোট বাকি ৳ ১,৫৮০
            TransactionEntity(
                customerId = c3,
                type = TransactionType.CREDIT.code,
                amount = 1180.0,
                dateMillis = daysAgo(4, 15),
                note = "পেঁয়াজ, রসুন, আলু ও মশলা",
                createdAt = daysAgo(4, 15)
            ),
            TransactionEntity(
                customerId = c3,
                type = TransactionType.CREDIT.code,
                amount = 400.0,
                dateMillis = daysAgo(1, 18),
                note = "ডিম ২ হালি ও বিস্কুট",
                createdAt = daysAgo(1, 18)
            ),

            // হাজী সেলিম উদ্দিন -> মোট বাকি ৳ ৭৫০
            TransactionEntity(
                customerId = c4,
                type = TransactionType.CREDIT.code,
                amount = 1250.0,
                dateMillis = daysAgo(3, 12),
                note = "চা পাতা, চিনি ও খেজুর",
                createdAt = daysAgo(3, 12)
            ),
            TransactionEntity(
                customerId = c4,
                type = TransactionType.PAYMENT.code,
                amount = 500.0,
                dateMillis = daysAgo(0, 11),
                note = "নগদ জমা দিয়েছেন",
                createdAt = daysAgo(0, 11)
            ),

            // রফিকুল ইসলাম -> মোট বাকি ৳ ৩২০
            TransactionEntity(
                customerId = c5,
                type = TransactionType.CREDIT.code,
                amount = 320.0,
                dateMillis = daysAgo(0, 12),
                note = "সরিষার তেল ও লবণ",
                createdAt = daysAgo(0, 12)
            )
        )

        dao.insertTransactions(sampleTransactions)
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }

    suspend fun addCustomer(name: String, phone: String): Long {
        return dao.insertCustomer(
            CustomerEntity(
                name = name.trim(),
                phone = phone.trim()
            )
        )
    }

    suspend fun updateCustomer(id: Long, name: String, phone: String, createdAt: Long) {
        dao.updateCustomer(
            CustomerEntity(
                id = id,
                name = name.trim(),
                phone = phone.trim(),
                createdAt = createdAt
            )
        )
    }

    suspend fun deleteCustomer(customerId: Long) {
        dao.deleteCustomerById(customerId)
    }

    suspend fun addTransaction(
        customerId: Long,
        type: TransactionType,
        amount: Double,
        dateMillis: Long,
        note: String
    ) {
        dao.insertTransaction(
            TransactionEntity(
                customerId = customerId,
                type = type.code,
                amount = amount,
                dateMillis = dateMillis,
                note = note.trim()
            )
        )
    }

    suspend fun deleteTransaction(transactionId: Long) {
        dao.deleteTransactionById(transactionId)
    }

    suspend fun createBackupJson(): String = withContext(Dispatchers.IO) {
        val customers = dao.getAllCustomersOnce()
        val transactions = dao.getAllTransactionsOnce()
        val now = System.currentTimeMillis()
        BackupSerializer.toJson(customers, transactions, now)
    }

    fun recordBackupSaved(timestampMillis: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_BACKUP, timestampMillis).apply()
    }

    fun getLastBackupTimestamp(): Long? {
        val saved = prefs.getLong(KEY_LAST_BACKUP, 0L)
        return if (saved > 0L) saved else null
    }

    fun parseBackupJson(rawJson: String): BackupPayload? {
        return BackupSerializer.fromJson(rawJson)
    }

    suspend fun restoreFromBackup(payload: BackupPayload) = withContext(Dispatchers.IO) {
        dao.replaceAllData(payload.customers, payload.transactions)
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "bakir_khata_prefs"
        private const val KEY_SEEDED = "sample_data_seeded"
        private const val KEY_LAST_BACKUP = "last_backup_timestamp"
    }
}
