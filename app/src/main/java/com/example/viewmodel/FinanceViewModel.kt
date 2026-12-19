package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FinanceRepository
import com.example.model.AnalyticsPeriod
import com.example.model.AppTab
import com.example.model.DateFilterPreset
import com.example.model.FinanceFormatter
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.model.UserBudgetSettings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WizardState(
    val step: Int = 0, // 0: Tipo (burbujas), 1: Monto, 2: Categoría, 3: Método y confirmar, 4: Éxito
    val type: TransactionType? = null,
    val amountInput: String = "",
    val category: TransactionCategory? = null,
    val paymentMethod: PaymentMethod? = null,
    val note: String = "",
    val isSaving: Boolean = false,
    val lastSavedSummary: String? = null,
    val lastSavedEpochMs: Long = 0L,
    val errorMessage: String? = null,
)

data class MovementFilterState(
    val preset: DateFilterPreset = DateFilterPreset.MONTH,
    val customStartDateKey: String? = null,
    val customEndDateKey: String? = null,
    val selectedCategory: TransactionCategory? = null,
    val selectedType: TransactionType? = null,
    val searchQuery: String = "",
)

class FinanceViewModel(
    private val repository: FinanceRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.REGISTER)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _wizard = MutableStateFlow(WizardState())
    val wizard: StateFlow<WizardState> = _wizard.asStateFlow()

    private val _filters = MutableStateFlow(MovementFilterState())
    val filters: StateFlow<MovementFilterState> = _filters.asStateFlow()

    private val _analyticsPeriod = MutableStateFlow(AnalyticsPeriod.MONTH)
    val analyticsPeriod: StateFlow<AnalyticsPeriod> = _analyticsPeriod.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    val transactionsState: StateFlow<UiState<List<TransactionRecord>>> =
        repository.observeTransactions(currentUserId)
            .map<List<TransactionRecord>, UiState<List<TransactionRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing transactions", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "No se pudieron cargar los movimientos."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val settingsState: StateFlow<UserBudgetSettings> =
        repository.observeSettings(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing settings", firestoreError ?: error)
                emit(UserBudgetSettings(userId = currentUserId))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UserBudgetSettings(userId = currentUserId)
            )

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectWizardType(type: TransactionType) {
        _wizard.update { state ->
            val keepCategory = state.category?.type == type
            state.copy(
                type = type,
                category = if (keepCategory) state.category else null,
                step = 1,
                errorMessage = null
            )
        }
    }

    fun appendAmountDigit(token: String) {
        _wizard.update { state ->
            val current = state.amountInput
            val updated = when {
                token == "BACK" -> current.dropLast(1)
                token == "CLEAR" -> ""
                token == "." -> {
                    when {
                        current.contains(".") -> current
                        current.isEmpty() -> "0."
                        else -> "$current."
                    }
                }
                else -> {
                    val dotIndex = current.indexOf('.')
                    if (dotIndex != -1 && current.length - dotIndex > 2) current
                    else if (current == "0" && token != ".") token
                    else if (current.length >= 10) current
                    else current + token
                }
            }
            state.copy(amountInput = updated, errorMessage = null)
        }
    }

    fun setQuickAmount(amount: String) {
        _wizard.update { it.copy(amountInput = amount, errorMessage = null) }
    }

    fun advanceFromAmount() {
        val cents = FinanceFormatter.parseAmountToCents(_wizard.value.amountInput)
        if (cents == null || cents <= 0L) {
            _wizard.update { it.copy(errorMessage = "Ingresa un monto mayor a 0.") }
            return
        }
        _wizard.update { it.copy(step = 2, errorMessage = null) }
    }

    fun selectWizardCategory(category: TransactionCategory) {
        _wizard.update { it.copy(category = category, step = 3, errorMessage = null) }
    }

    fun selectWizardPaymentMethod(method: PaymentMethod) {
        _wizard.update { it.copy(paymentMethod = method, errorMessage = null) }
    }

    fun updateWizardNote(note: String) {
        _wizard.update { it.copy(note = note.take(FinanceRepository.MAX_NOTE_LENGTH), errorMessage = null) }
    }

    fun goToWizardStep(step: Int) {
        _wizard.update { it.copy(step = step.coerceIn(0, 3), errorMessage = null) }
    }

    fun wizardBack() {
        _wizard.update { state ->
            if (state.step in 1..3) state.copy(step = state.step - 1, errorMessage = null)
            else state
        }
    }

    fun resetWizard() {
        _wizard.value = WizardState()
    }

    fun submitWizardTransaction() {
        val state = _wizard.value
        if (state.isSaving) return
        val type = state.type ?: return
        val category = state.category ?: return
        val method = state.paymentMethod ?: run {
            _wizard.update { it.copy(errorMessage = "Selecciona efectivo, tarjeta o transferencia.") }
            return
        }
        val cents = FinanceFormatter.parseAmountToCents(state.amountInput) ?: run {
            _wizard.update { it.copy(errorMessage = "Ingresa un monto válido mayor a 0.") }
            return
        }
        val epoch = System.currentTimeMillis()
        val symbol = settingsState.value.currencySymbol

        _wizard.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.addTransaction(
                userId = currentUserId,
                type = type,
                amountCents = cents,
                category = category,
                paymentMethod = method,
                note = state.note,
                epochMs = epoch,
            )
            result.fold(
                onSuccess = {
                    val summary = "${type.label} · ${FinanceFormatter.formatMoney(cents, symbol)} · ${category.label}"
                    _wizard.update {
                        it.copy(
                            isSaving = false,
                            step = 4,
                            lastSavedSummary = summary,
                            lastSavedEpochMs = epoch,
                            errorMessage = null
                        )
                    }
                    _snackbarMessage.tryEmit("Movimiento registrado")
                },
                onFailure = { error ->
                    _wizard.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.localizedMessage ?: "No se pudo guardar el movimiento."
                        )
                    }
                }
            )
        }
    }

    fun updateFilterPreset(preset: DateFilterPreset) {
        _filters.update {
            it.copy(
                preset = preset,
                customStartDateKey = if (preset == DateFilterPreset.CUSTOM) it.customStartDateKey else null,
                customEndDateKey = if (preset == DateFilterPreset.CUSTOM) it.customEndDateKey else null,
            )
        }
    }

    fun setCustomDateRange(startKey: String, endKey: String) {
        _filters.update {
            it.copy(
                preset = DateFilterPreset.CUSTOM,
                customStartDateKey = startKey,
                customEndDateKey = endKey
            )
        }
    }

    fun toggleFilterCategory(category: TransactionCategory?) {
        _filters.update { state ->
            state.copy(selectedCategory = if (state.selectedCategory == category) null else category)
        }
    }

    fun setFilterType(type: TransactionType?) {
        _filters.update { it.copy(selectedType = type) }
    }

    fun setSearchQuery(query: String) {
        _filters.update { it.copy(searchQuery = query) }
    }

    fun clearFilters() {
        _filters.value = MovementFilterState(preset = DateFilterPreset.ALL)
    }

    fun setAnalyticsPeriod(period: AnalyticsPeriod) {
        _analyticsPeriod.value = period
    }

    fun togglePendingPaid(tx: TransactionRecord) {
        viewModelScope.launch {
            val newPaid = !tx.pendingPaid
            val res = repository.togglePendingPaid(currentUserId, tx.id, newPaid)
            res.fold(
                onSuccess = {
                    _snackbarMessage.tryEmit(if (newPaid) "Marcado como pagado" else "Marcado como pendiente")
                },
                onFailure = {
                    _snackbarMessage.tryEmit("No se pudo actualizar el estado")
                }
            )
        }
    }

    fun updateTransaction(
        tx: TransactionRecord,
        type: TransactionType,
        amountCents: Long,
        category: TransactionCategory,
        method: PaymentMethod,
        note: String,
        pendingPaid: Boolean,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.updateTransaction(
                userId = currentUserId,
                transactionId = tx.id,
                type = type,
                amountCents = amountCents,
                category = category,
                paymentMethod = method,
                note = note,
                pendingPaid = pendingPaid,
                dateKey = tx.dateKey,
                timeLabel = tx.timeLabel,
                entryEpochMs = tx.entryEpochMs,
            )
            res.fold(
                onSuccess = {
                    _snackbarMessage.tryEmit("Movimiento actualizado")
                    onDone()
                },
                onFailure = {
                    _snackbarMessage.tryEmit("No se pudo actualizar el movimiento")
                }
            )
        }
    }

    fun deleteTransaction(tx: TransactionRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deleteTransaction(currentUserId, tx.id)
            res.fold(
                onSuccess = {
                    _snackbarMessage.tryEmit("Movimiento eliminado")
                    onDone()
                },
                onFailure = {
                    _snackbarMessage.tryEmit("No se pudo eliminar el movimiento")
                }
            )
        }
    }

    fun saveSettings(
        monthlyBudgetCents: Long,
        monthlySavingsGoalCents: Long,
        currencySymbol: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.saveSettings(
                userId = currentUserId,
                monthlyBudgetCents = monthlyBudgetCents,
                monthlySavingsGoalCents = monthlySavingsGoalCents,
                currencySymbol = currencySymbol,
            )
            res.fold(
                onSuccess = {
                    _snackbarMessage.tryEmit("Preferencias guardadas")
                    onDone()
                },
                onFailure = {
                    _snackbarMessage.tryEmit("Error al guardar preferencias")
                }
            )
        }
    }

    fun notifyMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    fun filterTransactions(
        all: List<TransactionRecord>,
        filter: MovementFilterState,
    ): List<TransactionRecord> {
        val today = FinanceFormatter.todayKey()
        val weekStart = FinanceFormatter.todayKey(System.currentTimeMillis() - 6L * 86_400_000L)
        val monthPrefix = FinanceFormatter.currentMonthPrefix()
        val q = filter.searchQuery.trim().lowercase()

        return all.filter { tx ->
            val dateOk = when (filter.preset) {
                DateFilterPreset.ALL -> true
                DateFilterPreset.TODAY -> tx.dateKey == today
                DateFilterPreset.WEEK -> tx.dateKey >= weekStart && tx.dateKey <= today
                DateFilterPreset.MONTH -> tx.dateKey.startsWith(monthPrefix)
                DateFilterPreset.CUSTOM -> {
                    val s = filter.customStartDateKey
                    val e = filter.customEndDateKey
                    (s == null || tx.dateKey >= s) && (e == null || tx.dateKey <= e)
                }
            }
            val catOk = filter.selectedCategory == null || tx.parsedCategory == filter.selectedCategory
            val typeOk = filter.selectedType == null || tx.parsedType == filter.selectedType
            val queryOk = q.isEmpty() ||
                tx.note.lowercase().contains(q) ||
                tx.parsedCategory.label.lowercase().contains(q) ||
                tx.parsedMethod.label.lowercase().contains(q)
            dateOk && catOk && typeOk && queryOk
        }
    }

    fun filterForAnalytics(
        all: List<TransactionRecord>,
        period: AnalyticsPeriod,
    ): List<TransactionRecord> {
        val today = FinanceFormatter.todayKey()
        val weekStart = FinanceFormatter.todayKey(System.currentTimeMillis() - 6L * 86_400_000L)
        val monthPrefix = FinanceFormatter.currentMonthPrefix()
        return when (period) {
            AnalyticsPeriod.WEEK -> all.filter { it.dateKey >= weekStart && it.dateKey <= today }
            AnalyticsPeriod.MONTH -> all.filter { it.dateKey.startsWith(monthPrefix) }
            AnalyticsPeriod.ALL -> all
        }
    }

    private companion object {
        const val TAG = "FinanceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
