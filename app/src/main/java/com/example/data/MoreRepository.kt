package com.example.data

import com.example.model.DebtDirection
import com.example.model.DebtPaymentEntry
import com.example.model.DebtRecord
import com.example.model.FinanceFormatter
import com.example.model.PaymentMethod
import com.example.model.SavingsChallengeRecord
import com.example.model.SavingsChallengeTier
import com.example.model.ScheduledBillRecord
import com.example.model.TransactionCategory
import com.example.model.TransactionType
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
import java.util.concurrent.ConcurrentHashMap

class MoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val challengeDocExists = ConcurrentHashMap<String, Boolean>()

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google.")
        if (expectedUserId != null && expectedUserId != uid) {
            throw IllegalStateException("La sesión cambió; operación cancelada.")
        }
        return uid
    }

    // --- SAVINGS CHALLENGE ---

    fun observeSavingsChallenge(userId: String): Flow<SavingsChallengeRecord> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/savings_challenge/$ACTIVE_CHALLENGE_DOC"
        emitAll(
            db.collection("users").document(uid)
                .collection("savings_challenge").document(ACTIVE_CHALLENGE_DOC)
                .snapshots()
                .map { snapshot ->
                    challengeDocExists[uid] = snapshot.exists()
                    snapshot.toObject(
                        SavingsChallengeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: SavingsChallengeRecord(userId = uid)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSavingsChallenge(
        userId: String,
        tier: SavingsChallengeTier,
        scaleMultiplier: Int,
        completedCells: List<Int>,
    ): Result<Unit> {
        var docPath = "users/$userId/savings_challenge/$ACTIVE_CHALLENGE_DOC"
        return try {
            val uid = requireUserId(userId)
            val safeMultiplier = scaleMultiplier.coerceIn(1, 50)
            val validMultiplier = listOf(1, 2, 5, 10, 20, 50).firstOrNull { it == safeMultiplier } ?: 5
            val uniqueCells = completedCells.distinct().filter { it in tier.cellUnits.indices }.sorted().take(50)
            val savedTotalCents = uniqueCells.sumOf { tier.cellAmountCents(it, validMultiplier) }
                .coerceIn(0L, FinanceRepository.MAX_AMOUNT_CENTS)

            val docRef = db.collection("users").document(uid)
                .collection("savings_challenge").document(ACTIVE_CHALLENGE_DOC)
            docPath = docRef.path

            val updateMap = mapOf(
                "tier" to tier.name,
                "scaleMultiplier" to validMultiplier.toLong(),
                "completedCells" to uniqueCells.map { it.toLong() },
                "savedTotalCents" to savedTotalCents,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val createMap = mapOf(
                "userId" to uid,
                "tier" to tier.name,
                "scaleMultiplier" to validMultiplier.toLong(),
                "completedCells" to uniqueCells.map { it.toLong() },
                "savedTotalCents" to savedTotalCents,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val knownExists = challengeDocExists[uid] ?: docRef.get().await().exists().also {
                challengeDocExists[uid] = it
            }

            if (knownExists) {
                try {
                    docRef.update(updateMap).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(createMap).await()
                        challengeDocExists[uid] = true
                    } else {
                        throw e
                    }
                }
            } else {
                docRef.set(createMap).await()
                challengeDocExists[uid] = true
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- SCHEDULED BILLS ---

    fun observeScheduledBills(userId: String): Flow<List<ScheduledBillRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/scheduled_bills"
        emitAll(
            db.collection("users").document(uid).collection("scheduled_bills")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ScheduledBillRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.dueDayInt }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addScheduledBill(
        userId: String,
        title: String,
        type: TransactionType,
        amountCents: Long,
        category: TransactionCategory,
        paymentMethod: PaymentMethod,
        dayOfMonth: Int,
        note: String,
    ): Result<String> {
        var docPath = "users/$userId/scheduled_bills"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "Ingresa un nombre para el cobro." }
            require(amountCents in 1L..FinanceRepository.MAX_AMOUNT_CENTS) { "Monto inválido." }
            val safeDay = dayOfMonth.coerceIn(1, 31)

            val docRef = db.collection("users").document(uid).collection("scheduled_bills").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "type" to type.name,
                    "amountCents" to amountCents,
                    "category" to category.name,
                    "paymentMethod" to paymentMethod.name,
                    "dayOfMonth" to safeDay.toLong(),
                    "active" to true,
                    "note" to note.trim().take(200),
                    "lastPostedMonthKey" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateScheduledBill(
        userId: String,
        billId: String,
        title: String,
        type: TransactionType,
        amountCents: Long,
        category: TransactionCategory,
        paymentMethod: PaymentMethod,
        dayOfMonth: Int,
        active: Boolean,
        note: String,
    ): Result<Unit> {
        var docPath = "users/$userId/scheduled_bills/$billId"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(60)
            require(billId.isNotBlank() && cleanTitle.isNotEmpty()) { "Datos inválidos." }
            require(amountCents in 1L..FinanceRepository.MAX_AMOUNT_CENTS) { "Monto inválido." }
            val docRef = db.collection("users").document(uid).collection("scheduled_bills").document(billId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "type" to type.name,
                    "amountCents" to amountCents,
                    "category" to category.name,
                    "paymentMethod" to paymentMethod.name,
                    "dayOfMonth" to dayOfMonth.coerceIn(1, 31).toLong(),
                    "active" to active,
                    "note" to note.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBillActive(userId: String, billId: String, active: Boolean): Result<Unit> {
        var docPath = "users/$userId/scheduled_bills/$billId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("scheduled_bills").document(billId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically creates the recurring movement AND stamps lastPostedMonthKey so it
     * is never duplicated within the same calendar month.
     */
    suspend fun postScheduledBillAtomically(
        userId: String,
        bill: ScheduledBillRecord,
        monthKey: String,
        autoLabel: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/scheduled_bills/${bill.id}"
        return try {
            val uid = requireUserId(userId)
            require(bill.id.isNotBlank()) { "Cobro inválido." }
            val nowMs = System.currentTimeMillis()
            val prefix = if (autoLabel) "[Auto] " else ""
            val txNote = buildString {
                append(prefix)
                append(bill.title)
                if (bill.note.isNotBlank()) {
                    append(" · ")
                    append(bill.note)
                }
            }.take(FinanceRepository.MAX_NOTE_LENGTH)

            val txRef = db.collection("users").document(uid).collection("transactions").document()
            val billRef = db.collection("users").document(uid).collection("scheduled_bills").document(bill.id)
            docPath = billRef.path

            val batch = db.batch()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to bill.parsedType.name,
                    "amountCents" to bill.amountCents,
                    "category" to bill.parsedCategory.name,
                    "paymentMethod" to bill.parsedMethod.name,
                    "note" to txNote,
                    "pendingPaid" to false,
                    "dateKey" to FinanceFormatter.todayKey(nowMs),
                    "timeLabel" to FinanceFormatter.timeLabel(nowMs),
                    "entryEpochMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                billRef,
                mapOf(
                    "lastPostedMonthKey" to monthKey,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteScheduledBill(userId: String, billId: String): Result<Unit> {
        var docPath = "users/$userId/scheduled_bills/$billId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("scheduled_bills").document(billId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- DEBTS & LOANS ---

    fun observeDebts(userId: String): Flow<List<DebtRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/debts"
        emitAll(
            db.collection("users").document(uid).collection("debts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DebtRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<DebtRecord> { it.settled }
                            .thenBy { if (it.dueDateKey.isBlank()) "9999-99-99" else it.dueDateKey }
                            .thenByDescending { it.remainingCents }
                    )
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addDebt(
        userId: String,
        direction: DebtDirection,
        personName: String,
        concept: String,
        totalAmountCents: Long,
        dueDateKey: String,
        paymentMethod: PaymentMethod,
        note: String,
    ): Result<String> {
        var docPath = "users/$userId/debts"
        return try {
            val uid = requireUserId(userId)
            val cleanName = personName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Ingresa el nombre de la persona o entidad." }
            require(totalAmountCents in 1L..FinanceRepository.MAX_AMOUNT_CENTS) { "Monto inválido." }

            val docRef = db.collection("users").document(uid).collection("debts").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "direction" to direction.name,
                    "personName" to cleanName,
                    "concept" to concept.trim().take(100),
                    "totalAmountCents" to totalAmountCents,
                    "paidAmountCents" to 0L,
                    "dueDateKey" to dueDateKey.trim().take(10),
                    "createdDateKey" to FinanceFormatter.todayKey(),
                    "paymentMethod" to paymentMethod.name,
                    "note" to note.trim().take(200),
                    "settled" to false,
                    "paymentHistory" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordDebtPayment(
        userId: String,
        debt: DebtRecord,
        paymentAmountCents: Long,
        label: String,
        recordAsTransaction: Boolean,
        paymentMethod: PaymentMethod,
    ): Result<Unit> {
        var docPath = "users/$userId/debts/${debt.id}"
        return try {
            val uid = requireUserId(userId)
            require(debt.id.isNotBlank()) { "Deuda inválida." }
            val safePay = paymentAmountCents.coerceIn(1L, debt.remainingCents.coerceAtLeast(1L))
            val newPaid = (debt.paidAmountCents + safePay).coerceAtMost(debt.totalAmountCents)
            val isNowSettled = newPaid >= debt.totalAmountCents
            val todayKey = FinanceFormatter.todayKey()
            val entry = DebtPaymentEntry(dateKey = todayKey, amountCents = safePay, label = label).encode()
            val updatedHistory = (debt.paymentHistory + entry).takeLast(50)

            val debtRef = db.collection("users").document(uid).collection("debts").document(debt.id)
            docPath = debtRef.path

            val batch = db.batch()
            batch.update(
                debtRef,
                mapOf(
                    "paidAmountCents" to newPaid,
                    "settled" to isNowSettled,
                    "paymentHistory" to updatedHistory,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (recordAsTransaction) {
                val nowMs = System.currentTimeMillis()
                val txRef = db.collection("users").document(uid).collection("transactions").document()
                val txType = if (debt.parsedDirection == DebtDirection.OWED_TO_ME) TransactionType.INCOME else TransactionType.EXPENSE
                val txCat = if (debt.parsedDirection == DebtDirection.OWED_TO_ME) TransactionCategory.OTRO_INGRESO else TransactionCategory.PAGOS_PENDIENTES
                val txNote = "${label}: ${debt.personName}${if (debt.concept.isNotBlank()) " · ${debt.concept}" else ""}".take(200)
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to txType.name,
                        "amountCents" to safePay,
                        "category" to txCat.name,
                        "paymentMethod" to paymentMethod.name,
                        "note" to txNote,
                        "pendingPaid" to isNowSettled,
                        "dateKey" to todayKey,
                        "timeLabel" to FinanceFormatter.timeLabel(nowMs),
                        "entryEpochMs" to nowMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDebt(userId: String, debtId: String): Result<Unit> {
        var docPath = "users/$userId/debts/$debtId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("debts").document(debtId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val ACTIVE_CHALLENGE_DOC = "active"
    }
}
