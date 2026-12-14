package com.example.bb.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.security.MessageDigest
import java.security.SecureRandom

class BBRepository(context: Context) {

    private val helper = BBDb(context)

    enum class TopUpResult { OK, NOT_ENOUGH_BALANCE, EXCEEDS_GOAL, INVALID }
    enum class SpendResult { OK, NOT_ENOUGH_BALANCE, INVALID }
    enum class ProfileResult { OK, LOGIN_TAKEN, EMAIL_TAKEN, ERROR }
    enum class PasswordResult { OK, WRONG_CURRENT, ERROR }

    fun register(name: String, login: String, email: String, password: String, startBalance: Long, withDemo: Boolean): Long {
        val db = helper.writableDatabase
        val normalizedEmail = email.trim().lowercase()
        val normalizedLogin = login.trim().lowercase()
        db.rawQuery("SELECT 1 FROM users WHERE email = ?", arrayOf(normalizedEmail)).use { cursor ->
            if (cursor.moveToFirst()) return EMAIL_TAKEN
        }
        db.rawQuery("SELECT 1 FROM users WHERE login = ?", arrayOf(normalizedLogin)).use { cursor ->
            if (cursor.moveToFirst()) return LOGIN_TAKEN
        }
        val now = System.currentTimeMillis()
        val salt = newSalt()
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put("name", name.trim())
                put("login", normalizedLogin)
                put("email", normalizedEmail)
                put("salt", salt)
                put("pass_hash", hash(salt, password))
                put("balance", if (withDemo) DEMO_BALANCE else startBalance)
                put("created_at", now)
            }
            val id = db.insert("users", null, values)
            if (id <= 0L) return ERROR
            if (withDemo) seedDemo(db, id, now)
            db.setTransactionSuccessful()
            return id
        } finally {
            db.endTransaction()
        }
    }

    fun login(identifier: String, password: String): Long {
        val db = helper.readableDatabase
        val key = identifier.trim().lowercase()
        return db.rawQuery(
            "SELECT id, salt, pass_hash FROM users WHERE email = ? OR login = ?",
            arrayOf(key, key)
        ).use { cursor ->
            if (!cursor.moveToFirst()) {
                ERROR
            } else {
                val salt = cursor.getString(1)
                val stored = cursor.getString(2)
                val actual = hash(salt, password)
                if (MessageDigest.isEqual(stored.toByteArray(), actual.toByteArray())) cursor.getLong(0) else ERROR
            }
        }
    }

    fun getUser(id: Long): User? {
        return helper.readableDatabase.rawQuery(
            "SELECT id, name, login, email, balance, created_at FROM users WHERE id = ?",
            arrayOf(id.toString())
        ).use { c ->
            if (c.moveToFirst()) {
                User(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4), c.getLong(5))
            } else {
                null
            }
        }
    }

    fun updateProfile(userId: Long, name: String, login: String, email: String): ProfileResult {
        val db = helper.writableDatabase
        val normalizedLogin = login.trim().lowercase()
        val normalizedEmail = email.trim().lowercase()
        if (exists(db, "login", normalizedLogin, userId)) return ProfileResult.LOGIN_TAKEN
        if (exists(db, "email", normalizedEmail, userId)) return ProfileResult.EMAIL_TAKEN
        val values = ContentValues().apply {
            put("name", name.trim())
            put("login", normalizedLogin)
            put("email", normalizedEmail)
        }
        val rows = db.update("users", values, "id = ?", arrayOf(userId.toString()))
        return if (rows > 0) ProfileResult.OK else ProfileResult.ERROR
    }

    private fun exists(db: SQLiteDatabase, column: String, value: String, exceptUserId: Long): Boolean =
        db.rawQuery(
            "SELECT 1 FROM users WHERE $column = ? AND id <> ?",
            arrayOf(value, exceptUserId.toString())
        ).use { it.moveToFirst() }

    fun changePassword(userId: Long, currentPassword: String, newPassword: String): PasswordResult {
        val db = helper.writableDatabase
        val credentials = db.rawQuery(
            "SELECT salt, pass_hash FROM users WHERE id = ?",
            arrayOf(userId.toString())
        ).use { c -> if (c.moveToFirst()) c.getString(0) to c.getString(1) else null }
            ?: return PasswordResult.ERROR
        val actual = hash(credentials.first, currentPassword)
        if (!MessageDigest.isEqual(credentials.second.toByteArray(), actual.toByteArray())) {
            return PasswordResult.WRONG_CURRENT
        }
        val salt = newSalt()
        val values = ContentValues().apply {
            put("salt", salt)
            put("pass_hash", hash(salt, newPassword))
        }
        val rows = db.update("users", values, "id = ?", arrayOf(userId.toString()))
        return if (rows > 0) PasswordResult.OK else PasswordResult.ERROR
    }

    fun deleteAccount(userId: Long): Boolean =
        helper.writableDatabase.delete("users", "id = ?", arrayOf(userId.toString())) > 0

    fun addIncome(userId: Long, amount: Long): Boolean {
        if (amount <= 0L) return false
        helper.writableDatabase.execSQL(
            "UPDATE users SET balance = balance + ? WHERE id = ?",
            arrayOf<Any>(amount, userId)
        )
        return true
    }

    fun getGoals(userId: Long): List<Goal> {
        val result = ArrayList<Goal>()
        helper.readableDatabase.rawQuery(
            "SELECT id, user_id, title, target, saved, color, created_at FROM goals " +
                    "WHERE user_id = ? ORDER BY (saved >= target) ASC, id ASC",
            arrayOf(userId.toString())
        ).use { c ->
            while (c.moveToNext()) result.add(c.toGoal())
        }
        return result
    }

    fun getGoal(goalId: Long): Goal? {
        return helper.readableDatabase.rawQuery(
            "SELECT id, user_id, title, target, saved, color, created_at FROM goals WHERE id = ?",
            arrayOf(goalId.toString())
        ).use { c ->
            if (c.moveToFirst()) c.toGoal() else null
        }
    }

    fun addGoal(userId: Long, title: String, target: Long, colorIndex: Int): Long {
        val values = ContentValues().apply {
            put("user_id", userId)
            put("title", title.trim())
            put("target", target)
            put("saved", 0L)
            put("color", colorIndex)
            put("created_at", System.currentTimeMillis())
        }
        return helper.writableDatabase.insert("goals", null, values)
    }

    fun deleteGoal(userId: Long, goalId: Long): Boolean {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val goal = getGoal(goalId)?.takeIf { it.userId == userId } ?: return false
            db.delete("goals", "id = ?", arrayOf(goalId.toString()))
            if (!goal.reached) {
                db.execSQL("UPDATE users SET balance = balance + ? WHERE id = ?", arrayOf<Any>(goal.saved, userId))
            }
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun topUp(userId: Long, goalId: Long, amount: Long): TopUpResult {
        if (amount <= 0L) return TopUpResult.INVALID
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val user = getUser(userId) ?: return TopUpResult.INVALID
            val goal = getGoal(goalId)?.takeIf { it.userId == userId } ?: return TopUpResult.INVALID
            if (amount > user.balance) return TopUpResult.NOT_ENOUGH_BALANCE
            if (amount > goal.remaining) return TopUpResult.EXCEEDS_GOAL
            db.execSQL("UPDATE users SET balance = balance - ? WHERE id = ?", arrayOf<Any>(amount, userId))
            db.execSQL("UPDATE goals SET saved = saved + ? WHERE id = ?", arrayOf<Any>(amount, goalId))
            db.setTransactionSuccessful()
            return TopUpResult.OK
        } finally {
            db.endTransaction()
        }
    }

    fun addExpense(userId: Long, amount: Long, category: Category, note: String): SpendResult {
        if (amount <= 0L) return SpendResult.INVALID
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val user = getUser(userId) ?: return SpendResult.INVALID
            if (amount > user.balance) return SpendResult.NOT_ENOUGH_BALANCE
            val values = ContentValues().apply {
                put("user_id", userId)
                put("amount", amount)
                put("category", category.key)
                put("note", note.trim())
                put("created_at", System.currentTimeMillis())
            }
            db.insert("expenses", null, values)
            db.execSQL("UPDATE users SET balance = balance - ? WHERE id = ?", arrayOf<Any>(amount, userId))
            db.setTransactionSuccessful()
            return SpendResult.OK
        } finally {
            db.endTransaction()
        }
    }

    fun expenseTotalsByCategory(userId: Long, sinceMillis: Long): Map<Category, Long> {
        val result = LinkedHashMap<Category, Long>()
        helper.readableDatabase.rawQuery(
            "SELECT category, SUM(amount) FROM expenses WHERE user_id = ? AND created_at >= ? GROUP BY category",
            arrayOf(userId.toString(), sinceMillis.toString())
        ).use { c ->
            while (c.moveToNext()) {
                result[Category.fromKey(c.getString(0))] = c.getLong(1)
            }
        }
        return result
    }

    fun expenseCount(userId: Long): Int {
        return helper.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM expenses WHERE user_id = ?",
            arrayOf(userId.toString())
        ).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun lastDiscretionaryExpenseAt(userId: Long): Long? {
        val keys = Category.values().filter { it.discretionary }.joinToString(",") { "'${it.key}'" }
        return helper.readableDatabase.rawQuery(
            "SELECT MAX(created_at) FROM expenses WHERE user_id = ? AND category IN ($keys)",
            arrayOf(userId.toString())
        ).use { c ->
            if (!c.moveToFirst() || c.isNull(0)) null else c.getLong(0)
        }
    }

    fun addChatMessage(userId: Long, role: ChatRole, content: String) {
        val values = ContentValues().apply {
            put("user_id", userId)
            put("role", role.key)
            put("content", content)
            put("created_at", System.currentTimeMillis())
        }
        helper.writableDatabase.insert("chat_messages", null, values)
    }

    fun getChatMessages(userId: Long): List<ChatMessage> = queryChat(
        "SELECT id, role, content, created_at FROM chat_messages WHERE user_id = ? ORDER BY id ASC",
        userId
    )

    fun getRecentChatMessages(userId: Long, limit: Int): List<ChatMessage> = queryChat(
        "SELECT id, role, content, created_at FROM chat_messages WHERE user_id = ? ORDER BY id DESC LIMIT $limit",
        userId
    ).reversed()

    fun clearChat(userId: Long) {
        helper.writableDatabase.delete("chat_messages", "user_id = ?", arrayOf(userId.toString()))
    }

    private fun queryChat(sql: String, userId: Long): List<ChatMessage> {
        val result = ArrayList<ChatMessage>()
        helper.readableDatabase.rawQuery(sql, arrayOf(userId.toString())).use { c ->
            while (c.moveToNext()) {
                result.add(ChatMessage(c.getLong(0), ChatRole.fromKey(c.getString(1)), c.getString(2), c.getLong(3)))
            }
        }
        return result
    }

    private fun seedDemo(db: SQLiteDatabase, userId: Long, now: Long) {
        fun goal(title: String, target: Long, saved: Long) {
            val values = ContentValues().apply {
                put("user_id", userId)
                put("title", title)
                put("target", target)
                put("saved", saved)
                put("color", GoalColor.GREEN.ordinal)
                put("created_at", now)
            }
            db.insert("goals", null, values)
        }

        fun expense(daysAgo: Int, amount: Long, category: Category, note: String) {
            val values = ContentValues().apply {
                put("user_id", userId)
                put("amount", amount)
                put("category", category.key)
                put("note", note)
                put("created_at", now - daysAgo * DAY_MS - 60_000L)
            }
            db.insert("expenses", null, values)
        }

        goal("Ноутбук", 80_000, 51_200)
        goal("Отпуск", 60_000, 18_000)
        goal("Наушники", 10_000, 6_500)
        goal("Книги", 5_000, 5_000)

        expense(1, 450, Category.FOOD, "Обед в кафе")
        expense(3, 1_800, Category.FOOD, "Продукты")
        expense(9, 2_300, Category.FOOD, "Продукты")
        expense(16, 3_100, Category.FOOD, "Продукты на неделю")
        expense(20, 1_250, Category.FOOD, "Ужин с друзьями")
        expense(26, 3_500, Category.FOOD, "Продукты")
        expense(5, 1_200, Category.TRANSPORT, "Проездной")
        expense(12, 1_500, Category.TRANSPORT, "Такси")
        expense(19, 1_500, Category.TRANSPORT, "Метро и автобус")
        expense(7, 3_990, Category.GAMES, "Новая игра")
        expense(14, 2_500, Category.GAMES, "Донат в игре")
        expense(22, 3_000, Category.GAMES, "Игровая мышь")
        expense(15, 6_000, Category.CLOTHES, "Кроссовки")
        expense(11, 2_510, Category.OTHER, "Подарок другу")
    }

    private fun Cursor.toGoal() = Goal(
        id = getLong(0),
        userId = getLong(1),
        title = getString(2),
        target = getLong(3),
        saved = getLong(4),
        colorIndex = getInt(5),
        createdAt = getLong(6)
    )

    private fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hash(salt: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest((salt + password).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val ERROR = -1L
        const val EMAIL_TAKEN = -2L
        const val LOGIN_TAKEN = -3L
        const val DAY_MS = 86_400_000L
        const val DEMO_BALANCE = 42_300L
    }
}