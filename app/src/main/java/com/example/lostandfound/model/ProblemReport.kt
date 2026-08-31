/**
 * Header: Data model for a free-text problem report filed from Settings > Support & About.
 * Persisted write-only to the "problem_reports" Firestore collection — there is no in-app read path.
 * Written by FirestoreProblemReportRepository from ReportProblemViewModel.
 */

package com.example.lostandfound.model

/** A free-text problem report filed from Settings > Support & About, stored in the
 *  "problem_reports" Firestore collection. Write-only from the app. */
data class ProblemReport(
    val id: String = "",
    val reportingUid: String = "",
    val message: String = "",
    val timestamp: Long = 0L
)
