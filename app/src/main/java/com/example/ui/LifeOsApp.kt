package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.data.model.SyncStatus
import com.example.ui.components.ArchiveMark
import com.example.ui.navigation.AppRoute
import com.example.ui.navigation.LifeSection
import com.example.ui.screens.*
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import com.example.viewmodel.LifeOsViewModel
import kotlinx.coroutines.launch

private fun sectionIcon(section: LifeSection): ImageVector = when (section) {
    LifeSection.DASHBOARD -> Icons.Default.Home
    LifeSection.DAILY_LOG -> Icons.AutoMirrored.Filled.MenuBook
    LifeSection.HABIT_TRACKER -> Icons.Default.CheckCircle
    LifeSection.CHALLENGES -> Icons.Default.EmojiEvents
    LifeSection.PLANNING -> Icons.Default.Explore
    LifeSection.WEALTH -> Icons.Default.AccountBalanceWallet
    LifeSection.MEMORIES -> Icons.Default.PhotoLibrary
    LifeSection.LIFE_CHECKLIST -> Icons.Default.Checklist
    LifeSection.RULEBOOK -> Icons.Default.Gavel
    LifeSection.KNOWLEDGE_VAULT -> Icons.Default.LibraryBooks
    LifeSection.NOTEPAD -> Icons.Default.EditNote
}

private fun sectionRoute(section: LifeSection, dailyLogDate: String? = null): AppRoute = when (section) {
    LifeSection.DASHBOARD -> AppRoute.Dashboard
    LifeSection.DAILY_LOG -> AppRoute.DailyLog(dailyLogDate)
    LifeSection.HABIT_TRACKER -> AppRoute.Habits
    LifeSection.CHALLENGES -> AppRoute.Challenges
    LifeSection.PLANNING -> AppRoute.Planning
    LifeSection.WEALTH -> AppRoute.Wealth
    LifeSection.MEMORIES -> AppRoute.Memories
    LifeSection.LIFE_CHECKLIST -> AppRoute.Checklist
    LifeSection.RULEBOOK -> AppRoute.Rulebook
    LifeSection.KNOWLEDGE_VAULT -> AppRoute.Vault
    LifeSection.NOTEPAD -> AppRoute.Notepad
}

