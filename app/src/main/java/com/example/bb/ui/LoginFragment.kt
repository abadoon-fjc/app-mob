package com.example.bb.ui

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.data.BBRepository
import com.example.bb.databinding.FragmentLoginBinding

class LoginFragment : Fragment(), HidesBottomBar {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private var passwordVisible = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnInfo.setOnClickListener { navigator().openAuthor() }
        binding.btnTogglePassword.setOnClickListener { togglePassword() }
        binding.btnLogin.setOnClickListener { login() }
        binding.btnGoRegister.setOnClickListener { navigator().open(RegisterFragment()) }

        binding.etEmail.doAfterTextChanged { binding.tvError.isVisible = false }
        binding.etPassword.doAfterTextChanged { binding.tvError.isVisible = false }
    }

    private fun togglePassword() {
        passwordVisible = !passwordVisible
        val variation = if (passwordVisible) {
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        } else {
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        binding.etPassword.inputType = InputType.TYPE_CLASS_TEXT or variation
        binding.etPassword.setSelection(binding.etPassword.text.length)
        binding.btnTogglePassword.setImageResource(if (passwordVisible) R.drawable.ic_eye_off else R.drawable.ic_eye)
    }

    private fun login() {
        val email = binding.etEmail.trimmedText()
        val password = binding.etPassword.text.toString()
        if (email.isEmpty() || password.isEmpty()) {
            showError(R.string.login_error_empty)
            return
        }
        val userId = repository.login(email, password)
        if (userId == BBRepository.ERROR) {
            showError(R.string.login_error_wrong)
            return
        }
        session.userId = userId
        hideKeyboard()
        navigator().openRoot(HomeFragment())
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
