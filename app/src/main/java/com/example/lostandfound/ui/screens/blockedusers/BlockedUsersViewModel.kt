/**
 * Header: Backs BlockedUsersScreen.
 * Resolves the current user's blocked-uid list from their profile into full UserProfile objects and exposes an unblock action.
 * Reads/writes through UserRepository; unblocking here lets that reporter's items reappear on Home.
 */

package com.example.lostandfound.ui.screens.blockedusers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.data.UserRepositoryProvider
import com.example.lostandfound.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Lists the profiles the current user has blocked, resolved from their profile's
 *  `blockedUids`, and lets them unblock one at a time. */
class BlockedUsersViewModel(
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val userRepository: UserRepository = UserRepositoryProvider.repository
) : ViewModel() {

    private val uid = authRepository.currentUser.value?.uid.orEmpty()

    private val blockedUidsFlow = userRepository.observeProfile(uid).map { it?.blockedUids ?: emptyList() }

    private val _blockedProfiles = MutableStateFlow<List<UserProfile>>(emptyList())
    val blockedProfiles: StateFlow<List<UserProfile>> = _blockedProfiles

    init {
        viewModelScope.launch {
            blockedUidsFlow.collect { uids ->
                _blockedProfiles.value = uids.mapNotNull { userRepository.getProfileOnce(it) }
            }
        }
    }

    fun unblock(blockedUid: String) {
        if (uid.isBlank()) return
        viewModelScope.launch {
            runCatching { userRepository.unblockUser(uid, blockedUid) }
        }
    }
}
