package com.example.data

import android.content.Context
import com.example.R
import com.example.model.FinanceFormatter
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UserBudgetSettings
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

class FinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para guardar tus datos.")
        if (expectedUserId != null && expectedUserId != uid) {
            throw IllegalStateException("La sesión cambió; operación cancelada por seguridad.")
        }
        return uid
    }

    fun observeTransactions(userId: String): Flow<List<TransactionRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TransactionRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<TransactionRecord> { it.entryEpochMs }
                            .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    )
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

    fun observeSettings(userId: String): Flow<UserBudgetSettings> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/settings/$SETTINGS_DOC_ID"
        emitAll(
            db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserBudgetSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserBudgetSettings(userId = uid)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addTransaction(
        userId: String,
        type: TransactionType,
        amountCents: Long,
        category: TransactionCategory,
        paymentMethod: PaymentMethod,
        note: String,
        epochMs: Long = System.currentTimeMillis(),
    ): Result<String> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            require(amountCents in 1L..MAX_AMOUNT_CENTS) {
                "El monto debe ser mayor a 0."
            }
            val cleanNote = note.trim().take(MAX_NOTE_LENGTH)
            val safeEpoch = epochMs.coerceIn(1L, MAX_EPOCH_MS)
            val dateKey = FinanceFormatter.todayKey(safeEpoch)
            val timeLabel = FinanceFormatter.timeLabel(safeEpoch)

            val docRef = db.collection("users").document(uid)
                .collection("transactions").document()
            docPath = docRef.path

            // Strict parity with firestore.rules (NO @DocumentId `id` key written)
            val payload = mapOf(
                "userId" to uid,
                "type" to type.name,
                "amountCents" to amountCents,
                "category" to category.name,
                "paymentMethod" to paymentMethod.name,
                "note" to cleanNote,
                "pendingPaid" to false,
                "dateKey" to dateKey,
                "timeLabel" to timeLabel,
                "entryEpochMs" to safeEpoch,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        userId: String,
        transactionId: String,
        type: TransactionType,
        amountCents: Long,
        category: TransactionCategory,
        paymentMethod: PaymentMethod,
        note: String,
        pendingPaid: Boolean,
        dateKey: String,
        timeLabel: String,
        entryEpochMs: Long,
    ): Result<Unit> {
        var docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "ID de movimiento inválido." }
            require(amountCents in 1L..MAX_AMOUNT_CENTS) { "El monto debe ser mayor a 0." }
            val cleanNote = note.trim().take(MAX_NOTE_LENGTH)

            val docRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            docPath = docRef.path

            // Partial update preserving immutable userId & createdAt
            val updates = mapOf(
                "type" to type.name,
                "amountCents" to amountCents,
                "category" to category.name,
                "paymentMethod" to paymentMethod.name,
                "note" to cleanNote,
                "pendingPaid" to pendingPaid,
                "dateKey" to dateKey,
                "timeLabel" to timeLabel,
                "entryEpochMs" to entryEpochMs.coerceIn(1L, MAX_EPOCH_MS),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePendingPaid(
        userId: String,
        transactionId: String,
        paid: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "ID de movimiento inválido." }
            val docRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pendingPaid" to paid,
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

    suspend fun deleteTransaction(
        userId: String,
        transactionId: String,
    ): Result<Unit> {
        var docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "ID de movimiento inválido." }
            val docRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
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

    suspend fun saveSettings(
        userId: String,
        monthlyBudgetCents: Long,
        monthlySavingsGoalCents: Long,
        currencySymbol: String,
    ): Result<Unit> {
        var docPath = "users/$userId/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId(userId)
            val safeBudget = monthlyBudgetCents.coerceIn(0L, MAX_AMOUNT_CENTS)
            val safeGoal = monthlySavingsGoalCents.coerceIn(0L, MAX_AMOUNT_CENTS)
            val safeSymbol = currencySymbol.trim().ifEmpty { "$" }.take(6)

            val docRef = db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "monthlyBudgetCents" to safeBudget,
                        "monthlySavingsGoalCents" to safeGoal,
                        "currencySymbol" to safeSymbol,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "monthlyBudgetCents" to safeBudget,
                        "monthlySavingsGoalCents" to safeGoal,
                        "currencySymbol" to safeSymbol,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val SETTINGS_DOC_ID = "preferences"
        const val MAX_AMOUNT_CENTS = 99_999_999_999L
        const val MAX_NOTE_LENGTH = 200
        const val MAX_EPOCH_MS = 4_102_444_800_000L
    }
}
