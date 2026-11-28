package com.eventqr.app.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.feature.certificates.CertificateRulesScreen
import com.eventqr.app.feature.certificates.CertificateRulesViewModel
import com.eventqr.app.feature.events.EventDetails
import com.eventqr.app.feature.events.EventDetailsScreen
import com.eventqr.app.feature.events.EventDetailsViewModel
import com.eventqr.app.feature.events.EventListScreen
import com.eventqr.app.feature.events.EventListViewModel
import com.eventqr.app.feature.milestone.MarshalsScreen
import com.eventqr.app.feature.milestone.MarshalsViewModel
import com.eventqr.app.feature.milestone.MilestoneFormScreen
import com.eventqr.app.feature.milestone.MilestoneFormViewModel
import com.eventqr.app.feature.milestone.MilestoneListScreen
import com.eventqr.app.feature.milestone.MilestoneListViewModel
import com.eventqr.app.feature.milestone.MilestoneSettingsScreen
import com.eventqr.app.feature.milestone.MilestoneSettingsViewModel
import com.eventqr.app.feature.milestone.QuizBuilderScreen
import com.eventqr.app.feature.monitor.SecretCodeScreen
import com.eventqr.app.feature.monitor.SecretCodeViewModel
import com.eventqr.app.feature.organizer.AddListViewModel
import com.eventqr.app.feature.organizer.EventFormScreen
import com.eventqr.app.feature.organizer.EventFormViewModel
import com.eventqr.app.feature.organizer.RegistrationsScreen
import com.eventqr.app.feature.organizer.RegistrationsViewModel
import com.eventqr.app.feature.organizer.ScanPurposesScreen
import com.eventqr.app.feature.organizer.StaffScreen
import com.eventqr.app.preview.PreviewData as D

// Organizer screens for setting up an event and its milestones.

@ScreenPreview
@Composable
fun OrganizerEventListPreview() = PreviewTheme {
    val vm = remember { EventListViewModel(ok(D.events)).apply { events.set(D.events) } }
    EventListScreen(vm, D.organizer, onEvent = {}, onCreate = {}, onProfile = {})
}

@ScreenPreview
@Composable
fun OrganizerEventDetailsPreview() = PreviewTheme {
    val details = EventDetails(D.summit.copy(registrationId = null), milestones = D.setting)
    val vm = remember { EventDetailsViewModel(ok(details), never).apply { this.details.set(details) } }
    EventDetailsScreen(vm, D.organizer, D.links, onBack = {})
}

@ScreenPreview
@Composable
fun CreateEventPreview() = PreviewTheme {
    EventFormScreen(remember { EventFormViewModel(null) { ApiResult.NetworkError } }, onBack = {})
}

@ScreenPreview
@Composable
fun MilestoneSettingsPreview() = PreviewTheme {
    val data = D.researchDay to D.setting.copy(eventId = 3, setStatus = com.eventqr.app.core.network.SetStatus.DRAFT,
        milestoneCount = 2, totalWeight = 60, locked = false, eventStarted = false)
    val vm = remember { MilestoneSettingsViewModel(ok(data)) { ApiResult.NetworkError }.apply { state.set(data) } }
    MilestoneSettingsScreen(vm, onMilestones = {}, onBack = {})
}

@ScreenPreview
@Composable
fun MilestoneListReadyPreview() = PreviewTheme {
    MilestoneListScreen(remember { MilestoneListViewModel(ok(D.milestoneSet)).apply { set.set(D.milestoneSet) } },
        onAdd = {}, onEdit = {}, onBack = {})
}

@ScreenPreview
@Composable
fun MilestoneListDraftPreview() = PreviewTheme {
    MilestoneListScreen(remember { MilestoneListViewModel(ok(D.draftSet)).apply { set.set(D.draftSet) } },
        onAdd = {}, onEdit = {}, onBack = {})
}

private fun quizForm() = MilestoneFormViewModel(12, ok(D.milestoneSet), ok(D.booths), { ApiResult.NetworkError })

@ScreenPreview
@Composable
fun EditQuizMilestonePreview() = PreviewTheme {
    MilestoneFormScreen(remember { quizForm() }, onQuestions = {}, onDone = {}, onBack = {})
}

@ScreenPreview
@Composable
fun QuizBuilderPreview() = PreviewTheme {
    QuizBuilderScreen(remember { quizForm() }, onBack = {})
}

@ScreenPreview
@Composable
fun MarshalsPreview() = PreviewTheme {
    val vm = remember { MarshalsViewModel(ok(D.staffRoles), { ApiResult.NetworkError }, { ApiResult.NetworkError }).apply { staff.set(D.staffRoles) } }
    MarshalsScreen(vm, onStaff = {}, onBack = {})
}

@ScreenPreview
@Composable
fun SecretCodePreview() = PreviewTheme {
    val vm = remember { SecretCodeViewModel(ok(D.codeStatus), { ApiResult.NetworkError }, never).apply { status.set(D.codeStatus) } }
    SecretCodeScreen(vm, onBack = {})
}

@ScreenPreview
@Composable
fun CertificateRulesPreview() = PreviewTheme {
    val vm = remember { CertificateRulesViewModel(ok(D.rules)) { ApiResult.NetworkError }.apply { rules.set(D.rules) } }
    CertificateRulesScreen(vm, onBack = {})
}

@ScreenPreview
@Composable
fun StaffPreview() = PreviewTheme {
    StaffScreen(remember { AddListViewModel(ok(D.staff), { ApiResult.NetworkError }).apply { list.set(D.staff) } }, onBack = {})
}

@ScreenPreview
@Composable
fun ScanPurposesPreview() = PreviewTheme {
    ScanPurposesScreen(remember { AddListViewModel(ok(D.booths), { ApiResult.NetworkError }).apply { list.set(D.booths) } }, onBack = {})
}

@ScreenPreview
@Composable
fun RegistrationsPreview() = PreviewTheme {
    RegistrationsScreen(remember { RegistrationsViewModel(ok(D.registrations)).apply { list.set(D.registrations) } }, onBack = {})
}
