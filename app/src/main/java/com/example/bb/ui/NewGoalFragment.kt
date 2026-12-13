package com.example.bb.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.data.GoalColor
import com.example.bb.databinding.FragmentNewGoalBinding
import com.example.bb.util.Money
import com.example.bb.util.MoneyInput

class NewGoalFragment : Fragment() {

    private var _binding: FragmentNewGoalBinding? = null
    private val binding get() = _binding!!

    private var selectedColor = GoalColor.GREEN

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentNewGoalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        MoneyInput.attach(binding.etGoalAmount) { binding.tvError.isVisible = false }
        binding.etGoalName.doAfterTextChanged { binding.tvError.isVisible = false }

        colorDots().forEach { (color, dot) ->
            dot.setOnClickListener { selectColor(color) }
        }
        selectColor(selectedColor)

        binding.btnCreateGoal.setOnClickListener { createGoal() }
        binding.btnBack.setOnClickListener {
            hideKeyboard()
            navigator().back()
        }
    }

    private fun colorDots(): Map<GoalColor, View> = mapOf(
        GoalColor.GREEN to binding.dotGreen,
        GoalColor.BLUE to binding.dotBlue,
        GoalColor.ORANGE to binding.dotOrange,
        GoalColor.PURPLE to binding.dotPurple
    )

    private fun selectColor(color: GoalColor) {
        selectedColor = color
        colorDots().forEach { (dotColor, dot) -> dot.isSelected = dotColor == color }
    }

    private fun createGoal() {
        val title = binding.etGoalName.trimmedText()
        val amount = Money.parse(binding.etGoalAmount.text)
        when {
            title.isEmpty() -> showError(R.string.new_goal_error_name)
            amount <= 0L -> showError(R.string.new_goal_error_amount)
            else -> {
                repository.addGoal(session.userId, title, amount, selectedColor.ordinal)
                val nav = navigator()
                val message = getString(R.string.toast_goal_created)
                hideKeyboard()
                nav.back()
                nav.showNotification(message, BannerKind.SUCCESS)
            }
        }
    }

    private fun showError(@StringRes message: Int) {
        binding.tvError.setText(message)
        binding.tvError.isVisible = true
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
