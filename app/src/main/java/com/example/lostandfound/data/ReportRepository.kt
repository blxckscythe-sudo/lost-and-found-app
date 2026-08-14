package com.example.lostandfound.data

import com.example.lostandfound.model.Report

interface ReportRepository {
    /** Files [report] and returns the persisted report (with its final id). */
    suspend fun submitReport(report: Report): Report
}

object ReportRepositoryProvider {
    val repository: ReportRepository by lazy { FirestoreReportRepository() }
}
