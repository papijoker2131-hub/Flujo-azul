package com.example.model

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatCasa
import com.example.ui.theme.CatComida
import com.example.ui.theme.CatEntretenimiento
import com.example.ui.theme.CatFreelance
import com.example.ui.theme.CatImprevistos
import com.example.ui.theme.CatNegocio
import com.example.ui.theme.CatOtroIngreso
import com.example.ui.theme.CatPagosPendientes
import com.example.ui.theme.CatRegalo
import com.example.ui.theme.CatSalario
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TransactionType(val label: String) {
    INCOME("Ingreso"),
    EXPENSE("Gasto");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class TransactionCategory(
    val label: String,
    val shortLabel: String,
    val type: TransactionType,
    val icon: ImageVector,
    val color: Color,
    val description: String,
) {
    // 5 exact expense categories requested by the user
    COMIDA(
        label = "Comida",
        shortLabel = "Comida",
        type = TransactionType.EXPENSE,
        icon = Icons.Rounded.Restaurant,
        color = CatComida,
        description = "Súper, restaurantes, cafés y snacks"
    ),
    CASA(
        label = "Casa",
        shortLabel = "Casa",
        type = TransactionType.EXPENSE,
        icon = Icons.Rounded.Home,
        color = CatCasa,
        description = "Renta, luz, agua, internet y hogar"
    ),
    ENTRETENIMIENTO(
        label = "Entretenimiento",
        shortLabel = "Ocio",
        type = TransactionType.EXPENSE,
        icon = Icons.Rounded.Movie,
        color = CatEntretenimiento,
        description = "Cine, streaming, salidas y hobbies"
    ),
    PAGOS_PENDIENTES(
        label = "Pagos pendientes",
        shortLabel = "Pendientes",
        type = TransactionType.EXPENSE,
        icon = Icons.Rounded.ReceiptLong,
        color = CatPagosPendientes,
        description = "Facturas, cuotas y deudas por liquidar"
    ),
    IMPREVISTOS(
        label = "Imprevistos",
        shortLabel = "Imprevistos",
        type = TransactionType.EXPENSE,
        icon = Icons.Rounded.Bolt,
        color = CatImprevistos,
        description = "Emergencias, salud o gastos sorpresa"
    ),

    // Complementary income categories
    SALARIO(
        label = "Salario",
        shortLabel = "Salario",
        type = TransactionType.INCOME,
        icon = Icons.Rounded.Work,
        color = CatSalario,
        description = "Sueldo mensual, quincena o nómina"
    ),
    NEGOCIO(
        label = "Negocio",
        shortLabel = "Negocio",
        type = TransactionType.INCOME,
        icon = Icons.Rounded.Storefront,
        color = CatNegocio,
        description = "Ventas, ingresos propios o comercio"
    ),
    FREELANCE(
        label = "Freelance",
        shortLabel = "Freelance",
        type = TransactionType.INCOME,
        icon = Icons.Rounded.LaptopMac,
        color = CatFreelance,
        description = "Proyectos, asesorías o trabajos extra"
    ),
    REGALO(
        label = "Regalo / Bono",
        shortLabel = "Bono",
        type = TransactionType.INCOME,
        icon = Icons.Rounded.CardGiftcard,
        color = CatRegalo,
        description = "Bonos, premios, reembolsos o regalos"
    ),
    OTRO_INGRESO(
        label = "Otro ingreso",
        shortLabel = "Otros",
        type = TransactionType.INCOME,
        icon = Icons.Rounded.AccountBalanceWallet,
        color = CatOtroIngreso,
        description = "Cualquier otra entrada de dinero"
    );

    companion object {
        fun forType(type: TransactionType): List<TransactionCategory> =
            entries.filter { it.type == type }

        fun fromRaw(raw: String): TransactionCategory =
            entries.firstOrNull { it.name == raw } ?: COMIDA
    }
}

enum class PaymentMethod(
    val label: String,
    val icon: ImageVector,
    val subtitle: String,
) {
    EFECTIVO(
        label = "Efectivo",
        icon = Icons.Rounded.Payments,
        subtitle = "Billete o moneda física"
    ),
    TARJETA(
        label = "Tarjeta",
        icon = Icons.Rounded.CreditCard,
        subtitle = "Débito o crédito"
    ),
    TRANSFERENCIA(
        label = "Transferencia",
        icon = Icons.Rounded.SwapHoriz,
        subtitle = "Banco o billetera digital"
    );

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: EFECTIVO
    }
}

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val amountCents: Long = 0L,
    val category: String = TransactionCategory.COMIDA.name,
    val paymentMethod: String = PaymentMethod.EFECTIVO.name,
    val note: String = "",
    val pendingPaid: Boolean = false,
    val dateKey: String = "",
    val timeLabel: String = "",
    val entryEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: TransactionType get() = TransactionType.fromRaw(type)
    val parsedCategory: TransactionCategory get() = TransactionCategory.fromRaw(category)
    val parsedMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val amountDouble: Double get() = amountCents / 100.0
}

