package com.example.lostandfound.model

/** A free-text problem report filed from Settings > Support & About, stored in the
 *  "problem_reports" Firestore collection. Write-only from the app. */
data class ProblemReport(
    val id: String = "",
    val reportingUid: String = "",
    val message: String = "",
    val timestamp: Long = 0L
)
