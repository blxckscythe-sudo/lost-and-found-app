package com.example.lostandfound.data

import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.ClaimStatus
import kotlinx.coroutines.flow.Flow

interface ClaimRepository {
    /** Live claims submitted against a specific item — for the reporter's Claims section. */
    fun observeClaimsForItem(itemId: String): Flow<List<Claim>>

    /** Live claims a given user has submitted — for My Claims. */
    fun observeClaimsByUser(uid: String): Flow<List<Claim>>

    suspend fun submitClaim(claim: Claim): Claim

    suspend fun updateClaimStatus(claimId: String, status: ClaimStatus)

    /** Permanently removes a claim — used by account deletion. */
    suspend fun deleteClaim(claimId: String)
}

/** Provides the single, app-wide [ClaimRepository] instance. */
object ClaimRepositoryProvider {
    val repository: ClaimRepository by lazy { FirestoreClaimRepository() }
}