@Keep
@IgnoreExtraProperties
data class UserBudgetSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthlyBudgetCents: Long = 0L,
    val monthlySavingsGoalCents: Long = 0L,
    val currencySymbol: String = "$",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class DateFilterPreset(val label: String) {
    ALL("Todo"),
    TODAY("Hoy"),
    WEEK("7 días"),
    MONTH("Este mes"),
    CUSTOM("Rango")
}

enum class AnalyticsPeriod(val label: String) {
    WEEK("7 días"),
    MONTH("Este mes"),
    ALL("Todo")
}

enum class InsightSeverity { POSITIVE, TIP, WARNING }

data class FinancialInsight(
    val id: String,
    val title: String,
    val message: String,
    val actionHint: String,
    val severity: InsightSeverity,
)

enum class AppTab(val label: String) {
    REGISTER("Registrar"),
    MOVEMENTS("Movimientos"),
    ANALYTICS("Gráficas"),
    MORE("Más"),
}

object FinanceFormatter {
    private val spanishLocale = Locale("es", "ES")

    fun formatMoney(cents: Long, symbol: String = "$", showPlus: Boolean = false): String {
        val absValue = kotlin.math.abs(cents) / 100.0
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val formatted = nf.format(absValue)
        return when {
            cents < 0 -> "-$symbol$formatted"
            showPlus && cents > 0 -> "+$symbol$formatted"
            else -> "$symbol$formatted"
        }
    }

    fun formatCompactMoney(cents: Long, symbol: String = "$"): String {
        val absValue = kotlin.math.abs(cents) / 100.0
        val sign = if (cents < 0) "-" else ""
        return when {
            absValue >= 1_000_000 -> String.format(Locale.US, "%s%s%.1fM", sign, symbol, absValue / 1_000_000.0)
            absValue >= 1_000 -> String.format(Locale.US, "%s%s%.1fk", sign, symbol, absValue / 1_000.0)
            else -> String.format(Locale.US, "%s%s%.0f", sign, symbol, absValue)
        }
    }

    fun todayKey(epochMs: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(epochMs))

    fun timeLabel(epochMs: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date(epochMs))

    fun displayDateTime(epochMs: Long): String {
        val sdf = SimpleDateFormat("d MMM yyyy · HH:mm", spanishLocale)
        return sdf.format(Date(epochMs))
    }

    fun displayShortDate(dateKey: String): String {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return dateKey
            val today = todayKey()
            val yesterday = todayKey(System.currentTimeMillis() - 86_400_000L)
            when (dateKey) {
                today -> "Hoy · ${SimpleDateFormat("d MMM", spanishLocale).format(parsed)}"
                yesterday -> "Ayer · ${SimpleDateFormat("d MMM", spanishLocale).format(parsed)}"
                else -> SimpleDateFormat("EEE d MMM yyyy", spanishLocale)
                    .format(parsed)
                    .replaceFirstChar { it.uppercase(spanishLocale) }
            }
        } catch (_: Exception) {
            dateKey
        }
    }

    fun dayShortLabel(dateKey: String): String {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return dateKey
            SimpleDateFormat("EEE", spanishLocale).format(parsed)
                .replace(".", "")
                .take(3)
                .replaceFirstChar { it.uppercase(spanishLocale) }
        } catch (_: Exception) {
            dateKey.takeLast(2)
        }
    }

    fun currentMonthPrefix(epochMs: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date(epochMs))

    fun parseAmountToCents(input: String): Long? {
        val cleaned = input.trim().replace(",", ".")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value <= 0.0 || value > 999_999_999.99) return null
        return kotlin.math.round(value * 100.0).toLong()
    }
}
