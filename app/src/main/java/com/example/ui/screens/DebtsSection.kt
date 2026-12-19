package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DebtDirection
import com.example.model.DebtRecord
import com.example.model.FinanceFormatter
import com.example.model.PaymentMethod
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SapphirePrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

@Composable
fun DebtsSection(
    debts: List<DebtRecord>,
    selectedDirection: DebtDirection,
    currencySymbol: String,
    onSelectDirection: (DebtDirection) -> Unit,
    onAddDebt: (DebtDirection, String, String, Long, String, PaymentMethod, String, () -> Unit) -> Unit,
    onRecordPayment: (DebtRecord, Long, String, Boolean, PaymentMethod, () -> Unit) -> Unit,
    onDeleteDebt: (DebtRecord) -> Unit,
) {
    val financeColors = LocalFinanceColors.current

    val owedToMeRemaining = remember(debts) {
        debts.filter { it.parsedDirection == DebtDirection.OWED_TO_ME && !it.settled }.sumOf { it.remainingCents }
    }
    val iOweRemaining = remember(debts) {
        debts.filter { it.parsedDirection == DebtDirection.I_OWE && !it.settled }.sumOf { it.remainingCents }
    }
    val visibleDebts = remember(debts, selectedDirection) {
        debts.filter { it.parsedDirection == selectedDirection }
    }

    var showAddForm by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<DebtRecord?>(null) }
    var historyTarget by remember { mutableStateOf<DebtRecord?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Dual Summary Hero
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Deudas y cuentas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Registra abonos proporcionales o pago total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SapphirePrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Handshake, contentDescription = null, tint = SapphirePrimary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = financeColors.incomeContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectDirection(DebtDirection.OWED_TO_ME) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Me deben", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                FinanceFormatter.formatMoney(owedToMeRemaining, currencySymbol),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = financeColors.income,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Surface(
                        color = financeColors.expenseContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectDirection(DebtDirection.I_OWE) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Yo debo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                FinanceFormatter.formatMoney(iOweRemaining, currencySymbol),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = financeColors.expense,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Button(
                    onClick = { showAddForm = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_debt_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (selectedDirection == DebtDirection.OWED_TO_ME) "Agregar dinero que me deben"
                        else "Agregar deuda por pagar",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Direction Toggle Chips
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DebtDirection.entries.forEach { dir ->
                val selected = dir == selectedDirection
                val accent = if (dir == DebtDirection.OWED_TO_ME) financeColors.income else financeColors.expense
                FilterChip(
                    selected = selected,
                    onClick = { onSelectDirection(dir) },
                    label = {
                        Text(
                            dir.label,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("debt_dir_${dir.name.lowercase()}")
                )
            }
        }

        if (visibleDebts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = SapphirePrimary.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = if (selectedDirection == DebtDirection.OWED_TO_ME) "Nadie te debe dinero por ahora"
                        else "Sin deudas pendientes registradas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Anota préstamos o compras compartidas con su fecha y controla abonos parciales o totales.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            visibleDebts.forEach { debt ->
                DebtCard(
                    debt = debt,
                    currencySymbol = currencySymbol,
                    onPayClick = { paymentTarget = debt },
                    onHistoryClick = { historyTarget = debt }
                )
            }
        }
    }

    if (showAddForm) {
        AddDebtSheet(
            initialDirection = selectedDirection,
            currencySymbol = currencySymbol,
            onDismiss = { showAddForm = false },
            onSave = { dir, person, concept, totalCents, dueKey, method, note ->
                onAddDebt(dir, person, concept, totalCents, dueKey, method, note) {
                    showAddForm = false
                }
            }
        )
    }

    paymentTarget?.let { debt ->
        DebtPaymentSheet(
            debt = debt,
            currencySymbol = currencySymbol,
            onDismiss = { paymentTarget = null },
            onConfirmPayment = { amountCents, label, syncTx, method ->
                onRecordPayment(debt, amountCents, label, syncTx, method) {
                    paymentTarget = null
                }
            }
        )
    }

    historyTarget?.let { debt ->
        DebtHistorySheet(
            debt = debt,
            currencySymbol = currencySymbol,
            onDismiss = { historyTarget = null },
            onDelete = {
                historyTarget = null
                onDeleteDebt(debt)
            }
        )
    }
}

@Composable
private fun DebtCard(
    debt: DebtRecord,
    currencySymbol: String,
    onPayClick: () -> Unit,
    onHistoryClick: () -> Unit,
) {
    val financeColors = LocalFinanceColors.current
    val accent = if (debt.parsedDirection == DebtDirection.OWED_TO_ME) financeColors.income else financeColors.expense
    val animProgress by animateFloatAsState(
        targetValue = debt.progressFraction,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "debt_progress"
    )
    val initial = debt.personName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onHistoryClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (debt.concept.isNotBlank()) {
                        Text(
                            text = debt.concept,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = debt.dueCountdownLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            debt.settled -> financeColors.income
                            debt.isOverdue -> financeColors.expense
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (debt.settled) "Saldada"
                        else FinanceFormatter.formatMoney(debt.remainingCents, currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (debt.settled) financeColors.income else accent,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "de ${FinanceFormatter.formatCompactMoney(debt.totalAmountCents, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animProgress },
                color = if (debt.settled) financeColors.income else SapphirePrimary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Abonado: ${FinanceFormatter.formatMoney(debt.paidAmountCents, currencySymbol)} (${(debt.progressFraction * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onHistoryClick) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = "Ver historial de abonos",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!debt.settled) {
                        Button(
                            onClick = onPayClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.testTag("pay_debt_${debt.id}")
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Abonar", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            color = financeColors.incomeContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = financeColors.income, modifier = Modifier.size(14.dp))
                                Text("Pagada", style = MaterialTheme.typography.labelSmall, color = financeColors.income, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddDebtSheet(
    initialDirection: DebtDirection,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (DebtDirection, String, String, Long, String, PaymentMethod, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current

    var direction by remember { mutableStateOf(initialDirection) }
    var personName by remember { mutableStateOf("") }
    var concept by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var dueDateKey by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.TRANSFERENCIA) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nuevo registro de deuda",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DebtDirection.entries.forEach { dir ->
                    val accent = if (dir == DebtDirection.OWED_TO_ME) financeColors.income else financeColors.expense
                    FilterChip(
                        selected = direction == dir,
                        onClick = { direction = dir },
                        label = { Text(dir.label, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = personName,
                onValueChange = { personName = it.take(60) },
                label = { Text("Persona o entidad") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("debt_person_input")
            )

            OutlinedTextField(
                value = concept,
                onValueChange = { concept = it.take(100) },
                label = { Text("Concepto (ej. Préstamo, Cena, Celular)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(12) },
                label = { Text("Monto total ($currencySymbol)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("debt_amount_input")
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (dueDateKey.isBlank()) "Elegir fecha límite (opcional)"
                    else "Fecha límite: ${FinanceFormatter.displayShortDate(dueDateKey)}"
                )
            }

            Text("Método habitual", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { pm ->
                    FilterChip(
                        selected = method == pm,
                        onClick = { method = pm },
                        leadingIcon = { Icon(pm.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(pm.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SapphirePrimary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        )
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Notas opcionales") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            errorMsg?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val cents = FinanceFormatter.parseAmountToCents(amountText)
                    when {
                        personName.trim().isEmpty() -> errorMsg = "Ingresa el nombre de la persona o entidad."
                        cents == null || cents <= 0L -> errorMsg = "Ingresa un monto válido."
                        else -> onSave(direction, personName.trim(), concept.trim(), cents, dueDateKey, method, note.trim())
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_debt_button")
            ) {
                Text("Guardar registro", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { ms ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dueDateKey = fmt.format(Date(ms))
                        }
                        showDatePicker = false
                    }
                ) { Text("Elegir") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DebtPaymentSheet(
    debt: DebtRecord,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirmPayment: (Long, String, Boolean, PaymentMethod) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current
    val remaining = debt.remainingCents

    var selectedMode by remember { mutableStateOf("PROPORTIONAL") } // TOTAL, PROPORTIONAL, CUSTOM
    var selectedFractionLabel by remember { mutableStateOf("50%") }
    var selectedAmountCents by remember { mutableStateOf((remaining * 0.50).roundToLong().coerceAtLeast(1L)) }
    var customText by remember { mutableStateOf("") }
    var recordAsTx by remember { mutableStateOf(true) }
    var method by remember { mutableStateOf(debt.parsedMethod) }

    val proportionalOptions = listOf(
        "25%" to 0.25,
        "33% (⅓)" to (1.0 / 3.0),
        "50% (½)" to 0.50,
        "75%" to 0.75,
    )

    val effectiveAmountCents = when (selectedMode) {
        "TOTAL" -> remaining
        "PROPORTIONAL" -> selectedAmountCents.coerceIn(1L, remaining)
        else -> (FinanceFormatter.parseAmountToCents(customText) ?: 0L).coerceAtMost(remaining)
    }
    val afterBalance = (remaining - effectiveAmountCents).coerceAtLeast(0L)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (debt.parsedDirection == DebtDirection.OWED_TO_ME) "Registrar abono de ${debt.personName}"
                else "Registrar pago a ${debt.personName}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Saldo pendiente: ${FinanceFormatter.formatMoney(remaining, currencySymbol)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Mode selector: Proporcional | Total | Otro
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("PROPORTIONAL" to "Proporcional", "TOTAL" to "Total", "CUSTOM" to "Otro monto").forEach { (key, label) ->
                    FilterChip(
                        selected = selectedMode == key,
                        onClick = { selectedMode = key },
                        label = { Text(label, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SapphirePrimary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("pay_mode_$key")
                    )
                }
            }

            when (selectedMode) {
                "PROPORTIONAL" -> {
                    Text(
                        text = "Elige la proporción a abonar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        proportionalOptions.forEach { (label, frac) ->
                            val calc = (remaining * frac).roundToLong().coerceIn(1L, remaining)
                            FilterChip(
                                selected = selectedFractionLabel == label,
                                onClick = {
                                    selectedFractionLabel = label
                                    selectedAmountCents = calc
                                },
                                label = {
                                    Text("$label · ${FinanceFormatter.formatCompactMoney(calc, currencySymbol)}")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = financeColors.income,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
                "TOTAL" -> {
                    Surface(
                        color = financeColors.incomeContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Liquidación total", style = MaterialTheme.typography.titleSmall, color = financeColors.income, fontWeight = FontWeight.Bold)
                            Text(
                                "Se marcará esta cuenta como saldada por ${FinanceFormatter.formatMoney(remaining, currencySymbol)}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                else -> {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(12) },
                        label = { Text("Monto a abonar ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Live calculation preview
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Este abono", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            FinanceFormatter.formatMoney(effectiveAmountCents, currencySymbol),
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = SapphirePrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Restará después", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            FinanceFormatter.formatMoney(afterBalance, currencySymbol),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (afterBalance == 0L) financeColors.income else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Registrar en Movimientos", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        if (debt.parsedDirection == DebtDirection.OWED_TO_ME) "Se sumará como ingreso"
                        else "Se registrará como gasto",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = recordAsTx, onCheckedChange = { recordAsTx = it })
            }

            if (recordAsTx) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            leadingIcon = { Icon(pm.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(pm.label) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val label = when (selectedMode) {
                        "TOTAL" -> "Pago total"
                        "PROPORTIONAL" -> "Abono $selectedFractionLabel"
                        else -> "Abono parcial"
                    }
                    if (effectiveAmountCents > 0L) {
                        onConfirmPayment(effectiveAmountCents, label, recordAsTx, method)
                    }
                },
                enabled = effectiveAmountCents > 0L,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_debt_payment_button")
            ) {
                Text(
                    if (afterBalance == 0L) "Liquidar cuenta" else "Confirmar abono",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtHistorySheet(
    debt: DebtRecord,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current
    var showConfirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(debt.personName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        debt.concept.ifBlank { debt.parsedDirection.label },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showConfirmDelete = true }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = financeColors.expense)
                }
            }

            if (debt.note.isNotBlank()) {
                Text(debt.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text("Historial de abonos (${debt.parsedHistory.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            if (debt.parsedHistory.isEmpty()) {
                Text(
                    "Aún no hay abonos registrados.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                debt.parsedHistory.forEach { entry ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(entry.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    FinanceFormatter.displayShortDate(entry.dateKey),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                FinanceFormatter.formatMoney(entry.amountCents, currencySymbol),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = financeColors.income,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("¿Eliminar este registro?") },
            text = { Text("Se borrará la deuda y su historial de abonos.") },
            confirmButton = {
                TextButton(onClick = { showConfirmDelete = false; onDelete() }) {
                    Text("Eliminar", color = financeColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("Cancelar") }
            }
        )
    }
}
