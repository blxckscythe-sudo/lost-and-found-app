package com.example.lostandfound.model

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
