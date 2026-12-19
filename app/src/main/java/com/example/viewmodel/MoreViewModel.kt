package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MoreRepository
import com.example.model.DebtDirection
import com.example.model.DebtRecord
import com.example.model.FinanceFormatter
import com.example.model.MoreSection
import com.example.model.PaymentMethod
import com.example.model.SavingsChallengeRecord
import com.example.model.SavingsChallengeTier
import com.example.model.ScheduledBillRecord
import com.example.model.TransactionCategory
import com.example.model.TransactionType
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class MoreViewModel(
    private val repository: MoreRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _selectedSection = MutableStateFlow(MoreSection.SAVINGS)
    val selectedSection: StateFlow<MoreSection> = _selectedSection.asStateFlow()

    private val _selectedDebtDirection = MutableStateFlow(DebtDirection.OWED_TO_ME)
    val selectedDebtDirection: StateFlow<DebtDirection> = _selectedDebtDirection.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val attemptedAutoPostKeys = mutableSetOf<String>()
    private val _optimisticChallenge = MutableStateFlow<SavingsChallengeRecord?>(null)

    private val remoteChallenge: StateFlow<SavingsChallengeRecord> =
        repository.observeSavingsChallenge(currentUserId)
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing savings challenge", fe ?: error)
                emit(SavingsChallengeRecord(userId = currentUserId))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = SavingsChallengeRecord(userId = currentUserId)
            )

    val savingsChallenge: StateFlow<SavingsChallengeRecord> =
        combine(remoteChallenge, _optimisticChallenge) { remote, optimistic ->
            optimistic ?: remote
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SavingsChallengeRecord(userId = currentUserId)
        )

    val scheduledBills: StateFlow<List<ScheduledBillRecord>> =
        repository.observeScheduledBills(currentUserId)
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing scheduled bills", fe ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val debts: StateFlow<List<DebtRecord>> =
        repository.observeDebts(currentUserId)
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing debts", fe ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    init {
        // Automatically post any active scheduled bills whose due day arrived this month
        viewModelScope.launch {
            scheduledBills.collect { bills ->
                checkAndAutoPostDueBills(bills)
            }
        }
    }

    private fun checkAndAutoPostDueBills(bills: List<ScheduledBillRecord>) {
        if (bills.isEmpty()) return
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val monthKey = FinanceFormatter.currentMonthPrefix(cal.timeInMillis)

        bills.forEach { bill ->
            val guardKey = "${bill.id}_$monthKey"
            if (
                bill.active &&
                bill.id.isNotBlank() &&
                !bill.isPostedForMonth(monthKey) &&
                today >= bill.effectiveDueDay(year, month) &&
                attemptedAutoPostKeys.add(guardKey)
            ) {
                viewModelScope.launch {
                    val res = repository.postScheduledBillAtomically(
                        userId = currentUserId,
                        bill = bill,
                        monthKey = monthKey,
                        autoLabel = true,
                    )
                    if (res.isSuccess) {
                        _events.tryEmit("Cobro programado registrado: ${bill.title}")
                    } else {
                        attemptedAutoPostKeys.remove(guardKey)
                    }
                }
            }
        }
    }

    fun selectSection(section: MoreSection) {
        _selectedSection.value = section
    }

    fun selectDebtDirection(direction: DebtDirection) {
        _selectedDebtDirection.value = direction
    }

    // --- Savings Challenge actions ---

    fun toggleEnvelopeCell(cellIndex: Int) {
        val current = _optimisticChallenge.value ?: savingsChallenge.value
        val tier = current.parsedTier
        val multiplier = current.multiplierInt
        if (cellIndex !in tier.cellUnits.indices) return
        val set = current.completedIndexSet.toMutableSet()
        val added = if (set.contains(cellIndex)) {
            set.remove(cellIndex)
            false
        } else {
            set.add(cellIndex)
            true
        }
        val sortedCells = set.sorted()
        val newTotal = sortedCells.sumOf { tier.cellAmountCents(it, multiplier) }
        _optimisticChallenge.value = current.copy(
            completedCells = sortedCells.map { it.toLong() },
            savedTotalCents = newTotal
        )
        viewModelScope.launch {
            val res = repository.saveSavingsChallenge(currentUserId, tier, multiplier, sortedCells)
            res.fold(
                onSuccess = {
                    if (added) {
                        _events.tryEmit("¡Sobre #${cellIndex + 1} guardado! Sigue así")
                    }
                    // Clear override only if no newer tap modified it
                    if (_optimisticChallenge.value?.completedCells == sortedCells.map { it.toLong() }) {
                        _optimisticChallenge.value = null
                    }
                },
                onFailure = { error ->
                    _optimisticChallenge.value = null
                    _events.tryEmit(error.localizedMessage ?: "No se pudo guardar el sobre")
                }
            )
        }
    }

    fun updateChallengeConfig(tier: SavingsChallengeTier, multiplier: Int, resetProgress: Boolean) {
        val current = _optimisticChallenge.value ?: savingsChallenge.value
        val nextCells = if (resetProgress) emptyList() else current.completedIndexSet.filter { it in tier.cellUnits.indices }.sorted()
        val newTotal = nextCells.sumOf { tier.cellAmountCents(it, multiplier) }
        _optimisticChallenge.value = current.copy(
            tier = tier.name,
            scaleMultiplier = multiplier.toLong(),
            completedCells = nextCells.map { it.toLong() },
            savedTotalCents = newTotal
        )
        viewModelScope.launch {
            val res = repository.saveSavingsChallenge(currentUserId, tier, multiplier, nextCells)
            res.fold(
                onSuccess = {
                    _events.tryEmit(if (resetProgress) "Reto reiniciado" else "Plan de ahorro actualizado")
                    if (
                        _optimisticChallenge.value?.tier == tier.name &&
                        _optimisticChallenge.value?.scaleMultiplier == multiplier.toLong() &&
                        _optimisticChallenge.value?.completedCells == nextCells.map { it.toLong() }
                    ) {
                        _optimisticChallenge.value = null
                    }
                },
                onFailure = { error ->
                    _optimisticChallenge.value = null
                    _events.tryEmit(error.localizedMessage ?: "No se pudo actualizar el reto")
                }
            )
        }
    }

    // --- Scheduled Bills actions ---

    fun addScheduledBill(
        title: String,
        type: TransactionType,
        amountCents: Long,
        category: TransactionCategory,
        method: PaymentMethod,
        dayOfMonth: Int,
        note: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.addScheduledBill(
                userId = currentUserId,
                title = title,
                type = type,
                amountCents = amountCents,
                category = category,
                paymentMethod = method,
                dayOfMonth = dayOfMonth,
                note = note,
            )
            res.fold(
                onSuccess = {
                    _events.tryEmit("Cobro programado guardado")
                    onDone()
                },
                onFailure = { _events.tryEmit("No se pudo guardar el cobro") }
            )
        }
    }

    fun updateScheduledBill(
        bill: ScheduledBillRecord,
        title: String,
        type: TransactionType,
        amountCents: Long,
        category: TransactionCategory,
        method: PaymentMethod,
        dayOfMonth: Int,
        active: Boolean,
        note: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.updateScheduledBill(
                userId = currentUserId,
                billId = bill.id,
                title = title,
                type = type,
                amountCents = amountCents,
                category = category,
                paymentMethod = method,
                dayOfMonth = dayOfMonth,
                active = active,
                note = note,
            )
            res.fold(
                onSuccess = {
                    _events.tryEmit("Cobro actualizado")
                    onDone()
                },
                onFailure = { _events.tryEmit("No se pudo actualizar") }
            )
        }
    }

    fun toggleBillActive(bill: ScheduledBillRecord) {
        viewModelScope.launch {
            val res = repository.toggleBillActive(currentUserId, bill.id, !bill.active)
            res.fold(
                onSuccess = { _events.tryEmit(if (!bill.active) "Cobro activado" else "Cobro pausado") },
                onFailure = { _events.tryEmit("No se pudo cambiar el estado del cobro") }
            )
        }
    }

    fun registerBillNow(bill: ScheduledBillRecord) {
        val monthKey = FinanceFormatter.currentMonthPrefix()
        viewModelScope.launch {
            val res = repository.postScheduledBillAtomically(
                userId = currentUserId,
                bill = bill,
                monthKey = monthKey,
                autoLabel = false,
            )
            res.fold(
                onSuccess = { _events.tryEmit("Registrado: ${bill.title}") },
                onFailure = { _events.tryEmit("No se pudo registrar el cobro") }
            )
        }
    }

    fun deleteScheduledBill(bill: ScheduledBillRecord) {
        viewModelScope.launch {
            val res = repository.deleteScheduledBill(currentUserId, bill.id)
            res.fold(
                onSuccess = { _events.tryEmit("Cobro eliminado") },
                onFailure = { _events.tryEmit("No se pudo eliminar el cobro") }
            )
        }
    }

    // --- Debts actions ---

    fun addDebt(
        direction: DebtDirection,
        personName: String,
        concept: String,
        totalAmountCents: Long,
        dueDateKey: String,
        method: PaymentMethod,
        note: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.addDebt(
                userId = currentUserId,
                direction = direction,
                personName = personName,
                concept = concept,
                totalAmountCents = totalAmountCents,
                dueDateKey = dueDateKey,
                paymentMethod = method,
                note = note,
            )
            res.fold(
                onSuccess = {
                    _events.tryEmit("Registro agregado")
                    onDone()
                },
                onFailure = { _events.tryEmit("No se pudo guardar el registro") }
            )
        }
    }

    fun recordDebtPayment(
        debt: DebtRecord,
        amountCents: Long,
        label: String,
        recordAsTransaction: Boolean,
        method: PaymentMethod,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.recordDebtPayment(
                userId = currentUserId,
                debt = debt,
                paymentAmountCents = amountCents,
                label = label,
                recordAsTransaction = recordAsTransaction,
                paymentMethod = method,
            )
            res.fold(
                onSuccess = {
                    val settledNow = debt.paidAmountCents + amountCents >= debt.totalAmountCents
                    _events.tryEmit(if (settledNow) "¡Cuenta saldada por completo!" else "Abono registrado")
                    onDone()
                },
                onFailure = { _events.tryEmit("No se pudo registrar el abono") }
            )
        }
    }

    fun deleteDebt(debt: DebtRecord) {
        viewModelScope.launch {
            val res = repository.deleteDebt(currentUserId, debt.id)
            res.fold(
                onSuccess = { _events.tryEmit("Registro eliminado") },
                onFailure = { _events.tryEmit("No se pudo eliminar el registro") }
            )
        }
    }

    private companion object {
        const val TAG = "MoreVM"
    }
}
