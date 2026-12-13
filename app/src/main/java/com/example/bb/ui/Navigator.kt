package com.example.bb.ui

import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.annotation.ColorRes
import androidx.fragment.app.Fragment
import com.example.bb.BBApp
import com.example.bb.R
import com.example.bb.data.BBRepository
import com.example.bb.data.SessionManager

enum class BannerKind(@ColorRes val colorRes: Int) {
    INFO(R.color.bb_navy),
    SUCCESS(R.color.bb_green),
    ERROR(R.color.bb_red)
}

interface HidesBottomBar

interface Navigator {
    fun open(fragment: Fragment)

    fun openRoot(fragment: Fragment)

    fun openTab(fragment: Fragment)

    fun back()

    fun home()

    fun openAuthor()

    fun showNotification(message: String, kind: BannerKind = BannerKind.INFO)
}

fun Fragment.navigator(): Navigator = requireActivity() as Navigator

private fun Fragment.bbApp(): BBApp = requireActivity().application as BBApp

val Fragment.repository: BBRepository get() = bbApp().repository

val Fragment.session: SessionManager get() = bbApp().session

fun Fragment.hideKeyboard() {
    val target = view ?: return
    val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.hideSoftInputFromWindow(target.windowToken, 0)
}

fun EditText.trimmedText(): String = text?.toString()?.trim().orEmpty()
