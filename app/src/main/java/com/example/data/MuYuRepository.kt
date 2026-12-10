package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.NumberFormat
import java.util.Locale

class MuYuRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Sesi pengguna berubah; operasi dibatalkan." }
        }
        return uid
    }

    fun observeTransactions(userId: String): Flow<List<TransaksiPenjualan>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TransaksiPenjualan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCashflows(userId: String): Flow<List<ArusKas>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/cashflows"
        emitAll(
            db.collection("users").document(uid).collection("cashflows")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ArusKas::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createSaleTransaction(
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
        downPaymentInput: Long,
        tenorMonthsInput: Long,
        monthlyInstallmentInput: Long?,
        notes: String
    ): Result<String> {
        var logPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            val cleanName = customerName.trim().take(100)
            val cleanPhone = customerPhone.trim().take(30)
            val cleanAddress = customerAddress.trim().take(250)
            val cleanIdNo = customerIdNumber.trim().take(40)
            val cleanItem = itemName.trim().take(120)
            val cleanNotes = notes.trim().take(500)

            require(cleanName.isNotEmpty()) { "Nama pelanggan wajib diisi." }
            require(cleanItem.isNotEmpty()) { "Nama barang wajib diisi." }
            require(capitalAmount in 0L..100_000_000_000L) { "Nominal modal tidak valid." }
            require(sellingPrice in 1L..100_000_000_000L) { "Harga jual harus lebih dari 0." }

            val effectiveDp = if (saleType == SaleType.CASH) {
                sellingPrice
            } else {
                downPaymentInput.coerceIn(0L, sellingPrice)
            }
            val initialDebt = (sellingPrice - effectiveDp).coerceAtLeast(0L)
            val totalPaid = effectiveDp
            val remainingDebt = initialDebt
            val effectiveTenor = if (saleType == SaleType.CASH || remainingDebt == 0L) {
                0L
            } else {
                tenorMonthsInput.coerceIn(1L, 120L)
            }
            val computedMonthly = when {
                saleType == SaleType.CASH || remainingDebt == 0L -> 0L
                monthlyInstallmentInput != null && monthlyInstallmentInput > 0L ->
                    monthlyInstallmentInput.coerceAtMost(sellingPrice)
                effectiveTenor > 0L ->
                    ((initialDebt + effectiveTenor - 1L) / effectiveTenor).coerceAtMost(sellingPrice)
                else -> initialDebt
            }
            val status = if (remainingDebt <= 0L) DebtStatus.LUNAS else DebtStatus.BERJALAN

            val txCol = db.collection("users").document(uid).collection("transactions")
            val cfCol = db.collection("users").document(uid).collection("cashflows")
            val txRef = txCol.document()
            logPath = txRef.path

            val batch = db.batch()
            val txPayload = buildTransactionCreateMap(
                userId = uid,
                customerName = cleanName,
                customerPhone = cleanPhone,
                customerAddress = cleanAddress,
                customerIdNumber = cleanIdNo,
                itemName = cleanItem,
                category = category,
                saleType = saleType,
                capitalAmount = capitalAmount,
                sellingPrice = sellingPrice,
                downPayment = effectiveDp,
                initialDebt = initialDebt,
                totalPaid = totalPaid,
                remainingDebt = remainingDebt,
                tenorMonths = effectiveTenor,
                monthlyInstallment = computedMonthly,
                status = status,
                notes = cleanNotes
            )
            batch.set(txRef, txPayload)

            // 1. Otomatis catat Modal keluar ke Arus Kas jika modal > 0
            if (capitalAmount > 0L) {
                val modalRef = cfCol.document()
                batch.set(
                    modalRef,
                    buildCashflowCreateMap(
                        userId = uid,
                        type = CashflowType.KELUAR,
                        category = CashflowCategory.MODAL_BARANG,
                        amount = capitalAmount,
                        title = "Modal: $cleanItem".take(150),
                        description = "${category.label} • Pelanggan: $cleanName".take(300),
                        transactionId = txRef.id,
                        customerName = cleanName,
                        installmentNumber = 0L
                    )
                )
            }

            // 2. Otomatis catat Uang Masuk (Penjualan Cash penuh atau DP Credit)
            if (saleType == SaleType.CASH && sellingPrice > 0L) {
                val cashInRef = cfCol.document()
                batch.set(
                    cashInRef,
                    buildCashflowCreateMap(
                        userId = uid,
                        type = CashflowType.MASUK,
                        category = CashflowCategory.PENJUALAN_CASH,
                        amount = sellingPrice,
                        title = "Penjualan Cash: $cleanItem".take(150),
                        description = "Pembayaran lunas dari $cleanName".take(300),
                        transactionId = txRef.id,
                        customerName = cleanName,
                        installmentNumber = 0L
                    )
                )
            } else if (saleType == SaleType.CREDIT && effectiveDp > 0L) {
                val dpRef = cfCol.document()
                batch.set(
                    dpRef,
                    buildCashflowCreateMap(
                        userId = uid,
                        type = CashflowType.MASUK,
                        category = CashflowCategory.DP_PENJUALAN,
                        amount = effectiveDp,
                        title = "DP Kredit: $cleanItem".take(150),
                        description = "Uang muka dari $cleanName • Sisa hutang ${formatRupiah(remainingDebt)}".take(300),
                        transactionId = txRef.id,
                        customerName = cleanName,
                        installmentNumber = 0L
                    )
                )
            }

            batch.commit().await()
            Result.success(txRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, logPath)
            Result.failure(e)
        }
    }

    suspend fun recordInstallmentPayment(
        userId: String,
        transaction: TransaksiPenjualan,
        paymentAmount: Long,
        paymentNote: String = ""
    ): Result<Unit> {
        var logPath = "users/$userId/transactions/${transaction.id}"
        return try {
            val uid = requireUserId(userId)
            require(transaction.id.isNotBlank()) { "ID transaksi tidak valid." }
            require(transaction.remainingDebt > 0L) { "Transaksi ini sudah lunas." }
            require(paymentAmount in 1L..transaction.remainingDebt) {
                "Nominal pembayaran harus antara Rp 1 dan ${formatRupiah(transaction.remainingDebt)}."
            }

            val newTotalPaid = (transaction.totalPaid + paymentAmount).coerceAtMost(transaction.sellingPrice)
            val newRemainingDebt = (transaction.sellingPrice - newTotalPaid).coerceAtLeast(0L)
            val nextInstallmentNo = (transaction.installmentsPaidCount + 1L).coerceAtMost(240L)
            val newStatus = if (newRemainingDebt <= 0L) DebtStatus.LUNAS else DebtStatus.BERJALAN

            val txRef = db.collection("users").document(uid)
                .collection("transactions").document(transaction.id)
            val cfRef = db.collection("users").document(uid)
                .collection("cashflows").document()
            logPath = txRef.path

            val cleanNote = paymentNote.trim()
            val descBase = "${transaction.itemName} • Sisa hutang: ${formatRupiah(newRemainingDebt)}"
            val fullDesc = if (cleanNote.isNotEmpty()) "$descBase • $cleanNote" else descBase

            val batch = db.batch()
            batch.update(
                txRef,
                mapOf(
                    "totalPaid" to newTotalPaid,
                    "remainingDebt" to newRemainingDebt,
                    "installmentsPaidCount" to nextInstallmentNo,
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                cfRef,
                buildCashflowCreateMap(
                    userId = uid,
                    type = CashflowType.MASUK,
                    category = CashflowCategory.CICILAN_PELANGGAN,
                    amount = paymentAmount,
                    title = "Cicilan ke-$nextInstallmentNo: ${transaction.customerName}".take(150),
                    description = fullDesc.take(300),
                    transactionId = transaction.id,
                    customerName = transaction.customerName.take(100),
                    installmentNumber = nextInstallmentNo
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, logPath)
            Result.failure(e)
        }
    }

    suspend fun updateCustomerIdentity(
        userId: String,
        transactionId: String,
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        customerIdNumber: String,
        notes: String
    ): Result<Unit> {
        var logPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "ID transaksi tidak valid." }
            val cleanName = customerName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Nama pelanggan wajib diisi." }

            val txRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            logPath = txRef.path

            txRef.update(
                mapOf(
                    "customerName" to cleanName,
                    "customerPhone" to customerPhone.trim().take(30),
                    "customerAddress" to customerAddress.trim().take(250),
                    "customerIdNumber" to customerIdNumber.trim().take(40),
                    "notes" to notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, logPath)
            Result.failure(e)
        }
    }

    suspend fun addManualCashflow(
        userId: String,
        type: CashflowType,
        category: CashflowCategory,
        amount: Long,
        title: String,
        description: String
    ): Result<Unit> {
        var logPath = "users/$userId/cashflows"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(150)
            require(cleanTitle.isNotEmpty()) { "Judul transaksi kas wajib diisi." }
            require(amount in 1L..100_000_000_000L) { "Nominal uang harus lebih dari 0." }

            val cfRef = db.collection("users").document(uid)
                .collection("cashflows").document()
            logPath = cfRef.path

            cfRef.set(
                buildCashflowCreateMap(
                    userId = uid,
                    type = type,
                    category = category,
                    amount = amount,
                    title = cleanTitle,
                    description = description.trim().take(300),
                    transactionId = "",
                    customerName = "",
                    installmentNumber = 0L
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, logPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCashflowEntry(
        userId: String,
        cashflow: ArusKas,
        linkedTransaction: TransaksiPenjualan?
    ): Result<Unit> {
        var logPath = "users/$userId/cashflows/${cashflow.id}"
        return try {
            val uid = requireUserId(userId)
            require(cashflow.id.isNotBlank()) { "ID arus kas tidak valid." }

            val cfRef = db.collection("users").document(uid)
                .collection("cashflows").document(cashflow.id)
            logPath = cfRef.path

            val batch = db.batch()
            batch.delete(cfRef)

            // Jika yang dihapus adalah pembayaran cicilan pelanggan, otomatis kembalikan saldo hutang transaksi!
            if (cashflow.categoryEnum == CashflowCategory.CICILAN_PELANGGAN &&
                linkedTransaction != null &&
                linkedTransaction.id == cashflow.transactionId
            ) {
                val txRef = db.collection("users").document(uid)
                    .collection("transactions").document(linkedTransaction.id)
                val revertedPaid = (linkedTransaction.totalPaid - cashflow.amount)
                    .coerceIn(linkedTransaction.downPayment, linkedTransaction.sellingPrice)
                val revertedRemaining = (linkedTransaction.sellingPrice - revertedPaid)
                    .coerceAtLeast(0L)
                val revertedCount = (linkedTransaction.installmentsPaidCount - 1L)
                    .coerceAtLeast(0L)
                val revertedStatus = if (revertedRemaining <= 0L) {
                    DebtStatus.LUNAS
                } else {
                    DebtStatus.BERJALAN
                }
                batch.update(
                    txRef,
                    mapOf(
                        "totalPaid" to revertedPaid,
                        "remainingDebt" to revertedRemaining,
                        "installmentsPaidCount" to revertedCount,
                        "status" to revertedStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, logPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSaleTransaction(
        userId: String,
        transactionId: String,
        relatedCashflowIds: List<String>
    ): Result<Unit> {
        var logPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "ID transaksi tidak valid." }

            val txRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            logPath = txRef.path

            val batch = db.batch()
            batch.delete(txRef)
            relatedCashflowIds.distinct().forEach { cfId ->
                if (cfId.isNotBlank()) {
                    val cfRef = db.collection("users").document(uid)
                        .collection("cashflows").document(cfId)
                    batch.delete(cfRef)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, logPath)
            Result.failure(e)
        }
    }
}

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("in").setRegion("ID").build())
    val prefix = if (amount < 0L) "-Rp " else "Rp "
    return "$prefix${formatter.format(kotlin.math.abs(amount))}"
}
