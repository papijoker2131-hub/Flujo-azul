package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DateFilterPreset
import com.example.model.FinanceFormatter
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UserBudgetSettings
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SapphireDeep
import com.example.ui.theme.SapphirePrimary
import com.example.viewmodel.MovementFilterState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovementsScreen(
    allTransactions: List<TransactionRecord>,
    filteredTransactions: List<TransactionRecord>,
    filters: MovementFilterState,
    settings: UserBudgetSettings,
    onUpdatePreset: (DateFilterPreset) -> Unit,
    onSetCustomRange: (startKey: String, endKey: String) -> Unit,
    onToggleCategory: (TransactionCategory?) -> Unit,
    onSetType: (TransactionType?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearFilters: () -> Unit,
    onTogglePendingPaid: (TransactionRecord) -> Unit,
    onUpdateTransaction: (
        tx: TransactionRecord,
        type: TransactionType,
        amountCents: Long,
        category: TransactionCategory,
        method: PaymentMethod,
        note: String,
        pendingPaid: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteTransaction: (TransactionRecord, onDone: () -> Unit) -> Unit,
    onOpenExportDialog: (List<TransactionRecord>) -> Unit,
    onGoToRegister: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val symbol = settings.currencySymbol.ifBlank { "$" }
    val financeColors = LocalFinanceColors.current

    var showSearch by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionRecord?>(null) }

    val filteredIncome = remember(filteredTransactions) {
        filteredTransactions.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amountCents }
    }
    val filteredExpense = remember(filteredTransactions) {
        filteredTransactions.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountCents }
    }
    val filteredNet = filteredIncome - filteredExpense

    val grouped = remember(filteredTransactions) {
        filteredTransactions.groupBy { it.dateKey }
            .toSortedMap(compareByDescending { it })
    }

    val availableCategories = remember(filters.selectedType) {
        when (filters.selectedType) {
            TransactionType.EXPENSE -> TransactionCategory.forType(TransactionType.EXPENSE)
            TransactionType.INCOME -> TransactionCategory.forType(TransactionType.INCOME)
            null -> TransactionCategory.entries
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Blue Top Header with Export to Excel button always accessible
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(
                    Brush.linearGradient(colors = listOf(SapphireDeep, SapphirePrimary, AzureAccent))
                )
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Movimientos",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${filteredTransactions.size} registro(s) mostrados",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showSearch = !showSearch },
                                modifier = Modifier.testTag("toggle_search_button")
                            ) {
                                Icon(
                                    imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = "Buscar movimientos",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("movements_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Preferencias",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Prominent Export Excel Bar + Summary Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "Balance filtrado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        FinanceFormatter.formatMoney(filteredNet, symbol),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "+${FinanceFormatter.formatCompactMoney(filteredIncome, symbol)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = Color(0xFF6EE7B7),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "-${FinanceFormatter.formatCompactMoney(filteredExpense, symbol)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = Color(0xFFFCA5A5),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenExportDialog(filteredTransactions.ifEmpty { allTransactions }) }
                                .testTag("export_excel_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TableChart,
                                    contentDescription = "Exportar a Excel",
                                    tint = SapphirePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Excel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SapphirePrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showSearch, enter = fadeIn(), exit = fadeOut()) {
                        OutlinedTextField(
                            value = filters.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Buscar nota, categoría o método...") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (filters.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .background(Color.White, RoundedCornerShape(16.dp))
                                .testTag("search_movements_input")
                        )
                    }
                }
            }
        }

        // Scrollable body with Filter Bar + Grouped Movements
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Date Filter Chips
            item(key = "date_filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(DateFilterPreset.entries) { preset ->
                        val isCustomActive = preset == DateFilterPreset.CUSTOM && filters.preset == DateFilterPreset.CUSTOM
                        val label = if (isCustomActive && filters.customStartDateKey != null && filters.customEndDateKey != null) {
                            "${filters.customStartDateKey.takeLast(5)} - ${filters.customEndDateKey.takeLast(5)}"
                        } else {
                            preset.label
                        }
                        FilterChip(
                            selected = filters.preset == preset,
                            onClick = {
                                if (preset == DateFilterPreset.CUSTOM) {
                                    showDateRangePicker = true
                                } else {
                                    onUpdatePreset(preset)
                                }
                            },
                            leadingIcon = if (preset == DateFilterPreset.CUSTOM) {
                                {
                                    Icon(
                                        Icons.Rounded.DateRange,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SapphirePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("date_filter_${preset.name.lowercase()}")
                        )
                    }
                }
            }

            // Type + Category Filters
            item(key = "category_filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = filters.selectedType == TransactionType.INCOME,
                            onClick = {
                                onSetType(if (filters.selectedType == TransactionType.INCOME) null else TransactionType.INCOME)
                            },
                            label = { Text("Ingresos") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = financeColors.income,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = filters.selectedType == TransactionType.EXPENSE,
                            onClick = {
                                onSetType(if (filters.selectedType == TransactionType.EXPENSE) null else TransactionType.EXPENSE)
                            },
                            label = { Text("Gastos") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = financeColors.expense,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(availableCategories) { category ->
                        val selected = filters.selectedCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleCategory(category) },
                            leadingIcon = {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (selected) Color.White else category.color
                                )
                            },
                            label = { Text(category.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = category.color,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("filter_cat_${category.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredTransactions.isEmpty()) {
                item(key = "empty_state") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (allTransactions.isEmpty()) Icons.Rounded.ReceiptLong else Icons.Rounded.FilterAltOff,
                                    contentDescription = null,
                                    tint = SapphirePrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = if (allTransactions.isEmpty()) "Aún no tienes movimientos"
                                else "Sin movimientos con estos filtros",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (allTransactions.isEmpty())
                                    "Toca el botón inferior para registrar tu primer ingreso o gasto en segundos."
                                else
                                    "Prueba cambiando el rango de fechas o limpia los filtros activos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (allTransactions.isEmpty()) {
                                Button(
                                    onClick = onGoToRegister,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Registrar primero")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onClearFilters,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Ver todos los registros")
                                }
                            }
                        }
                    }
                }
            } else {
                grouped.forEach { (dateKey, dayList) ->
                    val dayNet = dayList.sumOf {
                        if (it.parsedType == TransactionType.INCOME) it.amountCents else -it.amountCents
                    }
                    item(key = "header_$dateKey") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, start = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = FinanceFormatter.displayShortDate(dateKey),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = FinanceFormatter.formatMoney(dayNet, symbol, showPlus = true),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (dayNet >= 0) financeColors.income else financeColors.expense,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    items(dayList, key = { it.id.ifBlank { "${it.dateKey}_${it.timeLabel}_${it.entryEpochMs}" } }) { tx ->
                        MovementItemCard(
                            tx = tx,
                            currencySymbol = symbol,
                            onClick = { editingTx = tx },
                            onTogglePending = { onTogglePendingPaid(tx) }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showDateRangePicker) {
        val state = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val startMs = state.selectedStartDateMillis
                        val endMs = state.selectedEndDateMillis ?: startMs
                        if (startMs != null && endMs != null) {
                            val utcFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            onSetCustomRange(utcFmt.format(Date(startMs)), utcFmt.format(Date(endMs)))
                        }
                        showDateRangePicker = false
                    }
                ) { Text("Aplicar") }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) { Text("Cancelar") }
            }
        ) {
            DateRangePicker(
                state = state,
                title = {
                    Text(
                        "Filtrar por rango de fechas",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                modifier = Modifier.height(460.dp)
            )
        }
    }

    editingTx?.let { tx ->
        TransactionDetailSheet(
            tx = tx,
            currencySymbol = symbol,
            onDismiss = { editingTx = null },
            onSave = { type, amountCents, category, method, note, pendingPaid ->
                onUpdateTransaction(tx, type, amountCents, category, method, note, pendingPaid) {
                    editingTx = null
                }
            },
            onDelete = {
                onDeleteTransaction(tx) {
                    editingTx = null
                }
            }
        )
    }
}

