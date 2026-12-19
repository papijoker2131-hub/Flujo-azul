package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DebtDirection
import com.example.model.DebtRecord
import com.example.model.MoreSection
import com.example.model.PaymentMethod
import com.example.model.SavingsChallengeRecord
import com.example.model.SavingsChallengeTier
import com.example.model.ScheduledBillRecord
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.SapphireDeep
import com.example.ui.theme.SapphirePrimary

@Composable
fun MoreScreen(
    selectedSection: MoreSection,
    savingsChallenge: SavingsChallengeRecord,
    scheduledBills: List<ScheduledBillRecord>,
    debts: List<DebtRecord>,
    selectedDebtDirection: DebtDirection,
    currencySymbol: String,
    onSelectSection: (MoreSection) -> Unit,
    onToggleEnvelopeCell: (Int) -> Unit,
    onUpdateChallengeConfig: (SavingsChallengeTier, Int, Boolean) -> Unit,
    onAddBill: (String, TransactionType, Long, TransactionCategory, PaymentMethod, Int, String, () -> Unit) -> Unit,
    onUpdateBill: (ScheduledBillRecord, String, TransactionType, Long, TransactionCategory, PaymentMethod, Int, Boolean, String, () -> Unit) -> Unit,
    onToggleBillActive: (ScheduledBillRecord) -> Unit,
    onRegisterBillNow: (ScheduledBillRecord) -> Unit,
    onDeleteBill: (ScheduledBillRecord) -> Unit,
    onSelectDebtDirection: (DebtDirection) -> Unit,
    onAddDebt: (DebtDirection, String, String, Long, String, PaymentMethod, String, () -> Unit) -> Unit,
    onRecordDebtPayment: (DebtRecord, Long, String, Boolean, PaymentMethod, () -> Unit) -> Unit,
    onDeleteDebt: (DebtRecord) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(selectedSection) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Luminous Sapphire Header + 3-Segment Pill Bar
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
                                text = "Herramientas Plus",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Ahorro inteligente, cobros fijos y deudas",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("more_settings_button")) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Preferencias", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Sleek 3-Segment Pill Switcher
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MoreSection.entries.forEach { sec ->
                                val selected = sec == selectedSection
                                val icon = when (sec) {
                                    MoreSection.SAVINGS -> Icons.Rounded.Savings
                                    MoreSection.BILLS -> Icons.Rounded.EventRepeat
                                    MoreSection.DEBTS -> Icons.Rounded.Handshake
                                }
                                Surface(
                                    color = if (selected) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectSection(sec) }
                                        .testTag("more_section_${sec.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = sec.label,
                                            tint = if (selected) SapphirePrimary else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = sec.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) SapphirePrimary else Color.White,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scrollable Animated Section Content
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            AnimatedContent(
                targetState = selectedSection,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    (slideInHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
                        initialOffsetX = { if (forward) it / 4 else -it / 4 }
                    ) + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(180),
                            targetOffsetX = { if (forward) -it / 5 else it / 5 }
                        ) + fadeOut(tween(150)))
                },
                label = "more_section_transition"
            ) { section ->
                when (section) {
                    MoreSection.SAVINGS -> SavingsSection(
                        challenge = savingsChallenge,
                        currencySymbol = currencySymbol,
                        onToggleCell = onToggleEnvelopeCell,
                        onUpdateConfig = onUpdateChallengeConfig
                    )
                    MoreSection.BILLS -> ScheduledBillsSection(
                        bills = scheduledBills,
                        currencySymbol = currencySymbol,
                        onAddBill = onAddBill,
                        onUpdateBill = onUpdateBill,
                        onToggleActive = onToggleBillActive,
                        onRegisterNow = onRegisterBillNow,
                        onDeleteBill = onDeleteBill
                    )
                    MoreSection.DEBTS -> DebtsSection(
                        debts = debts,
                        selectedDirection = selectedDebtDirection,
                        currencySymbol = currencySymbol,
                        onSelectDirection = onSelectDebtDirection,
                        onAddDebt = onAddDebt,
                        onRecordPayment = onRecordDebtPayment,
                        onDeleteDebt = onDeleteDebt
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
