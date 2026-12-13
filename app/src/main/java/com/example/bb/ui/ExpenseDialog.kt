package com.example.bb.ui

import android.widget.Button
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.data.BBRepository
import com.example.bb.data.Category
import com.example.bb.databinding.DialogExpenseBinding
import com.example.bb.util.Money
import com.example.bb.util.MoneyInput

object ExpenseDialog {

    fun show(fragment: Fragment, onSaved: () -> Unit) {
        val binding = DialogExpenseBinding.inflate(fragment.layoutInflater)
        var selected = Category.FOOD

        val chips: Map<Category, Button> = mapOf(
            Category.FOOD to binding.chipFood,
            Category.TRANSPORT to binding.chipTransport,
            Category.GAMES to binding.chipGames,
            Category.CLOTHES to binding.chipClothes,
            Category.OTHER to binding.chipOther
        )
        fun select(category: Category) {
            selected = category
            chips.forEach { (chipCategory, chip) -> chip.isSelected = chipCategory == category }
        }
        chips.forEach { (category, chip) -> chip.setOnClickListener { select(category) } }
        select(selected)
        MoneyInput.attach(binding.etAmount) { binding.tvError.isVisible = false }

        BBDialog(fragment.requireContext())
            .title(R.string.expense_title)
            .content(binding.root)
            .negative()
            .positive(R.string.btn_save, autoDismiss = false) { dialog ->
                val amount = Money.parse(binding.etAmount.text)
                val note = binding.etNote.trimmedText()
                val error = when (fragment.repository.addExpense(fragment.session.userId, amount, selected, note)) {
                    BBRepository.SpendResult.OK -> null
                    BBRepository.SpendResult.NOT_ENOUGH_BALANCE -> R.string.expense_error_balance
                    BBRepository.SpendResult.INVALID -> R.string.expense_error_amount
                }
                if (error != null) {
                    binding.tvError.setText(error)
                    binding.tvError.isVisible = true
                } else {
                    val nav = fragment.navigator()
                    dialog.dismiss()
                    onSaved()
                    nav.showNotification(fragment.getString(R.string.toast_expense_saved), BannerKind.SUCCESS)
                }
            }
            .show()
    }
}
