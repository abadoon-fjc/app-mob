package com.example.bb.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.bb.R
import com.example.bb.data.BBRepository
import com.example.bb.data.ChatRole
import com.example.bb.databinding.FragmentAiChatBinding
import com.example.bb.databinding.ItemChatAiBinding
import com.example.bb.databinding.ItemChatUserBinding
import com.example.bb.net.ChatTurn
import com.example.bb.net.OpenAiClient
import com.example.bb.util.Money

class AiChatFragment : Fragment() {

    private var _binding: FragmentAiChatBinding? = null
    private val binding get() = _binding!!

    private var loading = false
    private var typingView: View? = null
    private var errorView: View? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAiChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val userId = session.userId
        val context = requireContext()
        val balance = repository.getUser(userId)?.balance ?: 0L
        val expensesTotal = repository.expenseTotalsByCategory(userId, thirtyDaysAgo()).values.sum()
        binding.tvDataLine.text = getString(
            R.string.ai_data_line,
            Money.format(context, balance),
            Money.format(context, expensesTotal),
            repository.getGoals(userId).size
        )

        val history = repository.getChatMessages(userId)
        history.forEach { addBubble(it.role, it.content) }
        updateEmptyHint()

        binding.btnClear.setOnClickListener { confirmClear() }
        binding.btnSend.setOnClickListener { sendFromInput() }
        binding.btnNewAdvice.setOnClickListener { send(getString(R.string.chat_advice_request)) }

