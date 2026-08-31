/**
 * Header: Defines ClaimStatus and the Claim data class representing a claim submitted by a non-reporter user on an item.
 * Tracks the claim's Pending/Approved/Declined lifecycle plus the claimant's identity and message.
 * Stored in the "claims" Firestore collection via FirestoreClaimRepository; submitting one also spawns a Conversation.
 */

package com.example.lostandfound.model

/** Lifecycle of a claim: starts [Pending], then the item's reporter resolves it to
 *  [Approved] or [Declined]. */
enum class ClaimStatus { Pending, Approved, Declined }

/** A claim submitted by someone other than the reporter, stored in "claims" keyed by auto id. */
data class Claim(
    val id: String = "",
    val itemId: String = "",
    val claimantUid: String = "",
    val claimantName: String = "",
    val claimantEmail: String = "",
    val message: String = "",
    val timestamp: Long = 0L,
    val status: ClaimStatus = ClaimStatus.Pending
)
