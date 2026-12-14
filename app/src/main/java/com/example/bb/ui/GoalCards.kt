package com.example.bb.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.example.bb.R
import com.example.bb.data.Goal
import com.example.bb.data.GoalColor
import com.example.bb.databinding.ItemGoalBinding
import com.example.bb.util.Money

object GoalCards {

    fun populate(
        container: LinearLayout,
        inflater: LayoutInflater,
        goals: List<Goal>,
        onDelete: (Goal) -> Unit,
        onTopUp: (Goal) -> Unit
    ) {
        container.removeAllViews()
        goals.forEach { goal ->
            val item = ItemGoalBinding.inflate(inflater, container, false)
            bind(item, goal, onDelete, onTopUp)
            container.addView(item.root)
        }
    }

    private fun bind(
        item: ItemGoalBinding,
        goal: Goal,
        onDelete: (Goal) -> Unit,
        onTopUp: (Goal) -> Unit
    ) {
        val context = item.root.context

        item.tvGoalTitle.text = goal.title
        item.btnGoalDelete.setOnClickListener { onDelete(goal) }
        item.tvGoalPercent.text = context.getString(R.string.percent_format, goal.percent)
        item.tvGoalAmounts.text = context.getString(
            R.string.goal_amounts,
            Money.group(goal.saved),
            Money.format(context, goal.target)
        )

        val color = ContextCompat.getColor(context, GoalColor.fromIndex(goal.colorIndex).colorRes)
        item.goalFill.backgroundTintList = ColorStateList.valueOf(color)
        val params = item.goalFill.layoutParams as LinearLayout.LayoutParams
        params.weight = goal.percent.toFloat()
        item.goalFill.layoutParams = params

        item.tvGoalPercent.isVisible = !goal.reached
        item.tvGoalReached.isVisible = goal.reached
        item.btnGoalTopUp.isVisible = !goal.reached
        item.btnGoalTopUp.setOnClickListener { onTopUp(goal) }
    }
}