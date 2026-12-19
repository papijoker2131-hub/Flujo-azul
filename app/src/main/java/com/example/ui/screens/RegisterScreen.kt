package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FinanceFormatter
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UserBudgetSettings
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.ExpenseCoralDeep
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.IncomeEmeraldDeep
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SapphireDeep
import com.example.ui.theme.SapphirePrimary
import com.example.viewmodel.WizardState
import kotlinx.coroutines.delay

@Composable
fun RegisterScreen(
    wizard: WizardState,
    transactions: List<TransactionRecord>,
    settings: UserBudgetSettings,
    onSelectType: (TransactionType) -> Unit,
    onAppendDigit: (String) -> Unit,
    onQuickAmount: (String) -> Unit,
    onAdvanceFromAmount: () -> Unit,
    onSelectCategory: (TransactionCategory) -> Unit,
    onSelectPaymentMethod: (PaymentMethod) -> Unit,
    onUpdateNote: (String) -> Unit,
    onWizardBack: () -> Unit,
    onSubmit: () -> Unit,
    onResetWizard: () -> Unit,
    onGoToMovements: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    // Handle Android Back button inside secondary wizard steps
    BackHandler(enabled = wizard.step in 1..4) {
        if (wizard.step == 4) onResetWizard() else onWizardBack()
    }

    val monthPrefix = remember { FinanceFormatter.currentMonthPrefix() }
    val monthIncome = remember(transactions, monthPrefix) {
        transactions.filter { it.dateKey.startsWith(monthPrefix) && it.parsedType == TransactionType.INCOME }
            .sumOf { it.amountCents }
    }
    val monthExpense = remember(transactions, monthPrefix) {
        transactions.filter { it.dateKey.startsWith(monthPrefix) && it.parsedType == TransactionType.EXPENSE }
            .sumOf { it.amountCents }
    }
    val monthBalance = monthIncome - monthExpense
    val symbol = settings.currencySymbol.ifBlank { "$" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Luminous Sapphire Hero Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(SapphireDeep, SapphirePrimary, AzureAccent),
                        start = Offset(0f, 0f),
                        end = Offset(1100f, 600f)
                    )
                )
        ) {
            // Subtle decorative floating glass circles in header
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.height * 0.65f,
                    center = Offset(size.width * 0.92f, size.height * 0.15f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.height * 0.42f,
                    center = Offset(size.width * 0.12f, size.height * 0.95f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(modifier = Modifier.widthIn(max = 640.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Flujo Azul",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Balance de este mes",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Abrir preferencias financieras",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = FinanceFormatter.formatMoney(monthBalance, symbol),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeaderStatPill(
                            label = "Ingresos",
                            value = FinanceFormatter.formatMoney(monthIncome, symbol),
                            icon = Icons.Rounded.ArrowUpward,
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.weight(1f)
                        )
                        HeaderStatPill(
                            label = "Gastos",
                            value = FinanceFormatter.formatMoney(monthExpense, symbol),
                            icon = Icons.Rounded.ArrowDownward,
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Guided Question Flow Body
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (wizard.step < 4) {
                WizardProgressHeader(
                    step = wizard.step,
                    onBack = onWizardBack
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            AnimatedContent(
                targetState = wizard.step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
                        initialOffsetX = { if (forward) it / 3 else -it / 3 }
                    ) + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(200),
                            targetOffsetX = { if (forward) -it / 4 else it / 4 }
                        ) + fadeOut(tween(180)))
                },
                label = "wizard_step_transition",
                modifier = Modifier.fillMaxWidth()
            ) { step ->
                when (step) {
                    0 -> StepTypeBubbles(onSelectType = onSelectType)
                    1 -> StepAmountInput(
                        type = wizard.type ?: TransactionType.EXPENSE,
                        amountInput = wizard.amountInput,
                        currencySymbol = symbol,
                        errorMessage = wizard.errorMessage,
                        onAppendDigit = onAppendDigit,
                        onQuickAmount = onQuickAmount,
                        onContinue = onAdvanceFromAmount,
                    )
                    2 -> StepCategoryPicker(
                        type = wizard.type ?: TransactionType.EXPENSE,
                        selectedCategory = wizard.category,
                        amountInput = wizard.amountInput,
                        currencySymbol = symbol,
                        onSelectCategory = onSelectCategory,
                    )
                    3 -> StepPaymentAndConfirm(
                        wizard = wizard,
                        currencySymbol = symbol,
                        onSelectMethod = onSelectPaymentMethod,
                        onUpdateNote = onUpdateNote,
                        onSubmit = onSubmit,
                    )
                    else -> StepSuccessCelebration(
                        summary = wizard.lastSavedSummary ?: "Movimiento guardado",
                        epochMs = wizard.lastSavedEpochMs,
                        onNewEntry = onResetWizard,
                        onViewMovements = onGoToMovements,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun HeaderStatPill(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WizardProgressHeader(
    step: Int,
    onBack: () -> Unit,
) {
    val stepTitles = listOf("Tipo", "Monto", "Categoría", "Pago")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.CenterStart) {
            if (step > 0) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("wizard_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Paso anterior",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            stepTitles.forEachIndexed { idx, _ ->
                val isActive = idx == step
                val isDone = idx < step
                val width by animateDpAsState(
                    targetValue = if (isActive) 28.dp else 10.dp,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                    label = "step_dot_width"
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(
                            when {
                                isActive -> SapphirePrimary
                                isDone -> SapphirePrimary.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                )
            }
        }

        Box(modifier = Modifier.widthIn(min = 48.dp), contentAlignment = Alignment.CenterEnd) {
            Text(
                text = "${step + 1}/4",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun StepTypeBubbles(
    onSelectType: (TransactionType) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val infinite = rememberInfiniteTransition(label = "bubbles_float")
    val incomeFloat by infinite.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "income_float"
    )
    val expenseFloat by infinite.animateFloat(
        initialValue = 8f,
        targetValue = -8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "expense_float"
    )
    val pulseScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bubble_pulse"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "¿Qué deseas registrar?",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Toca una burbuja para iniciar el registro rápido",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedChoiceBubble(
                title = "Ingreso",
                subtitle = "Dinero que entra",
                icon = Icons.Rounded.ArrowUpward,
                gradientColors = listOf(Color(0xFF10B981), IncomeEmerald, IncomeEmeraldDeep),
                haloColor = IncomeEmerald.copy(alpha = 0.2f),
                floatY = incomeFloat,
                pulseScale = pulseScale,
                testTag = "bubble_income",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectType(TransactionType.INCOME)
                },
                modifier = Modifier.weight(1f)
            )
            AnimatedChoiceBubble(
                title = "Gasto",
                subtitle = "Dinero que sale",
                icon = Icons.Rounded.ArrowDownward,
                gradientColors = listOf(Color(0xFFFF6B70), ExpenseCoral, ExpenseCoralDeep),
                haloColor = ExpenseCoral.copy(alpha = 0.2f),
                floatY = expenseFloat,
                pulseScale = pulseScale,
                testTag = "bubble_expense",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectType(TransactionType.EXPENSE)
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Helpful subtle micro-guide pill
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SapphirePrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = SapphirePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Fecha y hora automáticas",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Cada registro guarda el día y la hora exacta en la nube.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedChoiceBubble(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    haloColor: Color,
    floatY: Float,
    pulseScale: Float,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bubble_press_scale"
    )

    Column(
        modifier = modifier
            .graphicsLayer { translationY = floatY },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(164.dp)
        ) {
            // Soft breathing outer halo
            Box(
                modifier = Modifier
                    .size(158.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(haloColor)
            )
            // Main tactile bubble
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .scale(pressScale)
                    .shadow(14.dp, CircleShape, ambientColor = haloColor, spotColor = gradientColors.last())
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = gradientColors,
                            center = Offset(110f, 80f),
                            radius = 360f
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                    .testTag(testTag),
                contentAlignment = Alignment.Center
            ) {
                // Glossy top-left sheen highlight
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = size.width * 0.22f,
                        center = Offset(size.width * 0.30f, size.height * 0.24f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = size.width * 0.08f,
                        center = Offset(size.width * 0.48f, size.height * 0.16f)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun StepAmountInput(
    type: TransactionType,
    amountInput: String,
    currencySymbol: String,
    errorMessage: String?,
    onAppendDigit: (String) -> Unit,
    onQuickAmount: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val financeColors = LocalFinanceColors.current
    val accent = if (type == TransactionType.INCOME) financeColors.income else financeColors.expense
    val prompt = if (type == TransactionType.INCOME) "¿Cuánto ingresaste?" else "¿Cuánto gastaste?"
    val quickValues = listOf("50", "100", "250", "500", "1000")
    val haptic = LocalHapticFeedback.current

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = type.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = prompt,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Prominent amount display
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = currencySymbol,
                    style = MaterialTheme.typography.headlineLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 5.dp, end = 4.dp)
                )
                Text(
                    text = amountInput.ifEmpty { "0.00" },
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 44.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (amountInput.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Quick amount preset pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                items(quickValues) { preset ->
                    Surface(
                        color = if (amountInput == preset) SapphirePrimary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickAmount(preset)
                            }
                            .testTag("quick_amount_$preset")
                    ) {
                        Text(
                            text = "$currencySymbol$preset",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (amountInput == preset) Color.White
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tactile Calculator-Style Keypad (no soft-keyboard crowding)
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "BACK"),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAppendDigit(key)
                                    }
                                    .testTag("keypad_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "BACK") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Borrar dígito",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("amount_continue_button")
            ) {
                Text("Continuar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun StepCategoryPicker(
    type: TransactionType,
    selectedCategory: TransactionCategory?,
    amountInput: String,
    currencySymbol: String,
    onSelectCategory: (TransactionCategory) -> Unit,
) {
    val categories = remember(type) { TransactionCategory.forType(type) }
    val haptic = LocalHapticFeedback.current
    val financeColors = LocalFinanceColors.current
    val accent = if (type == TransactionType.INCOME) financeColors.income else financeColors.expense

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = accent.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50.dp)
        ) {
            Text(
                text = "${type.label} · $currencySymbol$amountInput",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = accent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "¿En qué categoría?",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Elige la opción que mejor describa este movimiento",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            categories.forEach { category ->
                val isSelected = category == selectedCategory
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) category.color.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surface,
                    shadowElevation = if (isSelected) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) category.color else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectCategory(category)
                        }
                        .testTag("category_${category.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(category.color.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = category.label,
                                tint = category.color,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = category.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = if (isSelected) category.color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepPaymentAndConfirm(
    wizard: WizardState,
    currencySymbol: String,
    onSelectMethod: (PaymentMethod) -> Unit,
    onUpdateNote: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val type = wizard.type ?: TransactionType.EXPENSE
    val category = wizard.category ?: TransactionCategory.COMIDA
    val haptic = LocalHapticFeedback.current
    val financeColors = LocalFinanceColors.current
    val accent = if (type == TransactionType.INCOME) financeColors.income else financeColors.expense

    var liveEpoch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            liveEpoch = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "¿Cómo fue el movimiento?",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )

            // Summary strip of previous answers
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(category.color.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(category.icon, contentDescription = null, tint = category.color)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "$currencySymbol${wizard.amountInput}",
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = accent,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // 3 Payment Method Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                PaymentMethod.entries.forEach { method ->
                    val selected = wizard.paymentMethod == method
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) SapphirePrimary.copy(alpha = 0.11f)
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) SapphirePrimary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectMethod(method)
                            }
                            .testTag("payment_${method.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) SapphirePrimary
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = method.icon,
                                    contentDescription = method.label,
                                    tint = if (selected) Color.White else SapphirePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = method.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = method.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Seleccionado",
                                    tint = SapphirePrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Optional note input
            OutlinedTextField(
                value = wizard.note,
                onValueChange = onUpdateNote,
                label = { Text("Nota opcional") },
                placeholder = { Text("Ej. Súper semanal, café, renta...") },
                leadingIcon = {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, tint = SapphirePrimary)
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_note_input")
            )

            // Auto-captured Date & Time pill
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = SapphirePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Se registrará el ${FinanceFormatter.displayDateTime(liveEpoch)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (wizard.errorMessage != null) {
                Text(
                    text = wizard.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = onSubmit,
                enabled = !wizard.isSaving && wizard.paymentMethod != null,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_transaction_button")
            ) {
                if (wizard.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Guardando...", style = MaterialTheme.typography.titleMedium)
                } else {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Registrar movimiento",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StepSuccessCelebration(
    summary: String,
    epochMs: Long,
    onNewEntry: () -> Unit,
    onViewMovements: () -> Unit,
) {
    val financeColors = LocalFinanceColors.current
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "success_scale"
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedVisibility(
                visible = true,
                enter = scaleIn(spring(dampingRatio = 0.55f))
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(financeColors.income.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(financeColors.income),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Éxito",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            Text(
                text = "¡Registrado con éxito!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.titleMedium,
                color = SapphirePrimary,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )
            if (epochMs > 0L) {
                Text(
                    text = FinanceFormatter.displayDateTime(epochMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onNewEntry,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("new_entry_button")
            ) {
                Text("Nuevo registro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onViewMovements,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("view_movements_button")
            ) {
                Text("Ver movimientos", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
