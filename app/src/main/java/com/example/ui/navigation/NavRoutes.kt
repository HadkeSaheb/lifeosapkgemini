package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object Dashboard : AppRoute
    @Serializable data class DailyLog(val initialDate: String? = null) : AppRoute
    @Serializable data object Habits : AppRoute
    @Serializable data object Challenges : AppRoute
    @Serializable data object Planning : AppRoute
    @Serializable data object Wealth : AppRoute
    @Serializable data object Memories : AppRoute
    @Serializable data object Checklist : AppRoute
    @Serializable data object Rulebook : AppRoute
    @Serializable data object Vault : AppRoute
    @Serializable data object Notepad : AppRoute
}

enum class LifeSection(
    val id: String,
    val label: String,
    val group: String
) {
    DASHBOARD("dashboard", "Dashboard", "Main"),
    DAILY_LOG("daily-log", "Daily Log", "Daily & Growth"),
    HABIT_TRACKER("habit-tracker", "Habit Tracker", "Daily & Growth"),
    CHALLENGES("challenges", "Challenges", "Daily & Growth"),
    PLANNING("planning", "Planning", "Strategy & Wealth"),
    WEALTH("wealth", "Wealth", "Strategy & Wealth"),
    MEMORIES("memories", "Memories", "Life & Wisdom"),
    LIFE_CHECKLIST("life-checklist", "Life Checklist", "Life & Wisdom"),
    RULEBOOK("rulebook", "Rulebook", "Life & Wisdom"),
    KNOWLEDGE_VAULT("knowledge-vault", "Knowledge Vault", "Life & Wisdom"),
    NOTEPAD("notepad", "Notepad", "Life & Wisdom");

    companion object {
        fun fromId(id: String?): LifeSection = entries.find { it.id == id } ?: DASHBOARD
    }
}
