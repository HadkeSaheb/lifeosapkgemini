package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

class LifeOsRepository(private val context: Context) {

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        isLenient = true
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences("lifeos_prefs", Context.MODE_PRIVATE)

    private val storeDir: File = File(context.filesDir, "lifeos_store").apply { mkdirs() }

    private fun readAssetText(assetPath: String): String? = runCatching {
        context.assets.open(assetPath).bufferedReader().use { it.readText() }
    }.getOrNull()

    private fun readLocalOrAsset(fileName: String, assetPath: String): String? {
        val localFile = File(storeDir, fileName)
        if (localFile.exists()) {
            val content = runCatching { localFile.readText() }.getOrNull()
            if (!content.isNullOrBlank()) return content
        }
        return readAssetText(assetPath)
    }

    suspend fun writeLocalJson(fileName: String, content: String) = withContext(Dispatchers.IO) {
        File(storeDir, fileName).writeText(content)
    }

    fun deleteLocalOverride(fileName: String) {
        File(storeDir, fileName).delete()
    }

    // --- Settings & Daily Dashboard Prefs ---
    fun isDarkTheme(): Boolean = prefs.getBoolean("app_theme_dark", true)
    fun setDarkTheme(isDark: Boolean) = prefs.edit().putBoolean("app_theme_dark", isDark).apply()

    fun isAppLockEnabled(): Boolean = prefs.getBoolean("app_lock_enabled", true)
    fun setAppLockEnabled(enabled: Boolean) = prefs.edit().putBoolean("app_lock_enabled", enabled).apply()

    fun getHeightCm(): String = prefs.getString("user_height_cm", "178") ?: "178"
    fun setHeightCm(h: String) = prefs.edit().putString("user_height_cm", h).apply()

    fun getWeightKg(): String = prefs.getString("user_weight_kg", "68") ?: "68"
    fun setWeightKg(w: String) = prefs.edit().putString("user_weight_kg", w).apply()

    fun getWaterGlasses(dateKey: String): Int {
        val savedDate = prefs.getString("water_date", "")
        if (savedDate != dateKey) {
            prefs.edit().putString("water_date", dateKey).putInt("water_glasses", 0).apply()
            return 0
        }
        return prefs.getInt("water_glasses", 0)
    }

    fun setWaterGlasses(dateKey: String, count: Int) {
        prefs.edit().putString("water_date", dateKey).putInt("water_glasses", count.coerceIn(0, 8)).apply()
    }

    fun getPrimaryIntent(): String =
        prefs.getString("primary_intent", "Build unstoppable momentum across deep work and discipline.")
            ?: "Build unstoppable momentum across deep work and discipline."

    fun setPrimaryIntent(intent: String) = prefs.edit().putString("primary_intent", intent).apply()

    fun isKaizenCompounded(dateKey: String): Boolean =
        prefs.getBoolean("kaizen_compounded_$dateKey", false)

    fun setKaizenCompounded(dateKey: String, compounded: Boolean) =
        prefs.edit().putBoolean("kaizen_compounded_$dateKey", compounded).apply()

    fun getDashboardTodos(): List<DashboardTodo> {
        val raw = prefs.getString("dashboard_todos_v2", null)
        if (!raw.isNullOrBlank()) {
            runCatching { return json.decodeFromString<List<DashboardTodo>>(raw) }
        }
        return listOf(
            DashboardTodo("t1", "Deep work block (90m)", false),
            DashboardTodo("t2", "Complete physical training", false),
            DashboardTodo("t3", "Log evening reflection", false)
        )
    }

    fun saveDashboardTodos(todos: List<DashboardTodo>) {
        prefs.edit().putString("dashboard_todos_v2", json.encodeToString(todos)).apply()
    }

    // --- GitHub Config ---
    fun getGitHubConfig(): GitHubSyncConfig {
        val raw = prefs.getString("github_sync_config", null)
        if (!raw.isNullOrBlank()) {
            runCatching { return json.decodeFromString<GitHubSyncConfig>(raw) }
        }
        return GitHubSyncConfig()
    }

    fun saveGitHubConfig(config: GitHubSyncConfig) {
        prefs.edit().putString("github_sync_config", json.encodeToString(config)).apply()
    }

