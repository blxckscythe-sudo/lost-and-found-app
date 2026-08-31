/**
 * Header: Backs ConversationScreen.
 * Streams a single conversation's metadata and messages live, sends new messages, and marks the conversation read for the signed-in user.
 * Constructed with a specific conversationId via ConversationViewModelFactory, mirroring ItemDetailViewModel's factory pattern.
 */

package com.example.lostandfound.ui.screens.messages

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.ConversationRepository
import com.example.lostandfound.data.ConversationRepositoryProvider
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.data.UserRepositoryProvider
import com.example.lostandfound.model.Conversation
import com.example.lostandfound.model.Message
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Backs [ConversationScreen]: a single conversation's live metadata + message history, sending
 *  new messages, and clearing the unread indicator for the signed-in user while the chat is open. */
class ConversationViewModel(
    private val conversationId: String,
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val userRepository: UserRepository = UserRepositoryProvider.repository,
    private val conversationRepository: ConversationRepository = ConversationRepositoryProvider.repository
) : ViewModel() {

    val currentUserUid: String? get() = authRepository.currentUser.value?.uid

    val conversation: StateFlow<Conversation?> = conversationRepository.observeConversation(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val messages: StateFlow<List<Message>> = conversationRepository.observeMessages(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var messageText by mutableStateOf("")
        private set

    var isSending by mutableStateOf(false)
        private set

    fun onMessageTextChange(value: String) {
        messageText = value
    }

    fun sendMessage() {
        val text = messageText.trim()
        if (text.isBlank() || isSending) return
        val user = authRepository.currentUser.value ?: return
        isSending = true
        messageText = ""
        viewModelScope.launch {
            val senderName = userRepository.getProfileOnce(user.uid)?.displayName?.ifBlank { null }
                ?: user.displayName.ifBlank { null }
                ?: "Anonymous"
            runCatching { conversationRepository.sendMessage(conversationId, user.uid, senderName, text) }
            isSending = false
        }
    }

    /** Clears the current user's unread indicator for this conversation — safe to call
     *  repeatedly (e.g. every time a new message arrives while the chat is open). */
    fun markRead() {
        val uid = currentUserUid ?: return
        viewModelScope.launch { runCatching { conversationRepository.markConversationRead(conversationId, uid) } }
    }
}

class ConversationViewModelFactory(private val conversationId: String) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ConversationViewModel(conversationId) as T
    }
}
