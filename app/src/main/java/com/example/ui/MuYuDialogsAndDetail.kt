package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ArusKas
import com.example.data.CashflowCategory
import com.example.data.CashflowType
import com.example.data.DebtStatus
import com.example.data.ItemCategory
import com.example.data.SaleType
import com.example.data.TransaksiPenjualan
import com.example.data.formatRupiah
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.ExpenseCrimsonBg
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    transaction: TransaksiPenjualan,
    relatedCashflows: List<ArusKas>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onPayInstallmentClick: () -> Unit,
    onEditIdentityClick: () -> Unit,
    onDeleteTransaction: () -> Unit,
    onDeleteCashflow: (ArusKas) -> Unit
) {
    BackHandler { onBack() }

    var showDeleteTxDialog by remember { mutableStateOf(false) }
    var cashflowToDelete by remember { mutableStateOf<ArusKas?>(null) }
    val isLunas = transaction.statusEnum == DebtStatus.LUNAS

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rincian Pelanggan", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = onEditIdentityClick) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Identitas Pelanggan")
                    }
                    IconButton(onClick = { showDeleteTxDialog = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Transaksi", tint = ExpenseCrimson)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identitas Pelanggan Card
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Identitas Pelanggan",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            StatusPill(
                                text = if (isLunas) "LUNAS" else "BERJALAN",
                                containerColor = if (isLunas) IncomeGreenBg else WarningAmberBg,
                                contentColor = if (isLunas) IncomeGreen else WarningAmber
                            )
                        }
                        DetailRow("Nama Lengkap", transaction.customerName)
                        DetailRow("No. HP / WA", transaction.customerPhone.ifBlank { "-" })
                        DetailRow("No. KTP / ID", transaction.customerIdNumber.ifBlank { "-" })
                        DetailRow("Alamat", transaction.customerAddress.ifBlank { "-" })
                        if (transaction.notes.isNotBlank()) {
                            DetailRow("Catatan", transaction.notes)
                        }
                        DetailRow("Tanggal Transaksi", formatTimestampId(transaction.createdAt))
                    }
                }
            }

            // Rincian Barang & Keuangan Otomatis Card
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
                        Text(
                            text = "Rincian Barang & Keuangan",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        DetailRow("Nama Barang", "${transaction.itemName} (${transaction.itemCategoryEnum.label})")
                        DetailRow("Jenis Pembelian", transaction.saleTypeEnum.label)
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        DetailMoneyRow("Nominal Modal", transaction.capitalAmount)
                        DetailMoneyRow("Harga Jual Total", transaction.sellingPrice)
                        DetailMoneyRow("Estimasi Laba", transaction.estimatedProfit, color = IncomeGreen)
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        DetailMoneyRow("Uang Muka (DP)", transaction.downPayment)
                        DetailMoneyRow("Nominal Hutang Awal", transaction.initialDebt)
                        if (transaction.saleTypeEnum == SaleType.CREDIT) {
                            DetailRow("Lama Cicilan", "${transaction.tenorMonths} Bulan")
                            DetailMoneyRow("Cicilan per Bulan", transaction.monthlyInstallment)
                            DetailRow(
                                "Progres Cicilan",
                                "${transaction.installmentsPaidCount} dari ${transaction.tenorMonths} kali bayar"
                            )
                        }
                        DetailMoneyRow("Total Sudah Terbayar", transaction.totalPaid, color = IncomeGreen)
                        DetailMoneyRow(
                            "Sisa Hutang Sekarang",
                            transaction.remainingDebt,
                            color = if (transaction.remainingDebt > 0L) WarningAmber else IncomeGreen,
                            bold = true
                        )

                        LinearProgressIndicator(
                            progress = { transaction.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (isLunas) IncomeGreen else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        if (transaction.remainingDebt > 0L) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onPayInstallmentClick,
                                enabled = !isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("detail_pay_installment_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Bayar Cicilan Sekarang")
                            }
                        }
                    }
                }
            }

            // Riwayat Pembayaran & Kas Terkait
            item {
                Text(
                    text = "Riwayat Pembayaran & Kas Terkait (${relatedCashflows.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (relatedCashflows.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = "Belum ada riwayat pembayaran atau arus kas untuk transaksi ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(relatedCashflows, key = { it.id }) { cf ->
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
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isMasuk) IncomeGreenBg else ExpenseCrimsonBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isMasuk) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                    contentDescription = cf.typeEnum.label,
                                    tint = if (isMasuk) IncomeGreen else ExpenseCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = cf.title, style = MaterialTheme.typography.titleSmall)
                                if (cf.description.isNotBlank()) {
                                    Text(
                                        text = cf.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatTimestampId(cf.createdAt),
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
                                if (cf.categoryEnum == CashflowCategory.CICILAN_PELANGGAN) {
                                    IconButton(
                                        onClick = { cashflowToDelete = cf },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Batalkan cicilan ini",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteTxDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteTxDialog = false },
            title = { Text("Hapus Transaksi Pelanggan?") },
            text = {
                Text("Semua catatan transaksi ${transaction.customerName} (${transaction.itemName}) dan catatan kas terkait akan dihapus otomatis.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteTxDialog = false
                        onDeleteTransaction()
                    }
                ) {
                    Text("Hapus Semua", color = ExpenseCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteTxDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    val cfDel = cashflowToDelete
    if (cfDel != null) {
        AlertDialog(
            onDismissRequest = { cashflowToDelete = null },
            title = { Text("Batalkan Pembayaran Cicilan?") },
            text = {
                Text("Nominal ${formatRupiah(cfDel.amount)} akan dihapus dari uang masuk dan ditambahkan kembali ke sisa hutang ${transaction.customerName}.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        cashflowToDelete = null
                        onDeleteCashflow(cfDel)
                    }
                ) {
                    Text("Batalkan Pembayaran", color = ExpenseCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { cashflowToDelete = null }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun DetailMoneyRow(
    label: String,
    amount: Long,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        RupiahText(
            amount = amount,
            color = color,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
        notes: String
    ) -> Unit
) {
    var saleType by remember { mutableStateOf(SaleType.CREDIT) }
    var category by remember { mutableStateOf(ItemCategory.PERABOTAN) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerAddress by remember { mutableStateOf("") }
    var customerIdNumber by remember { mutableStateOf("") }
    var itemName by remember { mutableStateOf("") }
    var capitalText by remember { mutableStateOf("") }
    var sellingText by remember { mutableStateOf("") }
    var dpText by remember { mutableStateOf("") }
    var tenorText by remember { mutableStateOf("6") }
    var monthlyCustomText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val capitalVal = capitalText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val sellingVal = sellingText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val dpVal = if (saleType == SaleType.CASH) {
        sellingVal
    } else {
        (dpText.filter { it.isDigit() }.toLongOrNull() ?: 0L).coerceIn(0L, sellingVal)
    }
    val tenorVal = if (saleType == SaleType.CASH) {
        0L
    } else {
        (tenorText.filter { it.isDigit() }.toLongOrNull() ?: 1L).coerceIn(1L, 120L)
    }
    val debtVal = (sellingVal - dpVal).coerceAtLeast(0L)
    val autoMonthly = if (saleType == SaleType.CREDIT && tenorVal > 0L && debtVal > 0L) {
        (debtVal + tenorVal - 1L) / tenorVal
    } else {
        0L
    }
    val customMonthly = monthlyCustomText.filter { it.isDigit() }.toLongOrNull()
    val effectiveMonthly = if (customMonthly != null && customMonthly > 0L) customMonthly else autoMonthly

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text("Catat Transaksi Baru") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Tipe Penjualan: CREDIT / CASH
                    Text("Jenis Transaksi", style = MaterialTheme.typography.titleSmall)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SaleType.entries.forEachIndexed { idx, type ->
                            SegmentedButton(
                                selected = saleType == type,
                                onClick = { saleType = type },
                                shape = SegmentedButtonDefaults.itemShape(idx, SaleType.entries.size)
                            ) {
                                Text(type.label)
                            }
                        }
                    }

                    // Kategori Barang
                    Text("Kategori Barang", style = MaterialTheme.typography.titleSmall)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ItemCategory.entries.forEachIndexed { idx, cat ->
                            SegmentedButton(
                                selected = category == cat,
                                onClick = { category = cat },
                                shape = SegmentedButtonDefaults.itemShape(idx, ItemCategory.entries.size)
                            ) {
                                Text(cat.label)
                            }
                        }
                    }

                    // Identitas Pelanggan
                    Text(
                        "Identitas Pelanggan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Nama Pelanggan *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_customer_name")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("No. HP / WA") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customerIdNumber,
                            onValueChange = { customerIdNumber = it },
                            label = { Text("No. KTP (Opsional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = customerAddress,
                        onValueChange = { customerAddress = it },
                        label = { Text("Alamat Lengkap") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Barang & Nominal Keuangan
                    Text(
                        "Detail Barang & Nominal",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("Nama Barang * (cth: Kulkas LG / Sofa L)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_item_name")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = capitalText,
                            onValueChange = { capitalText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Nominal Modal (Rp)") },
                            supportingText = { Text(formatRupiah(capitalVal)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_capital_amount")
                        )
                        OutlinedTextField(
                            value = sellingText,
                            onValueChange = { sellingText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Harga Jual (Rp) *") },
                            supportingText = { Text(formatRupiah(sellingVal)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_selling_price")
                        )
                    }

                    if (saleType == SaleType.CREDIT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = dpText,
                                onValueChange = { dpText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Uang Muka / DP (Rp)") },
                                supportingText = { Text(formatRupiah(dpVal)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = tenorText,
                                onValueChange = { tenorText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Tenor (Bulan)") },
                                supportingText = { Text("$tenorVal bulan") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3, 6, 9, 12, 18, 24).forEach { months ->
                                FilterChip(
                                    selected = tenorText == months.toString(),
                                    onClick = { tenorText = months.toString() },
                                    label = { Text("$months Bln") }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = monthlyCustomText,
                            onValueChange = { monthlyCustomText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Cicilan/Bulan (Kosongkan = Hitung Otomatis)") },
                            placeholder = { Text("Otomatis: ${formatRupiah(autoMonthly)}") },
                            supportingText = { Text("Terpakai: ${formatRupiah(effectiveMonthly)}/bln") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan Tambahan (Opsional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Live Pratinjau Kalkulasi Otomatis
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Pratinjau Kalkulasi Otomatis",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            DetailMoneyRow("Modal (Otomatis Uang Keluar)", capitalVal, color = ExpenseCrimson)
                            DetailMoneyRow(
                                label = if (saleType == SaleType.CASH) {
                                    "Tunai Masuk (Otomatis Uang Masuk)"
                                } else {
                                    "DP Masuk (Otomatis Uang Masuk)"
                                },
                                amount = dpVal,
                                color = IncomeGreen
                            )
                            DetailMoneyRow("Hutang Pelanggan", debtVal, color = WarningAmber, bold = true)
                            if (saleType == SaleType.CREDIT) {
                                DetailMoneyRow("Cicilan / Bulan ($tenorVal bln)", effectiveMonthly)
                            }
                            DetailMoneyRow(
                                "Estimasi Laba Barang",
                                sellingVal - capitalVal,
                                color = if (sellingVal - capitalVal >= 0L) IncomeGreen else ExpenseCrimson,
                                bold = true
                            )
                        }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError ?: "",
                            color = ExpenseCrimson,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Surface(shadowElevation = 6.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Batal")
                        }
                        Button(
                            onClick = {
                                when {
                                    customerName.trim().isEmpty() ->
                                        validationError = "Nama pelanggan wajib diisi."
                                    itemName.trim().isEmpty() ->
                                        validationError = "Nama barang wajib diisi."
                                    sellingVal <= 0L ->
                                        validationError = "Harga jual harus lebih dari Rp 0."
                                    else -> {
                                        validationError = null
                                        onSave(
                                            customerName,
                                            customerPhone,
                                            customerAddress,
                                            customerIdNumber,
                                            itemName,
                                            category,
                                            saleType,
                                            capitalVal,
                                            sellingVal,
                                            dpVal,
                                            tenorVal,
                                            customMonthly,
                                            notes
                                        )
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .weight(1.4f)
                                .height(50.dp)
                                .testTag("save_transaction_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Simpan Transaksi")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PayInstallmentDialog(
    transaction: TransaksiPenjualan,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (amount: Long, note: String) -> Unit
) {
    val defaultPay = remember(transaction) {
        val suggested = if (transaction.monthlyInstallment > 0L) {
            transaction.monthlyInstallment
        } else {
            transaction.remainingDebt
        }
        suggested.coerceAtMost(transaction.remainingDebt)
    }
    var amountText by remember(transaction.id) { mutableStateOf(defaultPay.toString()) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val payAmount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val newRemaining = (transaction.remainingDebt - payAmount).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Bayar Cicilan Pelanggan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${transaction.customerName} • ${transaction.itemName}",
                    style = MaterialTheme.typography.titleSmall
                )
                DetailMoneyRow("Sisa Hutang Saat Ini", transaction.remainingDebt, color = WarningAmber, bold = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = payAmount == defaultPay,
                        onClick = { amountText = defaultPay.toString() },
                        label = { Text("1x Cicilan") }
                    )
                    FilterChip(
                        selected = payAmount == transaction.remainingDebt,
                        onClick = { amountText = transaction.remainingDebt.toString() },
                        label = { Text("Lunasi Semua") }
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal Pembayaran (Rp)") },
                    supportingText = { Text(formatRupiah(payAmount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_pay_installment_amount")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Keterangan (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DetailMoneyRow(
                    "Sisa Hutang Setelah Bayar",
                    newRemaining,
                    color = if (newRemaining == 0L) IncomeGreen else WarningAmber,
                    bold = true
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = ExpenseCrimson,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (payAmount !in 1L..transaction.remainingDebt) {
                        errorMsg = "Nominal harus antara Rp 1 s/d ${formatRupiah(transaction.remainingDebt)}."
                    } else {
                        errorMsg = null
                        onConfirm(payAmount, note)
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("confirm_pay_installment_button")
            ) {
                Text(if (isSubmitting) "Menyimpan..." else "Catat Pembayaran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun EditCustomerIdentityDialog(
    transaction: TransaksiPenjualan,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String, address: String, idNo: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(transaction.customerName) }
    var phone by remember { mutableStateOf(transaction.customerPhone) }
    var address by remember { mutableStateOf(transaction.customerAddress) }
    var idNo by remember { mutableStateOf(transaction.customerIdNumber) }
    var notes by remember { mutableStateOf(transaction.notes) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Edit Identitas Pelanggan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Pelanggan *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("No. HP / WA") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = idNo,
                    onValueChange = { idNo = it },
                    label = { Text("No. KTP / ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onConfirm(name, phone, address, idNo, notes)
                    }
                },
                enabled = !isSubmitting && name.trim().isNotEmpty()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddManualCashflowDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (type: CashflowType, category: CashflowCategory, amount: Long, title: String, desc: String) -> Unit
) {
    var type by remember { mutableStateOf(CashflowType.KELUAR) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val amountVal = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val category = if (type == CashflowType.MASUK) {
        CashflowCategory.TAMBAH_MODAL
    } else {
        CashflowCategory.OPERASIONAL
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Catat Arus Kas Manual") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CashflowType.entries.forEachIndexed { idx, cfType ->
                        SegmentedButton(
                            selected = type == cfType,
                            onClick = { type = cfType },
                            shape = SegmentedButtonDefaults.itemShape(idx, CashflowType.entries.size)
                        ) {
                            Text(cfType.label)
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul / Keperluan *") },
                    placeholder = {
                        Text(
                            if (type == CashflowType.MASUK) "cth: Tambah Modal Toko"
                            else "cth: Ongkos Kirim / Listrik"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal (Rp) *") },
                    supportingText = { Text(formatRupiah(amountVal)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Keterangan (Opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg ?: "", color = ExpenseCrimson, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        title.trim().isEmpty() -> errorMsg = "Judul keperluan wajib diisi."
                        amountVal <= 0L -> errorMsg = "Nominal harus lebih dari Rp 0."
                        else -> {
                            errorMsg = null
                            onConfirm(type, category, amountVal, title, desc)
                        }
                    }
                },
                enabled = !isSubmitting
            ) {
                Text(if (isSubmitting) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Batal")
            }
        }
    )
}
