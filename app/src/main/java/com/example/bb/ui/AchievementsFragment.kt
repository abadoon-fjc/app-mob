package com.example.bb.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.databinding.FragmentAchievementsBinding
import com.example.bb.databinding.ItemAchievementBinding
import com.example.bb.domain.AchievementItem
import com.example.bb.domain.Achievements

class AchievementsFragment : Fragment() {

    private var _binding: FragmentAchievementsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAchievementsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val userId = session.userId
        val user = repository.getUser(userId)
        if (user != null) {
            val goals = repository.getGoals(userId)
            val state = Achievements.calculate(repository, user, goals)

            binding.tvLevel.text = getString(R.string.ach_level, state.level)
            binding.tvLevelTitle.text = resources.getStringArray(R.array.level_titles)[state.level - 1]
            binding.tvStreak.text = state.streakDays.toString()

            binding.rowTop.removeAllViews()
            binding.rowBottom.removeAllViews()
            state.items.forEachIndexed { index, item ->
                val row = if (index < ITEMS_PER_ROW) binding.rowTop else binding.rowBottom
                val itemBinding = ItemAchievementBinding.inflate(layoutInflater, row, false)
                bindItem(itemBinding, item)
                row.addView(itemBinding.root)
            }
        }

        binding.btnStreakInfo.setOnClickListener {
            showInfo(R.string.streak_info_title, R.string.streak_info_text)
        }
        binding.btnBack.setOnClickListener { navigator().back() }
    }

    private fun bindItem(item: ItemAchievementBinding, achievement: AchievementItem) {
        val context = requireContext()
        item.tvAchievement.setText(achievement.titleRes)
        item.btnAchievementInfo.setOnClickListener {
            showInfo(achievement.titleRes, achievement.descriptionRes)
        }
        if (achievement.unlocked) {
            item.ivAchievement.setBackgroundResource(R.drawable.bg_achievement_unlocked)
            item.ivAchievement.setImageResource(R.drawable.ic_star_filled)
            item.tvAchievement.setTextColor(ContextCompat.getColor(context, R.color.bb_navy))
        } else {
            item.ivAchievement.setBackgroundResource(R.drawable.bg_achievement_locked)
            item.ivAchievement.setImageResource(R.drawable.ic_star_outline)
            item.tvAchievement.setTextColor(ContextCompat.getColor(context, R.color.bb_muted))
        }
    }

    private fun showInfo(@StringRes title: Int, @StringRes message: Int) {
        BBDialog(requireContext())
            .title(title)
            .message(message)
            .positive(R.string.btn_ok)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val ITEMS_PER_ROW = 3
    }
}
