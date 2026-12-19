package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.FinanceFormatter
import com.example.model.SavingsAcademy
import com.example.model.SavingsChallengeRecord
import com.example.model.SavingsChallengeTier
import com.example.model.SavingsLesson
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SapphireDeep
import com.example.ui.theme.SapphirePrimary
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavingsSection(
    challenge: SavingsChallengeRecord,
    currencySymbol: String,
    onToggleCell: (Int) -> Unit,
    onUpdateConfig: (SavingsChallengeTier, Int, Boolean) -> Unit,
) {
    val financeColors = LocalFinanceColors.current
    val haptic = LocalHapticFeedback.current

    val tier = challenge.parsedTier
    val multiplier = challenge.multiplierInt
    val completedSet = challenge.completedIndexSet
    val goalCents = remember(tier, multiplier) { tier.totalGoalCents(multiplier) }
    val savedCents = remember(tier, multiplier, completedSet) {
        completedSet.filter { it in tier.cellUnits.indices }.sumOf { tier.cellAmountCents(it, multiplier) }
    }
    val progress = if (goalCents > 0L) (savedCents.toFloat() / goalCents.toFloat()).coerceIn(0f, 1f) else 0f
    val animProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "savings_ring_progress"
    )

    var suggestedIndex by remember { mutableStateOf<Int?>(null) }
    var expandedLessonId by remember { mutableStateOf<String?>("sobres_flexibles") }
    var showResetConfirm by remember { mutableStateOf(false) }

    val scales = listOf(1, 2, 5, 10)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Progress Card with Circular Ring + Dice Picker
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val incomeColor = financeColors.income
                        Canvas(modifier = Modifier.size(92.dp)) {
                            val strokeW = 10.dp.toPx()
                            val d = size.minDimension - strokeW
                            val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                            drawArc(
                                color = Color(0xFFE4ECF8),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(d, d),
                                style = Stroke(strokeW)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(SapphirePrimary, AzureAccent, incomeColor)),
                                startAngle = -90f,
                                sweepAngle = 360f * animProgress,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(d, d),
                                style = Stroke(strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = SapphirePrimary
                            )
                            Text(
                                text = "${completedSet.size}/${tier.cellUnits.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            color = SapphirePrimary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "Sobres Flexibles",
                                style = MaterialTheme.typography.labelSmall,
                                color = SapphirePrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = FinanceFormatter.formatMoney(savedCents, currencySymbol),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Meta: ${FinanceFormatter.formatMoney(goalCents, currencySymbol)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("reset_challenge_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reiniciar reto",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Fun dice button that suggests an affordable untouched envelope
                val hasRemaining = completedSet.size < tier.cellUnits.size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val remaining = tier.cellUnits.indices.filter { it !in completedSet }
                            if (remaining.isNotEmpty()) {
                                // Bias towards smaller gentle envelopes so it doesn't break the wallet!
                                val sortedByCost = remaining.sortedBy { tier.cellUnits[it] }
                                val gentlePool = sortedByCost.take((sortedByCost.size / 2).coerceAtLeast(3))
                                suggestedIndex = gentlePool[Random.nextInt(gentlePool.size)]
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        enabled = hasRemaining,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dice_pick_envelope_button")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (hasRemaining) "Elegir sobre ligero" else "¡Tablero completado!",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                suggestedIndex?.let { idx ->
                    val amountText = FinanceFormatter.formatMoney(tier.cellAmountCents(idx, multiplier), currencySymbol)
                    Surface(
                        color = financeColors.incomeContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Reto sugerido: Sobre #${idx + 1} ($amountText)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = financeColors.income,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Ideal para avanzar sin apretar tu bolsillo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (idx !in completedSet) {
                                OutlinedButton(
                                    onClick = {
                                        onToggleCell(idx)
                                        suggestedIndex = null
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Guardar", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Difficulty & Scale Configurator
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Ajusta a tu bolsillo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SavingsChallengeTier.entries.forEach { option ->
                        FilterChip(
                            selected = tier == option,
                            onClick = {
                                suggestedIndex = null
                                onUpdateConfig(option, multiplier, false)
                            },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SapphirePrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("tier_${option.name.lowercase()}")
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Escala:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    scales.forEach { sc ->
                        FilterChip(
                            selected = multiplier == sc,
                            onClick = {
                                onUpdateConfig(tier, sc, false)
                            },
                            label = { Text("x$sc", maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SapphireDeep,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("scale_$sc")
                        )
                    }
                }
            }
        }

        // Interactive 5-Column Envelope Grid
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Savings, contentDescription = null, tint = SapphirePrimary, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = "Tu tablero de sobres",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Toca un cuadro cada vez que apartes esa cantidad",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val chunked = remember(tier) { tier.cellUnits.indices.toList().chunked(5) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunked.forEach { rowIndices ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowIndices.forEach { idx ->
                                val isDone = idx in completedSet
                                val isSuggested = suggestedIndex == idx
                                val amountCents = tier.cellAmountCents(idx, multiplier)
                                val cellScale by animateFloatAsState(
                                    targetValue = if (isSuggested) 1.08f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "cell_scale_$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .scale(cellScale)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            when {
                                                isDone -> financeColors.income
                                                isSuggested -> SapphirePrimary.copy(alpha = 0.16f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                            }
                                        )
                                        .border(
                                            width = if (isSuggested) 2.dp else 1.dp,
                                            color = when {
                                                isDone -> financeColors.income
                                                isSuggested -> SapphirePrimary
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (suggestedIndex == idx) suggestedIndex = null
                                            onToggleCell(idx)
                                        }
                                        .testTag("envelope_cell_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isDone) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "Guardado",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = FinanceFormatter.formatCompactMoney(amountCents, currencySymbol),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = FinanceFormatter.formatCompactMoney(amountCents, currencySymbol),
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            color = if (isSuggested) SapphirePrimary else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Academy: Learn to Save Like an Expert
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
        ) {
            Icon(Icons.Rounded.School, contentDescription = null, tint = SapphirePrimary)
            Column {
                Text(
                    text = "Aprende a ahorrar como experto",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Métodos probados, fáciles y gentiles con tu bolsillo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SavingsAcademy.lessons.forEach { lesson ->
            LessonAccordionCard(
                lesson = lesson,
                expanded = expandedLessonId == lesson.id,
                onToggle = {
                    expandedLessonId = if (expandedLessonId == lesson.id) null else lesson.id
                }
            )
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("¿Reiniciar tablero de sobres?") },
            text = { Text("Se desmarcarán todos los sobres completados para empezar una nueva ronda.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        suggestedIndex = null
                        onUpdateConfig(tier, multiplier, true)
                    }
                ) {
                    Text("Reiniciar", color = financeColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun LessonAccordionCard(
    lesson: SavingsLesson,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (expanded) SapphirePrimary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(20.dp)
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onToggle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        color = SapphirePrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = lesson.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = SapphirePrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Contraer" else "Expandir",
                    tint = SapphirePrimary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = lesson.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    lesson.howToSteps.forEachIndexed { idx, step ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(SapphirePrimary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SapphirePrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Clave de bolsillo: ${lesson.pocketTip}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
