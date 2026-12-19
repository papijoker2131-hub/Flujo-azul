package com.example.domain

import com.example.model.FinanceFormatter
import com.example.model.FinancialInsight
import com.example.model.InsightSeverity
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UserBudgetSettings

object FinancialAdvisor {

    fun generateInsights(
        transactions: List<TransactionRecord>,
        settings: UserBudgetSettings,
    ): List<FinancialInsight> {
        val symbol = settings.currencySymbol.ifBlank { "$" }
        val insights = mutableListOf<FinancialInsight>()

        val totalIncome = transactions.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amountCents }
        val totalExpense = transactions.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountCents }
        val netBalance = totalIncome - totalExpense

        if (transactions.isEmpty()) {
            return listOf(
                FinancialInsight(
                    id = "welcome_rule",
                    title = "Regla 50 / 30 / 20",
                    message = "Destina 50% de tus ingresos a necesidades (casa, comida), 30% a deseos (entretenimiento) y al menos 20% a ahorro o fondo de imprevistos.",
                    actionHint = "Registra tu primer ingreso para comenzar",
                    severity = InsightSeverity.TIP
                ),
                FinancialInsight(
                    id = "welcome_buffer",
                    title = "Crea un fondo de tranquilidad",
                    message = "Aparta una cantidad fija cada vez que recibas dinero, aunque sea pequeña. La constancia supera a los montos altos ocasionales.",
                    actionHint = "Define tu meta mensual en Preferencias",
                    severity = InsightSeverity.POSITIVE
                ),
                FinancialInsight(
                    id = "welcome_daily",
                    title = "Anota gastos al instante",
                    message = "Los gastos hormiga (cafés, apps, envíos) suelen sumar entre 10% y 15% del mes cuando no se registran el mismo día.",
                    actionHint = "Usa las burbujas de inicio en 5 segundos",
                    severity = InsightSeverity.TIP
                )
            )
        }

        // 1. Savings rate evaluation
        if (totalIncome > 0L) {
            val savingsRate = ((netBalance.toDouble() / totalIncome.toDouble()) * 100.0).toInt()
            when {
                savingsRate >= 20 -> insights.add(
                    FinancialInsight(
                        id = "savings_great",
                        title = "¡Excelente ritmo de ahorro ($savingsRate%)!",
                        message = "Estás guardando ${FinanceFormatter.formatMoney(netBalance, symbol)} de tus ingresos en este periodo, cumpliendo o superando el objetivo saludable del 20%.",
                        actionHint = "Considera mover el excedente a un fondo de reserva",
                        severity = InsightSeverity.POSITIVE
                    )
                )
                savingsRate in 1..19 -> insights.add(
                    FinancialInsight(
                        id = "savings_ok",
                        title = "Ahorro positivo del $savingsRate%",
                        message = "Vas por buen camino con ${FinanceFormatter.formatMoney(netBalance, symbol)} a favor. Recortar solo un 5% en gastos variables te acercará al 20%.",
                        actionHint = "Automatiza un pequeño apartado apenas recibas ingresos",
                        severity = InsightSeverity.TIP
                    )
                )
                else -> insights.add(
                    FinancialInsight(
                        id = "savings_deficit",
                        title = "Gastos superan tus ingresos",
                        message = "En este periodo hay una diferencia de ${FinanceFormatter.formatMoney(netBalance, symbol)}. Conviene pausar compras no esenciales esta semana.",
                        actionHint = "Revisa tus mayores categorías en la gráfica superior",
                        severity = InsightSeverity.WARNING
                    )
                )
            }
        } else if (totalExpense > 0L) {
            insights.add(
                FinancialInsight(
                    id = "missing_income",
                    title = "Aún no registras ingresos en este periodo",
                    message = "Llevas ${FinanceFormatter.formatMoney(totalExpense, symbol)} en gastos. Registrar tus ingresos permite calcular tu tasa de ahorro real.",
                    actionHint = "Toca la pestaña Registrar y elige Ingreso",
                    severity = InsightSeverity.TIP
                )
            )
        }

        // 2. Budget progress alert if configured
        if (settings.monthlyBudgetCents > 0L && totalExpense > 0L) {
            val pct = ((totalExpense.toDouble() / settings.monthlyBudgetCents.toDouble()) * 100.0).toInt()
            if (pct >= 100) {
                insights.add(
                    FinancialInsight(
                        id = "budget_exceeded",
                        title = "Presupuesto superado ($pct%)",
                        message = "Has superado tu límite de ${FinanceFormatter.formatMoney(settings.monthlyBudgetCents, symbol)} en ${FinanceFormatter.formatMoney(totalExpense - settings.monthlyBudgetCents, symbol)}.",
                        actionHint = "Prioriza solo gastos indispensables hasta cerrar mes",
                        severity = InsightSeverity.WARNING
                    )
                )
            } else if (pct >= 80) {
                val left = settings.monthlyBudgetCents - totalExpense
                insights.add(
                    FinancialInsight(
                        id = "budget_near",
                        title = "Cerca de tu presupuesto ($pct%)",
                        message = "Te quedan ${FinanceFormatter.formatMoney(left, symbol)} disponibles dentro de tu meta de gasto.",
                        actionHint = "Distribuye el saldo restante entre los días que faltan",
                        severity = InsightSeverity.TIP
                    )
                )
            }
        }

        // 3. Pending payments reminder
        val unpaidPending = transactions.filter {
            it.parsedCategory == TransactionCategory.PAGOS_PENDIENTES && !it.pendingPaid
        }
        if (unpaidPending.isNotEmpty()) {
            val pendingTotal = unpaidPending.sumOf { it.amountCents }
            insights.add(
                FinancialInsight(
                    id = "pending_alert",
                    title = "${unpaidPending.size} pago(s) pendiente(s)",
                    message = "Tienes ${FinanceFormatter.formatMoney(pendingTotal, symbol)} por liquidar. Pagar a tiempo evita recargos e intereses innecesarios.",
                    actionHint = "Márcalos como pagados en Movimientos al liquidarlos",
                    severity = InsightSeverity.WARNING
                )
            )
        }

        // 4. Top expense category tailored advice
        if (totalExpense > 0L) {
            val topCatEntry = transactions
                .filter { it.parsedType == TransactionType.EXPENSE }
                .groupBy { it.parsedCategory }
                .mapValues { (_, list) -> list.sumOf { it.amountCents } }
                .maxByOrNull { it.value }

            if (topCatEntry != null) {
                val share = ((topCatEntry.value.toDouble() / totalExpense.toDouble()) * 100.0).toInt()
                val tip = when (topCatEntry.key) {
                    TransactionCategory.COMIDA ->
                        "Planificar comidas semanales y llevar almuerzo 2 días puede reducir este gasto entre 15% y 25%."
                    TransactionCategory.CASA ->
                        "Revisa tarifas de internet, luz y suscripciones del hogar; renegociar un plan al año genera ahorro fijo."
                    TransactionCategory.ENTRETENIMIENTO ->
                        "Alterna salidas pagadas con planes gratuitos y revisa suscripciones activas que casi no uses."
                    TransactionCategory.PAGOS_PENDIENTES ->
                        "Prioriza saldar primero la deuda más pequeña o la de mayor interés para liberar flujo rápido."
                    TransactionCategory.IMPREVISTOS ->
                        "Destinar 5% de cada ingreso a un mini fondo de emergencia amortigua estos golpes sin endeudarte."
                    else ->
                        "Identifica los dos movimientos más altos de esta categoría para detectar oportunidades de mejora."
                }
                insights.add(
                    FinancialInsight(
                        id = "top_cat_${topCatEntry.key.name}",
                        title = "Mayor gasto: ${topCatEntry.key.label} ($share%)",
                        message = "Suma ${FinanceFormatter.formatMoney(topCatEntry.value, symbol)}. $tip",
                        actionHint = "Reducir 10% ahorraría ${FinanceFormatter.formatMoney(topCatEntry.value / 10L, symbol)}",
                        severity = if (share >= 45) InsightSeverity.WARNING else InsightSeverity.TIP
                    )
                )
            }
        }

        // 5. Payment method behavioral advice
        if (totalExpense > 0L) {
            val cardTotal = transactions
                .filter { it.parsedType == TransactionType.EXPENSE && it.parsedMethod == PaymentMethod.TARJETA }
                .sumOf { it.amountCents }
            val cardPct = ((cardTotal.toDouble() / totalExpense.toDouble()) * 100.0).toInt()
            if (cardPct >= 65) {
                insights.add(
                    FinancialInsight(
                        id = "card_heavy",
                        title = "Alto uso de tarjeta ($cardPct%)",
                        message = "Pagar con tarjeta reduce la percepción del gasto inmediato. Establecer un tope semanal ayuda a mantener el control.",
                        actionHint = "Prueba efectivo para pequeños gastos diarios",
                        severity = InsightSeverity.TIP
                    )
                )
            }
        }

        return insights.take(5)
    }
}
