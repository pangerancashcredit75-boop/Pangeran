package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ItemCategory(val label: String) {
    PERABOTAN("Perabotan"),
    ELEKTRONIK("Elektronik");

    companion object {
        fun fromRaw(raw: String): ItemCategory =
            entries.firstOrNull { it.name == raw } ?: PERABOTAN
    }
}

enum class SaleType(val label: String) {
    CASH("Cash / Tunai"),
    CREDIT("Credit / Cicilan");

    companion object {
        fun fromRaw(raw: String): SaleType =
            entries.firstOrNull { it.name == raw } ?: CREDIT
    }
}

enum class DebtStatus(val label: String) {
    BERJALAN("Cicilan Berjalan"),
    LUNAS("Lunas");

    companion object {
        fun fromRaw(raw: String): DebtStatus =
            entries.firstOrNull { it.name == raw } ?: BERJALAN
    }
}

enum class CashflowType(val label: String) {
    MASUK("Uang Masuk"),
    KELUAR("Uang Keluar");

    companion object {
        fun fromRaw(raw: String): CashflowType =
            entries.firstOrNull { it.name == raw } ?: MASUK
    }
}

enum class CashflowCategory(val label: String) {
    MODAL_BARANG("Modal Barang"),
    DP_PENJUALAN("Uang Muka (DP)"),
    PENJUALAN_CASH("Penjualan Cash"),
    CICILAN_PELANGGAN("Cicilan Pelanggan"),
    OPERASIONAL("Biaya Operasional"),
    TAMBAH_MODAL("Tambah Modal / Kas");

    companion object {
        fun fromRaw(raw: String): CashflowCategory =
            entries.firstOrNull { it.name == raw } ?: OPERASIONAL
    }
}

@Keep
@IgnoreExtraProperties
data class TransaksiPenjualan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val customerIdNumber: String = "",
    val itemName: String = "",
    val category: String = ItemCategory.PERABOTAN.name,
    val saleType: String = SaleType.CREDIT.name,
    val capitalAmount: Long = 0L,
    val sellingPrice: Long = 0L,
    val downPayment: Long = 0L,
    val initialDebt: Long = 0L,
    val totalPaid: Long = 0L,
    val remainingDebt: Long = 0L,
    val tenorMonths: Long = 0L,
    val monthlyInstallment: Long = 0L,
    val installmentsPaidCount: Long = 0L,
    val status: String = DebtStatus.BERJALAN.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val itemCategoryEnum: ItemCategory get() = ItemCategory.fromRaw(category)
    val saleTypeEnum: SaleType get() = SaleType.fromRaw(saleType)
    val statusEnum: DebtStatus get() = DebtStatus.fromRaw(status)
    val estimatedProfit: Long get() = sellingPrice - capitalAmount
    val progressFraction: Float
        get() = when {
            sellingPrice <= 0L -> 1f
            remainingDebt <= 0L -> 1f
            else -> (totalPaid.toFloat() / sellingPrice.toFloat()).coerceIn(0f, 1f)
        }
}

@Keep
@IgnoreExtraProperties
data class ArusKas(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = CashflowType.MASUK.name,
    val category: String = CashflowCategory.CICILAN_PELANGGAN.name,
    val amount: Long = 0L,
    val title: String = "",
    val description: String = "",
    val transactionId: String = "",
    val customerName: String = "",
    val installmentNumber: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: CashflowType get() = CashflowType.fromRaw(type)
    val categoryEnum: CashflowCategory get() = CashflowCategory.fromRaw(category)
}

data class FinancialSummary(
    val totalCapital: Long = 0L,
    val totalSellingValue: Long = 0L,
    val totalInitialDebt: Long = 0L,
    val totalPaidFromCustomers: Long = 0L,
    val totalRemainingDebt: Long = 0L,
    val totalCashIn: Long = 0L,
    val totalCashOut: Long = 0L,
    val netCashBalance: Long = 0L,
    val estimatedGrossProfit: Long = 0L,
    val activeCreditCount: Int = 0,
    val paidOffCount: Int = 0,
    val totalTransactionCount: Int = 0
)

fun buildTransactionCreateMap(
    userId: String,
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
    initialDebt: Long,
    totalPaid: Long,
    remainingDebt: Long,
    tenorMonths: Long,
    monthlyInstallment: Long,
    status: DebtStatus,
    notes: String
): Map<String, Any> = mapOf(
    "userId" to userId,
    "customerName" to customerName,
    "customerPhone" to customerPhone,
    "customerAddress" to customerAddress,
    "customerIdNumber" to customerIdNumber,
    "itemName" to itemName,
    "category" to category.name,
    "saleType" to saleType.name,
    "capitalAmount" to capitalAmount,
    "sellingPrice" to sellingPrice,
    "downPayment" to downPayment,
    "initialDebt" to initialDebt,
    "totalPaid" to totalPaid,
    "remainingDebt" to remainingDebt,
    "tenorMonths" to tenorMonths,
    "monthlyInstallment" to monthlyInstallment,
    "installmentsPaidCount" to 0L,
    "status" to status.name,
    "notes" to notes,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun buildCashflowCreateMap(
    userId: String,
    type: CashflowType,
    category: CashflowCategory,
    amount: Long,
    title: String,
    description: String,
    transactionId: String = "",
    customerName: String = "",
    installmentNumber: Long = 0L
): Map<String, Any> = mapOf(
    "userId" to userId,
    "type" to type.name,
    "category" to category.name,
    "amount" to amount,
    "title" to title,
    "description" to description,
    "transactionId" to transactionId,
    "customerName" to customerName,
    "installmentNumber" to installmentNumber,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)
