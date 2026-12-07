package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
data class DailyLogEntry(
    val mood: String = "",
    val sleep: String = "",
    val focusedTime: String = "",
    val summary: String = "",
    val tags: List<String> = emptyList(),
    val highlights: List<String> = listOf("", "", "")
)

@Serializable
data class DashboardTodo(
    val id: String,
    val text: String,
    val completed: Boolean = false
)

@Serializable
data class KeyEventItem(
    val title: String = "",
    val note: String = ""
)

@Serializable
data class HabitItem(
    val id: String,
    val name: String,
    val color: String = "#10b981"
)

@Serializable
data class HabitStore(
    val habits: List<HabitItem> = emptyList(),
    val completions: Map<String, List<String>> = emptyMap()
)

@Serializable
data class ChallengeItem(
    val id: String,
    val title: String,
    val description: String = "",
    val category: String = "focus",
    val startDate: String = "",
    val endDate: String = "",
    val reward: String = "",
    val rewardClaimed: Boolean = false,
    val completedDates: List<String> = emptyList(),
    val createdAt: String = ""
)

@Serializable
data class ChallengesStore(
    val challenges: List<ChallengeItem> = emptyList()
)

@Serializable
data class PlanNodePosition(
    val x: Double = 0.0,
    val y: Double = 0.0
)

@Serializable
data class PlanNode(
    val id: String,
    val label: String,
    val status: String? = "todo",
    val children: List<String> = emptyList(),
    val description: String? = null,
    val position: PlanNodePosition? = null
)

@Serializable
data class PlanEdge(
    val id: String,
    val source: String,
    val target: String,
    val label: String? = null
)

@Serializable
data class PlanChartPoint(
    val subject: String = "",
    val value: Double = 0.0,
    val fullMark: Double? = null
)

@Serializable
data class PlanItem(
    val id: Long,
    val title: String,
    val subtitle: String = "",
    val type: String = "flow",
    val content: String = "",
    val textPoints: List<String> = emptyList(),
    val chartData: List<PlanChartPoint> = emptyList(),
    val nodes: List<PlanNode> = emptyList(),
    val edges: List<PlanEdge> = emptyList()
)

@Serializable
data class ActiveWindow(
    val startMonth: String = "Apr",
    val endMonth: String = "Sep",
    val totalMonths: Int = 6,
    val maxRetentionMonths: Int = 6,
    val activeMonths: List<String> = listOf("Apr", "May", "Jun", "Jul", "Aug", "Sep"),
    val description: String = "Strict 6-month rolling window. When Month 7 begins, Month 1 is dropped and will not be fetched."
)

@Serializable
data class MonthValuePoint(
    val month: String = "",
    val value: Double = 0.0
)

@Serializable
data class WealthOverview(
    val netWorth: Double = 0.0,
    val netWorthChange: Double = 0.0,
    val netWorthHistory: List<MonthValuePoint> = emptyList(),
    val monthlyIncome: Double = 0.0,
    val monthlyIncomeChange: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val monthlyExpensesChange: Double = 0.0,
    val savings: Double = 0.0,
    val savingsRate: Double = 0.0
)

@Serializable
data class ExpenseCategoryBreakdown(
    val id: String = "",
    val name: String = "",
    val amount: Double = 0.0,
    val percentage: Double = 0.0,
    val color: String = "#10b981"
)

@Serializable
data class ExpenseBreakdown(
    val total: Double = 0.0,
    val period: String = "This Month",
    val categories: List<ExpenseCategoryBreakdown> = emptyList()
)

@Serializable
data class MonthlyCashflow(
    val month: String = "",
    val income: Double = 0.0,
    val expenses: Double = 0.0
)

@Serializable
data class BudgetItem(
    val id: String = "",
    val name: String = "",
    val limit: Double = 0.0,
    val spent: Double = 0.0
)

@Serializable
data class SubscriptionItem(
    val id: String,
    val name: String,
    val cost: Double = 0.0,
    val period: String = "month",
    val status: String = "Active",
    val icon: String = "credit-card"
)

@Serializable
data class WealthTransaction(
    val id: String,
    val title: String,
    val amount: Double = 0.0,
    val type: String = "expense",
    val category: String = "Other",
    val date: String = ""
)

@Serializable
data class UpcomingBill(
    val id: String,
    val title: String,
    val amount: Double = 0.0,
    val day: String = "",
    val month: String = "Sep",
    val daysLeft: String = "Soon"
)

