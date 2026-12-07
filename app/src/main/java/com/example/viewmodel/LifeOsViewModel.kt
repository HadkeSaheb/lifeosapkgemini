package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.LifeOsRepository
import com.example.data.sync.GitHubSyncManager
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class LifeOsViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = LifeOsRepository(application.applicationContext)
    val syncManager = GitHubSyncManager(viewModelScope)
    val json get() = repo.json

    private val _isDarkTheme = MutableStateFlow(repo.isDarkTheme())
    val isDarkTheme = _isDarkTheme.asStateFlow()

    private val _isAppLockEnabled = MutableStateFlow(repo.isAppLockEnabled())
    val isAppLockEnabled = _isAppLockEnabled.asStateFlow()

    private val _isUnlocked = MutableStateFlow(!repo.isAppLockEnabled())
    val isUnlocked = _isUnlocked.asStateFlow()

    private val _showFaceLock = MutableStateFlow(true)
    val showFaceLock = _showFaceLock.asStateFlow()

    private val _heightCm = MutableStateFlow(repo.getHeightCm())
    val heightCm = _heightCm.asStateFlow()

    private val _weightKg = MutableStateFlow(repo.getWeightKg())
    val weightKg = _weightKg.asStateFlow()

    private val _waterGlasses = MutableStateFlow(repo.getWaterGlasses(repo.getTodayKey()))
    val waterGlasses = _waterGlasses.asStateFlow()

    private val _primaryIntent = MutableStateFlow(repo.getPrimaryIntent())
    val primaryIntent = _primaryIntent.asStateFlow()

    private val _todos = MutableStateFlow(repo.getDashboardTodos())
    val todos = _todos.asStateFlow()

    private val _dailyLogs = MutableStateFlow<Map<String, DailyLogEntry>>(emptyMap())
    val dailyLogs = _dailyLogs.asStateFlow()

    private val _keyEvents = MutableStateFlow<Map<String, KeyEventItem>>(emptyMap())
    val keyEvents = _keyEvents.asStateFlow()

    private val _habits = MutableStateFlow(HabitStore())
    val habits = _habits.asStateFlow()

    private val _challenges = MutableStateFlow(ChallengesStore())
    val challenges = _challenges.asStateFlow()

    private val _plans = MutableStateFlow<List<PlanItem>>(emptyList())
    val plans = _plans.asStateFlow()

    private val _wealth = MutableStateFlow(WealthData())
    val wealth = _wealth.asStateFlow()

    private val _paidBills = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val paidBills = _paidBills.asStateFlow()

    private val _memories = MutableStateFlow(MemoriesStore())
    val memories = _memories.asStateFlow()

    private val _checklist = MutableStateFlow(ChecklistStore())
    val checklist = _checklist.asStateFlow()

    private val _rulebook = MutableStateFlow(RulebookStore())
    val rulebook = _rulebook.asStateFlow()

    private val _vault = MutableStateFlow(VaultStore())
    val vault = _vault.asStateFlow()

    private val _notepad = MutableStateFlow(NotepadStore())
    val notepad = _notepad.asStateFlow()

    private val _notifications = MutableStateFlow(repo.getNotifications())
    val notifications = _notifications.asStateFlow()

    private val _githubConfig = MutableStateFlow(repo.getGitHubConfig())
    val githubConfig = _githubConfig.asStateFlow()

    private val _kaizenRefreshTick = MutableStateFlow(0)
    val kaizenRefreshTick = _kaizenRefreshTick.asStateFlow()

    init {
        syncManager.refreshConfiguredState(_githubConfig.value)
        NotificationHelper.ensureChannel(application.applicationContext)
        NotificationHelper.schedulePeriodicCheck(application.applicationContext)
        loadAllModules()
    }

    private fun loadAllModules() {
        viewModelScope.launch {
            _dailyLogs.value = repo.loadDailyLogs()
            _keyEvents.value = repo.loadKeyEvents()
            _habits.value = repo.loadHabits()
            _challenges.value = repo.loadChallenges()
            _plans.value = repo.loadPlans()
            _wealth.value = repo.loadWealth()
            _memories.value = repo.loadMemories()
            _checklist.value = repo.loadChecklist()
            _rulebook.value = repo.loadRulebook()
            _vault.value = repo.loadVault()
            _notepad.value = repo.loadNotepad()
        }
    }

    // --- Theme & Security ---
    fun toggleTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        repo.setDarkTheme(next)
    }

    fun setAppLockEnabled(enabled: Boolean) {
        _isAppLockEnabled.value = enabled
        repo.setAppLockEnabled(enabled)
        if (!enabled) _isUnlocked.value = true
    }

    fun proceedToPinLock() { _showFaceLock.value = false }
    fun unlockApp() { _isUnlocked.value = true }
    fun lockNow() {
        _showFaceLock.value = true
        _isUnlocked.value = false
    }

    // --- Dashboard Vitals & Todos ---
    fun updateVitals(h: String, w: String) {
        _heightCm.value = h
        _weightKg.value = w
        repo.setHeightCm(h)
        repo.setWeightKg(w)
    }

    fun setWaterGlasses(count: Int) {
        val clamped = count.coerceIn(0, 8)
        _waterGlasses.value = clamped
        repo.setWaterGlasses(repo.getTodayKey(), clamped)
    }

    fun updatePrimaryIntent(text: String) {
        _primaryIntent.value = text
        repo.setPrimaryIntent(text)
    }

    fun addTodo(text: String) {
        if (text.isBlank()) return
        val next = _todos.value + DashboardTodo("todo_${System.currentTimeMillis()}", text.trim(), false)
        _todos.value = next
        repo.saveDashboardTodos(next)
    }

    fun toggleTodo(id: String) {
        val next = _todos.value.map { if (it.id == id) it.copy(completed = !it.completed) else it }
        _todos.value = next
        repo.saveDashboardTodos(next)
    }

    fun deleteTodo(id: String) {
        val next = _todos.value.filterNot { it.id == id }
        _todos.value = next
        repo.saveDashboardTodos(next)
    }

    fun isKaizenCompounded(dateStr: String): Boolean = repo.isKaizenCompounded(dateStr)

    fun toggleKaizenCompounded(dateStr: String) {
        val next = !repo.isKaizenCompounded(dateStr)
        repo.setKaizenCompounded(dateStr, next)
        _kaizenRefreshTick.value += 1
    }

    // --- Daily Log ---
    fun saveDailyLog(dateStr: String, entry: DailyLogEntry) {
        viewModelScope.launch {
            val map = _dailyLogs.value.toMutableMap()
            map[dateStr] = entry
            _dailyLogs.value = map
            repo.saveDailyLogsOverride(map)
            val parsed = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: LocalDate.now()
            val monthName = parsed.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            val repoPath = "data/daily-log/${parsed.year}/$monthName.json"
            syncManager.queuePush(repoPath, exportMonthJson(parsed.year, parsed.monthValue), _githubConfig.value)
        }
    }

    fun clearDailyLog(dateStr: String) {
        viewModelScope.launch {
            val map = _dailyLogs.value.toMutableMap()
            map.remove(dateStr)
            _dailyLogs.value = map
            repo.saveDailyLogsOverride(map)
        }
    }

    fun exportDayJson(dateStr: String): String {
        val entry = _dailyLogs.value[dateStr] ?: DailyLogEntry()
        return json.encodeToString(mapOf(dateStr to entry))
    }

    fun exportMonthJson(year: Int, month: Int): String {
        val prefix = "%04d-%02d-".format(year, month)
        val filtered = _dailyLogs.value.filterKeys { it.startsWith(prefix) }.toSortedMap()
        return json.encodeToString(filtered)
    }

    // --- Habits ---
    fun addHabit(name: String, color: String) {
        if (name.isBlank()) return
        val next = _habits.value.copy(
            habits = _habits.value.habits + HabitItem("h_${System.currentTimeMillis()}", name.trim(), color)
        )
        persistHabits(next)
    }

    fun deleteHabit(habitId: String) {
        val next = _habits.value.copy(habits = _habits.value.habits.filterNot { it.id == habitId })
        persistHabits(next)
    }

    fun toggleHabitCompletion(dateStr: String, habitId: String) {
        val currentMap = _habits.value.completions.toMutableMap()
        val list = currentMap[dateStr].orEmpty().toMutableList()
        if (list.contains(habitId)) list.remove(habitId) else list.add(habitId)
        currentMap[dateStr] = list
        persistHabits(_habits.value.copy(completions = currentMap))
    }

    fun importHabitsJson(raw: String): Boolean = runCatching {
        val decoded = json.decodeFromString<HabitStore>(raw)
        persistHabits(decoded)
        true
    }.getOrDefault(false)

    fun resetHabitsBaseline() {
        viewModelScope.launch {
            repo.deleteLocalOverride("habit.json")
            _habits.value = repo.loadHabits()
        }
    }

    private fun persistHabits(store: HabitStore) {
        _habits.value = store
        viewModelScope.launch {
            repo.saveHabits(store)
            syncManager.queuePush("data/habit.json", json.encodeToString(store), _githubConfig.value)
        }
    }

    // --- Challenges ---
    fun saveChallenge(item: ChallengeItem) {
        val existing = _challenges.value.challenges.any { it.id == item.id }
        val list = if (existing) {
            _challenges.value.challenges.map { if (it.id == item.id) item else it }
        } else {
            listOf(item) + _challenges.value.challenges
        }
        persistChallenges(ChallengesStore(list))
    }

    fun deleteChallenge(id: String) {
        persistChallenges(ChallengesStore(_challenges.value.challenges.filterNot { it.id == id }))
    }

    fun toggleChallengeCheckIn(id: String, dateStr: String) {
        val list = _challenges.value.challenges.map { ch ->
            if (ch.id != id) ch
            else {
                val dates = if (ch.completedDates.contains(dateStr)) ch.completedDates - dateStr else (ch.completedDates + dateStr).sorted()
                ch.copy(completedDates = dates)
            }
        }
        persistChallenges(ChallengesStore(list))
    }

    fun claimChallengeReward(id: String) {
        val list = _challenges.value.challenges.map { if (it.id == id) it.copy(rewardClaimed = true) else it }
        persistChallenges(ChallengesStore(list))
    }

    fun importChallengesJson(raw: String): Boolean = runCatching {
        val decoded = json.decodeFromString<ChallengesStore>(raw)
        persistChallenges(decoded)
        true
    }.getOrDefault(false)

    fun resetChallengesBaseline() {
        viewModelScope.launch {
            repo.deleteLocalOverride("challenges.json")
            _challenges.value = repo.loadChallenges()
        }
    }

    private fun persistChallenges(store: ChallengesStore) {
        _challenges.value = store
        viewModelScope.launch {
            repo.saveChallenges(store)
            syncManager.queuePush("data/challenges.json", json.encodeToString(store), _githubConfig.value)
        }
    }

    // --- Planning ---
    fun savePlan(plan: PlanItem) {
        val exists = _plans.value.any { it.id == plan.id }
        val next = if (exists) _plans.value.map { if (it.id == plan.id) plan else it } else listOf(plan) + _plans.value
        persistPlans(next)
    }

    fun deletePlan(id: Long) = persistPlans(_plans.value.filterNot { it.id == id })

    fun duplicatePlan(plan: PlanItem) {
        val nextId = (_plans.value.maxOfOrNull { it.id } ?: 0L) + 1L
        persistPlans(listOf(plan.copy(id = nextId, title = "${plan.title} (Copy)")) + _plans.value)
    }

    fun cycleFlowNodeStatus(planId: Long, nodeId: String) {
        val next = _plans.value.map { p ->
            if (p.id != planId) p
            else p.copy(nodes = p.nodes.map { n ->
                if (n.id != nodeId) n
                else {
                    val s = when (n.status) {
                        "todo" -> "active"
                        "active" -> "done"
                        else -> "todo"
                    }
                    n.copy(status = s)
                }
            })
        }
        persistPlans(next)
    }

    fun quickAddPlanItem(planId: Long, label: String) {
        if (label.isBlank()) return
        val next = _plans.value.map { p ->
            if (p.id != planId) p
            else if (p.type == "text") p.copy(textPoints = p.textPoints + label.trim())
            else p.copy(nodes = p.nodes + PlanNode(id = "${p.nodes.size + 1}", label = label.trim(), status = "todo"))
        }
        persistPlans(next)
    }

    fun importPlansJson(raw: String): Boolean = runCatching {
        val decoded = json.decodeFromString<List<PlanItem>>(raw)
        persistPlans(decoded)
        true
    }.getOrDefault(false)

    fun resetPlansBaseline() {
        viewModelScope.launch {
            repo.deleteLocalOverride("planning.json")
            _plans.value = repo.loadPlans()
        }
    }

    private fun persistPlans(list: List<PlanItem>) {
        _plans.value = list
        viewModelScope.launch {
            repo.savePlans(list)
            syncManager.queuePush("data/planning.json", json.encodeToString(list), _githubConfig.value)
        }
    }

    // --- Wealth ---
    fun updateWealthMetric(type: String, value: Double) {
        val cur = _wealth.value
        val ov = cur.overview
        val updatedOv = when (type) {
            "netWorth" -> {
                val hist = if (ov.netWorthHistory.isNotEmpty()) {
                    ov.netWorthHistory.dropLast(1) + ov.netWorthHistory.last().copy(value = value)
                } else ov.netWorthHistory
                ov.copy(netWorth = value, netWorthHistory = hist)
            }
            "monthlyIncome" -> {
                val sav = value - ov.monthlyExpenses
                val rate = if (value > 0) ((sav / value) * 100.0).toInt().toDouble() else 0.0
                ov.copy(monthlyIncome = value, savings = sav, savingsRate = rate)
            }
            "monthlyExpenses" -> {
                val sav = ov.monthlyIncome - value
                val rate = if (ov.monthlyIncome > 0) ((sav / ov.monthlyIncome) * 100.0).toInt().toDouble() else 0.0
                ov.copy(monthlyExpenses = value, savings = sav, savingsRate = rate)
            }
            else -> {
                val rate = if (ov.monthlyIncome > 0) ((value / ov.monthlyIncome) * 100.0).toInt().toDouble() else 0.0
                ov.copy(savings = value, savingsRate = rate)
            }
        }
        persistWealth(cur.copy(overview = updatedOv))
    }

    fun addWealthTransaction(title: String, amount: Double, isIncome: Boolean, category: String, dateStr: String) {
        if (title.isBlank() || amount <= 0) return
        val cur = _wealth.value
        val tx = WealthTransaction(
            id = "tx-${System.currentTimeMillis()}",
            title = title.trim(),
            amount = if (isIncome) amount else -amount,
            type = if (isIncome) "income" else "expense",
            category = category,
            date = dateStr
        )
        val ov = cur.overview
        val newNw = if (isIncome) ov.netWorth + amount else (ov.netWorth - amount).coerceAtLeast(0.0)
        val newInc = if (isIncome) ov.monthlyIncome + amount else ov.monthlyIncome
        val newExp = if (!isIncome) ov.monthlyExpenses + amount else ov.monthlyExpenses
        val newSav = newInc - newExp
        val newRate = if (newInc > 0) ((newSav / newInc) * 100).toInt().toDouble() else 0.0

        val updatedCats = if (!isIncome) {
            val colors = listOf("#f87171", "#fb923c", "#facc15", "#2dd4bf", "#38bdf8", "#818cf8", "#c084fc", "#f472b6")
            val cats = cur.expenseBreakdown.categories.toMutableList()
            val idx = cats.indexOfFirst { it.name.equals(category, ignoreCase = true) }
            if (idx >= 0) {
                cats[idx] = cats[idx].copy(amount = cats[idx].amount + amount)
            } else {
                cats.add(ExpenseCategoryBreakdown(category.lowercase(), category, amount, 0.0, colors[cats.size % colors.size]))
            }
            val tot = cats.sumOf { it.amount }
            val finalCats = cats.map { it.copy(percentage = if (tot > 0) ((it.amount / tot) * 100).toInt().toDouble() else 0.0) }
            cur.expenseBreakdown.copy(total = tot, categories = finalCats)
        } else cur.expenseBreakdown

        val cashflow = cur.incomeVsExpenses.toMutableList()
        if (cashflow.isNotEmpty()) {
            val last = cashflow.last()
            cashflow[cashflow.lastIndex] = last.copy(
                income = if (isIncome) last.income + amount else last.income,
                expenses = if (!isIncome) last.expenses + amount else last.expenses
            )
        }

        persistWealth(
            cur.copy(
                overview = ov.copy(netWorth = newNw, monthlyIncome = newInc, monthlyExpenses = newExp, savings = newSav, savingsRate = newRate),
                expenseBreakdown = updatedCats,
                incomeVsExpenses = cashflow,
                recentTransactions = listOf(tx) + cur.recentTransactions
            )
        )
    }

    fun deleteWealthTransaction(txId: String) {
        val cur = _wealth.value
        val tx = cur.recentTransactions.find { it.id == txId } ?: return
        val isIncome = tx.type == "income" || tx.amount > 0
        val absAmt = kotlin.math.abs(tx.amount)
        val ov = cur.overview
        val newNw = if (isIncome) (ov.netWorth - absAmt).coerceAtLeast(0.0) else ov.netWorth + absAmt
        val newInc = if (isIncome) (ov.monthlyIncome - absAmt).coerceAtLeast(0.0) else ov.monthlyIncome
        val newExp = if (!isIncome) (ov.monthlyExpenses - absAmt).coerceAtLeast(0.0) else ov.monthlyExpenses
        val newSav = newInc - newExp
        val newRate = if (newInc > 0) ((newSav / newInc) * 100).toInt().toDouble() else 0.0
        persistWealth(
            cur.copy(
                overview = ov.copy(netWorth = newNw, monthlyIncome = newInc, monthlyExpenses = newExp, savings = newSav, savingsRate = newRate),
                recentTransactions = cur.recentTransactions.filterNot { it.id == txId }
            )
        )
    }

    fun addWealthBill(title: String, amount: Double, day: String, month: String, daysLeft: String) {
        val bill = UpcomingBill("up-${System.currentTimeMillis()}", title.trim(), amount, day.ifBlank { "15" }, month, if (daysLeft.isBlank()) "Soon" else "$daysLeft days")
        persistWealth(_wealth.value.copy(upcomingPayments = listOf(bill) + _wealth.value.upcomingPayments))
    }

    fun deleteWealthBill(id: String) =
        persistWealth(_wealth.value.copy(upcomingPayments = _wealth.value.upcomingPayments.filterNot { it.id == id }))

    fun toggleBillPaid(id: String) {
        val map = _paidBills.value.toMutableMap()
        map[id] = !(map[id] ?: false)
        _paidBills.value = map
    }

    fun addWealthSubscription(name: String, cost: Double) {
        val sub = SubscriptionItem("sub-${System.currentTimeMillis()}", name.trim(), cost)
        persistWealth(_wealth.value.copy(subscriptions = _wealth.value.subscriptions + sub))
    }

    fun deleteWealthSubscription(id: String) =
        persistWealth(_wealth.value.copy(subscriptions = _wealth.value.subscriptions.filterNot { it.id == id }))

    fun advanceWealthMonth(): String {
        val monthsOrder = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val cur = _wealth.value
        val lastMonth = cur.incomeVsExpenses.lastOrNull()?.month ?: "Sep"
        val nextMonth = monthsOrder[(monthsOrder.indexOf(lastMonth) + 1) % 12]
        val inc = cur.overview.monthlyIncome
        val exp = cur.overview.monthlyExpenses
        val nextNw = cur.overview.netWorth + (inc - exp)
        val updated = cur.copy(
            overview = cur.overview.copy(
                netWorth = nextNw,
                netWorthHistory = (cur.overview.netWorthHistory + MonthValuePoint(nextMonth, nextNw)).takeLast(6)
            ),
            incomeVsExpenses = (cur.incomeVsExpenses + MonthlyCashflow(nextMonth, inc, exp)).takeLast(6)
        )
        persistWealth(updated)
        return nextMonth
    }

    fun importWealthJson(raw: String): Boolean = runCatching {
        val decoded = json.decodeFromString<WealthData>(raw)
        persistWealth(decoded)
        true
    }.getOrDefault(false)

    fun resetWealthBaseline() {
        viewModelScope.launch {
            repo.deleteLocalOverride("wealth.json")
            _wealth.value = repo.loadWealth()
        }
    }

    private fun persistWealth(data: WealthData) {
        viewModelScope.launch {
            val saved = repo.saveWealth(data)
            _wealth.value = saved
            syncManager.queuePush("data/wealth.json", json.encodeToString(saved), _githubConfig.value)
        }
    }

    // --- Memories ---
    fun addMemory(item: MemoryItem) = persistMemories(MemoriesStore(listOf(item) + _memories.value.memories))
    fun toggleMemoryFavorite(id: String) = persistMemories(
        MemoriesStore(_memories.value.memories.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it })
    )
    fun deleteMemory(id: String) = persistMemories(MemoriesStore(_memories.value.memories.filterNot { it.id == id }))
    fun importMemoriesJson(raw: String): Boolean = runCatching {
        persistMemories(json.decodeFromString<MemoriesStore>(raw)); true
    }.getOrDefault(false)
    fun resetMemoriesBaseline() = viewModelScope.launch {
        repo.deleteLocalOverride("memories.json"); _memories.value = repo.loadMemories()
    }
    private fun persistMemories(store: MemoriesStore) {
        _memories.value = store
        viewModelScope.launch {
            repo.saveMemories(store)
            syncManager.queuePush("data/memories.json", json.encodeToString(store), _githubConfig.value)
        }
    }

    // --- Life Checklist ---
    fun saveChecklistItem(item: ChecklistItem) {
        val exists = _checklist.value.items.any { it.id == item.id }
        val next = if (exists) _checklist.value.items.map { if (it.id == item.id) item else it } else listOf(item) + _checklist.value.items
        persistChecklist(ChecklistStore(next))
    }
    fun toggleChecklistItem(id: String) = persistChecklist(
        ChecklistStore(_checklist.value.items.map { if (it.id == id) it.copy(completed = !it.completed) else it })
    )
    fun deleteChecklistItem(id: String) = persistChecklist(ChecklistStore(_checklist.value.items.filterNot { it.id == id }))
    fun importChecklistJson(raw: String): Boolean = runCatching {
        persistChecklist(json.decodeFromString<ChecklistStore>(raw)); true
    }.getOrDefault(false)
    fun resetChecklistBaseline() = viewModelScope.launch {
        repo.deleteLocalOverride("life-checklist.json"); _checklist.value = repo.loadChecklist()
    }
    private fun persistChecklist(store: ChecklistStore) {
        _checklist.value = store
        viewModelScope.launch {
            repo.saveChecklist(store)
            syncManager.queuePush("data/life-checklist.json", json.encodeToString(store), _githubConfig.value)
        }
    }

    // --- Rulebook ---
    fun saveRule(rule: RuleItem) {
        val exists = _rulebook.value.rules.any { it.id == rule.id }
        val next = if (exists) _rulebook.value.rules.map { if (it.id == rule.id) rule else it } else _rulebook.value.rules + rule
        persistRulebook(_rulebook.value.copy(rules = next))
    }
    fun deleteRule(id: String) = persistRulebook(_rulebook.value.copy(rules = _rulebook.value.rules.filterNot { it.id == id }))
    fun importRulebookJson(raw: String): Boolean = runCatching {
        persistRulebook(json.decodeFromString<RulebookStore>(raw)); true
    }.getOrDefault(false)
    fun resetRulebookBaseline() = viewModelScope.launch {
        repo.deleteLocalOverride("rulebook.json"); _rulebook.value = repo.loadRulebook()
    }
    private fun persistRulebook(store: RulebookStore) {
        _rulebook.value = store
        viewModelScope.launch {
            repo.saveRulebook(store)
            syncManager.queuePush("data/rulebook.json", json.encodeToString(store), _githubConfig.value)
        }
    }

    // --- Knowledge Vault ---
    fun updateVault(store: VaultStore) {
        _vault.value = store
        viewModelScope.launch {
            repo.saveVault(store)
            syncManager.queuePush("data/vault.json", json.encodeToString(store), _githubConfig.value)
        }
    }
    fun importVaultJson(raw: String): Boolean = runCatching {
        updateVault(json.decodeFromString<VaultStore>(raw)); true
    }.getOrDefault(false)
    fun resetVaultBaseline() = viewModelScope.launch {
        repo.deleteLocalOverride("vault.json"); _vault.value = repo.loadVault()
    }

    // --- Notepad ---
    fun updateScratchpad(text: String) = persistNotepad(_notepad.value.copy(scratchpad = text))
    fun saveNote(note: NoteItem) {
        val exists = _notepad.value.notes.any { it.id == note.id }
        val next = if (exists) _notepad.value.notes.map { if (it.id == note.id) note else it } else listOf(note) + _notepad.value.notes
        persistNotepad(_notepad.value.copy(notes = next))
    }
    fun deleteNote(id: String) = persistNotepad(_notepad.value.copy(notes = _notepad.value.notes.filterNot { it.id == id }))
    fun importNotepadJson(raw: String): Boolean = runCatching {
        persistNotepad(json.decodeFromString<NotepadStore>(raw)); true
    }.getOrDefault(false)
    fun resetNotepadBaseline() = viewModelScope.launch {
        repo.deleteLocalOverride("notepad.json"); _notepad.value = repo.loadNotepad()
    }
    private fun persistNotepad(store: NotepadStore) {
        _notepad.value = store
        viewModelScope.launch {
            repo.saveNotepad(store)
            syncManager.queuePush("data/notepad.json", json.encodeToString(store), _githubConfig.value)
        }
    }

    // --- Notifications & GitHub ---
    fun saveNotifications(list: List<CustomNotificationItem>) {
        _notifications.value = list
        repo.saveNotifications(list)
    }

    fun updateGitHubConfig(config: GitHubSyncConfig) {
        _githubConfig.value = config
        repo.saveGitHubConfig(config)
        syncManager.refreshConfiguredState(config)
    }

    fun pushAllToGitHub(onComplete: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val payload = mapOf(
                "data/habit.json" to json.encodeToString(_habits.value),
                "data/challenges.json" to json.encodeToString(_challenges.value),
                "data/planning.json" to json.encodeToString(_plans.value),
                "data/wealth.json" to json.encodeToString(_wealth.value),
                "data/memories.json" to json.encodeToString(_memories.value),
                "data/life-checklist.json" to json.encodeToString(_checklist.value),
                "data/rulebook.json" to json.encodeToString(_rulebook.value),
                "data/vault.json" to json.encodeToString(_vault.value),
                "data/notepad.json" to json.encodeToString(_notepad.value)
            )
            onComplete(syncManager.pushNow(_githubConfig.value, payload))
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repo.clearAllLocalData()
            _heightCm.value = repo.getHeightCm()
            _weightKg.value = repo.getWeightKg()
            _waterGlasses.value = 0
            _primaryIntent.value = repo.getPrimaryIntent()
            _todos.value = repo.getDashboardTodos()
            _notifications.value = repo.getNotifications()
            _githubConfig.value = repo.getGitHubConfig()
            loadAllModules()
        }
    }
}
