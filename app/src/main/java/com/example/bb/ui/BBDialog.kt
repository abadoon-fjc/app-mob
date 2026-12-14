package com.example.bb.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import com.example.bb.R
import com.example.bb.databinding.DialogBaseBinding

class BBDialog(private val context: Context) {

    private val binding = DialogBaseBinding.inflate(LayoutInflater.from(context))
    private var dialog: AlertDialog? = null

    init {
        binding.btnDialogPositive.setText(R.string.btn_ok)
    }

    fun title(@StringRes res: Int) = apply { binding.tvDialogTitle.setText(res) }

    fun message(@StringRes res: Int) = apply {
        binding.tvDialogMessage.setText(res)
        binding.tvDialogMessage.isVisible = true
    }

    fun message(text: CharSequence) = apply {
        binding.tvDialogMessage.text = text
        binding.tvDialogMessage.isVisible = true
    }

    fun content(view: View) = apply {
        binding.dialogContent.addView(view)
        binding.dialogContent.isVisible = true
    }

    fun positive(
        @StringRes res: Int = R.string.btn_ok,
        danger: Boolean = false,
        autoDismiss: Boolean = true,
        onClick: (BBDialog) -> Unit = {}
    ) = apply {
        binding.btnDialogPositive.setText(res)
        if (danger) binding.btnDialogPositive.setBackgroundResource(R.drawable.bg_button_danger)
        binding.btnDialogPositive.setOnClickListener {
            if (autoDismiss) dismiss()
            onClick(this)
        }
    }

    fun negative(@StringRes res: Int = R.string.btn_cancel) = apply {
        binding.btnDialogNegative.setText(res)
        binding.btnDialogNegative.isVisible = true
        binding.btnDialogNegative.setOnClickListener { dismiss() }
    }

    fun dismiss() {
        dialog?.dismiss()
    }

    fun show(): BBDialog {
        val created = AlertDialog.Builder(context, R.style.Theme_BB_Dialog)
            .setView(binding.root)
            .create()
        created.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog = created
        created.show()
        return this
    }
}