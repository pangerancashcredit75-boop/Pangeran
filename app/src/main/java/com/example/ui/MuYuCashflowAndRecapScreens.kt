package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ArusKas
import com.example.data.CashflowCategory
import com.example.data.CashflowType
import com.example.data.DebtStatus
import com.example.data.FinancialSummary
import com.example.data.SaleType
import com.example.data.TransaksiPenjualan
import com.example.data.formatRupiah
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.ExpenseCrimsonBg
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenBg
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

enum class CashflowFilter(val label: String) {
    SEMUA("Semua"),
    MASUK("Uang Masuk"),
    KELUAR("Uang Keluar")
}

@Composable
fun MuYuCashflowScreen(
    summary: FinancialSummary,
    cashflows: List<ArusKas>,
    transactions: List<TransaksiPenjualan>,
    onAddManualCashflowClick: () -> Unit,
    onDeleteCashflow: (ArusKas, TransaksiPenjualan?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(CashflowFilter.SEMUA) }
    var pendingDelete by remember { mutableStateOf<ArusKas?>(null) }

    val txMap = remember(transactions) { transactions.associateBy { it.id } }
    val filtered = remember(cashflows, selectedFilter) {
        when (selectedFilter) {
            CashflowFilter.SEMUA -> cashflows
            CashflowFilter.MASUK -> cashflows.filter { it.typeEnum == CashflowType.MASUK }
            CashflowFilter.KELUAR -> cashflows.filter { it.typeEnum == CashflowType.KELUAR }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Summary strip + filter
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Uang Masuk",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RupiahText(
                            amount = summary.totalCashIn,
                            color = IncomeGreen,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Uang Keluar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RupiahText(
                            amount = summary.totalCashOut,
                            color = ExpenseCrimson,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Saldo Bersih",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RupiahText(
                            amount = summary.netCashBalance,
                            color = if (summary.netCashBalance >= 0L) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                ExpenseCrimson
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CashflowFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = onAddManualCashflowClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_manual_cashflow_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Kas", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Belum ada catatan arus kas.",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { cf ->
                    val isMasuk = cf.typeEnum == CashflowType.MASUK
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isMasuk) IncomeGreenBg else ExpenseCrimsonBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isMasuk) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                    contentDescription = cf.typeEnum.label,
                                    tint = if (isMasuk) IncomeGreen else ExpenseCrimson,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cf.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (cf.description.isNotBlank()) {
                                    Text(
                                        text = cf.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${cf.categoryEnum.label} • ${formatTimestampId(cf.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                RupiahText(
                                    amount = cf.amount,
                                    prefix = if (isMasuk) "+" else "-",
                                    color = if (isMasuk) IncomeGreen else ExpenseCrimson,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                IconButton(
                                    onClick = { pendingDelete = cf },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus catatan kas",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val target = pendingDelete
    if (target != null) {
        val isInstallment = target.categoryEnum == CashflowCategory.CICILAN_PELANGGAN
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Catatan Arus Kas?") },
            text = {
                Text(
                    if (isInstallment) {
                        "Menghapus pembayaran cicilan ${formatRupiah(target.amount)} akan otomatis menambahkan kembali sisa hutang pada data pelanggan terkait."
                    } else {
                        "Catatan '${target.title}' (${formatRupiah(target.amount)}) akan dihapus dari arus kas."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val linked = txMap[target.transactionId]
                        pendingDelete = null
                        onDeleteCashflow(target, linked)
                    }
                ) {
                    Text("Hapus", color = ExpenseCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun MuYuRecapScreen(
    summary: FinancialSummary,
    transactions: List<TransaksiPenjualan>,
    onTransactionClick: (TransaksiPenjualan) -> Unit,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Rekapitulasi Akumulasi Otomatis",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "Semua kolom modal, hutang pelanggan, cicilan, terbayar, sisa hutang, dan laba dihitung otomatis secara real-time. Ketuk baris pelanggan untuk melihat semua rincian.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            text = "${summary.totalTransactionCount} Transaksi",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        StatusPill(
                            text = "${summary.activeCreditCount} Berjalan",
                            containerColor = WarningAmberBg,
                            contentColor = WarningAmber
                        )
                        StatusPill(
                            text = "${summary.paidOffCount} Lunas",
                            containerColor = IncomeGreenBg,
                            contentColor = IncomeGreen
                        )
                    }
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Belum ada transaksi untuk direkap.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(hScroll)
                    ) {
                        // Table Header
                        Row(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RecapHeaderCell("Pelanggan & Barang", 170.dp, TextAlign.Start)
                            RecapHeaderCell("Tipe", 76.dp, TextAlign.Center)
                            RecapHeaderCell("Modal", 128.dp, TextAlign.End)
                            RecapHeaderCell("Harga Jual", 128.dp, TextAlign.End)
                            RecapHeaderCell("DP", 118.dp, TextAlign.End)
                            RecapHeaderCell("Hutang Awal", 128.dp, TextAlign.End)
                            RecapHeaderCell("Cicilan/Bln", 124.dp, TextAlign.End)
                            RecapHeaderCell("Tenor", 78.dp, TextAlign.Center)
                            RecapHeaderCell("Terbayar", 128.dp, TextAlign.End)
                            RecapHeaderCell("Sisa Hutang", 132.dp, TextAlign.End)
                            RecapHeaderCell("Laba", 124.dp, TextAlign.End)
                            RecapHeaderCell("Status", 94.dp, TextAlign.Center)
                        }

                        // Rows
                        transactions.forEachIndexed { index, tx ->
                            val rowBg = if (index % 2 == 0) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            }
                            Row(
                                modifier = Modifier
                                    .background(rowBg)
                                    .clickable { onTransactionClick(tx) }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.width(170.dp)) {
                                    Text(
                                        text = tx.customerName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tx.itemName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = tx.saleTypeEnum.name,
                                    modifier = Modifier.width(76.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                RecapMoneyCell(tx.capitalAmount, 128.dp)
                                RecapMoneyCell(tx.sellingPrice, 128.dp)
                                RecapMoneyCell(tx.downPayment, 118.dp)
                                RecapMoneyCell(tx.initialDebt, 128.dp)
                                RecapMoneyCell(tx.monthlyInstallment, 124.dp)
                                Text(
                                    text = if (tx.saleTypeEnum == SaleType.CASH) {
                                        "Cash"
                                    } else {
                                        "${tx.installmentsPaidCount}/${tx.tenorMonths} bln"
                                    },
                                    modifier = Modifier.width(78.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                RecapMoneyCell(tx.totalPaid, 128.dp, color = IncomeGreen)
                                RecapMoneyCell(
                                    tx.remainingDebt,
                                    132.dp,
                                    color = if (tx.remainingDebt > 0L) WarningAmber else IncomeGreen,
                                    bold = true
                                )
                                RecapMoneyCell(
                                    tx.estimatedProfit,
                                    124.dp,
                                    color = if (tx.estimatedProfit >= 0L) IncomeGreen else ExpenseCrimson
                                )
                                Box(
                                    modifier = Modifier.width(94.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val isLunas = tx.statusEnum == DebtStatus.LUNAS
                                    StatusPill(
                                        text = if (isLunas) "LUNAS" else "BERJALAN",
                                        containerColor = if (isLunas) IncomeGreenBg else WarningAmberBg,
                                        contentColor = if (isLunas) IncomeGreen else WarningAmber
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }

                        // Total Akumulasi Row
                        val totalDp = transactions.sumOf { it.downPayment }
                        val totalMonthly = transactions
                            .filter { it.statusEnum == DebtStatus.BERJALAN }
                            .sumOf { it.monthlyInstallment }
                        Row(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TOTAL AKUMULASI",
                                modifier = Modifier.width(170.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "${transactions.size}",
                                modifier = Modifier.width(76.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            RecapMoneyCell(summary.totalCapital, 128.dp, bold = true)
                            RecapMoneyCell(summary.totalSellingValue, 128.dp, bold = true)
                            RecapMoneyCell(totalDp, 118.dp, bold = true)
                            RecapMoneyCell(summary.totalInitialDebt, 128.dp, bold = true)
                            RecapMoneyCell(totalMonthly, 124.dp, bold = true)
                            Text(
                                text = "-",
                                modifier = Modifier.width(78.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium
                            )
                            RecapMoneyCell(summary.totalPaidFromCustomers, 128.dp, color = IncomeGreen, bold = true)
                            RecapMoneyCell(summary.totalRemainingDebt, 132.dp, color = WarningAmber, bold = true)
                            RecapMoneyCell(summary.estimatedGrossProfit, 124.dp, color = IncomeGreen, bold = true)
                            Text(
                                text = "OTOMATIS",
                                modifier = Modifier.width(94.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapHeaderCell(text: String, width: Dp, align: TextAlign) {
    Text(
        text = text,
        modifier = Modifier.width(width),
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        textAlign = align,
        maxLines = 1
    )
}

@Composable
private fun RecapMoneyCell(
    amount: Long,
    width: Dp,
    color: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Text(
        text = formatRupiah(amount),
        modifier = Modifier.width(width),
        color = color,
        textAlign = TextAlign.End,
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = MonoFontFamily,
            fontFeatureSettings = "tnum",
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        ),
        maxLines = 1
    )
}
