package com.example.bb.ui

import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.data.BBRepository
import com.example.bb.databinding.FragmentRegisterBinding
import com.example.bb.util.Money
import com.example.bb.util.MoneyInput

class RegisterFragment : Fragment(), HidesBottomBar {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        MoneyInput.attach(binding.etBalance)

        binding.balanceBlock.isVisible = !binding.switchDemo.isChecked
        binding.switchDemo.setOnCheckedChangeListener { _, isChecked ->
            binding.balanceBlock.isVisible = !isChecked
        }

        binding.btnRegister.setOnClickListener { register() }
        binding.btnBack.setOnClickListener { navigator().back() }

        binding.etName.doAfterTextChanged { binding.tvError.isVisible = false }
        binding.etLogin.doAfterTextChanged { binding.tvError.isVisible = false }
        binding.etEmail.doAfterTextChanged { binding.tvError.isVisible = false }
        binding.etPassword.doAfterTextChanged { binding.tvError.isVisible = false }
    }

    private fun register() {
        val name = binding.etName.trimmedText()
        val login = binding.etLogin.trimmedText()
        val email = binding.etEmail.trimmedText()
        val password = binding.etPassword.text.toString()
        val demo = binding.switchDemo.isChecked

        when {
            name.isEmpty() || login.isEmpty() || email.isEmpty() || password.isEmpty() -> showError(R.string.register_error_fields)
            !LOGIN_REGEX.matches(login) -> showError(R.string.register_error_login)
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> showError(R.string.register_error_email)
            password.length < MIN_PASSWORD_LENGTH -> showError(R.string.register_error_password)
            else -> {
                val balance = if (demo) 0L else Money.parse(binding.etBalance.text)
                when (val userId = repository.register(name, login, email, password, balance, demo)) {
                    BBRepository.LOGIN_TAKEN -> showError(R.string.register_error_login_taken)
                    BBRepository.EMAIL_TAKEN -> showError(R.string.register_error_taken)
                    BBRepository.ERROR -> showError(R.string.register_error_db)
                    else -> {
                        session.userId = userId
                        hideKeyboard()
                        navigator().openRoot(HomeFragment())
                    }
                }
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

    private companion object {
        const val MIN_PASSWORD_LENGTH = 6
        val LOGIN_REGEX = Regex("[A-Za-z0-9_.]{3,20}")
    }
}
