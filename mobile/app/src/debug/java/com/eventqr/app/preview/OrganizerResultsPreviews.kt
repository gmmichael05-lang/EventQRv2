package com.eventqr.app.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.feature.certificates.EligibilityScreen
import com.eventqr.app.feature.certificates.EligibilityViewModel
import com.eventqr.app.feature.evaluation.EvaluationScreen
import com.eventqr.app.feature.evaluation.EvaluationViewModel
import com.eventqr.app.feature.evaluation.QuestionnaireResultsScreen
import com.eventqr.app.feature.evaluation.QuestionnaireResultsViewModel
import com.eventqr.app.feature.monitor.AttendeeProgressScreen
import com.eventqr.app.feature.monitor.AttendeeProgressViewModel
import com.eventqr.app.feature.monitor.DashboardScreen
import com.eventqr.app.feature.monitor.DashboardViewModel
import com.eventqr.app.feature.monitor.PauseHistoryScreen
import com.eventqr.app.feature.monitor.PauseHistoryViewModel
import com.eventqr.app.feature.monitor.TimelineScreen
import com.eventqr.app.feature.monitor.TimelineViewModel
import com.eventqr.app.preview.PreviewData as D

// Organizer screens for watching an event live and handling results afterwards.

@ScreenPreview
@Composable
fun DashboardPreview() = PreviewTheme {
    val vm = remember { DashboardViewModel(ok(D.dashboard)) { error("No export in previews") }.apply { dashboard.set(D.dashboard) } }
    DashboardScreen(vm, eventId = 2, onAttendee = { _, _ -> }, onBack = {})
}

@ScreenPreview
@Composable
fun AttendeeProgressPreview() = PreviewTheme {
    val vm = remember { AttendeeProgressViewModel { _, _, _ -> ApiResult.Ok(D.attendeeProgress) }.apply { list.set(D.attendeeProgress) } }
    AttendeeProgressScreen(vm, onAttendee = { _, _ -> }, onBack = {})
}

@ScreenPreview
@Composable
fun TimelinePreview() = PreviewTheme {
    TimelineScreen(remember { TimelineViewModel(ok(D.timeline)).apply { items.set(D.timeline) } }, attendeeName = "Alex Reyes", onBack = {})
}

@ScreenPreview
@Composable
fun PauseHistoryPreview() = PreviewTheme {
    val vm = remember { PauseHistoryViewModel { ApiResult.Ok(D.history) }.apply { history.set(D.history) } }
    PauseHistoryScreen(vm, onBack = {})
}

@ScreenPreview
@Composable
fun EligibilityPreview() = PreviewTheme {
    val vm = remember { EligibilityViewModel(ok(D.eligibility), { ApiResult.NetworkError }, { ApiResult.NetworkError }).apply { preview.set(D.eligibility) } }
    EligibilityScreen(vm, onBack = {})
}

@ScreenPreview
@Composable
fun EvaluationBaselinePreview() = PreviewTheme {
    val vm = remember {
        EvaluationViewModel(
            loadBaseline = ok(D.baseline), saveBaseline = { ApiResult.NetworkError },
            loadSamples = ok(D.samples), draw = { ApiResult.NetworkError }, saveManual = { _, _ -> ApiResult.NetworkError },
            loadMetrics = ok(D.metrics), loadAccounts = ok(D.testAccounts), setAccounts = { ApiResult.NetworkError },
            export = { error("No export in previews") },
        ).apply {
            baseline.set(Unit)
            samples.set(D.samples)
            metrics.set(D.metrics)
            accounts.set(D.testAccounts)
        }
    }
    EvaluationScreen(vm, eventId = 4, onBack = {})
}

@ScreenPreview
@Composable
fun QuestionnaireResultsPreview() = PreviewTheme {
    val vm = remember { QuestionnaireResultsViewModel(ok(D.results), never).apply { results.set(D.results) } }
    QuestionnaireResultsScreen(vm, eventEnded = true, onBack = {})
}
