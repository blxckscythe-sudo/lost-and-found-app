/**
 * Header: Defines the abstraction over filing abuse reports against an item/reporter.
 * Exposes a single submitReport entry point that returns the persisted report with its final id.
 * Implemented by FirestoreReportRepository and used by ItemDetailViewModel's report/block flow.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.Report

/** Abstraction over filing abuse reports against an item/reporter. */
interface ReportRepository {
    /** Files [report] and returns the persisted report (with its final id). */
    suspend fun submitReport(report: Report): Report
}

object ReportRepositoryProvider {
    val repository: ReportRepository by lazy { FirestoreReportRepository() }
}
