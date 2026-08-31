/**
 * Header: Backs MyReportsScreen.
 * Exposes the current signed-in user's own reported items as a live-filtered StateFlow derived from the shared item repository.
 * Read-only — filters ItemRepository.items by reporterUid; has no write actions of its own.
 */

package com.example.lostandfound.ui.screens.myreports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.ItemRepository
import com.example.lostandfound.data.ItemRepositoryProvider
import com.example.lostandfound.model.Item
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Items reported by the current signed-in user, live-filtered from the shared item list. */
class MyReportsViewModel(
    itemRepository: ItemRepository = ItemRepositoryProvider.repository,
    authRepository: AuthRepository = AuthRepositoryProvider.repository
) : ViewModel() {

    private val uid = authRepository.currentUser.value?.uid.orEmpty()

    val myItems: StateFlow<List<Item>> = itemRepository.items
        .map { list -> list.filter { it.reporterUid == uid } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
