/**
 * Header: Firestore-backed implementation of ReportRepository.
 * Write-only submission of abuse reports into the "reports" collection with a server-stamped timestamp.
 * Backs the report flow triggered from Item Detail's overflow menu.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.Report
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

private const val REPORTS_COLLECTION = "reports"

/** Firestore-backed [ReportRepository]. Write-only — no listener/query, so no index needed. */
class FirestoreReportRepository : ReportRepository {

    private val db = FirebaseFirestore.getInstance()
    private val reportsCollection = db.collection(REPORTS_COLLECTION)

    override suspend fun submitReport(report: Report): Report {
        val docRef = reportsCollection.document()
        val saved = report.copy(id = docRef.id)
        docRef.set(saved.toFirestoreMap()).await()
        return saved
    }
}

/** Field set written for a newly-filed report, with a server-stamped [Report.timestamp]. */
private fun Report.toFirestoreMap(): Map<String, Any?> = mapOf(
    "reportedItemId" to reportedItemId,
    "reportedUid" to reportedUid,
    "reportingUid" to reportingUid,
    "reason" to reason.name,
    "details" to details,
    "timestamp" to FieldValue.serverTimestamp()
)
