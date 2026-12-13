package com.example.bb.util

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.text.method.DigitsKeyListener
import android.widget.EditText
import com.example.bb.R
import kotlin.math.abs

object Money {

    private const val NBSP = ' '
    private const val MAX_DIGITS = 10

    fun group(value: Long, separator: Char = NBSP): String {
        val digits = abs(value).toString()
        val sb = StringBuilder()
        digits.forEachIndexed { index, ch ->
            if (index > 0 && (digits.length - index) % 3 == 0) sb.append(separator)
            sb.append(ch)
        }
        return if (value < 0) "-$sb" else sb.toString()
    }

    fun format(context: Context, value: Long): String =
        context.getString(R.string.money_format, group(value))

    fun parse(text: CharSequence?): Long {
        if (text == null) return 0L
        val digits = text.filter { it.isDigit() }.take(MAX_DIGITS).toString()
        return digits.toLongOrNull() ?: 0L
    }
}

object MoneyInput {

    fun attach(editText: EditText, onValueChanged: (Long) -> Unit = {}) {
        editText.keyListener = DigitsKeyListener.getInstance("0123456789 ")
        editText.addTextChangedListener(object : TextWatcher {
            private var editing = false

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

            override fun afterTextChanged(s: Editable?) {
                if (s == null || editing) return
                editing = true
                val value = Money.parse(s)
                val formatted = if (s.any { it.isDigit() }) Money.group(value, ' ') else ""
                if (formatted != s.toString()) {
                    s.replace(0, s.length, formatted)
                }
                editing = false
                onValueChanged(value)
            }
        })
    }

    fun setAmount(editText: EditText, value: Long) {
        editText.setText(if (value > 0L) Money.group(value, ' ') else "")
        editText.setSelection(editText.text.length)
    }
}
