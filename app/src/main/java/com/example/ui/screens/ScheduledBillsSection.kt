package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.FinanceFormatter
import com.example.model.PaymentMethod
import com.example.model.ScheduledBillRecord
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SapphirePrimary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduledBillsSection(
    bills: List<ScheduledBillRecord>,
    currencySymbol: String,
    onAddBill: (String, TransactionType, Long, TransactionCategory, PaymentMethod, Int, String, () -> Unit) -> Unit,
    onUpdateBill: (ScheduledBillRecord, String, TransactionType, Long, TransactionCategory, PaymentMethod, Int, Boolean, String, () -> Unit) -> Unit,
    onToggleActive: (ScheduledBillRecord) -> Unit,
    onRegisterNow: (ScheduledBillRecord) -> Unit,
    onDeleteBill: (ScheduledBillRecord) -> Unit,
) {
    val financeColors = LocalFinanceColors.current
    val currentMonthKey = remember { FinanceFormatter.currentMonthPrefix() }
    val activeBills = remember(bills) { bills.filter { it.active } }
    val monthlyExpenseTotal = remember(activeBills) {
        activeBills.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountCents }
    }
    val postedCount = remember(activeBills, currentMonthKey) {
        activeBills.count { it.isPostedForMonth(currentMonthKey) }
    }

    var showForm by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<ScheduledBillRecord?>(null) }
    var presetTitle by remember { mutableStateOf("") }
    var presetDay by remember { mutableIntStateOf(30) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Summary Hero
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
                            text = "Cobros programados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Se registran solos al llegar su día del mes",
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
                        Icon(Icons.Rounded.EventRepeat, contentDescription = null, tint = SapphirePrimary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Gasto mensual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                FinanceFormatter.formatMoney(monthlyExpenseTotal, currencySymbol),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = financeColors.expense
                            )
                        }
                    }
                    Surface(
                        color = financeColors.incomeContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Registrados hoy/mes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$postedCount de ${activeBills.size}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = financeColors.income
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        editingBill = null
                        presetTitle = ""
                        presetDay = 30
                        showForm = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_scheduled_bill_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Agregar cobro programado", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Quick preset suggestions when empty or few bills
        if (bills.size < 3) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Plantillas rápidas",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Internet" to 30, "Renta" to 1, "Luz" to 15, "Streaming" to 20).forEach { (title, day) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                editingBill = null
                                presetTitle = title
                                presetDay = day
                                showForm = true
                            },
                            label = { Text("$title · día $day") }
                        )
                    }
                }
            }
        }

        if (bills.isEmpty()) {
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
                        Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = SapphirePrimary.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp)
                    )
                    Text("Sin cobros automáticos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Programa tu internet, renta o suscripciones y Flujo Azul creará el movimiento automáticamente cada mes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            bills.forEach { bill ->
                val posted = bill.isPostedForMonth(currentMonthKey)
                val daysLeft = bill.daysUntilDueFromToday()
                val cat = bill.parsedCategory
                val isIncome = bill.parsedType == TransactionType.INCOME

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            editingBill = bill
                            showForm = true
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cat.color.copy(alpha = if (bill.active) 0.14f else 0.06f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(cat.icon, contentDescription = null, tint = if (bill.active) cat.color else Color.Gray)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bill.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Día ${bill.dueDayInt} · ${bill.parsedMethod.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FinanceFormatter.formatMoney(
                                        if (isIncome) bill.amountCents else -bill.amountCents,
                                        currencySymbol,
                                        showPlus = true
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (isIncome) financeColors.income else financeColors.expense,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Switch(
                                    checked = bill.active,
                                    onCheckedChange = { onToggleActive(bill) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = when {
                                    !bill.active -> MaterialTheme.colorScheme.surfaceVariant
                                    posted -> financeColors.incomeContainer
                                    daysLeft == 0 -> financeColors.pendingContainer
                                    else -> SapphirePrimary.copy(alpha = 0.1f)
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (posted && bill.active) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = financeColors.income, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = when {
                                            !bill.active -> "Pausado"
                                            posted -> "Registrado este mes"
                                            daysLeft == 0 -> "Se cobra hoy"
                                            else -> "Próximo en $daysLeft día(s)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            !bill.active -> MaterialTheme.colorScheme.onSurfaceVariant
                                            posted -> financeColors.income
                                            daysLeft == 0 -> financeColors.pending
                                            else -> SapphirePrimary
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (bill.active && !posted) {
                                OutlinedButton(
                                    onClick = { onRegisterNow(bill) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Registrar ya", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ScheduledBillFormSheet(
            existing = editingBill,
            initialTitle = presetTitle,
            initialDay = presetDay,
            currencySymbol = currencySymbol,
            onDismiss = { showForm = false },
            onSave = { title, type, amountCents, cat, method, day, note ->
                val cur = editingBill
                if (cur == null) {
                    onAddBill(title, type, amountCents, cat, method, day, note) { showForm = false }
                } else {
                    onUpdateBill(cur, title, type, amountCents, cat, method, day, cur.active, note) { showForm = false }
                }
            },
            onDelete = editingBill?.let { bill ->
                {
                    showForm = false
                    onDeleteBill(bill)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ScheduledBillFormSheet(
    existing: ScheduledBillRecord?,
    initialTitle: String,
    initialDay: Int,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (String, TransactionType, Long, TransactionCategory, PaymentMethod, Int, String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current

    var title by remember { mutableStateOf(existing?.title ?: initialTitle) }
    var type by remember { mutableStateOf(existing?.parsedType ?: TransactionType.EXPENSE) }
    var amountText by remember {
        mutableStateOf(
            if (existing != null) String.format(Locale.US, "%.2f", existing.amountCents / 100.0) else ""
        )
    }
    var category by remember { mutableStateOf(existing?.parsedCategory ?: TransactionCategory.CASA) }
    var method by remember { mutableStateOf(existing?.parsedMethod ?: PaymentMethod.TRANSFERENCIA) }
    var dayText by remember { mutableStateOf((existing?.dueDayInt ?: initialDay).toString()) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (existing == null) "Nuevo cobro programado" else "Editar cobro",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = financeColors.expense)
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(60) },
                label = { Text("Nombre (ej. Internet, Renta)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("bill_title_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = {
                            type = t
                            if (category.type != t) category = TransactionCategory.forType(t).first()
                        },
                        label = {
                            Text(
                                t.label,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (t == TransactionType.INCOME) financeColors.income else financeColors.expense,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(12) },
                    label = { Text("Monto ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.4f).testTag("bill_amount_input")
                )
                OutlinedTextField(
                    value = dayText,
                    onValueChange = { dayText = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Día (1-31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("bill_day_input")
                )
            }

            Text("Categoría", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransactionCategory.forType(type).forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        leadingIcon = { Icon(cat.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(cat.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cat.color,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        )
                    )
                }
            }

            Text("Método de pago", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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
                label = { Text("Nota opcional") },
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
                    val day = dayText.toIntOrNull()
                    when {
                        title.trim().isEmpty() -> errorMsg = "Escribe el nombre del cobro."
                        cents == null || cents <= 0L -> errorMsg = "Ingresa un monto válido."
                        day == null || day !in 1..31 -> errorMsg = "El día debe estar entre 1 y 31."
                        else -> onSave(title.trim(), type, cents, category, method, day, note.trim())
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_bill_button")
            ) {
                Text("Guardar cobro automático", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("¿Eliminar cobro programado?") },
            text = { Text("Ya no se registrará automáticamente en los próximos meses.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Eliminar", color = financeColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            }
        )
    }
}
