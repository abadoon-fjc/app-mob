package com.example.bb.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.data.BBRepository
import com.example.bb.data.Goal
import com.example.bb.databinding.FragmentTopUpBinding
import com.example.bb.util.Money
import com.example.bb.util.MoneyInput

class TopUpFragment : Fragment() {

    private var _binding: FragmentTopUpBinding? = null
    private val binding get() = _binding!!

    private var balance = 0L
    private var goal: Goal? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTopUpBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            hideKeyboard()
            navigator().back()
        }

        val userId = session.userId
        balance = repository.getUser(userId)?.balance ?: 0L
        val goalId = arguments?.getLong(ARG_GOAL_ID, NO_GOAL) ?: NO_GOAL
        goal = repository.getGoal(goalId)?.takeIf { it.userId == userId && !it.reached }

        binding.tvAvailable.text = Money.format(requireContext(), balance)

        val current = goal
        if (current == null) {
            showNoGoal()
            return
        }
        binding.tvGoalName.text = current.title

        MoneyInput.attach(binding.etAmount) { updatePreview() }

        binding.btnQuick500.setOnClickListener { addToAmount(500L) }
        binding.btnQuick1000.setOnClickListener { addToAmount(1_000L) }
        binding.btnQuickAll.setOnClickListener {
            MoneyInput.setAmount(binding.etAmount, minOf(balance, current.remaining))
        }
        binding.btnTransfer.setOnClickListener { transfer() }

        updatePreview()
    }

    private fun showNoGoal() {
        binding.tvGoalName.isVisible = false
        binding.tvNoGoals.isVisible = true
        binding.etAmount.isEnabled = false
        binding.btnQuick500.isEnabled = false
        binding.btnQuick1000.isEnabled = false
        binding.btnQuickAll.isEnabled = false
        binding.btnTransfer.isEnabled = false
        binding.tvBalanceAfter.text = Money.format(requireContext(), balance)
    }

    private fun addToAmount(delta: Long) {
        val current = Money.parse(binding.etAmount.text)
        MoneyInput.setAmount(binding.etAmount, current + delta)
    }

    private fun updatePreview() {
        val goal = goal ?: return
        val context = requireContext()
        val amount = Money.parse(binding.etAmount.text)
        binding.tvError.isVisible = false

        val balanceAfter = balance - amount
        val savedAfter = goal.saved + amount
        val percentAfter = ((savedAfter * 100L) / goal.target).coerceIn(0L, 100L).toInt()

        binding.tvBalanceAfter.text = Money.format(context, balanceAfter)
        binding.tvGoalAfterLabel.text = getString(R.string.topup_goal_after, goal.title)
        binding.tvGoalAfterValue.text = getString(
            R.string.topup_goal_after_value,
            Money.format(context, savedAfter),
            percentAfter
        )

        val bad = ContextCompat.getColor(context, R.color.bb_red)
        val normal = ContextCompat.getColor(context, R.color.bb_navy)
        binding.tvBalanceAfter.setTextColor(if (balanceAfter < 0L) bad else normal)
        binding.tvGoalAfterValue.setTextColor(if (savedAfter > goal.target) bad else normal)
    }

    private fun transfer() {
        val goal = goal ?: return
        val amount = Money.parse(binding.etAmount.text)
        if (amount <= 0L) {
            showError(getString(R.string.topup_error_amount))
            return
        }
        when (repository.topUp(session.userId, goal.id, amount)) {
            BBRepository.TopUpResult.OK -> {
                val reached = repository.getGoal(goal.id)?.reached == true
                val nav = navigator()
                val message = if (reached) {
                    getString(R.string.notify_goal_reached, goal.title)
                } else {
                    getString(R.string.toast_topup_done)
                }
                hideKeyboard()
                nav.back()
                nav.showNotification(message, BannerKind.SUCCESS)
            }
            BBRepository.TopUpResult.NOT_ENOUGH_BALANCE -> showError(getString(R.string.topup_error_balance))
            BBRepository.TopUpResult.EXCEEDS_GOAL -> showError(
                getString(R.string.topup_error_exceeds, Money.format(requireContext(), goal.remaining))
            )
            BBRepository.TopUpResult.INVALID -> showError(getString(R.string.topup_error_generic))
        }
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.isVisible = true
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_GOAL_ID = "goalId"
        private const val NO_GOAL = -1L

        fun newInstance(goalId: Long) = TopUpFragment().apply {
            arguments = bundleOf(ARG_GOAL_ID to goalId)
        }
    }
}
