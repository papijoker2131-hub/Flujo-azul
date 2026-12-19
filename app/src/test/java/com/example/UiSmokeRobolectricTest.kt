package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.ExcelExporter
import com.example.domain.FinancialAdvisor
import com.example.model.AnalyticsPeriod
import com.example.model.DebtDirection
import com.example.model.DebtRecord
import com.example.model.FinanceFormatter
import com.example.model.MoreSection
import com.example.model.PaymentMethod
import com.example.model.SavingsChallengeRecord
import com.example.model.SavingsChallengeTier
import com.example.model.ScheduledBillRecord
import com.example.model.TransactionCategory
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UserBudgetSettings
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.MovementsScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.theme.FlujoAzulTheme
import com.example.viewmodel.MovementFilterState
import com.example.viewmodel.WizardState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UiSmokeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTx = listOf(
        TransactionRecord(
            id = "tx1",
            userId = "u1",
            type = TransactionType.INCOME.name,
            amountCents = 150000L,
            category = TransactionCategory.SALARIO.name,
            paymentMethod = PaymentMethod.TRANSFERENCIA.name,
            note = "Quincena",
            pendingPaid = false,
            dateKey = FinanceFormatter.todayKey(),
            timeLabel = "09:30",
            entryEpochMs = System.currentTimeMillis()
        ),
        TransactionRecord(
            id = "tx2",
            userId = "u1",
            type = TransactionType.EXPENSE.name,
            amountCents = 25000L,
            category = TransactionCategory.COMIDA.name,
            paymentMethod = PaymentMethod.TARJETA.name,
            note = "Súper",
            pendingPaid = false,
            dateKey = FinanceFormatter.todayKey(),
            timeLabel = "13:15",
            entryEpochMs = System.currentTimeMillis()
        )
    )

    private val sampleSettings = UserBudgetSettings(
        userId = "u1",
        monthlyBudgetCents = 500000L,
        monthlySavingsGoalCents = 100000L,
        currencySymbol = "$"
    )

    private val sampleBill = ScheduledBillRecord(
        id = "b1",
        userId = "u1",
        title = "Internet",
        type = TransactionType.EXPENSE.name,
        amountCents = 59900L,
        category = TransactionCategory.CASA.name,
        paymentMethod = PaymentMethod.TRANSFERENCIA.name,
        dayOfMonth = 30L,
        active = true,
        note = "Fibra óptica",
        lastPostedMonthKey = ""
    )

    private val sampleDebt = DebtRecord(
        id = "d1",
        userId = "u1",
        direction = DebtDirection.OWED_TO_ME.name,
        personName = "Carlos",
        concept = "Préstamo",
        totalAmountCents = 100000L,
        paidAmountCents = 25000L,
        dueDateKey = FinanceFormatter.todayKey(),
        createdDateKey = FinanceFormatter.todayKey(),
        paymentMethod = PaymentMethod.TRANSFERENCIA.name,
        note = "Sin prisa",
        settled = false,
        paymentHistory = listOf("${FinanceFormatter.todayKey()}|25000|Abono 25%")
    )

    @Test
    fun renderRegisterWizardAllSteps() {
        composeRule.setContent {
            FlujoAzulTheme {
                RegisterScreen(
                    wizard = WizardState(step = 0),
                    transactions = sampleTx,
                    settings = sampleSettings,
                    onSelectType = {},
                    onAppendDigit = {},
                    onQuickAmount = {},
                    onAdvanceFromAmount = {},
                    onSelectCategory = {},
                    onSelectPaymentMethod = {},
                    onUpdateNote = {},
                    onWizardBack = {},
                    onSubmit = {},
                    onResetWizard = {},
                    onGoToMovements = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.onNodeWithTag("bubble_income").assertExists()
        composeRule.onNodeWithTag("bubble_expense").assertExists()
    }

    @Test
    fun renderMovementsScreen() {
        composeRule.setContent {
            FlujoAzulTheme {
                MovementsScreen(
                    allTransactions = sampleTx,
                    filteredTransactions = sampleTx,
                    filters = MovementFilterState(),
                    settings = sampleSettings,
                    onUpdatePreset = {},
                    onSetCustomRange = { _, _ -> },
                    onToggleCategory = {},
                    onSetType = {},
                    onSearchQueryChange = {},
                    onClearFilters = {},
                    onTogglePendingPaid = {},
                    onUpdateTransaction = { _, _, _, _, _, _, _, _ -> },
                    onDeleteTransaction = { _, _ -> },
                    onOpenExportDialog = {},
                    onGoToRegister = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.onNodeWithTag("export_excel_button").assertExists()
        composeRule.onNodeWithTag("movement_card_tx1").assertExists()
    }

    @Test
    fun renderAnalyticsScreen() {
        composeRule.setContent {
            FlujoAzulTheme {
                AnalyticsScreen(
                    periodTransactions = sampleTx,
                    allTransactions = sampleTx,
                    period = AnalyticsPeriod.MONTH,
                    settings = sampleSettings,
                    onSelectPeriod = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.onNodeWithTag("analytics_period_month").assertExists()
        assertTrue(FinancialAdvisor.generateInsights(sampleTx, sampleSettings).isNotEmpty())
    }

    @Test
    fun renderMoreSavingsSectionAndDice() {
        var toggled = -1
        composeRule.setContent {
            FlujoAzulTheme {
                MoreScreen(
                    selectedSection = MoreSection.SAVINGS,
                    savingsChallenge = SavingsChallengeRecord(
                        userId = "u1",
                        tier = SavingsChallengeTier.SUAVE.name,
                        scaleMultiplier = 5L,
                        completedCells = listOf(0L, 1L),
                        savedTotalCents = 1500L
                    ),
                    scheduledBills = listOf(sampleBill),
                    debts = listOf(sampleDebt),
                    selectedDebtDirection = DebtDirection.OWED_TO_ME,
                    currencySymbol = "$",
                    onSelectSection = {},
                    onToggleEnvelopeCell = { toggled = it },
                    onUpdateChallengeConfig = { _, _, _ -> },
                    onAddBill = { _, _, _, _, _, _, _, _ -> },
                    onUpdateBill = { _, _, _, _, _, _, _, _, _, _ -> },
                    onToggleBillActive = {},
                    onRegisterBillNow = {},
                    onDeleteBill = {},
                    onSelectDebtDirection = {},
                    onAddDebt = { _, _, _, _, _, _, _, _ -> },
                    onRecordDebtPayment = { _, _, _, _, _, _ -> },
                    onDeleteDebt = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.onNodeWithTag("dice_pick_envelope_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("scale_10").performScrollTo().assertExists()
        composeRule.onNodeWithTag("envelope_cell_0").performScrollTo().performClick()
        assertEquals(0, toggled)
    }

    @Test
    fun renderMoreBillsSectionAndOpenForm() {
        composeRule.setContent {
            FlujoAzulTheme {
                MoreScreen(
                    selectedSection = MoreSection.BILLS,
                    savingsChallenge = SavingsChallengeRecord(),
                    scheduledBills = listOf(sampleBill),
                    debts = listOf(sampleDebt),
                    selectedDebtDirection = DebtDirection.OWED_TO_ME,
                    currencySymbol = "$",
                    onSelectSection = {},
                    onToggleEnvelopeCell = {},
                    onUpdateChallengeConfig = { _, _, _ -> },
                    onAddBill = { _, _, _, _, _, _, _, _ -> },
                    onUpdateBill = { _, _, _, _, _, _, _, _, _, _ -> },
                    onToggleBillActive = {},
                    onRegisterBillNow = {},
                    onDeleteBill = {},
                    onSelectDebtDirection = {},
                    onAddDebt = { _, _, _, _, _, _, _, _ -> },
                    onRecordDebtPayment = { _, _, _, _, _, _ -> },
                    onDeleteDebt = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.onNodeWithTag("add_scheduled_bill_button").performClick()
        composeRule.onNodeWithTag("bill_title_input").performTextInput("Renta")
        composeRule.onNodeWithTag("bill_amount_input").performTextInput("4500")
        composeRule.onNodeWithTag("save_bill_button").assertExists()
    }

    @Test
    fun renderMoreDebtsSectionAndOpenPaymentSheet() {
        composeRule.setContent {
            FlujoAzulTheme {
                MoreScreen(
                    selectedSection = MoreSection.DEBTS,
                    savingsChallenge = SavingsChallengeRecord(),
                    scheduledBills = listOf(sampleBill),
                    debts = listOf(sampleDebt),
                    selectedDebtDirection = DebtDirection.OWED_TO_ME,
                    currencySymbol = "$",
                    onSelectSection = {},
                    onToggleEnvelopeCell = {},
                    onUpdateChallengeConfig = { _, _, _ -> },
                    onAddBill = { _, _, _, _, _, _, _, _ -> },
                    onUpdateBill = { _, _, _, _, _, _, _, _, _, _ -> },
                    onToggleBillActive = {},
                    onRegisterBillNow = {},
                    onDeleteBill = {},
                    onSelectDebtDirection = {},
                    onAddDebt = { _, _, _, _, _, _, _, _ -> },
                    onRecordDebtPayment = { _, _, _, _, _, _ -> },
                    onDeleteDebt = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.onNodeWithTag("pay_debt_d1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pay_mode_TOTAL").performClick()
        composeRule.onNodeWithTag("confirm_debt_payment_button").assertExists()
    }

    @Test
    fun renderSettingsBottomSheetAndExcelExport() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = ExcelExporter.writeWorkbookToCache(context, sampleTx, "$")
        assertTrue(file.exists() && file.length() > 100L)

        composeRule.setContent {
            FlujoAzulTheme {
                SettingsBottomSheet(
                    userEmail = "test@example.com",
                    userDisplayName = "Test",
                    settings = sampleSettings,
                    onDismiss = {},
                    onSaveSettings = { _, _, _ -> },
                    onExportAllExcel = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.onNodeWithTag("save_settings_button").assertExists()
    }
}
