package com.example.bb.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.databinding.DialogIncomeBinding
import com.example.bb.databinding.FragmentHomeBinding
import com.example.bb.util.Money
import com.example.bb.util.MoneyInput

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnAchievements.setOnClickListener { navigator().open(AchievementsFragment()) }
        binding.btnAuthor.setOnClickListener { navigator().openAuthor() }
        binding.btnAddIncome.setOnClickListener { showIncomeDialog() }
        binding.btnAddExpense.setOnClickListener {
            ExpenseDialog.show(this) { if (_binding != null) refresh() }
        }

        refresh()
    }

    private fun refresh() {
        val userId = session.userId
        val user = repository.getUser(userId)
        if (user == null) {

            session.logout()
            binding.root.post { if (isAdded) navigator().openRoot(LoginFragment()) }
            return
        }
        val goals = repository.getGoals(userId)
        val context = requireContext()

        binding.tvBalance.text = Money.format(context, user.balance)
        val savedInActiveGoals = goals.filter { !it.reached }.sumOf { it.saved }
        binding.tvSaved.text = getString(R.string.home_saved_in_goals, Money.format(context, savedInActiveGoals))
        binding.tvGoalsCount.text = resources.getQuantityString(R.plurals.goals_count, goals.size, goals.size)

        binding.tvGoalsEmpty.isVisible = goals.isEmpty()
        GoalCards.populate(
            binding.goalsContainer,
            layoutInflater,
            goals,
            onDelete = { goal -> DeleteGoalDialog.show(this, goal) { if (_binding != null) refresh() } }
        ) { goal ->
            navigator().open(TopUpFragment.newInstance(goal.id))
        }
    }

    private fun showIncomeDialog() {
        val dialogBinding = DialogIncomeBinding.inflate(layoutInflater)
        MoneyInput.attach(dialogBinding.etIncome)
        dialogBinding.etIncome.doAfterTextChanged { dialogBinding.tvIncomeError.isVisible = false }

        BBDialog(requireContext())
            .title(R.string.income_title)
            .content(dialogBinding.root)
            .negative()
            .positive(autoDismiss = false) { dialog ->
                val amount = Money.parse(dialogBinding.etIncome.text)
                if (amount <= 0L) {
                    dialogBinding.tvIncomeError.isVisible = true
                } else {
                    repository.addIncome(session.userId, amount)
                    dialog.dismiss()
                    navigator().showNotification(getString(R.string.toast_income_done), BannerKind.SUCCESS)
                    if (_binding != null) refresh()
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}