    // --- Custom Notifications ---
    fun getNotifications(): List<CustomNotificationItem> {
        val raw = prefs.getString("custom_notifications", null)
        if (!raw.isNullOrBlank()) {
            runCatching { return json.decodeFromString<List<CustomNotificationItem>>(raw) }
        }
        return defaultNotifications()
    }

    fun saveNotifications(list: List<CustomNotificationItem>) {
        prefs.edit().putString("custom_notifications", json.encodeToString(list)).apply()
    }

    // --- Module Loaders ---
    suspend fun loadDailyLogs(): Map<String, DailyLogEntry> = withContext(Dispatchers.IO) {
        val merged = mutableMapOf<String, DailyLogEntry>()
        val monthFiles = runCatching {
            context.assets.list("data/daily-log/2026")?.toList().orEmpty()
        }.getOrDefault(emptyList())

        for (file in monthFiles) {
            if (!file.endsWith(".json")) continue
            val text = readAssetText("data/daily-log/2026/$file") ?: continue
            runCatching {
                val decoded = json.decodeFromString<Map<String, DailyLogEntry>>(text)
                merged.putAll(decoded)
            }
        }

        val localFile = File(storeDir, "daily_logs.json")
        if (localFile.exists()) {
            runCatching {
                val localDecoded = json.decodeFromString<Map<String, DailyLogEntry>>(localFile.readText())
                merged.putAll(localDecoded)
            }
        }
        merged
    }

    suspend fun saveDailyLogsOverride(allLogs: Map<String, DailyLogEntry>) {
        writeLocalJson("daily_logs.json", json.encodeToString(allLogs))
    }

