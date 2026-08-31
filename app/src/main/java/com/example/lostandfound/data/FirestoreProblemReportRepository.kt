/**
 * Header: Firestore-backed implementation of ProblemReportRepository.
 * Write-only submission of user-filed problem reports into the "problem_reports" collection with a server-stamped timestamp.
 * Backs the "Report a Problem" screen reachable from Settings.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.ProblemReport
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

private const val PROBLEM_REPORTS_COLLECTION = "problem_reports"

/** Firestore-backed [ProblemReportRepository]. Write-only — no listener/query, so no index
 *  needed. */
class FirestoreProblemReportRepository : ProblemReportRepository {

    private val db = FirebaseFirestore.getInstance()
    private val problemReportsCollection = db.collection(PROBLEM_REPORTS_COLLECTION)

    override suspend fun submitReport(report: ProblemReport): ProblemReport {
        val docRef = problemReportsCollection.document()
        val saved = report.copy(id = docRef.id)
        docRef.set(saved.toFirestoreMap()).await()
        return saved
    }
}

/** Field set written for a newly-filed problem report, with a server-stamped [ProblemReport.timestamp]. */
private fun ProblemReport.toFirestoreMap(): Map<String, Any?> = mapOf(
    "reportingUid" to reportingUid,
    "message" to message,
    "timestamp" to FieldValue.serverTimestamp()
)
