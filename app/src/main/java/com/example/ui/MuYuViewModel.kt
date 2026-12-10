package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArusKas
import com.example.data.CashflowCategory
import com.example.data.CashflowType
import com.example.data.DebtStatus
import com.example.data.FinancialSummary
import com.example.data.ItemCategory
import com.example.data.MuYuRepository
import com.example.data.SaleType
import com.example.data.TransaksiPenjualan
import com.example.data.formatRupiah
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MuYuUiState {
    data object Loading : MuYuUiState
    data class Success(
        val transactions: List<TransaksiPenjualan>,
        val cashflows: List<ArusKas>,
        val summary: FinancialSummary
    ) : MuYuUiState
    data class Error(val message: String) : MuYuUiState
}

class MuYuViewModel(
    private val repository: MuYuRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    val uiState: StateFlow<MuYuUiState> = combine(
        repository.observeTransactions(currentUserId),
        repository.observeCashflows(currentUserId)
    ) { transactions, cashflows ->
        val summary = computeSummary(transactions, cashflows)
        MuYuUiState.Success(
            transactions = transactions,
            cashflows = cashflows,
            summary = summary
        ) as MuYuUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Gagal memuat data MuYu GRUP", rootError)
            emit(
                MuYuUiState.Error(
                    rootError.message ?: "Gagal memuat data dari server."
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = MuYuUiState.Loading
        )

    private fun computeSummary(
        transactions: List<TransaksiPenjualan>,
        cashflows: List<ArusKas>
    ): FinancialSummary {
        val totalCapital = transactions.sumOf { it.capitalAmount }
        val totalSelling = transactions.sumOf { it.sellingPrice }
        val totalInitialDebt = transactions.sumOf { it.initialDebt }
        val totalPaid = transactions.sumOf { it.totalPaid }
        val totalRemaining = transactions.sumOf { it.remainingDebt }
        val cashIn = cashflows.filter { it.typeEnum == CashflowType.MASUK }.sumOf { it.amount }
        val cashOut = cashflows.filter { it.typeEnum == CashflowType.KELUAR }.sumOf { it.amount }
        val activeCount = transactions.count { it.statusEnum == DebtStatus.BERJALAN }
        val paidOffCount = transactions.count { it.statusEnum == DebtStatus.LUNAS }

        return FinancialSummary(
            totalCapital = totalCapital,
            totalSellingValue = totalSelling,
            totalInitialDebt = totalInitialDebt,
            totalPaidFromCustomers = totalPaid,
            totalRemainingDebt = totalRemaining,
            totalCashIn = cashIn,
            totalCashOut = cashOut,
            netCashBalance = cashIn - cashOut,
            estimatedGrossProfit = totalSelling - totalCapital,
            activeCreditCount = activeCount,
            paidOffCount = paidOffCount,
            totalTransactionCount = transactions.size
        )
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun createTransaction(
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        customerIdNumber: String,
        itemName: String,
        category: ItemCategory,
        saleType: SaleType,
        capitalAmount: Long,
        sellingPrice: Long,
        downPayment: Long,
        tenorMonths: Long,
        monthlyInstallment: Long?,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createSaleTransaction(
                userId = currentUserId,
                customerName = customerName,
                customerPhone = customerPhone,
                customerAddress = customerAddress,
                customerIdNumber = customerIdNumber,
                itemName = itemName,
                category = category,
                saleType = saleType,
                capitalAmount = capitalAmount,
                sellingPrice = sellingPrice,
                downPaymentInput = downPayment,
                tenorMonthsInput = tenorMonths,
                monthlyInstallmentInput = monthlyInstallment,
                notes = notes
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "Transaksi $customerName berhasil dicatat & arus kas terhitung otomatis."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Gagal menyimpan transaksi."
            }
        }
    }

    fun payInstallment(
        transaction: TransaksiPenjualan,
        amount: Long,
        note: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.recordInstallmentPayment(
                userId = currentUserId,
                transaction = transaction,
                paymentAmount = amount,
                paymentNote = note
            )
            _isSubmitting.value = false
            result.onSuccess {
                val sisa = (transaction.remainingDebt - amount).coerceAtLeast(0L)
                _actionMessage.value = if (sisa == 0L) {
                    "Cicilan ${transaction.customerName} LUNAS!"
                } else {
                    "Pembayaran ${formatRupiah(amount)} tercatat. Sisa hutang ${formatRupiah(sisa)}."
                }
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Gagal mencatat pembayaran cicilan."
            }
        }
    }

    fun updateCustomerIdentity(
        transactionId: String,
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        customerIdNumber: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updateCustomerIdentity(
                userId = currentUserId,
                transactionId = transactionId,
                customerName = customerName,
                customerPhone = customerPhone,
                customerAddress = customerAddress,
                customerIdNumber = customerIdNumber,
                notes = notes
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "Identitas pelanggan diperbarui."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Gagal memperbarui identitas pelanggan."
            }
        }
    }

    fun addManualCashflow(
        type: CashflowType,
        category: CashflowCategory,
        amount: Long,
        title: String,
        description: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addManualCashflow(
                userId = currentUserId,
                type = type,
                category = category,
                amount = amount,
                title = title,
                description = description
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "${type.label} ${formatRupiah(amount)} berhasil dicatat."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Gagal mencatat arus kas."
            }
        }
    }

    fun deleteCashflow(cashflow: ArusKas, linkedTransaction: TransaksiPenjualan?) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.deleteCashflowEntry(
                userId = currentUserId,
                cashflow = cashflow,
                linkedTransaction = linkedTransaction
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = if (cashflow.categoryEnum == CashflowCategory.CICILAN_PELANGGAN) {
                    "Pembayaran cicilan dihapus & sisa hutang dikembalikan otomatis."
                } else {
                    "Catatan arus kas dihapus."
                }
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Gagal menghapus catatan arus kas."
            }
        }
    }

    fun deleteTransaction(transaction: TransaksiPenjualan, relatedCashflowIds: List<String>, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.deleteSaleTransaction(
                userId = currentUserId,
                transactionId = transaction.id,
                relatedCashflowIds = relatedCashflowIds
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "Transaksi ${transaction.customerName} & kas terkait dihapus."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Gagal menghapus transaksi."
            }
        }
    }

    private companion object {
        const val TAG = "MuYuVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
