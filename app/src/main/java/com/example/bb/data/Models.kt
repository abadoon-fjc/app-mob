package com.example.bb.data

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import com.example.bb.R

data class User(
    val id: Long,
    val name: String,
    val login: String,
    val email: String,
    val balance: Long,
    val createdAt: Long
)

data class Goal(
    val id: Long,
    val userId: Long,
    val title: String,
    val target: Long,
    val saved: Long,
    val colorIndex: Int,
    val createdAt: Long
) {
    val reached: Boolean get() = saved >= target
    val remaining: Long get() = (target - saved).coerceAtLeast(0L)
    val percent: Int
        get() = if (target <= 0L) 0 else ((saved * 100L) / target).coerceIn(0L, 100L).toInt()
}

data class Expense(
    val id: Long,
    val userId: Long,
    val amount: Long,
    val category: Category,
    val note: String,
    val createdAt: Long
)

enum class Category(val key: String, @StringRes val titleRes: Int, val discretionary: Boolean) {
    FOOD("food", R.string.cat_food, false),
    TRANSPORT("transport", R.string.cat_transport, false),
    GAMES("games", R.string.cat_games, true),
    CLOTHES("clothes", R.string.cat_clothes, true),
    OTHER("other", R.string.cat_other, true);

    companion object {
        fun fromKey(key: String): Category = values().firstOrNull { it.key == key } ?: OTHER
    }
}

enum class GoalColor(@ColorRes val colorRes: Int) {
    GREEN(R.color.bb_green),
    BLUE(R.color.bb_blue),
    ORANGE(R.color.bb_orange),
    PURPLE(R.color.bb_purple);

    companion object {
        fun fromIndex(index: Int): GoalColor = values().getOrElse(index) { GREEN }
    }
}

enum class ChatRole(val key: String) {
    USER("user"),
    ASSISTANT("assistant");

    companion object {
        fun fromKey(key: String): ChatRole = values().firstOrNull { it.key == key } ?: ASSISTANT
    }
}

data class ChatMessage(
    val id: Long,
    val role: ChatRole,
    val content: String,
    val createdAt: Long
)