@Composable
private fun MovementItemCard(
    tx: TransactionRecord,
    currencySymbol: String,
    onClick: () -> Unit,
    onTogglePending: () -> Unit,
) {
    val financeColors = LocalFinanceColors.current
    val cat = tx.parsedCategory
    val method = tx.parsedMethod
    val isIncome = tx.parsedType == TransactionType.INCOME
    val isPending = cat == TransactionCategory.PAGOS_PENDIENTES

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("movement_card_${tx.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cat.color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = cat.icon,
                        contentDescription = cat.label,
                        tint = cat.color,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tx.note.isNotBlank()) {
                        Text(
                            text = tx.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = method.icon,
                                contentDescription = null,
                                tint = SapphirePrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = method.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = tx.timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = FinanceFormatter.formatMoney(
                            if (isIncome) tx.amountCents else -tx.amountCents,
                            currencySymbol,
                            showPlus = true
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (isIncome) financeColors.income else financeColors.expense,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (isPending) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = if (tx.pendingPaid) financeColors.incomeContainer else financeColors.pendingContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onTogglePending)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (tx.pendingPaid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = if (tx.pendingPaid) financeColors.income else financeColors.pending,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (tx.pendingPaid) "Pagado" else "Marcar pagado",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (tx.pendingPaid) financeColors.income else financeColors.pending,
                                    fontWeight = FontWeight.Bold
                                )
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
private fun TransactionDetailSheet(
    tx: TransactionRecord,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (TransactionType, Long, TransactionCategory, PaymentMethod, String, Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current

    var type by remember { mutableStateOf(tx.parsedType) }
    var category by remember { mutableStateOf(tx.parsedCategory) }
    var method by remember { mutableStateOf(tx.parsedMethod) }
    var amountText by remember { mutableStateOf(String.format(Locale.US, "%.2f", tx.amountDouble)) }
    var note by remember { mutableStateOf(tx.note) }
    var pendingPaid by remember { mutableStateOf(tx.pendingPaid) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Detalle del movimiento",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${FinanceFormatter.displayShortDate(tx.dateKey)} · ${tx.timeLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("delete_movement_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar movimiento",
                        tint = financeColors.expense
                    )
                }
            }

            // Type switch
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEach { t ->
                    val selected = type == t
                    val color = if (t == TransactionType.INCOME) financeColors.income else financeColors.expense
                    FilterChip(
                        selected = selected,
                        onClick = {
                            type = t
                            if (category.type != t) {
                                category = TransactionCategory.forType(t).first()
                            }
                        },
                        label = {
                            Text(t.label, fontWeight = FontWeight.Bold)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(12) },
                label = { Text("Monto ($currencySymbol)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Categoría", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TransactionCategory.forType(type).forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        leadingIcon = {
                            Icon(cat.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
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
                        leadingIcon = {
                            Icon(pm.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(pm.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SapphirePrimary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        )
                    )
                }
            }

            if (category == TransactionCategory.PAGOS_PENDIENTES) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "¿Ya liquidaste este pago?",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(checked = pendingPaid, onCheckedChange = { pendingPaid = it })
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Nota") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Button(
                onClick = {
                    val cents = FinanceFormatter.parseAmountToCents(amountText)
                    if (cents == null || cents <= 0L) {
                        errorMsg = "Ingresa un monto válido mayor a 0."
                    } else {
                        onSave(type, cents, category, method, note, pendingPaid)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Guardar cambios", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar movimiento?") },
            text = { Text("Esta acción eliminará el registro de tu historial en la nube.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("Eliminar", color = financeColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun ExportExcelDialog(
    count: Int,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onSaveToDevice: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SapphirePrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, tint = SapphirePrimary, modifier = Modifier.size(28.dp))
            }
        },
        title = {
            Text("Exportar a Excel (.xlsx)", textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Se generará un libro Excel ordenado con $count movimiento(s), encabezados azules, fórmulas de totales y hoja de resumen por categoría.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onShare,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_share_button")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartir archivo Excel")
                }
                OutlinedButton(
                    onClick = onSaveToDevice,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_save_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar en el dispositivo")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
