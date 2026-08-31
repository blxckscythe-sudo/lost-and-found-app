/**
 * Header: Data model for a user-filed abuse report against an item or reporter, plus its ReportReason enum.
 * Persisted write-only to the "reports" Firestore collection — there is no in-app read path.
 * Written by FirestoreReportRepository from ItemDetailViewModel's report flow; reviewed via the Firebase console.
 */

package com.example.lostandfound.model

enum class ReportReason { Spam, Inappropriate, Scam, Other }

/** A user-filed abuse report against an item/reporter, stored in the "reports" Firestore
 *  collection. Write-only from the app — there is no in-app read path; reports are reviewed
 *  directly in the Firebase console. */
data class Report(
    val id: String = "",
    val reportedItemId: String = "",
    val reportedUid: String = "",
    val reportingUid: String = "",
    val reason: ReportReason = ReportReason.Other,
    val details: String = "",
    val timestamp: Long = 0L
)
