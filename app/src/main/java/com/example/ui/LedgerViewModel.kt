package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BackupPayload
import com.example.data.CustomerSummary
import com.example.data.LedgerRepository
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.util.BanglaFormatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val customers: List<CustomerSummary> = emptyList(),
    val searchQuery: String = "",
    val totalDueFromAll: Double = 0.0,
    val todayCredit: Double = 0.0,
    val todayPayment: Double = 0.0,
    val totalCustomerCount: Int = 0,
    val totalTransactionCount: Int = 0,
    val lastBackupTimestamp: Long? = null,
    val isLoading: Boolean = true
)

data class CustomerDetailUiState(
    val customer: CustomerSummary? = null,
    val transactions: List<TransactionEntity> = emptyList(),
    val isLoading: Boolean = true
)

class LedgerViewModel(
    private val repository: LedgerRepository
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val lastBackupFlow = MutableStateFlow(repository.getLastBackupTimestamp())

    val homeUiState: StateFlow<HomeUiState> = combine(
        repository.customerSummaries,
        repository.allTransactions,
        searchQueryFlow,
        lastBackupFlow
    ) { summaries, allTransactions, query, lastBackup ->
        val now = System.currentTimeMillis()
        var todayCredit = 0.0
        var todayPayment = 0.0

        for (tx in allTransactions) {
            if (BanglaFormatters.isSameLocalDay(tx.dateMillis, now)) {
                if (tx.transactionType == TransactionType.CREDIT) {
                    todayCredit += tx.amount
                } else {
                    todayPayment += tx.amount
                }
            }
        }

        val totalDue = summaries.sumOf { it.totalDue.coerceAtLeast(0.0) }
        val trimmedQuery = query.trim()
        val normalizedQueryDigits = BanglaFormatters.toEnglishDigits(trimmedQuery)

        val filtered = if (trimmedQuery.isEmpty()) {
            summaries
        } else {
            summaries.filter { customer ->
                val matchesName = customer.name.contains(trimmedQuery, ignoreCase = true)
                val customerPhoneEn = BanglaFormatters.toEnglishDigits(customer.phone)
                val matchesPhone = customer.phone.contains(trimmedQuery, ignoreCase = true) ||
                    (normalizedQueryDigits.isNotEmpty() && customerPhoneEn.contains(normalizedQueryDigits))
                matchesName || matchesPhone
            }
        }

        HomeUiState(
            customers = filtered,
            searchQuery = query,
            totalDueFromAll = totalDue,
            todayCredit = todayCredit,
            todayPayment = todayPayment,
            totalCustomerCount = summaries.size,
            totalTransactionCount = allTransactions.size,
            lastBackupTimestamp = lastBackup,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            repository.seedSampleDataIfNeeded()
        }
    }

    fun observeCustomerDetail(customerId: Long): Flow<CustomerDetailUiState> {
        return combine(
            repository.observeCustomerSummary(customerId),
            repository.observeTransactionsForCustomer(customerId)
        ) { summary, transactions ->
            CustomerDetailUiState(
                customer = summary,
                transactions = transactions,
                isLoading = false
            )
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun addCustomer(
        name: String,
        phone: String,
        onAdded: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.addCustomer(name, phone)
            onAdded(id)
        }
    }

    fun updateCustomer(
        id: Long,
        name: String,
        phone: String,
        createdAt: Long,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateCustomer(id, name, phone, createdAt)
            onUpdated()
        }
    }

    fun deleteCustomer(
        customerId: Long,
        onDeleted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.deleteCustomer(customerId)
            onDeleted()
        }
    }

    fun addTransaction(
        customerId: Long,
        type: TransactionType,
        amount: Double,
        dateMillis: Long,
        note: String,
        onAdded: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addTransaction(
                customerId = customerId,
                type = type,
                amount = amount,
                dateMillis = dateMillis,
                note = note
            )
            onAdded()
        }
    }

    fun deleteTransaction(
        transactionId: Long,
        onDeleted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.deleteTransaction(transactionId)
            onDeleted()
        }
    }

    suspend fun createBackupJson(): String {
        return repository.createBackupJson()
    }

    fun markBackupSaved() {
        val now = System.currentTimeMillis()
        repository.recordBackupSaved(now)
        lastBackupFlow.value = now
    }

    fun parseBackupJson(rawJson: String): BackupPayload? {
        return repository.parseBackupJson(rawJson)
    }

    fun restoreBackup(
        payload: BackupPayload,
        onRestored: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.restoreFromBackup(payload)
            onRestored()
        }
    }
}

class LedgerViewModelFactory(
    private val repository: LedgerRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LedgerViewModel::class.java)) {
            return LedgerViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
