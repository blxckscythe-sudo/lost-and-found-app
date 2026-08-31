/**
 * Header: Backs MyClaimsScreen.
 * Combines the current user's submitted claims with the item repository to produce MyClaimRow entries (claim plus the claimed item's title) as a live StateFlow.
 * Reads from ClaimRepository/ItemRepository via combine(); has no write actions of its own.
 */

package com.example.lostandfound.ui.screens.myclaims

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.ClaimRepository
import com.example.lostandfound.data.ClaimRepositoryProvider
import com.example.lostandfound.data.ItemRepository
import com.example.lostandfound.data.ItemRepositoryProvider
import com.example.lostandfound.model.Claim
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** A claim paired with the title of the item it was submitted against, for display. */
data class MyClaimRow(val claim: Claim, val itemTitle: String)

/** Claims the current user has submitted, live-joined against item titles for display. */
class MyClaimsViewModel(
    claimRepository: ClaimRepository = ClaimRepositoryProvider.repository,
    itemRepository: ItemRepository = ItemRepositoryProvider.repository,
    authRepository: AuthRepository = AuthRepositoryProvider.repository
) : ViewModel() {

    private val uid = authRepository.currentUser.value?.uid.orEmpty()

    val myClaims: StateFlow<List<MyClaimRow>> = combine(
        claimRepository.observeClaimsByUser(uid),
        itemRepository.items
    ) { claims, items ->
        claims.map { claim ->
            val title = items.find { it.id == claim.itemId }?.title ?: "Unknown item"
            MyClaimRow(claim, title)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
