package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MuYuRepository
import com.example.data.TransaksiPenjualan
import com.example.ui.AddManualCashflowDialog
import com.example.ui.AddTransactionDialog
import com.example.ui.AuthScreen
import com.example.ui.BrandLogoBadge
import com.example.ui.CustomerDetailScreen
import com.example.ui.EditCustomerIdentityDialog
import com.example.ui.MuYuCashflowScreen
import com.example.ui.MuYuCustomersScreen
import com.example.ui.MuYuDashboardScreen
import com.example.ui.MuYuRecapScreen
import com.example.ui.MuYuUiState
import com.example.ui.MuYuViewModel
import com.example.ui.PayInstallmentDialog
import com.example.ui.signOut
import com.example.ui.theme.MuYuGrupTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MuYuGrupTheme {
                AppContent()
            }
        }
    }
}

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    BERANDA("Beranda", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    PELANGGAN("Pelanggan", Icons.Rounded.People, Icons.Outlined.People),
    ARUS_KAS("Arus Kas", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    REKAP("Rekap", Icons.Rounded.TableChart, Icons.Outlined.TableChart)
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val email = user.email ?: "Akun Google"
        key(uid) {
            MuYuWorkspace(
                currentUserId = uid,
                userEmail = email
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuYuWorkspace(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MuYuViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MuYuViewModel(MuYuRepository(db), currentUserId)
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.BERANDA) }
    var selectedTransactionId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddTransaction by remember { mutableStateOf(false) }
    var showAddManualCashflow by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<TransaksiPenjualan?>(null) }
    var editIdentityTarget by remember { mutableStateOf<TransaksiPenjualan?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val successState = uiState as? MuYuUiState.Success
    val selectedTransaction = remember(successState, selectedTransactionId) {
        val id = selectedTransactionId ?: return@remember null
        successState?.transactions?.firstOrNull { it.id == id }
    }

    if (selectedTransaction != null && successState != null) {
        val relatedCashflows = remember(successState.cashflows, selectedTransaction.id) {
            successState.cashflows.filter { it.transactionId == selectedTransaction.id }
        }
        CustomerDetailScreen(
            transaction = selectedTransaction,
            relatedCashflows = relatedCashflows,
            isSubmitting = isSubmitting,
            onBack = { selectedTransactionId = null },
            onPayInstallmentClick = { payTarget = selectedTransaction },
            onEditIdentityClick = { editIdentityTarget = selectedTransaction },
            onDeleteTransaction = {
                val cfIds = relatedCashflows.map { it.id }
                viewModel.deleteTransaction(selectedTransaction, cfIds) {
                    selectedTransactionId = null
                }
            },
            onDeleteCashflow = { cf ->
                viewModel.deleteCashflow(cf, selectedTransaction)
            }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BrandLogoBadge(size = 38.dp, cornerRadius = 10.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "MuYu GRUP",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showSignOutDialog = true },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Keluar akun"
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar {
                            MainTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = { showAddTransaction = true },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Transaksi") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_transaction")
                    )
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            MainTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)

                        when (val state = uiState) {
                            MuYuUiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator()
                                        Text(
                                            text = "Memuat data MuYu GRUP...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            is MuYuUiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Terjadi kesalahan: ${state.message}",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }

                            is MuYuUiState.Success -> {
                                when (selectedTab) {
                                    MainTab.BERANDA -> MuYuDashboardScreen(
                                        summary = state.summary,
                                        transactions = state.transactions,
                                        cashflows = state.cashflows,
                                        onPayInstallmentClick = { payTarget = it },
                                        onTransactionClick = { selectedTransactionId = it.id },
                                        onSeeAllCustomersClick = { selectedTab = MainTab.PELANGGAN },
                                        onSeeAllCashflowClick = { selectedTab = MainTab.ARUS_KAS },
                                        onAddTransactionClick = { showAddTransaction = true },
                                        modifier = contentModifier
                                    )

                                    MainTab.PELANGGAN -> MuYuCustomersScreen(
                                        transactions = state.transactions,
                                        onTransactionClick = { selectedTransactionId = it.id },
                                        onPayInstallmentClick = { payTarget = it },
                                        modifier = contentModifier
                                    )

                                    MainTab.ARUS_KAS -> MuYuCashflowScreen(
                                        summary = state.summary,
                                        cashflows = state.cashflows,
                                        transactions = state.transactions,
                                        onAddManualCashflowClick = { showAddManualCashflow = true },
                                        onDeleteCashflow = { cf, linked ->
                                            viewModel.deleteCashflow(cf, linked)
                                        },
                                        modifier = contentModifier
                                    )

                                    MainTab.REKAP -> MuYuRecapScreen(
                                        summary = state.summary,
                                        transactions = state.transactions,
                                        onTransactionClick = { selectedTransactionId = it.id },
                                        modifier = contentModifier
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTransaction) {
        AddTransactionDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showAddTransaction = false },
            onSave = { cName, cPhone, cAddr, cId, item, cat, type, cap, sell, dp, tenor, monthly, notes ->
                viewModel.createTransaction(
                    customerName = cName,
                    customerPhone = cPhone,
                    customerAddress = cAddr,
                    customerIdNumber = cId,
                    itemName = item,
                    category = cat,
                    saleType = type,
                    capitalAmount = cap,
                    sellingPrice = sell,
                    downPayment = dp,
                    tenorMonths = tenor,
                    monthlyInstallment = monthly,
                    notes = notes
                ) {
                    showAddTransaction = false
                }
            }
        )
    }

    val currentPayTarget = payTarget
    if (currentPayTarget != null) {
        PayInstallmentDialog(
            transaction = currentPayTarget,
            isSubmitting = isSubmitting,
            onDismiss = { payTarget = null },
            onConfirm = { amount, note ->
                viewModel.payInstallment(currentPayTarget, amount, note) {
                    payTarget = null
                }
            }
        )
    }

    val currentEditTarget = editIdentityTarget
    if (currentEditTarget != null) {
        EditCustomerIdentityDialog(
            transaction = currentEditTarget,
            isSubmitting = isSubmitting,
            onDismiss = { editIdentityTarget = null },
            onConfirm = { name, phone, address, idNo, notes ->
                viewModel.updateCustomerIdentity(
                    transactionId = currentEditTarget.id,
                    customerName = name,
                    customerPhone = phone,
                    customerAddress = address,
                    customerIdNumber = idNo,
                    notes = notes
                ) {
                    editIdentityTarget = null
                }
            }
        )
    }

    if (showAddManualCashflow) {
        AddManualCashflowDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showAddManualCashflow = false },
            onConfirm = { type, category, amount, title, desc ->
                viewModel.addManualCashflow(type, category, amount, title, desc) {
                    showAddManualCashflow = false
                }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Keluar dari MuYu GRUP?") },
            text = { Text("Anda perlu masuk kembali dengan akun Google untuk melihat catatan Anda.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                ) {
                    Text("Keluar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
