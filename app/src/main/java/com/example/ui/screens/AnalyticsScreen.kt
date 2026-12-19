package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.FinancialAdvisor
import com.example.model.AnalyticsPeriod
import com.example.model.FinanceFormatter
import com.example.model.FinancialInsight
import com.example.model.InsightSeverity
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UserBudgetSettings
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SapphireDeep
import com.example.ui.theme.SapphirePrimary
import kotlin.math.max

@Composable
fun AnalyticsScreen(
    periodTransactions: List<TransactionRecord>,
    allTransactions: List<TransactionRecord>,
    period: AnalyticsPeriod,
    settings: UserBudgetSettings,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val symbol = settings.currencySymbol.ifBlank { "$" }
    val financeColors = LocalFinanceColors.current

    val totalIncome = remember(periodTransactions) {
        periodTransactions.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amountCents }
    }
    val totalExpense = remember(periodTransactions) {
        periodTransactions.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountCents }
    }
    val net = totalIncome - totalExpense
    val savingsRate = if (totalIncome > 0L) ((net.toDouble() / totalIncome.toDouble()) * 100.0).toInt() else 0

    val expenseByCategory = remember(periodTransactions) {
        periodTransactions
            .filter { it.parsedType == TransactionType.EXPENSE }
            .groupBy { it.parsedCategory }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }
            .entries
            .sortedByDescending { it.value }
    }

    val methodTotals = remember(periodTransactions) {
        PaymentMethod.entries.associateWith { method ->
            periodTransactions.filter { it.parsedType == TransactionType.EXPENSE && it.parsedMethod == method }
                .sumOf { it.amountCents }
        }
    }

    val last7DaysData = remember(allTransactions) {
        val now = System.currentTimeMillis()
        (6 downTo 0).map { daysAgo ->
            val key = FinanceFormatter.todayKey(now - daysAgo * 86_400_000L)
            val inc = allTransactions.filter { it.dateKey == key && it.parsedType == TransactionType.INCOME }
                .sumOf { it.amountCents }
            val exp = allTransactions.filter { it.dateKey == key && it.parsedType == TransactionType.EXPENSE }
                .sumOf { it.amountCents }
            Triple(FinanceFormatter.dayShortLabel(key), inc, exp)
        }
    }

    val insights = remember(periodTransactions, settings) {
        FinancialAdvisor.generateInsights(periodTransactions, settings)
    }

    var selectedSlice by remember { mutableStateOf<TransactionCategory?>(null) }
    var animateTrigger by remember(period, periodTransactions.size) { mutableStateOf(false) }
    LaunchedEffect(period, periodTransactions.size) { animateTrigger = true }

    val animProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "chart_sweep_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Blue Gradient Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(Brush.linearGradient(colors = listOf(SapphireDeep, SapphirePrimary, AzureAccent)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 680.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Gráficas y Consejos",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Entiende tu flujo y mejora tus ahorros",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("analytics_settings_button")) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Preferencias", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Period chips
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnalyticsPeriod.entries.forEach { p ->
                            val selected = p == period
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedSlice = null
                                    onSelectPeriod(p)
                                },
                                label = { Text(p.label, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    labelColor = Color.White,
                                    selectedContainerColor = Color.White,
                                    selectedLabelColor = SapphirePrimary
                                ),
                                border = null,
                                modifier = Modifier.testTag("analytics_period_${p.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Income vs Expense Comparative Bar Card
            item(key = "compare_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ingresos vs Gastos",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = if (net >= 0) financeColors.incomeContainer else financeColors.expenseContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = if (totalIncome > 0) "Ahorro: $savingsRate%"
                                    else FinanceFormatter.formatMoney(net, symbol, showPlus = true),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (net >= 0) financeColors.income else financeColors.expense,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val maxVal = max(max(totalIncome, totalExpense), 1L).toFloat()
                        AnimatedHorizontalBarRow(
                            label = "Ingresos",
                            valueText = FinanceFormatter.formatMoney(totalIncome, symbol),
                            fraction = (totalIncome / maxVal) * animProgress,
                            color = financeColors.income
                        )
                        AnimatedHorizontalBarRow(
                            label = "Gastos",
                            valueText = FinanceFormatter.formatMoney(totalExpense, symbol),
                            fraction = (totalExpense / maxVal) * animProgress,
                            color = financeColors.expense
                        )

                        // Optional budget / goal progress
                        if (settings.monthlyBudgetCents > 0L && period == AnalyticsPeriod.MONTH) {
                            val ratio = (totalExpense.toFloat() / settings.monthlyBudgetCents.toFloat()).coerceIn(0f, 1f)
                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.TrackChanges, contentDescription = null, tint = SapphirePrimary, modifier = Modifier.size(16.dp))
                                            Text("Presupuesto mensual", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            "${(ratio * 100).toInt()}% de ${FinanceFormatter.formatCompactMoney(settings.monthlyBudgetCents, symbol)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ratio >= 0.9f) financeColors.expense else SapphirePrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio * animProgress },
                                        color = if (ratio >= 0.95f) financeColors.expense else SapphirePrimary,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }

                        if (settings.monthlySavingsGoalCents > 0L && period == AnalyticsPeriod.MONTH) {
                            val saved = max(net, 0L)
                            val goalRatio = (saved.toFloat() / settings.monthlySavingsGoalCents.toFloat()).coerceIn(0f, 1f)
                            Surface(
                                color = financeColors.incomeContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Savings, contentDescription = null, tint = financeColors.income, modifier = Modifier.size(16.dp))
                                            Text("Meta de ahorro", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            "${(goalRatio * 100).toInt()}% de ${FinanceFormatter.formatCompactMoney(settings.monthlySavingsGoalCents, symbol)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = financeColors.income,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { goalRatio * animProgress },
                                        color = financeColors.income,
                                        trackColor = Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Expense Category Donut Chart
            item(key = "donut_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Gastos por categoría",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        if (expenseByCategory.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoGraph,
                                    contentDescription = null,
                                    tint = SapphirePrimary.copy(alpha = 0.45f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "Registra gastos para ver tu gráfica de categorías",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(176.dp)) {
                                    val strokeWidth = 28.dp.toPx()
                                    val diameter = size.minDimension - strokeWidth
                                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                                    val arcSize = Size(diameter, diameter)

                                    // Background ring
                                    drawArc(
                                        color = Color(0xFFE8EFFA),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth)
                                    )

                                    var startAngle = -90f
                                    expenseByCategory.forEach { (cat, cents) ->
                                        val sweep = ((cents.toFloat() / totalExpense.toFloat()) * 360f) * animProgress
                                        val isFocused = selectedSlice == null || selectedSlice == cat
                                        drawArc(
                                            color = if (isFocused) cat.color else cat.color.copy(alpha = 0.25f),
                                            startAngle = startAngle,
                                            sweepAngle = max(sweep - 1.8f, 0f),
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(
                                                width = if (selectedSlice == cat) strokeWidth + 6.dp.toPx() else strokeWidth,
                                                cap = StrokeCap.Butt
                                            )
                                        )
                                        startAngle += sweep
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val activeEntry = selectedSlice?.let { cat -> expenseByCategory.firstOrNull { it.key == cat } }
                                    Text(
                                        text = activeEntry?.key?.shortLabel ?: "Total gastos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = FinanceFormatter.formatCompactMoney(activeEntry?.value ?: totalExpense, symbol),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = activeEntry?.key?.color ?: MaterialTheme.colorScheme.onSurface
                                    )
                                    if (activeEntry != null) {
                                        val pct = ((activeEntry.value.toDouble() / totalExpense.toDouble()) * 100.0).toInt()
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Interactive Legend Rows
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                expenseByCategory.forEach { (cat, cents) ->
                                    val pct = ((cents.toDouble() / totalExpense.toDouble()) * 100.0).toInt()
                                    val selected = selectedSlice == cat
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) cat.color.copy(alpha = 0.1f) else Color.Transparent)
                                            .clickable { selectedSlice = if (selected) null else cat }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(cat.color)
                                        )
                                        Icon(cat.icon, contentDescription = null, tint = cat.color, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = cat.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = FinanceFormatter.formatMoney(cents, symbol),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Last 7 Days Flow Bar Chart
            item(key = "flow_7_days") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Flujo últimos 7 días",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                LegendDot(color = financeColors.income, label = "Ing.")
                                LegendDot(color = financeColors.expense, label = "Gas.")
                            }
                        }

                        val maxDayVal = max(last7DaysData.maxOfOrNull { max(it.second, it.third) } ?: 1L, 1L).toFloat()
                        val incomeColor = financeColors.income
                        val expenseColor = financeColors.expense

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            val slotW = size.width / last7DaysData.size
                            val barW = (slotW * 0.28f).coerceAtMost(22.dp.toPx())
                            val gap = 4.dp.toPx()
                            val baseline = size.height - 6.dp.toPx()
                            val maxBarH = baseline - 8.dp.toPx()

                            // Baseline rule
                            drawLine(
                                color = Color(0xFFD7E2F1),
                                start = Offset(0f, baseline),
                                end = Offset(size.width, baseline),
                                strokeWidth = 1.5.dp.toPx()
                            )

                            last7DaysData.forEachIndexed { idx, (_, inc, exp) ->
                                val centerX = slotW * idx + slotW / 2f
                                val incH = ((inc / maxDayVal) * maxBarH * animProgress).coerceAtLeast(if (inc > 0) 6.dp.toPx() else 0f)
                                val expH = ((exp / maxDayVal) * maxBarH * animProgress).coerceAtLeast(if (exp > 0) 6.dp.toPx() else 0f)

                                if (incH > 0f) {
                                    drawRoundRect(
                                        color = incomeColor,
                                        topLeft = Offset(centerX - barW - gap / 2f, baseline - incH),
                                        size = Size(barW, incH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }
                                if (expH > 0f) {
                                    drawRoundRect(
                                        color = expenseColor,
                                        topLeft = Offset(centerX + gap / 2f, baseline - expH),
                                        size = Size(barW, expH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            last7DaysData.forEach { (label, _, _) ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Payment Methods Breakdown
            if (totalExpense > 0L) {
                item(key = "methods_card") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Gastos por método de pago",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            PaymentMethod.entries.forEach { method ->
                                val cents = methodTotals[method] ?: 0L
                                val ratio = (cents.toFloat() / totalExpense.toFloat()).coerceIn(0f, 1f)
                                val pct = (ratio * 100f).toInt()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SapphirePrimary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(method.icon, contentDescription = null, tint = SapphirePrimary, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(method.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                "${FinanceFormatter.formatMoney(cents, symbol)} ($pct%)",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { ratio * animProgress },
                                            color = SapphirePrimary,
                                            trackColor = MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Financial Advice Section ("Consejos para ahorrar")
            item(key = "advice_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = SapphirePrimary)
                    Text(
                        text = "Consejos para ahorrar y mejorar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            items(insights, key = { it.id }) { insight ->
                InsightCard(insight = insight)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AnimatedHorizontalBarRow(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InsightCard(insight: FinancialInsight) {
    val financeColors = LocalFinanceColors.current
    val (accent, bg, icon) = when (insight.severity) {
        InsightSeverity.POSITIVE -> Triple(financeColors.income, financeColors.incomeContainer.copy(alpha = 0.5f), Icons.Rounded.CheckCircle)
        InsightSeverity.WARNING -> Triple(financeColors.pending, financeColors.pendingContainer.copy(alpha = 0.55f), Icons.Rounded.WarningAmber)
        InsightSeverity.TIP -> Triple(SapphirePrimary, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), Icons.Rounded.Lightbulb)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = insight.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = bg,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = insight.actionHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
