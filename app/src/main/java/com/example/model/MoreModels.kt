package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.min

enum class MoreSection(val label: String) {
    SAVINGS("Ahorro"),
    BILLS("Cobros"),
    DEBTS("Deudas"),
}

enum class SavingsChallengeTier(
    val label: String,
    val subtitle: String,
    val cellUnits: List<Int>,
) {
    SUAVE(
        label = "Suave",
        subtitle = "30 sobres ligeros",
        // Gentle mixed pattern: mostly small numbers so it never hurts the wallet
        cellUnits = listOf(
            1, 2, 1, 3, 2, 4,
            1, 5, 2, 3, 1, 4,
            6, 2, 3, 5, 1, 4,
            7, 2, 3, 5, 8, 2,
            4, 6, 3, 9, 5, 10
        )
    ),
    EQUILIBRADO(
        label = "Equilibrado",
        subtitle = "30 sobres constantes",
        cellUnits = List(30) { it + 1 }
    ),
    META_ALTA(
        label = "Meta alta",
        subtitle = "50 sobres flexibles",
        cellUnits = List(50) { ((it % 25) + 1) * if (it < 25) 1 else 2 }
    );

    fun cellAmountCents(index: Int, multiplier: Int): Long {
        val unit = cellUnits.getOrElse(index) { 1 }
        return unit.toLong() * multiplier.toLong() * 100L
    }

    fun totalGoalCents(multiplier: Int): Long =
        cellUnits.sumOf { it.toLong() } * multiplier.toLong() * 100L

    companion object {
        fun fromRaw(raw: String): SavingsChallengeTier =
            entries.firstOrNull { it.name == raw } ?: SUAVE
    }
}

@Keep
@IgnoreExtraProperties
data class SavingsChallengeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tier: String = SavingsChallengeTier.SUAVE.name,
    val scaleMultiplier: Long = 5L,
    val completedCells: List<Long> = emptyList(),
    val savedTotalCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedTier: SavingsChallengeTier get() = SavingsChallengeTier.fromRaw(tier)
    val multiplierInt: Int get() = scaleMultiplier.toInt().coerceIn(1, 50)
    val completedIndexSet: Set<Int> get() = completedCells.map { it.toInt() }.toSet()
}

data class SavingsLesson(
    val id: String,
    val badge: String,
    val title: String,
    val summary: String,
    val howToSteps: List<String>,
    val pocketTip: String,
)

object SavingsAcademy {
    val lessons: List<SavingsLesson> = listOf(
        SavingsLesson(
            id = "sobres_flexibles",
            badge = "Activo en esta app",
            title = "Cuadrícula de Sobres Flexibles",
            summary = "El método más amigable para empezar sin ahogar tu presupuesto: cada semana o cuando tengas un extra, eliges un sobre pequeño, lo guardas y lo tachas.",
            howToSteps = listOf(
                "Escoge una escala cómoda (x1, x5 o x10) según tu bolsillo.",
                "En semanas ajustadas elige los sobres más pequeños ($1 o $2); en semanas buenas, uno mediano.",
                "Usa el botón de dado para hacerlo divertido y no pensarlo demasiado."
            ),
            pocketTip = "Visualizar cómo se llenan los cuadros libera motivación real sin sentir restricciones."
        ),
        SavingsLesson(
            id = "52_semanas_inverso",
            badge = "Ideal todo el año",
            title = "Reto Inverso de 52 Semanas",
            summary = "Al revés del reto clásico: empiezas con un monto más alto cuando estás motivado y bajas poco a poco hasta llegar a cantidades mínimas en diciembre.",
            howToSteps = listOf(
                "Semana 1 ahorras la cantidad mayor y cada semana restas una unidad.",
                "Cuando llegan fechas con muchos gastos, tu cuota ya es casi simbólica.",
                "Puedes hacerlo con moneda pequeña o billetes bajos."
            ),
            pocketTip = "Asegura tu constancia durante las épocas más caras del año."
        ),
        SavingsLesson(
            id = "billete_invisible",
            badge = "Sin esfuerzo",
            title = "El Truco del Billete Invisible",
            summary = "Elige una denominación fija (ej. billetes de $20 o $5) y cada vez que llegue a tus manos como cambio, guárdalo sin gastarlo.",
            howToSteps = listOf(
                "Solo aplica cuando pagas en efectivo y recibes cambio.",
                "Coloca esos billetes en un sobre o cuenta separada fuera de la cartera.",
                "Dos billetes por semana se convierten en un colchón sorprendente al año."
            ),
            pocketTip = "Nunca sientes una obligación fija porque depende de tu flujo natural."
        ),
        SavingsLesson(
            id = "pagate_primero",
            badge = "Nivel experto",
            title = "Págate a Ti Primero (Regla 1% +)",
            summary = "En lugar de ahorrar 'lo que sobre' al final del mes, aparta una fracción pequeña apenas recibes dinero. Sube 1% cada trimestre.",
            howToSteps = listOf(
                "Define un porcentaje tan cómodo que casi no lo notes (incluso 3% o 5%).",
                "Usa un cobro programado tipo 'Ahorro automático' en la sección Cobros.",
                "Cuando te acostumbres, súbelo un 1% sin sacrificar tu estilo de vida."
            ),
            pocketTip = "Lo que no ves en tu saldo disponible, no te tientas a gastarlo."
        ),
        SavingsLesson(
            id = "regla_48h",
            badge = "Frena impulsos",
            title = "Regla de las 48 Horas",
            summary = "Antes de hacer una compra no esencial, espera dos días completos. Si después ya no la necesitas, transfiere la mitad a tus sobres.",
            howToSteps = listOf(
                "Anota el artículo y su precio cuando te entre la tentación.",
                "Pregúntate a las 48 h: ¿lo usaré al menos 10 veces este año?",
                "Cada compra evitada marca un sobre de tu cuadrícula."
            ),
            pocketTip = "Transforma el deseo impulsivo en una victoria financiera instantánea."
        ),
    )
}

