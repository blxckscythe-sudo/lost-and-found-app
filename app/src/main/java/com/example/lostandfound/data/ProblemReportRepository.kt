package com.example.lostandfound.data

import com.example.lostandfound.model.ProblemReport

interface ProblemReportRepository {
    /** Files [report] and returns the persisted report (with its final id). */
    suspend fun submitReport(report: ProblemReport): ProblemReport
}

object ProblemReportRepositoryProvider {
    val repository: ProblemReportRepository by lazy { FirestoreProblemReportRepository() }
}
