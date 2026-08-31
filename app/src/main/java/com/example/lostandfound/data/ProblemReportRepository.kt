/**
 * Header: Defines the abstraction over filing free-text problem reports from Settings > Support & About.
 * Exposes a single submitReport entry point that returns the persisted report with its final id.
 * Implemented by FirestoreProblemReportRepository and used by ReportProblemViewModel.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.ProblemReport

/** Abstraction over filing free-text problem reports from Settings > Support & About. */
interface ProblemReportRepository {
    /** Files [report] and returns the persisted report (with its final id). */
    suspend fun submitReport(report: ProblemReport): ProblemReport
}

object ProblemReportRepositoryProvider {
    val repository: ProblemReportRepository by lazy { FirestoreProblemReportRepository() }
}
