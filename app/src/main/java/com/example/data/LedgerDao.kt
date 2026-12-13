package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

    @Query(
        """
        SELECT c.id, c.name, c.phone, c.createdAt,
               COALESCE(SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount ELSE 0.0 END), 0.0) AS totalCredit,
               COALESCE(SUM(CASE WHEN t.type = 'PAYMENT' THEN t.amount ELSE 0.0 END), 0.0) AS totalPayment,
               COALESCE(SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount WHEN t.type = 'PAYMENT' THEN -t.amount ELSE 0.0 END), 0.0) AS totalDue,
               MAX(t.dateMillis) AS lastActivityMillis
        FROM customers c
        LEFT JOIN transactions t ON c.id = t.customerId
        GROUP BY c.id
        ORDER BY totalDue DESC, c.name ASC
        """
    )
    fun observeCustomerSummaries(): Flow<List<CustomerSummary>>

    @Query(
        """
        SELECT c.id, c.name, c.phone, c.createdAt,
               COALESCE(SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount ELSE 0.0 END), 0.0) AS totalCredit,
               COALESCE(SUM(CASE WHEN t.type = 'PAYMENT' THEN t.amount ELSE 0.0 END), 0.0) AS totalPayment,
               COALESCE(SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount WHEN t.type = 'PAYMENT' THEN -t.amount ELSE 0.0 END), 0.0) AS totalDue,
               MAX(t.dateMillis) AS lastActivityMillis
        FROM customers c
        LEFT JOIN transactions t ON c.id = t.customerId
        WHERE c.id = :customerId
        GROUP BY c.id
        """
    )
    fun observeCustomerSummary(customerId: Long): Flow<CustomerSummary?>

    @Query(
        """
        SELECT * FROM transactions
        WHERE customerId = :customerId
        ORDER BY dateMillis DESC, id DESC
        """
    )
    fun observeTransactionsForCustomer(customerId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun getCustomerCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :customerId")
    suspend fun deleteCustomerById(customerId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM customers")
    suspend fun deleteAllCustomers()

    @Transaction
    suspend fun replaceAllData(
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>
    ) {
        deleteAllTransactions()
        deleteAllCustomers()
        if (customers.isNotEmpty()) {
            insertCustomers(customers)
        }
        if (transactions.isNotEmpty()) {
            insertTransactions(transactions)
        }
    }
}
