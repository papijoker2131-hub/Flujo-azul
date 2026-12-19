package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.ExcelExporter
import com.example.data.FinanceRepository
import com.example.data.MoreRepository
import com.example.model.AppTab
import com.example.model.TransactionRecord
import com.example.model.UiState
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExportExcelDialog
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.MovementsScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.theme.FlujoAzulTheme
import com.example.ui.theme.SapphirePrimary
import com.example.viewmodel.FinanceViewModel
import com.example.viewmodel.MoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FlujoAzulTheme {
                FlujoAzulRoot()
            }
        }
    }
}

@Composable
private fun FlujoAzulRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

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
        key(user.uid) {
            MainAppContent(currentUser = user)
        }
    }
}

@Composable
private fun MainAppContent(currentUser: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: FinanceViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FinanceViewModel(FinanceRepository(db), currentUser.uid)
            }
        }
    )

    val moreVm: MoreViewModel = viewModel(
        key = "${currentUser.uid}_more",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MoreViewModel(MoreRepository(db), currentUser.uid)
            }
        }
    )

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val wizard by vm.wizard.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val analyticsPeriod by vm.analyticsPeriod.collectAsStateWithLifecycle()
    val txState by vm.transactionsState.collectAsStateWithLifecycle()
    val settings by vm.settingsState.collectAsStateWithLifecycle()

    val moreSection by moreVm.selectedSection.collectAsStateWithLifecycle()
    val savingsChallenge by moreVm.savingsChallenge.collectAsStateWithLifecycle()
    val scheduledBills by moreVm.scheduledBills.collectAsStateWithLifecycle()
    val debts by moreVm.debts.collectAsStateWithLifecycle()
    val selectedDebtDir by moreVm.selectedDebtDirection.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var exportCandidates by remember { mutableStateOf<List<TransactionRecord>?>(null) }

    LaunchedEffect(vm) {
        vm.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(moreVm) {
        moreVm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val createExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExcelExporter.XLSX_MIME)
    ) { uri ->
        val list = exportCandidates
        if (uri != null && list != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        ExcelExporter.writeWorkbookToUri(context, uri, list, settings.currencySymbol)
                    }
                    vm.notifyMessage("Archivo Excel guardado correctamente")
                } catch (e: Exception) {
                    vm.notifyMessage("No se pudo guardar el archivo Excel")
                } finally {
                    exportCandidates = null
                }
            }
        } else {
            exportCandidates = null
        }
    }

    val allTransactions = when (val s = txState) {
        is UiState.Success -> s.data
        else -> emptyList()
    }
    val filteredTransactions = remember(allTransactions, filters) {
        vm.filterTransactions(allTransactions, filters)
    }
    val analyticsTransactions = remember(allTransactions, analyticsPeriod) {
        vm.filterForAnalytics(allTransactions, analyticsPeriod)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            val icon = when (tab) {
                                AppTab.REGISTER -> if (selected) Icons.Rounded.SwapVert else Icons.Outlined.SwapVert
                                AppTab.MOVEMENTS -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
                                AppTab.ANALYTICS -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
                                AppTab.MORE -> Icons.Rounded.Add
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(if (tab == AppTab.MORE) 28.dp else 24.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SapphirePrimary,
                                    selectedTextColor = SapphirePrimary,
                                    indicatorColor = SapphirePrimary.copy(alpha = 0.14f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            val icon = when (tab) {
                                AppTab.REGISTER -> if (selected) Icons.Rounded.SwapVert else Icons.Outlined.SwapVert
                                AppTab.MOVEMENTS -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
                                AppTab.ANALYTICS -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
                                AppTab.MORE -> Icons.Rounded.Add
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, softWrap = false) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SapphirePrimary,
                                    selectedTextColor = SapphirePrimary,
                                    indicatorColor = SapphirePrimary.copy(alpha = 0.14f)
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = txState) {
                        is UiState.Loading -> {
                            Crossfade(
                                targetState = selectedTab,
                                animationSpec = tween(220),
                                label = "tab_crossfade_loading"
                            ) { tab ->
                                when (tab) {
                                    AppTab.REGISTER -> RegisterScreen(
                                        wizard = wizard,
                                        transactions = emptyList(),
                                        settings = settings,
                                        onSelectType = vm::selectWizardType,
                                        onAppendDigit = vm::appendAmountDigit,
                                        onQuickAmount = vm::setQuickAmount,
                                        onAdvanceFromAmount = vm::advanceFromAmount,
                                        onSelectCategory = vm::selectWizardCategory,
                                        onSelectPaymentMethod = vm::selectWizardPaymentMethod,
                                        onUpdateNote = vm::updateWizardNote,
                                        onWizardBack = vm::wizardBack,
                                        onSubmit = vm::submitWizardTransaction,
                                        onResetWizard = vm::resetWizard,
                                        onGoToMovements = { vm.resetWizard(); vm.selectTab(AppTab.MOVEMENTS) },
                                        onOpenSettings = { showSettingsSheet = true }
                                    )
                                    AppTab.MORE -> MoreScreen(
                                        selectedSection = moreSection,
                                        savingsChallenge = savingsChallenge,
                                        scheduledBills = scheduledBills,
                                        debts = debts,
                                        selectedDebtDirection = selectedDebtDir,
                                        currencySymbol = settings.currencySymbol,
                                        onSelectSection = moreVm::selectSection,
                                        onToggleEnvelopeCell = moreVm::toggleEnvelopeCell,
                                        onUpdateChallengeConfig = moreVm::updateChallengeConfig,
                                        onAddBill = moreVm::addScheduledBill,
                                        onUpdateBill = moreVm::updateScheduledBill,
                                        onToggleBillActive = moreVm::toggleBillActive,
                                        onRegisterBillNow = moreVm::registerBillNow,
                                        onDeleteBill = moreVm::deleteScheduledBill,
                                        onSelectDebtDirection = moreVm::selectDebtDirection,
                                        onAddDebt = moreVm::addDebt,
                                        onRecordDebtPayment = moreVm::recordDebtPayment,
                                        onDeleteDebt = moreVm::deleteDebt,
                                        onOpenSettings = { showSettingsSheet = true }
                                    )
                                    else -> Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.background),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CircularProgressIndicator(color = SapphirePrimary)
                                            Text("Sincronizando tus datos...", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }

                        is UiState.Error -> {
                            if (selectedTab == AppTab.MORE) {
                                MoreScreen(
                                    selectedSection = moreSection,
                                    savingsChallenge = savingsChallenge,
                                    scheduledBills = scheduledBills,
                                    debts = debts,
                                    selectedDebtDirection = selectedDebtDir,
                                    currencySymbol = settings.currencySymbol,
                                    onSelectSection = moreVm::selectSection,
                                    onToggleEnvelopeCell = moreVm::toggleEnvelopeCell,
                                    onUpdateChallengeConfig = moreVm::updateChallengeConfig,
                                    onAddBill = moreVm::addScheduledBill,
                                    onUpdateBill = moreVm::updateScheduledBill,
                                    onToggleBillActive = moreVm::toggleBillActive,
                                    onRegisterBillNow = moreVm::registerBillNow,
                                    onDeleteBill = moreVm::deleteScheduledBill,
                                    onSelectDebtDirection = moreVm::selectDebtDirection,
                                    onAddDebt = moreVm::addDebt,
                                    onRecordDebtPayment = moreVm::recordDebtPayment,
                                    onDeleteDebt = moreVm::deleteDebt,
                                    onOpenSettings = { showSettingsSheet = true }
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = MaterialTheme.shapes.large
                                    ) {
                                        Text(
                                            text = state.message,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(20.dp)
                                        )
                                    }
                                    androidx.compose.material3.Button(
                                        onClick = { showSettingsSheet = true }
                                    ) {
                                        Text("Abrir preferencias / cuenta")
                                    }
                                }
                            }
                        }

                        is UiState.Success -> {
                            Crossfade(
                                targetState = selectedTab,
                                animationSpec = tween(220),
                                label = "tab_crossfade"
                            ) { tab ->
                                when (tab) {
                                    AppTab.REGISTER -> RegisterScreen(
                                        wizard = wizard,
                                        transactions = allTransactions,
                                        settings = settings,
                                        onSelectType = vm::selectWizardType,
                                        onAppendDigit = vm::appendAmountDigit,
                                        onQuickAmount = vm::setQuickAmount,
                                        onAdvanceFromAmount = vm::advanceFromAmount,
                                        onSelectCategory = vm::selectWizardCategory,
                                        onSelectPaymentMethod = vm::selectWizardPaymentMethod,
                                        onUpdateNote = vm::updateWizardNote,
                                        onWizardBack = vm::wizardBack,
                                        onSubmit = vm::submitWizardTransaction,
                                        onResetWizard = vm::resetWizard,
                                        onGoToMovements = { vm.resetWizard(); vm.selectTab(AppTab.MOVEMENTS) },
                                        onOpenSettings = { showSettingsSheet = true }
                                    )

                                    AppTab.MOVEMENTS -> MovementsScreen(
                                        allTransactions = allTransactions,
                                        filteredTransactions = filteredTransactions,
                                        filters = filters,
                                        settings = settings,
                                        onUpdatePreset = vm::updateFilterPreset,
                                        onSetCustomRange = vm::setCustomDateRange,
                                        onToggleCategory = vm::toggleFilterCategory,
                                        onSetType = vm::setFilterType,
                                        onSearchQueryChange = vm::setSearchQuery,
                                        onClearFilters = vm::clearFilters,
                                        onTogglePendingPaid = vm::togglePendingPaid,
                                        onUpdateTransaction = vm::updateTransaction,
                                        onDeleteTransaction = vm::deleteTransaction,
                                        onOpenExportDialog = { list -> exportCandidates = list },
                                        onGoToRegister = { vm.selectTab(AppTab.REGISTER) },
                                        onOpenSettings = { showSettingsSheet = true }
                                    )

                                    AppTab.ANALYTICS -> AnalyticsScreen(
                                        periodTransactions = analyticsTransactions,
                                        allTransactions = allTransactions,
                                        period = analyticsPeriod,
                                        settings = settings,
                                        onSelectPeriod = vm::setAnalyticsPeriod,
                                        onOpenSettings = { showSettingsSheet = true }
                                    )

                                    AppTab.MORE -> MoreScreen(
                                        selectedSection = moreSection,
                                        savingsChallenge = savingsChallenge,
                                        scheduledBills = scheduledBills,
                                        debts = debts,
                                        selectedDebtDirection = selectedDebtDir,
                                        currencySymbol = settings.currencySymbol,
                                        onSelectSection = moreVm::selectSection,
                                        onToggleEnvelopeCell = moreVm::toggleEnvelopeCell,
                                        onUpdateChallengeConfig = moreVm::updateChallengeConfig,
                                        onAddBill = moreVm::addScheduledBill,
                                        onUpdateBill = moreVm::updateScheduledBill,
                                        onToggleBillActive = moreVm::toggleBillActive,
                                        onRegisterBillNow = moreVm::registerBillNow,
                                        onDeleteBill = moreVm::deleteScheduledBill,
                                        onSelectDebtDirection = moreVm::selectDebtDirection,
                                        onAddDebt = moreVm::addDebt,
                                        onRecordDebtPayment = moreVm::recordDebtPayment,
                                        onDeleteDebt = moreVm::deleteDebt,
                                        onOpenSettings = { showSettingsSheet = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            userEmail = currentUser.email,
            userDisplayName = currentUser.displayName,
            settings = settings,
            onDismiss = { showSettingsSheet = false },
            onSaveSettings = { budget, goal, symbol ->
                vm.saveSettings(budget, goal, symbol) { showSettingsSheet = false }
            },
            onExportAllExcel = {
                showSettingsSheet = false
                exportCandidates = allTransactions
            },
            onSignOut = {
                showSettingsSheet = false
                signOutUser(credentialManager, scope)
            }
        )
    }

    exportCandidates?.let { list ->
        ExportExcelDialog(
            count = list.size,
            onDismiss = { exportCandidates = null },
            onShare = {
                scope.launch {
                    try {
                        val file = withContext(Dispatchers.IO) {
                            ExcelExporter.writeWorkbookToCache(context, list, settings.currencySymbol)
                        }
                        val shareIntent = ExcelExporter.createShareIntent(context, file)
                        context.startActivity(Intent.createChooser(shareIntent, "Compartir reporte Excel"))
                        vm.notifyMessage("Reporte Excel listo para compartir")
                    } catch (e: Exception) {
                        vm.notifyMessage("No se pudo generar el archivo Excel")
                    } finally {
                        exportCandidates = null
                    }
                }
            },
            onSaveToDevice = {
                createExcelLauncher.launch(ExcelExporter.suggestedFileName())
            }
        )
    }
}
