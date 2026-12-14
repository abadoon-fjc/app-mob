package com.example.bb.ui

import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.data.Goal
import com.example.bb.util.Money

object DeleteGoalDialog {

    fun show(fragment: Fragment, goal: Goal, onDeleted: () -> Unit) {
        val context = fragment.requireContext()
        val saved = Money.format(context, goal.saved)
        val messageRes = if (goal.reached) R.string.delete_goal_reached_message else R.string.delete_goal_message

        BBDialog(context)
            .title(R.string.delete_goal_title)
            .message(fragment.getString(messageRes, goal.title, saved))
            .negative()
            .positive(R.string.btn_delete_confirm, danger = true) {
                if (fragment.repository.deleteGoal(fragment.session.userId, goal.id)) {
                    fragment.navigator().showNotification(fragment.getString(R.string.toast_goal_deleted), BannerKind.SUCCESS)
                    onDeleted()
                }
            }
            .show()
    }
}