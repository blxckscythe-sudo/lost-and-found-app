/**
 * Header: Backs MessagesScreen.
 * Streams the signed-in user's conversations live, sorted by most recent activity.
 * Reads through ConversationRepository.observeConversationsForUser, reacting to sign-in/sign-out via flatMapLatest.
 */

package com.example.lostandfound.ui.screens.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.ConversationRepository
import com.example.lostandfound.data.ConversationRepositoryProvider
import com.example.lostandfound.model.Conversation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Backs [MessagesScreen]: the signed-in user's conversations, newest activity first. */
@OptIn(ExperimentalCoroutinesApi::class)
class MessagesViewModel(
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val conversationRepository: ConversationRepository = ConversationRepositoryProvider.repository
) : ViewModel() {

    val currentUserUid: String? get() = authRepository.currentUser.value?.uid

    val conversations: StateFlow<List<Conversation>> = authRepository.currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else conversationRepository.observeConversationsForUser(user.uid)
        }
        .map { list -> list.sortedByDescending { it.lastMessageTimestamp } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
