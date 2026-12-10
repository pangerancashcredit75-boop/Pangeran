package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ArusKas
import com.example.data.CashflowType
import com.example.data.DebtStatus
import com.example.data.FinancialSummary
import com.example.data.TransaksiPenjualan
import com.example.data.formatRupiah
import com.example.ui.theme.DeepForestEnd
import com.example.ui.theme.DeepForestStart
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.ExpenseCrimsonBg
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenBg
import com.example.ui.theme.RoyalGoldAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

@Composable
fun MuYuDashboardScreen(
    summary: FinancialSummary,
    transactions: List<TransaksiPenjualan>,
    cashflows: List<ArusKas>,
    onPayInstallmentClick: (TransaksiPenjualan) -> Unit,
    onTransactionClick: (TransaksiPenjualan) -> Unit,
    onSeeAllCustomersClick: () -> Unit,
    onSeeAllCashflowClick: () -> Unit,
    onAddTransactionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCredits = transactions.filter { it.statusEnum == DebtStatus.BERJALAN }.take(5)
    val recentCashflows = cashflows.take(5)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Saldo Kas Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(DeepForestStart, DeepForestEnd)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "SALDO KAS BERSIH",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyalGoldAccent
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                RupiahText(
                                    amount = summary.netCashBalance,
                                    color = Color.White,
                                    style = MaterialTheme.typography.headlineMedium
                                )
                            }
                            BrandLogoBadge(size = 48.dp, cornerRadius = 14.dp)
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = null,
                                        tint = Color(0xFF7CE8AE),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Uang Masuk",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD5F5E3)
                                    )
                                }
                                RupiahText(
                                    amount = summary.totalCashIn,
                                    color = Color(0xFF8FF2BC),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = null,
                                        tint = Color(0xFFFFA8A0),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Uang Keluar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFFDE0DD)
                                    )
                                }
                                RupiahText(
                                    amount = summary.totalCashOut,
                                    color = Color(0xFFFFB5AE),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. 2x2 Akumulasi Otomatis Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Akumulasi Otomatis",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        label = "Total Modal",
                        amount = summary.totalCapital,
                        subtitle = "${summary.totalTransactionCount} transaksi barang",
                        icon = Icons.Rounded.Inventory2,
                        accentColor = ExpenseCrimson,
                        accentBg = ExpenseCrimsonBg,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Sisa Hutang",
                        amount = summary.totalRemainingDebt,
                        subtitle = "${summary.activeCreditCount} cicilan aktif",
                        icon = Icons.Rounded.CreditScore,
                        accentColor = WarningAmber,
                        accentBg = WarningAmberBg,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        label = "Total Terbayar",
                        amount = summary.totalPaidFromCustomers,
                        subtitle = "${summary.paidOffCount} pelanggan lunas",
                        icon = Icons.Rounded.Payments,
                        accentColor = IncomeGreen,
                        accentBg = IncomeGreenBg,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Estimasi Laba",
                        amount = summary.estimatedGrossProfit,
                        subtitle = "Jual: ${formatRupiah(summary.totalSellingValue)}",
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentBg = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Empty onboarding prompt if no transactions yet
        if (transactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Belum Ada Transaksi Penjualan",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Catat penjualan Cash atau Credit perabotan & elektronik pertama Anda. Modal, hutang, cicilan, dan kas terhitung otomatis.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onAddTransactionClick,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .testTag("empty_add_transaction_button")
                        ) {
                            Text("Tambah Transaksi Pertama")
                        }
                    }
                }
            }
        }

        // 4. Tagihan Cicilan Berjalan
        if (activeCredits.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cicilan Pelanggan Berjalan",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onSeeAllCustomersClick) {
                        Text("Lihat Semua")
                    }
                }
            }

            items(activeCredits, key = { it.id }) { tx ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTransactionClick(tx) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${tx.itemName} • ${tx.itemCategoryEnum.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onPayInstallmentClick(tx) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text("Bayar", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        LinearProgressIndicator(
                            progress = { tx.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Cicilan ${tx.installmentsPaidCount}/${tx.tenorMonths} bln (${formatRupiah(tx.monthlyInstallment)}/bln)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Sisa: ${formatRupiah(tx.remainingDebt)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarningAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 5. Aktivitas Arus Kas Terbaru
        if (recentCashflows.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Arus Kas Terbaru",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onSeeAllCashflowClick) {
                        Text("Lihat Semua")
                    }
                }
            }

            items(recentCashflows, key = { it.id }) { cf ->
                val isMasuk = cf.typeEnum == CashflowType.MASUK
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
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
                            Text(
                                text = "${cf.categoryEnum.label} • ${formatShortDateId(cf.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        RupiahText(
                            amount = cf.amount,
                            prefix = if (isMasuk) "+" else "-",
                            color = if (isMasuk) IncomeGreen else ExpenseCrimson,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }
}