    suspend fun loadKeyEvents(): Map<String, KeyEventItem> = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("key-events.json", "data/key-events.json") ?: return@withContext emptyMap()
        runCatching { json.decodeFromString<Map<String, KeyEventItem>>(raw) }.getOrDefault(emptyMap())
    }

    suspend fun loadHabits(): HabitStore = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("habit.json", "data/habit.json") ?: return@withContext HabitStore()
        runCatching { json.decodeFromString<HabitStore>(raw) }.getOrDefault(HabitStore())
    }

    suspend fun saveHabits(store: HabitStore) {
        writeLocalJson("habit.json", json.encodeToString(store))
    }

    suspend fun loadChallenges(): ChallengesStore = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("challenges.json", "data/challenges.json") ?: return@withContext ChallengesStore()
        runCatching { json.decodeFromString<ChallengesStore>(raw) }.getOrDefault(ChallengesStore())
    }

    suspend fun saveChallenges(store: ChallengesStore) {
        writeLocalJson("challenges.json", json.encodeToString(store))
    }

    suspend fun loadPlans(): List<PlanItem> = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("planning.json", "data/planning.json") ?: return@withContext emptyList()
        runCatching { json.decodeFromString<List<PlanItem>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun savePlans(plans: List<PlanItem>) {
        writeLocalJson("planning.json", json.encodeToString(plans))
    }

    suspend fun loadWealth(): WealthData = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("wealth.json", "data/wealth.json") ?: return@withContext enforceSixMonthWindow(WealthData())
        val parsed = runCatching { json.decodeFromString<WealthData>(raw) }.getOrDefault(WealthData())
        enforceSixMonthWindow(parsed)
    }

    suspend fun saveWealth(data: WealthData): WealthData {
        val sanitized = enforceSixMonthWindow(data)
        writeLocalJson("wealth.json", json.encodeToString(sanitized))
        return sanitized
    }

    fun enforceSixMonthWindow(raw: WealthData): WealthData {
        val monthsOrder = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val cashflowList = if (raw.incomeVsExpenses.isEmpty()) {
            listOf("Apr", "May", "Jun", "Jul", "Aug", "Sep").map { MonthlyCashflow(it, 0.0, 0.0) }
        } else {
            raw.incomeVsExpenses.takeLast(6)
        }
        val netWorthHist = if (raw.overview.netWorthHistory.isEmpty()) {
            cashflowList.map { MonthValuePoint(it.month, raw.overview.netWorth) }
        } else {
            raw.overview.netWorthHistory.takeLast(6)
        }
        val activeMonths = cashflowList.map { it.month }
        val startM = activeMonths.firstOrNull() ?: "Apr"
        val endM = activeMonths.lastOrNull() ?: "Sep"
        val filteredTx = raw.recentTransactions.filter { tx ->
            if (tx.date.isBlank()) true
            else {
                val found = monthsOrder.find { m -> tx.date.contains(m, ignoreCase = true) }
                found == null || activeMonths.contains(found)
            }
        }
        return raw.copy(
            activeWindow = ActiveWindow(
                startMonth = startM,
                endMonth = endM,
                totalMonths = activeMonths.size,
                maxRetentionMonths = 6,
                activeMonths = activeMonths
            ),
            overview = raw.overview.copy(netWorthHistory = netWorthHist),
            incomeVsExpenses = cashflowList,
            recentTransactions = filteredTx
        )
    }

    suspend fun loadMemories(): MemoriesStore = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("memories.json", "data/memories.json") ?: return@withContext MemoriesStore()
        runCatching { json.decodeFromString<MemoriesStore>(raw) }.getOrDefault(MemoriesStore())
    }

    suspend fun saveMemories(store: MemoriesStore) {
        writeLocalJson("memories.json", json.encodeToString(store))
    }

    suspend fun loadChecklist(): ChecklistStore = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("life-checklist.json", "data/life-checklist.json") ?: return@withContext ChecklistStore()
        runCatching { json.decodeFromString<ChecklistStore>(raw) }.getOrDefault(ChecklistStore())
    }

    suspend fun saveChecklist(store: ChecklistStore) {
        writeLocalJson("life-checklist.json", json.encodeToString(store))
    }

    suspend fun loadRulebook(): RulebookStore = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("rulebook.json", "data/rulebook.json") ?: return@withContext RulebookStore()
        runCatching { json.decodeFromString<RulebookStore>(raw) }.getOrDefault(RulebookStore())
    }

    suspend fun saveRulebook(store: RulebookStore) {
        writeLocalJson("rulebook.json", json.encodeToString(store))
    }

    suspend fun loadVault(): VaultStore = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("vault.json", "data/vault.json") ?: return@withContext VaultStore()
        runCatching { json.decodeFromString<VaultStore>(raw) }.getOrDefault(VaultStore())
    }

    suspend fun saveVault(store: VaultStore) {
        writeLocalJson("vault.json", json.encodeToString(store))
    }

    suspend fun loadNotepad(): NotepadStore = withContext(Dispatchers.IO) {
        val raw = readLocalOrAsset("notepad.json", "data/notepad.json") ?: return@withContext NotepadStore()
        runCatching { json.decodeFromString<NotepadStore>(raw) }.getOrDefault(NotepadStore())
    }

    suspend fun saveNotepad(store: NotepadStore) {
        writeLocalJson("notepad.json", json.encodeToString(store))
    }

    suspend fun clearAllLocalData() = withContext(Dispatchers.IO) {
        val keepDark = isDarkTheme()
        val keepLock = isAppLockEnabled()
        prefs.edit().clear().apply()
        setDarkTheme(keepDark)
        setAppLockEnabled(keepLock)
        storeDir.listFiles()?.forEach { it.delete() }
    }

    fun getTodayKey(): String = LocalDate.now().toString()

    companion object {
        fun defaultNotifications(): List<CustomNotificationItem> = listOf(
            CustomNotificationItem(
                id = "default-water-interval",
                title = "Hydration Break",
                message = "Time to drink a full glass of water, fix your posture, and take a deep breath.",
                scheduleType = "interval",
                time = "08:00",
                startTime = "08:00",
                endTime = "21:00",
                intervalMinutes = 30,
                frequency = "daily",
                targetTab = "habit-tracker",
                enabled = true,
                createdAt = "2026-01-01T00:00:00.000Z"
            ),
            CustomNotificationItem(
                id = "default-morning",
                title = "Morning Briefing",
                message = "Review today's top 3 strategic tasks and habit checklist.",
                scheduleType = "time",
                time = "08:00",
                frequency = "daily",
                targetTab = "dashboard",
                enabled = true,
                createdAt = "2026-01-01T00:00:00.000Z"
            ),
            CustomNotificationItem(
                id = "default-evening",
                title = "Night Reflection",
                message = "Time for your Daily Log: score your day, celebrate wins, and clear your mind.",
                scheduleType = "time",
                time = "21:30",
                frequency = "daily",
                targetTab = "daily-log",
                enabled = true,
                createdAt = "2026-01-01T00:00:00.000Z"
            )
        )
    }
}