@Serializable
data class WealthData(
    val currency: String = "INR",
    val currencySymbol: String = "₹",
    val activeWindow: ActiveWindow = ActiveWindow(),
    val overview: WealthOverview = WealthOverview(),
    val expenseBreakdown: ExpenseBreakdown = ExpenseBreakdown(),
    val incomeVsExpenses: List<MonthlyCashflow> = emptyList(),
    val budgets: List<BudgetItem> = emptyList(),
    val subscriptions: List<SubscriptionItem> = emptyList(),
    val recentTransactions: List<WealthTransaction> = emptyList(),
    val upcomingPayments: List<UpcomingBill> = emptyList()
)

@Serializable
data class MemoryItem(
    val id: String,
    val date: String = "",
    val title: String,
    val description: String = "",
    val category: String = "Life",
    val tags: List<String> = emptyList(),
    val image: String = "",
    val location: String = "",
    val isFavorite: Boolean = false
)

@Serializable
data class MemoriesStore(
    val memories: List<MemoryItem> = emptyList()
)

@Serializable
data class ChecklistItem(
    val id: String,
    val title: String,
    val category: String = "Milestone",
    val completed: Boolean = false,
    val note: String = "",
    val targetDate: String = ""
)

@Serializable
data class ChecklistStore(
    val items: List<ChecklistItem> = emptyList()
)

@Serializable
data class RuleCategory(
    val id: String,
    val name: String,
    val icon: String = "BookOpen"
)

@Serializable
data class RuleItem(
    val id: String,
    val categoryId: String,
    val title: String,
    val description: String = "",
    val points: List<String> = emptyList()
)

@Serializable
data class RulebookStore(
    val categories: List<RuleCategory> = emptyList(),
    val rules: List<RuleItem> = emptyList()
)

@Serializable
data class BookItem(
    val id: String,
    val title: String,
    val author: String = "",
    val category: String = "General",
    val status: String = "reading",
    val currentPage: Int = 0,
    val totalPages: Int = 200,
    val summary: String = "",
    val favoriteQuote: String = ""
)

@Serializable
data class SkillMilestone(
    val id: String,
    val text: String,
    val done: Boolean = false
)

@Serializable
data class SkillItem(
    val id: String,
    val title: String,
    val origin: String = "",
    val category: String = "Tech",
    val level: String = "Beginner",
    val targetOutcome: String = "",
    val milestones: List<SkillMilestone> = emptyList()
)

@Serializable
data class MentalModelItem(
    val id: String,
    val title: String,
    val origin: String = "",
    val category: String = "Strategy",
    val coreIdea: String = "",
    val application: String = "",
    val tags: List<String> = emptyList()
)

@Serializable
data class QuoteItem(
    val id: String,
    val quote: String,
    val author: String = "",
    val category: String = "Wisdom",
    val source: String = ""
)

@Serializable
data class VaultStore(
    val books: List<BookItem> = emptyList(),
    val skills: List<SkillItem> = emptyList(),
    val mentalModels: List<MentalModelItem> = emptyList(),
    val quotes: List<QuoteItem> = emptyList()
)

@Serializable
data class NoteChecklistItem(
    val id: String,
    val text: String,
    val done: Boolean = false
)

@Serializable
data class NoteItem(
    val id: String,
    val title: String,
    val content: String = "",
    val category: String = "important",
    val pinned: Boolean = false,
    val starred: Boolean = false,
    val archived: Boolean = false,
    val color: String = "default",
    val tags: List<String> = emptyList(),
    val checklist: List<NoteChecklistItem> = emptyList(),
    val createdAt: String = "",
    val updatedAt: String = ""
)

@Serializable
data class NotepadStore(
    val scratchpad: String = "",
    val notes: List<NoteItem> = emptyList()
)

@Serializable
data class CustomNotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val scheduleType: String = "time", // "time" | "interval"
    val time: String = "08:00",
    val startTime: String = "08:00",
    val endTime: String = "21:00",
    val intervalMinutes: Int = 30,
    val frequency: String = "daily", // "daily" | "weekdays" | "weekends" | "once"
    val targetTab: String = "dashboard",
    val enabled: Boolean = true,
    val lastTriggeredDate: String? = null,
    val lastTriggeredSlot: String? = null,
    val createdAt: String = ""
)

@Serializable
data class GitHubSyncConfig(
    val token: String = "",
    val owner: String = "",
    val repo: String = "",
    val branch: String = "main",
    val autoSyncEnabled: Boolean = false
)

enum class SyncStatus {
    IDLE, SYNCING, SAVED, ERROR, UNCONFIGURED
}
