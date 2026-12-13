package com.example.bb.ui

import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.data.BBRepository
import com.example.bb.data.User
import com.example.bb.databinding.DialogChangePasswordBinding
import com.example.bb.databinding.DialogEditProfileBinding
import com.example.bb.databinding.FragmentProfileBinding
import com.example.bb.domain.Achievements
import com.example.bb.util.Money
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val user = repository.getUser(session.userId)
        if (user == null) {
            session.logout()
            binding.root.post { if (isAdded) navigator().openRoot(LoginFragment()) }
            return
        }
        bindUser(user)

        binding.btnEditProfile.setOnClickListener { showEditDialog() }
        binding.btnChangePassword.setOnClickListener { showPasswordDialog() }
        binding.btnLogout.setOnClickListener { confirmLogout() }
        binding.tvDeleteAccount.setOnClickListener { confirmDelete() }
    }

    private fun bindUser(user: User) {
        val context = requireContext()
        val goals = repository.getGoals(user.id)
        val level = Achievements.calculate(repository, user, goals).level

        binding.tvAvatar.text = user.name.trim().take(1).uppercase()
        binding.tvProfileName.text = user.name
        val since = SimpleDateFormat("d MMMM yyyy", Locale("ru")).format(Date(user.createdAt))
        binding.tvProfileSince.text = getString(R.string.profile_member_since, since)
        binding.tvProfileLogin.text = user.login
        binding.tvProfileEmail.text = user.email
        binding.tvStatBalance.text = Money.format(context, user.balance)
        binding.tvStatGoals.text = goals.size.toString()
        binding.tvStatLevel.text = level.toString()
    }

    private fun showEditDialog() {
        val user = repository.getUser(session.userId) ?: return
        val dialogBinding = DialogEditProfileBinding.inflate(layoutInflater)
        dialogBinding.etName.setText(user.name)
        dialogBinding.etLogin.setText(user.login)
        dialogBinding.etEmail.setText(user.email)
        clearErrorOnEdit(dialogBinding.tvError, dialogBinding.etName, dialogBinding.etLogin, dialogBinding.etEmail)

        BBDialog(requireContext())
            .title(R.string.edit_profile_title)
            .content(dialogBinding.root)
            .negative()
            .positive(R.string.btn_save, autoDismiss = false) { dialog ->
                val name = dialogBinding.etName.trimmedText()
                val login = dialogBinding.etLogin.trimmedText()
                val email = dialogBinding.etEmail.trimmedText()
                val error = validateProfile(name, login, email)
                    ?: when (repository.updateProfile(session.userId, name, login, email)) {
                        BBRepository.ProfileResult.OK -> null
                        BBRepository.ProfileResult.LOGIN_TAKEN -> R.string.profile_error_taken_login
                        BBRepository.ProfileResult.EMAIL_TAKEN -> R.string.profile_error_taken_email
                        BBRepository.ProfileResult.ERROR -> R.string.profile_error_db
                    }
                if (error != null) {
                    showError(dialogBinding.tvError, error)
                } else {
                    dialog.dismiss()
                    if (_binding != null) {
                        repository.getUser(session.userId)?.let { bindUser(it) }
                    }
                    navigator().showNotification(getString(R.string.profile_saved), BannerKind.SUCCESS)
                }
            }
            .show()
    }

    @StringRes
    private fun validateProfile(name: String, login: String, email: String): Int? = when {
        name.isEmpty() || login.isEmpty() || email.isEmpty() -> R.string.profile_error_fields
        !LOGIN_REGEX.matches(login) -> R.string.register_error_login
        !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> R.string.register_error_email
        else -> null
    }

    private fun showPasswordDialog() {
        val dialogBinding = DialogChangePasswordBinding.inflate(layoutInflater)
        clearErrorOnEdit(dialogBinding.tvError, dialogBinding.etCurrent, dialogBinding.etNew, dialogBinding.etRepeat)

        BBDialog(requireContext())
            .title(R.string.change_password_title)
            .content(dialogBinding.root)
            .negative()
            .positive(R.string.btn_save, autoDismiss = false) { dialog ->
                val current = dialogBinding.etCurrent.text.toString()
                val newPassword = dialogBinding.etNew.text.toString()
                val repeat = dialogBinding.etRepeat.text.toString()
                val error = when {
                    current.isEmpty() || newPassword.isEmpty() || repeat.isEmpty() -> R.string.password_error_fields
                    newPassword.length < MIN_PASSWORD_LENGTH -> R.string.password_error_short
                    newPassword != repeat -> R.string.password_error_mismatch
                    newPassword == current -> R.string.password_error_same
                    else -> when (repository.changePassword(session.userId, current, newPassword)) {
                        BBRepository.PasswordResult.OK -> null
                        BBRepository.PasswordResult.WRONG_CURRENT -> R.string.password_error_wrong
                        BBRepository.PasswordResult.ERROR -> R.string.password_error_db
                    }
                }
                if (error != null) {
                    showError(dialogBinding.tvError, error)
                } else {
                    dialog.dismiss()
                    navigator().showNotification(getString(R.string.password_changed), BannerKind.SUCCESS)
                }
            }
            .show()
    }

    private fun clearErrorOnEdit(error: TextView, vararg fields: EditText) {
        fields.forEach { field -> field.doAfterTextChanged { error.isVisible = false } }
    }

    private fun confirmLogout() {
        BBDialog(requireContext())
            .title(R.string.logout_title)
            .message(R.string.logout_message)
            .negative()
            .positive(R.string.btn_logout_confirm) {
                session.logout()
                navigator().openRoot(LoginFragment())
            }
            .show()
    }

    private fun confirmDelete() {
        BBDialog(requireContext())
            .title(R.string.delete_account_title)
            .message(R.string.delete_account_message)
            .negative()
            .positive(R.string.btn_delete_confirm, danger = true) {
                val nav = navigator()
                if (repository.deleteAccount(session.userId)) {
                    session.logout()
                    nav.openRoot(LoginFragment())
                    nav.showNotification(getString(R.string.delete_account_done), BannerKind.INFO)
                }
            }
            .show()
    }

    private fun showError(target: TextView, @StringRes message: Int) {
        target.setText(message)
        target.isVisible = true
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
