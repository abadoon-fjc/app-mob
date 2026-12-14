package com.example.bb.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.databinding.FragmentGoalsBinding
import com.example.bb.util.Money

class GoalsFragment : Fragment() {

    private var _binding: FragmentGoalsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentGoalsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnAddGoal.setOnClickListener { navigator().open(NewGoalFragment()) }

        refresh()
    }

    private fun refresh() {
        val userId = session.userId
        val balance = repository.getUser(userId)?.balance ?: 0L
        val goals = repository.getGoals(userId)

        binding.tvBalance.text = getString(R.string.goals_balance, Money.format(requireContext(), balance))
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}