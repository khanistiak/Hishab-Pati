package com.example.ui.screens.insights

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class InsightsTabMode(val label: String, val labelBn: String) {
    INCOME("Income", "আয়"),
    EXPENSE("Expense", "ব্যয়")
}

data class InsightsDateRange(
    val startMillis: Long,
    val endMillis: Long,
    val formattedDisplay: String,
    val formattedDisplayBn: String
)

data class CategoryExpenseItem(
    val categoryName: String,
    val amount: Double,
    val percentage: Float, // 0..100
    val count: Int,
    val color: Color
)

data class SubcategoryExpenseItem(
    val subcategoryName: String,
    val amount: Double,
    val percentageOfCategory: Float, // 0..100
    val count: Int,
    val color: Color
)

data class SpendingTrendPoint(
    val label: String,
    val amount: Double,
    val timestamp: Long
)

data class SpendingTrendSummary(
    val points: List<SpendingTrendPoint>,
    val totalExpense: Double,
    val highestDayLabel: String,
    val highestDayAmount: Double,
    val averageDailySpending: Double
)

data class IncomeSourceItem(
    val name: String,
    val amount: Double,
    val percentage: Float,
    val count: Int,
    val color: Color
)

data class CashFlowMonthData(
    val monthLabel: String,
    val fullMonthLabel: String,
    val year: Int,
    val income: Double,
    val expense: Double,
    val net: Double,
    val savingsRate: Double, // 0..100
    val highestExpenseCategory: String? = null,
    val highestExpenseAmount: Double = 0.0,
    val highestIncomeCategory: String? = null,
    val highestIncomeAmount: Double = 0.0
)

data class CashFlowSummary(
    val monthlyData: List<CashFlowMonthData>,
    val totalIncome: Double,
    val totalExpense: Double,
    val netCashFlow: Double,
    val savingsAmount: Double,
    val overallSavingsRate: Double
)

data class MerchantExpenseItem(
    val merchantName: String,
    val amount: Double,
    val count: Int
)

data class PeriodComparisonData(
    val currentIncome: Double,
    val previousIncome: Double,
    val incomeDiff: Double,
    val incomeChangePct: Double,
    val currentExpense: Double,
    val previousExpense: Double,
    val expenseDiff: Double,
    val expenseChangePct: Double,
    val currentNet: Double,
    val previousNet: Double,
    val netDiff: Double,
    val netChangePct: Double
)

data class HealthSubScore(
    val key: String,
    val label: String,
    val labelBn: String,
    val pointsEarned: Int,
    val maxPoints: Int,
    val weightPct: Int,
    val detail: String,
    val detailBn: String,
    val hasData: Boolean
)

data class FinancialHealthData(
    val score: Int, // 0..100 (clamped by scoreCap)
    val rating: String,
    val ratingBn: String,
    val totalIncome: Double,
    val totalExpenses: Double,
    val netSavings: Double,
    val savingsRate: Double?, // null if income is 0
    val expenseToIncomeRatio: Double?, // null if income is 0
    val budgetAdherencePct: Double?, // null if no budgets
    val explanation: String,
    val explanationBn: String,
    val letterGrade: String = "--",
    val hasActivity: Boolean = true,
    val subScores: List<HealthSubScore> = emptyList(),
    val rawScoreUncapped: Int = score,
    val scoreCap: Int = 100,
    val isCappedByCompleteness: Boolean = false,
    val missingDataNotes: List<String> = emptyList(),
    val missingDataNotesBn: List<String> = emptyList(),
    val creditCardUtilizationPct: Double? = null,
    val totalBorrowedRemaining: Double = 0.0,
    val debtToIncomePct: Double? = null,
    val activeSavingsGoalsCount: Int = 0,
    val hasPriorMonthHistory: Boolean = false,
    val nextGradeSteps: List<String> = emptyList(),
    val nextGradeStepsBn: List<String> = emptyList()
)

data class SmartInsightItem(
    val title: String,
    val titleBn: String,
    val description: String,
    val descriptionBn: String,
    val isPositive: Boolean
)