        setLoading(loading)
        if (loading) {
            showTyping()
        } else if (history.isEmpty()) {
            send(getString(R.string.chat_advice_request))
        }
    }

    private fun sendFromInput() {
        if (loading) return
        val text = binding.etMessage.trimmedText()
        if (text.isEmpty()) return
        binding.etMessage.text.clear()
        send(text)
    }

    private fun send(text: String) {
        val message = text.trim()
        if (loading || message.isEmpty()) return
        val userId = session.userId
        removeError()
        repository.addChatMessage(userId, ChatRole.USER, message)
        addBubble(ChatRole.USER, message)
        requestReply(userId)
    }

    private fun requestReply(userId: Long) {
        val repo = repository
        val config = session.aiConfig()
        val turns = buildTurns(userId)

        loading = true
        setLoading(true)
        showTyping()

        OpenAiClient.requestChat(config, turns) { result ->
            loading = false
            if (result is OpenAiClient.Result.Success) {
                repo.addChatMessage(userId, ChatRole.ASSISTANT, result.text)
            }
            if (_binding == null) return@requestChat
            hideTyping()
            setLoading(false)
            when (result) {
                is OpenAiClient.Result.Success -> addBubble(ChatRole.ASSISTANT, result.text)
                is OpenAiClient.Result.Failure -> {
                    val bubble = addBubble(ChatRole.ASSISTANT, errorText(result))
                    bubble.backgroundTintList =
                        ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.bb_red))
                    errorView = bubble
                }
            }
        }
    }

    private fun buildTurns(userId: Long): List<ChatTurn> {
        val history = repository.getRecentChatMessages(userId, HISTORY_LIMIT)
            .dropWhile { it.role == ChatRole.ASSISTANT }
        val turns = ArrayList<ChatTurn>()
        turns.add(ChatTurn(ROLE_SYSTEM, buildSystemPrompt(userId)))
        history.forEach { turns.add(ChatTurn(it.role.key, it.content)) }
        return turns
    }

    private fun buildSystemPrompt(userId: Long): String {
        val context = requireContext()
        val balance = repository.getUser(userId)?.balance ?: 0L

        val byCategory = repository.expenseTotalsByCategory(userId, thirtyDaysAgo())
        val total = byCategory.values.sum()
        val categoryLines = if (byCategory.isEmpty()) {
            getString(R.string.ai_prompt_no_expenses)
        } else {
            byCategory.entries.sortedByDescending { it.value }.joinToString("\n") { entry ->
                getString(
                    R.string.ai_prompt_category_line,
                    getString(entry.key.titleRes),
                    Money.format(context, entry.value)
                )
            }
        }

        val goals = repository.getGoals(userId)
        val goalLines = if (goals.isEmpty()) {
            getString(R.string.ai_prompt_no_goals)
        } else {
            goals.joinToString("\n") { goal ->
                getString(
                    R.string.ai_prompt_goal_line,
                    goal.title,
                    Money.format(context, goal.saved),
                    Money.format(context, goal.target),
                    goal.percent
                )
            }
        }

        val dataBlock = getString(
            R.string.ai_data_block,
            Money.format(context, balance),
            Money.format(context, total),
            categoryLines,
            goalLines
        )
        return getString(R.string.ai_system_prompt, dataBlock)
    }

    private fun addBubble(role: ChatRole, text: String): TextView {
        val bubble = if (role == ChatRole.USER) {
            ItemChatUserBinding.inflate(layoutInflater, binding.chatContainer, false).root
        } else {
            ItemChatAiBinding.inflate(layoutInflater, binding.chatContainer, false).root
        }
        bubble.text = text
        binding.chatContainer.addView(bubble)
        updateEmptyHint()
        scrollToBottom()
        return bubble
    }

    private fun showTyping() {
        typingView = addBubble(ChatRole.ASSISTANT, getString(R.string.chat_typing))
    }

    private fun hideTyping() {
        typingView?.let { binding.chatContainer.removeView(it) }
        typingView = null
    }

    private fun removeError() {
        errorView?.let { binding.chatContainer.removeView(it) }
        errorView = null
    }

    private fun updateEmptyHint() {
        binding.tvChatEmpty.isVisible = binding.chatContainer.childCount == 0
    }

    private fun scrollToBottom() {
        binding.scrollChat.post {
            _binding?.scrollChat?.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnSend.isEnabled = !isLoading
        binding.btnNewAdvice.isEnabled = !isLoading
    }

    private fun confirmClear() {
        BBDialog(requireContext())
            .title(R.string.chat_clear_title)
            .message(R.string.chat_clear_message)
            .negative()
            .positive(R.string.btn_delete, danger = true) {
                repository.clearChat(session.userId)
                binding.chatContainer.removeAllViews()
                typingView = null
                errorView = null
                updateEmptyHint()
                if (loading) showTyping()
            }
            .show()
    }

    private fun errorText(failure: OpenAiClient.Result.Failure): String {
        val details = failure.details.orEmpty()
        return when (failure.kind) {
            OpenAiClient.ErrorKind.NO_KEY -> getString(R.string.ai_error_no_key)
            OpenAiClient.ErrorKind.UNAUTHORIZED -> withDetails(getString(R.string.ai_error_unauthorized), details)
            OpenAiClient.ErrorKind.RATE_LIMIT -> withDetails(getString(R.string.ai_error_rate), details)
            OpenAiClient.ErrorKind.NETWORK -> getString(R.string.ai_error_network, details)
            OpenAiClient.ErrorKind.SERVER -> withDetails(getString(R.string.ai_error_server), details)
            OpenAiClient.ErrorKind.EMPTY -> getString(R.string.ai_error_empty)
            OpenAiClient.ErrorKind.OTHER -> getString(R.string.ai_error_other, details)
        }
    }

    private fun withDetails(message: String, details: String): String =
        if (details.isBlank()) message else "$message\n$details"

    private fun thirtyDaysAgo(): Long = System.currentTimeMillis() - THIRTY_DAYS * BBRepository.DAY_MS

    override fun onDestroyView() {
        super.onDestroyView()
        typingView = null
        errorView = null
        _binding = null
    }

    private companion object {
        const val THIRTY_DAYS = 30L
        const val HISTORY_LIMIT = 16
        const val ROLE_SYSTEM = "system"
    }
}
