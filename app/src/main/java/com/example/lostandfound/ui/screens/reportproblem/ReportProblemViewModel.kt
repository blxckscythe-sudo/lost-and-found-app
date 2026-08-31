/**
 * Header: Backs ReportProblemScreen.
 * Submits the user's free-text problem report to the "problem_reports" Firestore collection and tracks submitting/submitted/error state.
 * Delegates persistence to ProblemReportRepository; a thin, single-purpose ViewModel.
 */

package com.example.lostandfound.ui.screens.reportproblem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.ProblemReportRepository
import com.example.lostandfound.data.ProblemReportRepositoryProvider
import com.example.lostandfound.model.ProblemReport
import kotlinx.coroutines.launch

/** Backs [ReportProblemScreen]: submits the free-text message and flips to a confirmation view. */
class ReportProblemViewModel(
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val problemReportRepository: ProblemReportRepository = ProblemReportRepositoryProvider.repository
) : ViewModel() {

    var isSubmitting by mutableStateOf(false)
        private set
    var isSubmitted by mutableStateOf(false)
        private set
    var submitError by mutableStateOf<String?>(null)
        private set

    fun submit(message: String) {
        if (message.isBlank()) return
        val uid = authRepository.currentUser.value?.uid.orEmpty()
        isSubmitting = true
        submitError = null
        viewModelScope.launch {
            runCatching {
                problemReportRepository.submitReport(ProblemReport(reportingUid = uid, message = message.trim()))
            }
                .onSuccess { isSubmitted = true }
                .onFailure { submitError = it.message ?: "Failed to submit report" }
            isSubmitting = false
        }
    }
}