@Composable
fun LifeOsApp(
    viewModel: LifeOsViewModel,
    widthSizeClass: WindowWidthSizeClass,
    pendingTargetTab: String?,
    onConsumedTargetTab: () -> Unit
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val isAppLockEnabled by viewModel.isAppLockEnabled.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val showFaceLock by viewModel.showFaceLock.collectAsStateWithLifecycle()

    if (isAppLockEnabled && !isUnlocked) {
        if (showFaceLock) {
            FakeFaceLockScreen(
                onProceedToPin = { viewModel.proceedToPinLock() },
                onInstantUnlock = { viewModel.unlockApp() }
            )
        } else {
            PinLockScreen(
                onUnlocked = { viewModel.unlockApp() }
            )
        }
        return
    }

    val colors = LocalLifeOsColors.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showSettings by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }

    // Collect all reactive flows
    val dailyLogs by viewModel.dailyLogs.collectAsStateWithLifecycle()
    val keyEvents by viewModel.keyEvents.collectAsStateWithLifecycle()
    val habitStore by viewModel.habits.collectAsStateWithLifecycle()
    val challenges by viewModel.challenges.collectAsStateWithLifecycle()
    val plans by viewModel.plans.collectAsStateWithLifecycle()
    val wealth by viewModel.wealth.collectAsStateWithLifecycle()
    val paidBills by viewModel.paidBills.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val checklist by viewModel.checklist.collectAsStateWithLifecycle()
    val rulebook by viewModel.rulebook.collectAsStateWithLifecycle()
    val vault by viewModel.vault.collectAsStateWithLifecycle()
    val notepad by viewModel.notepad.collectAsStateWithLifecycle()

    val todos by viewModel.todos.collectAsStateWithLifecycle()
    val primaryIntent by viewModel.primaryIntent.collectAsStateWithLifecycle()
    val heightCm by viewModel.heightCm.collectAsStateWithLifecycle()
    val weightKg by viewModel.weightKg.collectAsStateWithLifecycle()
    val waterGlasses by viewModel.waterGlasses.collectAsStateWithLifecycle()
    val kaizenRefreshTick by viewModel.kaizenRefreshTick.collectAsStateWithLifecycle()

    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val githubConfig by viewModel.githubConfig.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncManager.status.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncManager.lastMessage.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentSection = remember(navBackStackEntry) {
        val dest = navBackStackEntry?.destination
        when {
            dest?.hasRoute<AppRoute.DailyLog>() == true -> LifeSection.DAILY_LOG
            dest?.hasRoute<AppRoute.Habits>() == true -> LifeSection.HABIT_TRACKER
            dest?.hasRoute<AppRoute.Challenges>() == true -> LifeSection.CHALLENGES
            dest?.hasRoute<AppRoute.Planning>() == true -> LifeSection.PLANNING
            dest?.hasRoute<AppRoute.Wealth>() == true -> LifeSection.WEALTH
            dest?.hasRoute<AppRoute.Memories>() == true -> LifeSection.MEMORIES
            dest?.hasRoute<AppRoute.Checklist>() == true -> LifeSection.LIFE_CHECKLIST
            dest?.hasRoute<AppRoute.Rulebook>() == true -> LifeSection.RULEBOOK
            dest?.hasRoute<AppRoute.Vault>() == true -> LifeSection.KNOWLEDGE_VAULT
            dest?.hasRoute<AppRoute.Notepad>() == true -> LifeSection.NOTEPAD
            else -> LifeSection.DASHBOARD
        }
    }

    fun navigateToSection(section: LifeSection, dailyLogDate: String? = null) {
        navController.navigate(sectionRoute(section, dailyLogDate)) {
            popUpTo<AppRoute.Dashboard> {
                saveState = true
            }
            launchSingleTop = true
            restoreState = dailyLogDate == null
        }
    }

    // Handle deep-link tab jump when tapped from a notification
    LaunchedEffect(pendingTargetTab) {
        if (!pendingTargetTab.isNullOrBlank()) {
            navigateToSection(LifeSection.fromId(pendingTargetTab))
            onConsumedTargetTab()
        }
    }

    val isExpandedLayout = widthSizeClass != WindowWidthSizeClass.Compact
    val activeNotifCount = notifications.count { it.enabled }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.rail,
                drawerContentColor = colors.ink,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ArchiveMark(size = 28.dp)
                        Column {
                            Text("LIFE-OS", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                            Text("Personal Archive Studio", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                        }
                    }

                    HorizontalDivider(color = colors.edge)

                    val groups = listOf("Main", "Daily & Growth", "Strategy & Wealth", "Life & Wisdom")
                    groups.forEach { grp ->
                        Text(
                            grp.uppercase(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.sub
                        )
                        LifeSection.entries.filter { it.group == grp }.forEach { section ->
                            val selected = currentSection == section
                            NavigationDrawerItem(
                                label = { Text(section.label) },
                                icon = { Icon(sectionIcon(section), contentDescription = section.label) },
                                selected = selected,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navigateToSection(section)
                                },
                                modifier = Modifier.testTag("drawer_nav_${section.id}"),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = colors.selection,
                                    selectedIconColor = colors.goldInk,
                                    selectedTextColor = colors.ink,
                                    unselectedContainerColor = Color.Transparent,
                                    unselectedIconColor = colors.sub,
                                    unselectedTextColor = colors.ink
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = colors.edge, modifier = Modifier.padding(vertical = 6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isDarkTheme) "Light" else "Dark")
                        }
                        if (isAppLockEnabled) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    viewModel.lockNow()
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Lock")
                            }
                        }
                    }
                }
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.paper)
        ) {
            if (isExpandedLayout) {
                NavigationRail(
                    containerColor = colors.rail,
                    contentColor = colors.ink,
                    header = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.padding(top = 8.dp).testTag("rail_menu_button")
                        ) {
                            ArchiveMark(size = 26.dp)
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LifeSection.entries.forEach { section ->
                            val selected = currentSection == section
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToSection(section) },
                                icon = { Icon(sectionIcon(section), contentDescription = section.label) },
                                label = { Text(section.label.split(" ").first(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("rail_nav_${section.id}")
                            )
                        }
                    }
                }
            }

            Scaffold(
                containerColor = colors.paper,
                topBar = {
                    Surface(
                        color = colors.rail,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("topbar_menu_button")
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Open navigation menu", tint = colors.ink)
                                }
                                ArchiveMark(size = 22.dp)
                                Text(
                                    currentSection.label.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // GitHub Sync Indicator Pill
                                Surface(
                                    onClick = { showSettings = true },
                                    modifier = Modifier.testTag("topbar_sync_pill"),
                                    shape = RoundedCornerShape(100.dp),
                                    color = colors.panel,
                                    border = BorderStroke(1.dp, colors.edge)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val dotColor = when (syncStatus) {
                                            SyncStatus.SAVED -> LifeOsPalette.Emerald
                                            SyncStatus.SYNCING -> LifeOsPalette.Amber
                                            SyncStatus.ERROR -> LifeOsPalette.Rose
                                            SyncStatus.IDLE -> LifeOsPalette.Sky
                                            SyncStatus.UNCONFIGURED -> colors.sub
                                        }
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                                        Text(
                                            when (syncStatus) {
                                                SyncStatus.SYNCING -> "Sync"
                                                SyncStatus.SAVED -> "Saved"
                                                SyncStatus.ERROR -> "Err"
                                                SyncStatus.IDLE -> "Git"
                                                SyncStatus.UNCONFIGURED -> "Local"
                                            },
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.ink
                                        )
                                    }
                                }

                                // Notifications Bell
                                BadgedBox(
                                    badge = {
                                        if (activeNotifCount > 0) {
                                            Badge(containerColor = LifeOsPalette.Gold, contentColor = LifeOsPalette.FeatureInk) {
                                                Text("$activeNotifCount")
                                            }
                                        }
                                    }
                                ) {
                                    IconButton(
                                        onClick = { showNotifications = true },
                                        modifier = Modifier.testTag("topbar_notifications_button")
                                    ) {
                                        Icon(Icons.Default.Notifications, contentDescription = "Custom notifications", tint = colors.ink)
                                    }
                                }

                                // Avatar -> Settings Dialog
                                IconButton(
                                    onClick = { showSettings = true },
                                    modifier = Modifier.testTag("topbar_settings_button")
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.img_profile_thumb),
                                        contentDescription = "Open settings and profile",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(32.dp).clip(CircleShape).border(1.5.dp, colors.gold, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!isExpandedLayout) {
                        NavigationBar(
                            containerColor = colors.rail,
                            contentColor = colors.ink,
                            tonalElevation = 0.dp
                        ) {
                            val bottomItems = listOf(
                                Triple(LifeSection.DASHBOARD, "Home", Icons.Default.Home),
                                Triple(LifeSection.LIFE_CHECKLIST, "Checklist", Icons.Default.CheckCircle),
                                Triple(LifeSection.DAILY_LOG, "Daily Log", Icons.AutoMirrored.Filled.MenuBook),
                                Triple(LifeSection.PLANNING, "Planning", Icons.Default.Explore)
                            )
                            bottomItems.forEach { (section, label, icon) ->
                                val selected = currentSection == section
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToSection(section) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("bottom_nav_${section.id}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.goldInk,
                                        selectedTextColor = colors.ink,
                                        indicatorColor = colors.selection,
                                        unselectedIconColor = colors.sub,
                                        unselectedTextColor = colors.sub
                                    )
                                )
                            }
                            NavigationBarItem(
                                selected = currentSection !in bottomItems.map { it.first },
                                onClick = { scope.launch { drawerState.open() } },
                                icon = { Icon(Icons.Default.Apps, contentDescription = "More sections") },
                                label = { Text("More", maxLines = 1) },
                                modifier = Modifier.testTag("bottom_nav_more")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.fillMaxSize().widthIn(max = 1200.dp)) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoute.Dashboard
                        ) {
                            composable<AppRoute.Dashboard> {
                                DashboardScreen(
                                    dailyLogs = dailyLogs,
                                    keyEvents = keyEvents,
                                    habitStore = habitStore,
                                    rulebook = rulebook,
                                    todos = todos,
                                    primaryIntent = primaryIntent,
                                    heightCm = heightCm,
                                    weightKg = weightKg,
                                    waterGlasses = waterGlasses,
                                    onUpdateIntent = viewModel::updatePrimaryIntent,
                                    onAddTodo = viewModel::addTodo,
                                    onToggleTodo = viewModel::toggleTodo,
                                    onDeleteTodo = viewModel::deleteTodo,
                                    onUpdateVitals = viewModel::updateVitals,
                                    onSetWaterGlasses = viewModel::setWaterGlasses,
                                    onToggleHabitToday = viewModel::toggleHabitCompletion,
                                    onOpenDailyLog = { date -> navigateToSection(LifeSection.DAILY_LOG, date) },
                                    onNavigateSection = { sec -> navigateToSection(sec) }
                                )
                            }

                            composable<AppRoute.DailyLog> { backStackEntry ->
                                val route = backStackEntry.toRoute<AppRoute.DailyLog>()
                                DailyLogScreen(
                                    initialDate = route.initialDate,
                                    dailyLogs = dailyLogs,
                                    kaizenRefreshTick = kaizenRefreshTick,
                                    isKaizenCompounded = viewModel::isKaizenCompounded,
                                    onToggleKaizen = viewModel::toggleKaizenCompounded,
                                    onSaveEntry = viewModel::saveDailyLog,
                                    onClearEntry = viewModel::clearDailyLog,
                                    exportDayJson = viewModel::exportDayJson,
                                    exportMonthJson = viewModel::exportMonthJson
                                )
                            }

                            composable<AppRoute.Habits> {
                                HabitTrackerScreen(
                                    habitStore = habitStore,
                                    json = viewModel.json,
                                    onAddHabit = viewModel::addHabit,
                                    onDeleteHabit = viewModel::deleteHabit,
                                    onToggleCompletion = viewModel::toggleHabitCompletion,
                                    onImportJson = viewModel::importHabitsJson,
                                    onResetBaseline = viewModel::resetHabitsBaseline
                                )
                            }

                            composable<AppRoute.Challenges> {
                                ChallengesScreen(
                                    store = challenges,
                                    json = viewModel.json,
                                    onSaveChallenge = viewModel::saveChallenge,
                                    onDeleteChallenge = viewModel::deleteChallenge,
                                    onToggleCheckIn = viewModel::toggleChallengeCheckIn,
                                    onClaimReward = viewModel::claimChallengeReward,
                                    onImportJson = viewModel::importChallengesJson,
                                    onResetBaseline = viewModel::resetChallengesBaseline
                                )
                            }

                            composable<AppRoute.Planning> {
                                PlanningScreen(
                                    plans = plans,
                                    json = viewModel.json,
                                    onSavePlan = viewModel::savePlan,
                                    onDeletePlan = viewModel::deletePlan,
                                    onDuplicatePlan = viewModel::duplicatePlan,
                                    onCycleFlowNodeStatus = viewModel::cycleFlowNodeStatus,
                                    onQuickAddItem = viewModel::quickAddPlanItem,
                                    onImportJson = viewModel::importPlansJson,
                                    onResetBaseline = viewModel::resetPlansBaseline
                                )
                            }

                            composable<AppRoute.Wealth> {
                                WealthScreen(
                                    wealth = wealth,
                                    paidBills = paidBills,
                                    json = viewModel.json,
                                    onUpdateMetric = viewModel::updateWealthMetric,
                                    onAddTransaction = viewModel::addWealthTransaction,
                                    onDeleteTransaction = viewModel::deleteWealthTransaction,
                                    onAddBill = viewModel::addWealthBill,
                                    onDeleteBill = viewModel::deleteWealthBill,
                                    onToggleBillPaid = viewModel::toggleBillPaid,
                                    onAddSubscription = viewModel::addWealthSubscription,
                                    onDeleteSubscription = viewModel::deleteWealthSubscription,
                                    onAdvanceMonth = viewModel::advanceWealthMonth,
                                    onImportJson = viewModel::importWealthJson,
                                    onResetBaseline = viewModel::resetWealthBaseline
                                )
                            }

                            composable<AppRoute.Memories> {
                                MemoriesScreen(
                                    store = memories,
                                    json = viewModel.json,
                                    onAddMemory = viewModel::addMemory,
                                    onToggleFavorite = viewModel::toggleMemoryFavorite,
                                    onDeleteMemory = viewModel::deleteMemory,
                                    onImportJson = viewModel::importMemoriesJson,
                                    onResetBaseline = viewModel::resetMemoriesBaseline
                                )
                            }

                            composable<AppRoute.Checklist> {
                                LifeChecklistScreen(
                                    store = checklist,
                                    json = viewModel.json,
                                    onSaveItem = viewModel::saveChecklistItem,
                                    onToggleItem = viewModel::toggleChecklistItem,
                                    onDeleteItem = viewModel::deleteChecklistItem,
                                    onImportJson = viewModel::importChecklistJson,
                                    onResetBaseline = viewModel::resetChecklistBaseline
                                )
                            }

                            composable<AppRoute.Rulebook> {
                                RulebookScreen(
                                    store = rulebook,
                                    json = viewModel.json,
                                    onSaveRule = viewModel::saveRule,
                                    onDeleteRule = viewModel::deleteRule,
                                    onImportJson = viewModel::importRulebookJson,
                                    onResetBaseline = viewModel::resetRulebookBaseline
                                )
                            }

                            composable<AppRoute.Vault> {
                                KnowledgeVaultScreen(
                                    vault = vault,
                                    json = viewModel.json,
                                    onUpdateVault = viewModel::updateVault,
                                    onImportJson = viewModel::importVaultJson,
                                    onResetBaseline = viewModel::resetVaultBaseline
                                )
                            }

                            composable<AppRoute.Notepad> {
                                NotepadScreen(
                                    store = notepad,
                                    json = viewModel.json,
                                    onUpdateScratchpad = viewModel::updateScratchpad,
                                    onSaveNote = viewModel::saveNote,
                                    onDeleteNote = viewModel::deleteNote,
                                    onImportJson = viewModel::importNotepadJson,
                                    onResetBaseline = viewModel::resetNotepadBaseline
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            isDarkTheme = isDarkTheme,
            isAppLockEnabled = isAppLockEnabled,
            githubConfig = githubConfig,
            syncStatus = syncStatus,
            syncMessage = syncMessage,
            onToggleTheme = viewModel::toggleTheme,
            onToggleAppLock = viewModel::setAppLockEnabled,
            onLockNow = {
                showSettings = false
                viewModel.lockNow()
            },
            onUpdateGitHubConfig = viewModel::updateGitHubConfig,
            onPushAllToGitHub = viewModel::pushAllToGitHub,
            onClearAllData = viewModel::clearAllLocalData,
            onDismiss = { showSettings = false }
        )
    }

    if (showNotifications) {
        CustomNotificationsDialog(
            notifications = notifications,
            onSaveList = viewModel::saveNotifications,
            onDismiss = { showNotifications = false }
        )
    }
}
