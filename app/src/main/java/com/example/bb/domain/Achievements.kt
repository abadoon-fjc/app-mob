package com.example.bb.domain

import androidx.annotation.StringRes
import com.example.bb.R
import com.example.bb.data.BBRepository
import com.example.bb.data.Goal
import com.example.bb.data.User

data class AchievementItem(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val unlocked: Boolean
)

data class AchievementsState(
    val level: Int,
    val streakDays: Int,
    val items: List<AchievementItem>
)

object Achievements {

    const val MAX_LEVEL = 7

    fun calculate(
        repository: BBRepository,
        user: User,
        goals: List<Goal>,
        now: Long = System.currentTimeMillis()
    ): AchievementsState {
        val lastExtra = repository.lastDiscretionaryExpenseAt(user.id) ?: user.createdAt
        val streak = ((now - lastExtra) / BBRepository.DAY_MS).toInt().coerceAtLeast(0)
        val totalSaved = goals.sumOf { it.saved }

        val items = listOf(
            AchievementItem(R.string.ach_first_expense, R.string.ach_first_expense_desc, repository.expenseCount(user.id) >= 1),
            AchievementItem(R.string.ach_goal_50, R.string.ach_goal_50_desc, goals.any { it.percent >= 50 }),
            AchievementItem(R.string.ach_week, R.string.ach_week_desc, streak >= 7),
            AchievementItem(R.string.ach_goal_done, R.string.ach_goal_done_desc, goals.any { it.reached }),
            AchievementItem(R.string.ach_month, R.string.ach_month_desc, streak >= 30),
            AchievementItem(R.string.ach_saved_100k, R.string.ach_saved_100k_desc, totalSaved >= 100_000L)
        )
        val level = (1 + items.count { it.unlocked }).coerceAtMost(MAX_LEVEL)
        return AchievementsState(level, streak, items)
    }
}