@Keep
@IgnoreExtraProperties
data class ScheduledBillRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val amountCents: Long = 0L,
    val category: String = TransactionCategory.CASA.name,
    val paymentMethod: String = PaymentMethod.TRANSFERENCIA.name,
    val dayOfMonth: Long = 1L,
    val active: Boolean = true,
    val note: String = "",
    val lastPostedMonthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: TransactionType get() = TransactionType.fromRaw(type)
    val parsedCategory: TransactionCategory get() = TransactionCategory.fromRaw(category)
    val parsedMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val dueDayInt: Int get() = dayOfMonth.toInt().coerceIn(1, 31)

    fun effectiveDueDay(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return min(dueDayInt, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
    }

    fun isPostedForMonth(monthKey: String): Boolean = lastPostedMonthKey == monthKey

    fun daysUntilDueFromToday(): Int {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH)
        val today = now.get(Calendar.DAY_OF_MONTH)
        val currentMonthKey = String.format(Locale.US, "%04d-%02d", year, month + 1)
        val thisMonthDue = effectiveDueDay(year, month)

        return if (!isPostedForMonth(currentMonthKey) && today <= thisMonthDue) {
            thisMonthDue - today
        } else {
            val next = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, 1)
            }
            val nextDue = effectiveDueDay(next.get(Calendar.YEAR), next.get(Calendar.MONTH))
            next.set(Calendar.DAY_OF_MONTH, nextDue)
            val diffMs = next.timeInMillis - now.timeInMillis
            (diffMs / 86_400_000L).toInt().coerceAtLeast(1)
        }
    }
}

enum class DebtDirection(val label: String, val shortLabel: String) {
    OWED_TO_ME("Me deben", "Por cobrar"),
    I_OWE("Yo debo", "Por pagar");

    companion object {
        fun fromRaw(raw: String): DebtDirection =
            entries.firstOrNull { it.name == raw } ?: OWED_TO_ME
    }
}

data class DebtPaymentEntry(
    val dateKey: String,
    val amountCents: Long,
    val label: String,
) {
    fun encode(): String = "$dateKey|$amountCents|${label.replace("|", " ").take(40)}"

    companion object {
        fun decode(raw: String): DebtPaymentEntry? {
            val parts = raw.split("|")
            if (parts.size < 2) return null
            val amount = parts[1].toLongOrNull() ?: return null
            val label = parts.getOrNull(2).orEmpty().ifBlank { "Abono" }
            return DebtPaymentEntry(dateKey = parts[0], amountCents = amount, label = label)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class DebtRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val direction: String = DebtDirection.OWED_TO_ME.name,
    val personName: String = "",
    val concept: String = "",
    val totalAmountCents: Long = 0L,
    val paidAmountCents: Long = 0L,
    val dueDateKey: String = "",
    val createdDateKey: String = "",
    val paymentMethod: String = PaymentMethod.TRANSFERENCIA.name,
    val note: String = "",
    val settled: Boolean = false,
    val paymentHistory: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedDirection: DebtDirection get() = DebtDirection.fromRaw(direction)
    val parsedMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val remainingCents: Long get() = (totalAmountCents - paidAmountCents).coerceAtLeast(0L)
    val progressFraction: Float
        get() = if (totalAmountCents <= 0L) 0f
        else (paidAmountCents.toFloat() / totalAmountCents.toFloat()).coerceIn(0f, 1f)
    val parsedHistory: List<DebtPaymentEntry>
        get() = paymentHistory.mapNotNull { DebtPaymentEntry.decode(it) }.reversed()

    val isOverdue: Boolean
        get() {
            if (settled || dueDateKey.isBlank()) return false
            return dueDateKey < FinanceFormatter.todayKey()
        }

    fun dueCountdownLabel(): String {
        if (settled) return "Saldada"
        if (dueDateKey.isBlank()) return "Sin fecha límite"
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val due = fmt.parse(dueDateKey) ?: return dueDateKey
            val today = fmt.parse(FinanceFormatter.todayKey()) ?: Date()
            val days = ((due.time - today.time) / 86_400_000L).toInt()
            when {
                days < 0 -> "Vencida hace ${-days} día(s)"
                days == 0 -> "Vence hoy"
                days == 1 -> "Vence mañana"
                else -> "En $days días"
            }
        } catch (_: Exception) {
            dueDateKey
        }
    }
}
